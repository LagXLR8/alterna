#version 330

// Lays the beam over the finished picture. Neighbours at about the same depth are averaged, which
// takes the grain out of the beam without smearing it over edges.

uniform sampler2D BeamSampler;
uniform sampler2D DepthSampler;

out vec4 fragColor;

float distance_at(ivec2 pixel) {
    float depth = texelFetch(DepthSampler, clamp(pixel, ivec2(0), textureSize(DepthSampler, 0) - 1), 0).r;
    return 1.0 / max(1.0 - depth, 1.0e-7);
}

void main() {
    ivec2 pixel = ivec2(gl_FragCoord.xy);
    ivec2 half_ = pixel / 2, last = textureSize(BeamSampler, 0) - 1;
    float here = distance_at(pixel);
    vec3 sum = vec3(0.0);
    float weights = 0.0;
    for (int x = -2; x <= 2; x++) {
        for (int y = -2; y <= 2; y++) {
            ivec2 at = clamp(half_ + ivec2(x, y), ivec2(0), last);
            float there = distance_at(at * 2 + 1);
            float weight = 1.0 / (0.02 + abs(there - here) / min(there, here));
            weight *= 1.0 - 0.1 * float(x * x + y * y);
            weight = max(weight, 0.0);
            vec3 c = texelFetch(BeamSampler, at, 0).rgb;
            sum += c * c * weight;
            weights += weight;
        }
    }
    fragColor = vec4(sqrt(sum / max(weights, 1.0e-4)), 1.0);
}
