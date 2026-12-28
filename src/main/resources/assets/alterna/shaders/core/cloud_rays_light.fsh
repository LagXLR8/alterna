#version 330

#moj_import <minecraft:globals.glsl>
#moj_import <alterna:cloud_rays.glsl>

// Lays the shafts under the clouds of the rift, which come at half the resolution, over the picture.

uniform sampler2D RaysSampler;

flat in mat4 invViewProj;

out vec4 fragColor;

// Averages the neighbours at about the same distance, which takes the grain out of the shafts
// without smearing them over edges.
float shafts(ivec2 pixel, float here) {
    ivec2 center = pixel / 2, last = textureSize(RaysSampler, 0) - 1;
    float sum = 0.0;
    float weights = 0.0;
    for (int x = -2; x <= 2; x++) {
        for (int y = -2; y <= 2; y++) {
            ivec2 at = clamp(center + ivec2(x, y), ivec2(0), last);
            // beyond the last shafts it makes no difference how far
            float there = min(length(position(at * 2 + 1, invViewProj)), Shape.z);
            float weight = max(1.0 - 0.11 * float(x * x + y * y), 0.0) / (0.05 + abs(there - here) / min(there, here));
            float c = texelFetch(RaysSampler, at, 0).r;
            sum += c * c * weight;
            weights += weight;
        }
    }
    return sum / max(weights, 1.0e-4);
}

void main() {
    ivec2 pixel = ivec2(gl_FragCoord.xy);
    float far = min(length(position(pixel, invViewProj)), Shape.z);
    fragColor = vec4(shafts(pixel, far) * Color.rgb, 0.0);
}
