#version 330

// Shared by the two passes that draw the sun under the clouds of the rift. Needs minecraft:globals.glsl.

layout(std140) uniform CloudRaysInfo {
    // camera x and z, how far the highest clouds are above it, seconds
    vec4 Camera;
    // how far the light leans in x and z per block up, how far away there are shafts, depth over which they fade
    vec4 Shape;
    // rgb of the light, one over the width of the map in blocks
    vec4 Color;
    // from the highest clouds down to the dense ones in the mouth, and to the sea; what the map holds as 1, in blocks;
    // what is left of the light below the dense clouds
    vec4 Depth;
};

uniform sampler2D DepthSampler;

float hash(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * 0.1031);
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

float noise(vec2 p) {
    vec2 i = floor(p), f = p - i;
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x), mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), f.x), f.y);
}

// What a pixel shows, relative to the camera.
vec3 position(ivec2 pixel, mat4 invViewProj) {
    float depth = texelFetch(DepthSampler, clamp(pixel, ivec2(0), textureSize(DepthSampler, 0) - 1), 0).r;
    vec4 unproj = invViewProj * vec4((vec2(pixel) + 0.5) / ScreenSize * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    return unproj.xyz / unproj.w;
}
