#version 330

// For renderers that do not draw blocks with the game's own shaders (Sodium, or a shader pack in
// Iris). All there is to go by then is the finished picture and its depth: where a pixel is follows
// from the depth, its own colour is guessed from how it compares with the pixels round it.

#moj_import <minecraft:fog.glsl>
#moj_import <alterna:flashlight.glsl>
#moj_import <alterna:flashlight_surface.glsl>

uniform sampler2D SceneSampler;
uniform sampler2D DepthSampler;

flat in mat4 invViewProj;

out vec4 fragColor;

vec3 position_at(ivec2 pixel, ivec2 size) {
    pixel = clamp(pixel, ivec2(0), size - 1);
    float depth = texelFetch(DepthSampler, pixel, 0).r;
    vec4 unproj = invViewProj * vec4((vec2(pixel) + 0.5) / vec2(size) * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    return unproj.xyz / unproj.w;
}

// The neighbour that lies on the same surface is the closer one of the two.
vec3 along_surface(vec3 pos, vec3 before, vec3 after) {
    vec3 a = pos - before, b = after - pos;
    return dot(a, a) < dot(b, b) ? a : b;
}

void main() {
    ivec2 pixel = ivec2(gl_FragCoord.xy), size = textureSize(DepthSampler, 0);
    vec4 scene = texelFetch(SceneSampler, pixel, 0);
    vec3 seen = max(scene.rgb - FlashlightPicture.x, vec3(0.0)) / (1.0 - FlashlightPicture.x) * FlashlightPicture.z;
    fragColor = vec4(seen, scene.a);
    if (texelFetch(DepthSampler, pixel, 0).r >= 1.0) return;
    vec3 pos = position_at(pixel, size);
    vec3 normal = cross(along_surface(pos, position_at(pixel - ivec2(1, 0), size), position_at(pixel + ivec2(1, 0), size)),
                        along_surface(pos, position_at(pixel - ivec2(0, 1), size), position_at(pixel + ivec2(0, 1), size)));
    normal = dot(normal, normal) > 1.0e-14 ? normalize(normal) : normalize(-pos);
    if (dot(normal, pos) > 0.0) normal = -normal;

    vec3 light = flashlight_irradiance(pos, normal, 1.0);
    if (max(light.r, max(light.g, light.b)) < 0.0005) return;
    float around = max(scene.r, max(scene.g, scene.b)), weights = 1.0;
    for (int k = 0; k < 16; k++) {
        float r = sqrt((float(k) + 0.5) / 16.0) * float(size.y) * 0.022, a = float(k) * 2.3999632;
        ivec2 at = clamp(pixel + ivec2(vec2(cos(a), sin(a)) * r), ivec2(0), size - 1);
        vec3 there = position_at(at, size);
        float weight = 1.0 / (1.0 + 40.0 * abs(dot(there - pos, normal)));
        vec3 c = texelFetch(SceneSampler, at, 0).rgb;
        around += max(c.r, max(c.g, c.b)) * weight;
        weights += weight;
    }
    around /= weights;
    vec3 surface = min(scene.rgb * clamp(0.5 / max(around, 0.004), 0.6, 14.0), vec3(0.92));
    float far = length(pos);
    fragColor.rgb = flashlight_apply(seen, surface, light, flashlight_clear(far, fog_cylindrical_distance(pos)));
}
