#version 330

// What the flashlights do to a surface. Needs alterna:flashlight.glsl and minecraft:fog.glsl.

// The same for a surface: the further a shadow falls from what casts it, the softer its edge.
vec3 flashlight_shadow(int i, vec3 pos, vec3 normal, float facing, float noise) {
    if (Flashlights[i].Side.w < 0.5) return vec3(1.0);
    float tileSize = FlashlightParams.w;
    float spread = 2.0 * Flashlights[i].Axis.w;
    float along = dot(pos - Flashlights[i].Origin.xyz, Flashlights[i].Axis.xyz);
    float texel = spread * along / tileSize;
    vec4 s = Flashlights[i].ToShadow * vec4(pos + normal * (0.012 + texel * (1.2 + 2.0 * (1.0 - facing))), 1.0);
    s.xyz /= s.w;
    vec2 tileSpan = Flashlights[i].Tile.zw - Flashlights[i].Tile.xy;
    float here = s.w - 0.012 - texel * 1.5;
    vec2 low = Flashlights[i].Tile.xy, high = Flashlights[i].Tile.zw;

    // radius of the reflector, in blocks
    const float bulb = 0.055;
    float turn = noise * 6.2831853;
    // look for whatever is in the way
    float search = clamp(bulb / spread * (1.0 / 0.9 - 1.0 / max(along, 1.0)), 2.0 / tileSize, 0.045);
    float blockers = 0.0, blockerDepth = 0.0;
    for (int k = 0; k < 6; k++) {
        float r = sqrt((float(k) + 0.5) / 6.0), a = float(k) * 2.3999632 + turn;
        float d = flashlight_linear_depth(textureLod(FlashlightShadow, clamp(s.xy + vec2(cos(a), sin(a)) * r * search * tileSpan, low, high), 0.0).r);
        if (d < here) {
            blockers += 1.0;
            blockerDepth += d;
        }
    }
    vec3 tint = flashlight_to_linear(textureLod(FlashlightTint, clamp(s.xy, low, high), 0.0).rgb);
    if (blockers < 0.5) return tint;
    blockerDepth /= blockers;
    float soft = clamp(bulb * (s.w - blockerDepth) / max(blockerDepth, 0.2) / (spread * s.w), 1.1 / tileSize, 0.045);
    float lit = 0.0;
    for (int k = 0; k < 12; k++) {
        float r = sqrt((float(k) + 0.5) / 12.0), a = float(k) * 2.3999632 + turn;
        float d = flashlight_linear_depth(textureLod(FlashlightShadow, clamp(s.xy + vec2(cos(a), sin(a)) * r * soft * tileSpan, low, high), 0.0).r);
        lit += step(here, d);
    }
    return tint * lit / 12.0;
}

// Which blocks each glow light sees: red what it sees, green where there is anything but wall.
uniform sampler2D GlowSeen;

float glow_visible(int i, vec3 pos) {
    float tile = GlowLights[i].Color.w;
    if (tile < -0.5) return 1.0;
    float side = GlowParams.y;
    vec3 cell = pos - GlowLights[i].Corner.xyz;
    if (any(lessThan(cell, vec3(0.5))) || any(greaterThan(cell, vec3(side - 0.5)))) return 0.0;
    float layer = floor(cell.y - 0.5), between = cell.y - 0.5 - layer;
    vec2 size = vec2(textureSize(GlowSeen, 0));
    vec2 corner = vec2(mod(tile, 6.0) * side * 5.0, floor(tile / 6.0) * side * 4.0);
    vec2 seen = vec2(0.0);
    for (int k = 0; k < 2; k++) {
        float at = min(layer + float(k), side - 1.0);
        vec2 slice = vec2(mod(at, 5.0), floor(at / 5.0)) * side;
        seen += textureLod(GlowSeen, (corner + slice + cell.xz) / size, 0.0).rg * (k == 0 ? 1.0 - between : between);
    }
    return smoothstep(0.1, 0.9, seen.r / max(seen.g, 0.02));
}

vec3 glow_irradiance(vec3 pos, vec3 normal, float diffuse) {
    vec3 sum = vec3(0.0);
    int count = int(GlowParams.x);
    for (int i = 0; i < count; i++) {
        vec3 toLight = GlowLights[i].Origin.xyz - pos;
        float dist2 = dot(toLight, toLight), range = GlowLights[i].Origin.w;
        if (dist2 >= range * range) continue;
        float dist = sqrt(dist2) + 0.0001;
        // the cube is not a point: what lies close beside it is lit a little round the corner
        float facing = mix(0.6, clamp((dot(normal, toLight / dist) + 0.25) / 1.25, 0.0, 1.0), diffuse);
        float window = 1.0 - dist2 / (range * range);
        float light = facing * window * window / (0.35 + dist2 * 0.55);
        if (light < 0.0005) continue;
        light *= glow_visible(i, pos + normal * diffuse * 0.5);
        sum += GlowLights[i].Color.rgb * exp(-FlashlightMedium.rgb * dist) * light;
    }
    return sum;
}

// Light of all flashlights on a surface, linear, before the surface's own colour. pos is relative to
// the camera. diffuse 0 is for things without a surface, such as particles.
vec3 flashlight_irradiance(vec3 pos, vec3 normal, float diffuse) {
    vec3 sum = glow_irradiance(pos, normal, diffuse);
    float noise = flashlight_noise(gl_FragCoord.xy);
    int count = int(FlashlightParams.x);
    for (int i = 0; i < count; i++) {
        vec3 toPos = pos - Flashlights[i].Origin.xyz;
        float dist = length(toPos);
        float range = Flashlights[i].Origin.w;
        if (dist < range) {
            float along = dot(toPos, Flashlights[i].Axis.xyz);
            if (along > 0.02) {
                float beam = flashlight_profile(flashlight_beam_coords(i, toPos, along));
                float facing = max(dot(normal, -toPos / dist), 0.0);
                float light = beam * flashlight_falloff(dist, range) * mix(0.75, facing, diffuse);
                if (light > 0.0002) {
                    vec3 water = exp(-FlashlightMedium.rgb * dist);
                    sum += Flashlights[i].Color.rgb * water * light * flashlight_shadow(i, pos, normal * diffuse, facing, noise);
                }
            }
        }
        // one bounce off the lit spot fills the dark round it with a little of its colour
        vec3 toSpot = Flashlights[i].BounceOrigin.xyz - pos;
        float spotDist2 = dot(toSpot, toSpot);
        if (spotDist2 < 256.0) {
            float spotDist = sqrt(spotDist2) + 0.001;
            float leaves = clamp(dot(Flashlights[i].BounceNormal.xyz, -toSpot / spotDist) * 0.75 + 0.25, 0.0, 1.0);
            float arrives = mix(0.7, max(dot(normal, toSpot / spotDist) * 0.8 + 0.2, 0.0), diffuse);
            float window = 1.0 - spotDist2 / 256.0;
            float spot = Flashlights[i].BounceOrigin.w;
            sum += Flashlights[i].BounceColor.rgb * leaves * arrives * window * window / (1.0 + spot * spot + spotDist2);
        }
    }
    return sum;
}

// Adds light to a pixel that already has the game's own light and fog in it. clear is how much of the
// light still gets to the eye through the fog.
vec3 flashlight_apply(vec3 shaded, vec3 surface, vec3 light, float clear) {
    if (max(light.r, max(light.g, light.b)) * clear < 0.0008) return shaded;
    vec3 before = flashlight_to_linear(shaded);
    vec3 added = flashlight_to_linear(surface) * light * clear;
    added /= 1.0 + added;
    return flashlight_to_gamma(before + (1.0 - before) * added);
}

// The game darkens the sides of blocks by a fixed amount to fake a sun. Under a lamp that is wrong.
float flashlight_unshade(vec3 normal) {
    vec3 n = abs(normal);
    float shade = n.x > 0.9 ? 0.6 : n.z > 0.9 ? 0.8 : normal.y < -0.9 ? 0.5 : 1.0;
    return 1.0 / mix(1.0, shade, 0.85);
}

// Towards the camera, from how the position changes across the screen.
vec3 flashlight_normal(vec3 pos) {
    vec3 n = cross(dFdx(pos), dFdy(pos));
    float len = length(n);
    if (len < 1.0e-12) return normalize(-pos);
    n /= len;
    return dot(n, pos) > 0.0 ? -n : n;
}

// A lamp carries further than the daylight the game's fog is made for, so
// what it lights stays visible for a good bit longer than the rest.
float flashlight_clear(float sphericalDistance, float cylindricalDistance) {
    float murk = linear_fog_value(sphericalDistance, FogEnvironmentalStart, FogEnvironmentalEnd * FlashlightPicture.y);
    float edge = linear_fog_value(cylindricalDistance, FogRenderDistanceStart, FogRenderDistanceEnd);
    return (1.0 - murk) * (1.0 - murk) * (1.0 - edge);
}
