#version 330

#moj_import <minecraft:globals.glsl>
#moj_import <alterna:rift_rays.glsl>

// Lays the daylight of the rift sea over the finished picture: the shafts, which come at half the
// resolution, and where the view reaches the surface from below, the sun seen through the waves.

uniform sampler2D RaysSampler;

flat in mat4 invViewProj;

out vec4 fragColor;

// How the same noise slopes.
vec2 slope(vec2 p) {
    vec2 i = floor(p), f = p - i;
    vec2 u = f * f * (3.0 - 2.0 * f), du = 6.0 * f * (1.0 - f);
    float a = hash(i), b = hash(i + vec2(1.0, 0.0)), c = hash(i + vec2(0.0, 1.0)), d = hash(i + vec2(1.0, 1.0));
    return du * vec2(mix(b - a, d - c, u.y), mix(c - a, d - b, u.x));
}

// The sky and the sun in it, as the waves let them through. far is how far off that is.
vec3 surface(vec3 dir, float far) {
    vec2 p = Camera.xy + dir.xz * far;
    vec3 light = entering(p);
    if (light.g < 0.004) return vec3(0.0);
    float t = Camera.w;
    // small waves run together in the distance
    float small = 1.0 / (1.0 + far * far * 0.0009 / max(dir.y, 0.1));
    vec2 tilt = 0.16 * slope(p * 0.33 + vec2(0.16, 0.09) * t)
              + 0.17 * slope(vec2(p.x * 0.8 - p.y * 0.6, p.x * 0.6 + p.y * 0.8) * 0.85 - vec2(0.21, -0.27) * t)
              + 0.13 * small * slope(vec2(p.x * 0.6 + p.y * 0.8, p.y * 0.6 - p.x * 0.8) * 2.3 + vec2(-0.45, 0.38) * t);
    vec3 normal = normalize(vec3(tilt.x, -1.0, tilt.y));
    vec3 through = refract(dir, normal, 1.33);
    if (through == vec3(0.0)) return vec3(0.0); // too flat: the surface mirrors the dark water
    // the sun stands lower in the air than its light runs in the water
    vec2 lean = toLight().xz * 1.33;
    vec3 sun = vec3(lean.x, sqrt(max(1.0 - dot(lean, lean), 0.05)), lean.y);
    float at = max(dot(through, sun), 0.0);
    float glare = 1.5 * pow(at, 220.0) + 0.75 * pow(at, 36.0) + 0.24 * pow(at, 5.0);
    float window = smoothstep(0.0, 0.35, through.y);
    float lost = exp(-far / (0.55 * BayColor.w));
    // what is brightest looks white
    vec3 color = light * (0.10 + glare);
    return (color + 0.35 * max(color.g - 0.55, 0.0)) * window * lost;
}

// Averages the neighbours at about the same distance, which takes the grain out of the shafts
// without smearing them over edges.
vec3 shafts(ivec2 pixel, float here) {
    ivec2 center = pixel / 2, last = textureSize(RaysSampler, 0) - 1;
    vec3 sum = vec3(0.0);
    float weights = 0.0;
    for (int x = -2; x <= 2; x++) {
        for (int y = -2; y <= 2; y++) {
            ivec2 at = clamp(center + ivec2(x, y), ivec2(0), last);
            // beyond the last shafts it makes no difference how far
            float there = min(length(position(at * 2 + 1, invViewProj)), Shape.z);
            float weight = max(1.0 - 0.11 * float(x * x + y * y), 0.0) / (0.05 + abs(there - here) / min(there, here));
            vec3 c = texelFetch(RaysSampler, at, 0).rgb;
            sum += c * c * weight;
            weights += weight;
        }
    }
    return sum / max(weights, 1.0e-4);
}

void main() {
    ivec2 pixel = ivec2(gl_FragCoord.xy);
    vec3 world = position(pixel, invViewProj);
    float far = length(world);
    vec3 dir = world / far;
    vec3 sum = shafts(pixel, min(far, Shape.z));
    if (dir.y > 0.02) {
        float top = Camera.z / dir.y;
        if (far > top * 0.985 - 0.25) sum += surface(dir, top);
    }
    fragColor = vec4(sum, 0.0);
}
