#version 330

// The game's own terrain shader with flashlights added. In use only while one is lit nearby.

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:globals.glsl>
#moj_import <minecraft:chunksection.glsl>
#moj_import <alterna:flashlight.glsl>
#moj_import <alterna:flashlight_surface.glsl>

uniform sampler2D Sampler0;

in float sphericalVertexDistance;
in float cylindricalVertexDistance;
in vec4 vertexColor;
in vec2 texCoord0;
in vec3 surfacePos;
in vec4 surfaceColor;

out vec4 fragColor;

vec4 sampleNearest(sampler2D source, vec2 uv, vec2 pixelSize, vec2 du, vec2 dv, vec2 texelScreenSize) {
    // Convert our UV back up to texel coordinates and find out how far over we are from the center of each pixel
    vec2 uvTexelCoords = uv / pixelSize;
    vec2 texelCenter = round(uvTexelCoords) - 0.5f;
    vec2 texelOffset = uvTexelCoords - texelCenter;

    // Move our offset closer to the texel center based on texel size on screen
    texelOffset = (texelOffset - 0.5f) * pixelSize / texelScreenSize + 0.5f;
    texelOffset = clamp(texelOffset, 0.0f, 1.0f);

    uv = (texelCenter + texelOffset) * pixelSize;
    return textureGrad(source, uv, du, dv);
}

vec4 sampleNearest(sampler2D source, vec2 uv, vec2 pixelSize) {
    vec2 du = dFdx(uv);
    vec2 dv = dFdy(uv);
    vec2 texelScreenSize = sqrt(du * du + dv * dv);
    return sampleNearest(source, uv, pixelSize, du, dv, texelScreenSize);
}

// Rotated Grid Super-Sampling
vec4 sampleRGSS(sampler2D source, vec2 uv, vec2 pixelSize) {
    vec2 du = dFdx(uv);
    vec2 dv = dFdy(uv);

    vec2 texelScreenSize = sqrt(du * du + dv * dv);
    float maxTexelSize = max(texelScreenSize.x, texelScreenSize.y);

    float minPixelSize = min(pixelSize.x, pixelSize.y);

    float transitionStart = minPixelSize * 1.0;
    float transitionEnd = minPixelSize * 2.0;
    float blendFactor = smoothstep(transitionStart, transitionEnd, maxTexelSize);

    float duLength = length(du);
    float dvLength = length(dv);
    float minDerivative = min(duLength, dvLength);
    float maxDerivative = max(duLength, dvLength);

    float effectiveDerivative = sqrt(minDerivative * maxDerivative);

    float mipLevelExact = max(0.0, log2(effectiveDerivative / minPixelSize));

    float mipLevelLow = floor(mipLevelExact);
    float mipLevelHigh = mipLevelLow + 1.0;
    float mipBlend = fract(mipLevelExact);

    const vec2 offsets[4] = vec2[](
    vec2(0.125, 0.375),
    vec2(-0.125, -0.375),
    vec2(0.375, -0.125),
    vec2(-0.375, 0.125)
    );

    vec4 rgssColorLow = vec4(0.0);
    vec4 rgssColorHigh = vec4(0.0);
    for (int i = 0; i < 4; ++i) {
        vec2 sampleUV = uv + offsets[i] * pixelSize;
        rgssColorLow += textureLod(source, sampleUV, mipLevelLow);
        rgssColorHigh += textureLod(source, sampleUV, mipLevelHigh);
    }
    rgssColorLow *= 0.25;
    rgssColorHigh *= 0.25;

    vec4 rgssColor = mix(rgssColorLow, rgssColorHigh, mipBlend);

    vec4 nearestColor = sampleNearest(source, uv, pixelSize, du, dv, texelScreenSize);

    return mix(nearestColor, rgssColor, blendFactor);
}

// Water is no mirror, but ripples catch the lamp here and there.
vec3 flashlight_glints(vec3 pos, vec3 normal) {
    vec3 world = pos + FlashlightCamera.xyz;
    float time = FlashlightCamera.w;
    vec2 p = floor((abs(normal.y) > 0.5 ? world.xz : world.xy + world.zy) * 16.0) / 16.0;
    vec2 ripple = 0.10 * vec2(sin(p.x * 5.1 + p.y * 2.3 + time * 1.7) + sin(p.y * 9.7 - p.x * 3.1 - time * 2.6),
                              sin(p.y * 4.7 - p.x * 1.9 + time * 1.4) + sin(p.x * 8.9 + p.y * 4.3 + time * 2.9));
    vec3 n = abs(normal.y) > 0.5 ? normalize(vec3(ripple.x, normal.y, ripple.y)) : normal;
    vec3 sum = vec3(0.0);
    for (int i = 0; i < int(FlashlightParams.x); i++) {
        vec3 toPos = pos - Flashlights[i].Origin.xyz;
        float dist = length(toPos), along = dot(toPos, Flashlights[i].Axis.xyz);
        if (dist > Flashlights[i].Origin.w || along < 0.02) continue;
        vec3 halfway = normalize(-toPos / dist - normalize(pos));
        float light = flashlight_profile(flashlight_beam_coords(i, toPos, along)) * flashlight_falloff(dist, Flashlights[i].Origin.w);
        if (light > 0.001) sum += Flashlights[i].Color.rgb * light * pow(max(dot(n, halfway), 0.0), 180.0) * flashlight_visibility(i, pos + normal * 0.05);
    }
    return sum;
}

void main() {
    vec4 texel = UseRgss == 1 ? sampleRGSS(Sampler0, texCoord0, 1.0f / TextureSize) : sampleNearest(Sampler0, texCoord0, 1.0f / TextureSize);
    vec4 color = texel * vertexColor;
    color = mix(FogColor * vec4(1, 1, 1, color.a), color, ChunkVisibility);
#ifdef ALPHA_CUTOUT
    if (color.a < ALPHA_CUTOUT) {
        discard;
    }
#endif
    fragColor = apply_fog(color, sphericalVertexDistance, cylindricalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);

    vec3 normal = flashlight_normal(surfacePos);
    float clear = flashlight_clear(sphericalVertexDistance, cylindricalVertexDistance) * ChunkVisibility;
    vec3 light = flashlight_irradiance(surfacePos, normal, 1.0);
    vec3 surface = min(texel.rgb * surfaceColor.rgb * flashlight_unshade(normal), vec3(1.0));
#ifdef FLASHLIGHT_WATER
    // light goes into water and glass rather than staying on top, and shows what is behind
    float through = 1.0 - smoothstep(0.75, 0.98, fragColor.a);
    fragColor.rgb = flashlight_apply(fragColor.rgb, surface, light * mix(1.0, 0.03, through), clear);
    fragColor.a *= 1.0 - 0.55 * through * clear * (1.0 - exp(-0.9 * max(light.r, max(light.g, light.b))));
#else
    fragColor.rgb = flashlight_apply(fragColor.rgb, surface, light, clear);
#endif
#ifdef FLASHLIGHT_WATER
    vec3 glint = 1.0 - exp(-2.2 * clear * flashlight_glints(surfacePos, normal));
    fragColor.rgb += glint * (1.0 - fragColor.rgb);
    fragColor.a = max(fragColor.a, max(glint.r, max(glint.g, glint.b)));
#endif
}
