#version 330

// Shared by the passes that draw daylight in the rift sea. Needs minecraft:globals.glsl.

layout(std140) uniform RiftRaysInfo {
    // camera x and z, how far the surface is above it, seconds
    vec4 Camera;
    // how far the light leans in x and z per block up, how far away there are shafts, depth over which they fade
    vec4 Shape;
    // rgb of the light of the sky, one over the width of the map in blocks
    vec4 SkyColor;
    // rgb of the light in the Fungite Bay, how far one sees
    vec4 BayColor;
};

uniform sampler2D DepthSampler;
uniform sampler2D SkySampler; // red: open to the sky, green: the bay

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

// Light behind the waves at a place on the surface: broad patches that wander one way, narrower
// ones that wander the other, so shafts swell, split and die down again.
float waves(vec2 p) {
    float t = Camera.w;
    float broad = noise(p * 0.15 + vec2(0.045, 0.028) * t);
    float narrow = noise(vec2(p.x * 0.8 - p.y * 0.6, p.x * 0.6 + p.y * 0.8) * 0.55 - vec2(0.065, -0.090) * t);
    float fine = noise(p * 1.45 + vec2(-0.13, 0.15) * t);
    float bundled = smoothstep(0.30, 0.66, broad * narrow + 0.12 * fine);
    return bundled * (0.35 + 1.9 * fine * fine);
}

// The light that comes in at a place on the surface.
vec3 entering(vec2 p) {
    vec2 open = texture(SkySampler, p * SkyColor.w).rg;
    return open.r * SkyColor.rgb + open.g * BayColor.rgb;
}

vec3 toLight() {
    return normalize(vec3(Shape.x, 1.0, Shape.y));
}

// What a pixel shows, relative to the camera.
vec3 position(ivec2 pixel, mat4 invViewProj) {
    float depth = texelFetch(DepthSampler, clamp(pixel, ivec2(0), textureSize(DepthSampler, 0) - 1), 0).r;
    vec4 unproj = invViewProj * vec4((vec2(pixel) + 0.5) / ScreenSize * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    return unproj.xyz / unproj.w;
}
