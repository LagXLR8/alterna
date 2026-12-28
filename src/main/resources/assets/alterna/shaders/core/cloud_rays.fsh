#version 330

#moj_import <minecraft:globals.glsl>
#moj_import <alterna:cloud_rays.glsl>

// Shafts of sunlight that fall into the rift through the gaps in its clouds, at half the resolution.
// Walks along the view and looks up through which place in the clouds the light at each point came.

// red: how much light the clouds let through, green: how deep it falls before it meets rock,
// blue: how much of it the dense clouds further down let through
uniform sampler2D GapSampler;

flat in mat4 invViewProj;

out vec4 fragColor;

const int STEPS = 72;
// Above the dense clouds everything is open and bright, and one looks through many shafts at once.
// So there are fewer of them, and those far off count less.
const float ABOVE = 0.60, CLEAR = 130.0;

// Few and broad shafts, with a finer grain in them, that change slowly. The higher from, the fewer.
float bundle(vec2 p, float from) {
    float t = Camera.w;
    float broad = noise(p * 0.075 + vec2(0.010, 0.006) * t);
    float fine = noise(vec2(p.x * 0.8 - p.y * 0.6, p.x * 0.6 + p.y * 0.8) * 0.23 - vec2(0.018, -0.022) * t);
    return smoothstep(from, from + 0.20, broad + 0.34 * (fine - 0.5)) * (0.5 + 1.2 * fine);
}

void main() {
    vec3 world = position(ivec2(gl_FragCoord.xy) * 2 + 1, invViewProj);
    float far = length(world);
    vec3 dir = world / far;
    far = min(far, Shape.z);
    float near = 0.0; // from above, it begins where the view goes down through the highest clouds
    if (Camera.z < 0.0) near = dir.y < -0.001 ? Camera.z / dir.y : far;
    else if (dir.y > 0.001) far = min(far, Camera.z / dir.y);
    if (dir.y < -0.001) far = min(far, max(Depth.y - Camera.z, 0.0) / -dir.y);
    if (near >= far) {
        fragColor = vec4(0.0, 0.0, 0.0, 1.0);
        return;
    }

    // what is on the other side of the dense clouds shows only through their gaps
    bool under = Camera.z > Depth.x;
    float veil = 1.0, cross = abs(dir.y) > 0.001 ? (Camera.z - Depth.x) / dir.y : -1.0;
    if (cross > 0.0 && cross < far) {
        float gap = textureLod(GapSampler, (Camera.xy + dir.xz * cross + Shape.xy * Depth.x) * Color.w, 0.0).b;
        veil = gap * gap;
    }

    float start = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
    float sum = 0.0;
    for (int i = 0; i < STEPS; i++) {
        float f = (float(i) + start) / float(STEPS);
        float t = near + (far - near) * f * (0.4 + 0.6 * f), stride = (far - near) * (0.4 + 1.2 * f) / float(STEPS);
        vec3 p = dir * t;
        float below = Camera.z - p.y;
        vec2 aside = p.xz + Shape.xy * below, entry = Camera.xy + aside;
        vec3 gap = textureLod(GapSampler, entry * Color.w, 0.0).rgb;
        // the map ends half its width away
        gap.r *= 1.0 - smoothstep(0.43, 0.49, max(abs(aside.x), abs(aside.y)) * Color.w);
        if (gap.r < 0.01) continue;
        float lit = gap.r * smoothstep(-1.0, 5.0, gap.g * Depth.z - below);
        // the dense clouds take most of it, and below them it thins out with depth
        float deeper = max(below - Depth.x, 0.0);
        float deep = smoothstep(-6.0, 10.0, below - Depth.x);
        lit *= mix(ABOVE * exp(-(t - near) / CLEAR), gap.b * Depth.w, deep) * exp(-deeper / Shape.w);
        if (under != (below > Depth.x)) lit *= veil;
        // they form under the highest clouds, and thin out with distance
        lit *= smoothstep(0.0, 14.0, below) * smoothstep(0.0, mix(60.0, 10.0, deep), t) * (1.0 - t / Shape.z);
        sum += lit * (bundle(entry, mix(0.66, 0.56, deep)) + 0.015 * deep) * stride;
    }
    float towards = max(dot(dir, normalize(vec3(Shape.x, 1.0, Shape.y))), 0.0);
    float t2 = towards * towards;
    sum *= (0.75 + 0.9 * t2 * t2) / 2.6;
    // never a white wall, however many of them stand behind each other
    sum = 1.0 - exp(-sum);
    fragColor = vec4(vec3(sqrt(sum)), 1.0);
}
