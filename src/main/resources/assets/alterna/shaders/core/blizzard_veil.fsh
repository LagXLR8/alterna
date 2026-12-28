#version 330

#moj_import <minecraft:globals.glsl>

// The storm inside the ice cave. Every line of sight gathers driven snow only along the part of it
// that runs through the cave: from outside the mouth is a white wall and the rift stays clear, and
// from just inside one can look out. See BlizzardVeil.java; the shape follows FrostlaceShelf.java.

layout(std140) uniform BlizzardVeilInfo {
    // which way the cave goes in (x, z), how far in the camera is, how far to the side
    vec4 Cave;
    // camera above the water, logarithm of the view at the water and on the summit, nothing nearer than this;
    // under water, negative, how far one sees there
    vec4 Air;
    // rgb, how much of it all there is, 1 for all of it; negative for the clouds only
    vec4 Snow;
    // camera, less the way the wind has blown so far; height of the camera
    vec4 Drift;
};

uniform sampler2D DepthSampler;

flat in mat4 invViewProj;

out vec4 fragColor;

const float FRONT = -6.0, BACK = 462.0, SIDE = 172.0, HALL = 200.0, SUMMIT = 236.0, TOP = 332.0, WOODS = 42.0;
const int STEPS = 22;

float hash(vec3 p) {
    p = fract(p * 0.1031);
    p += dot(p, p.zyx + 31.32);
    return fract((p.x + p.y) * p.z);
}

float noise(vec3 p) {
    vec3 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    vec2 o = vec2(0.0, 1.0);
    return mix(mix(mix(hash(i), hash(i + o.yxx), f.x), mix(hash(i + o.xyx), hash(i + o.yyx), f.x), f.y),
               mix(mix(hash(i + o.xxy), hash(i + o.yxy), f.x), mix(hash(i + o.xyy), hash(i + o.yyy), f.x), f.y), f.z);
}

void main() {
    float depth = texelFetch(DepthSampler, ivec2(gl_FragCoord.xy), 0).r;
    vec4 unproj = invViewProj * vec4(gl_FragCoord.xy / ScreenSize * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    vec3 at = unproj.xyz / unproj.w;
    float far = length(at);
    vec3 dir = at / far;
    // second time: only the clouds of the sky, drawn since; they show where no rock is loaded
    if (Snow.a < 0.0 && (depth >= 1.0 || Drift.w + at.y < 60.0)) discard;
    if (depth >= 1.0) far = 1200.0;
    // a diver, second time: gusts on the surface, and nowhere else
    bool gusts = Air.w < 0.0 && Snow.a < 1.0;
    if (gusts) {
        if (abs(Air.x + at.y) > 0.5) discard;
        far = 1200.0;
    }
    // into the axes of the cave: in, up, aside
    vec3 from = vec3(Cave.z, Air.x, Cave.w), go = vec3(dot(dir.xz, Cave.xy), dir.y, dir.z * Cave.x - dir.x * Cave.y);
    vec3 safe = mix(go, vec3(1.0e-5), lessThan(abs(go), vec3(1.0e-5)));
    vec3 a = (vec3(FRONT, 0.0, -SIDE - HALL) - from) / safe, b = (vec3(BACK, TOP, SIDE) - from) / safe;
    vec3 lo = min(a, b), hi = max(a, b);
    float begin = max(max(lo.x, max(lo.y, lo.z)), max(Air.w, 0.0)), end = min(min(hi.x, min(hi.y, hi.z)), far);
    if (end <= begin) discard;
    end = min(end, begin + 420.0);

    // looking back out through the mouth one sees further than into the storm
    float out_ = smoothstep(0.15, 0.80, -go.x) * (1.0 - smoothstep(50.0, 120.0, from.x));
    float left = 1.0, light = 0.0, was = 0.0;
    for (int i = 0; i < STEPS; i++) {
        // close steps first: there the storm hides everything within a few blocks
        float s = float(i + 1) / float(STEPS), next = s * s * (end - begin), t = begin + (was + next) * 0.5;
        vec3 p = from + go * t;
        float deep = smoothstep(-4.0, 48.0, p.x);
        float roof = 60.0 + 52.0 * smoothstep(-10.0, 90.0, p.x) + 210.0 * smoothstep(100.0, 240.0, p.x);
        float wide = 44.0 + 124.0 * smoothstep(-6.0, 118.0, p.x) + (p.z < 0.0 ? HALL * smoothstep(70.0, 170.0, p.x) : 0.0);
        float within = (1.0 - smoothstep(roof, roof + 8.0, p.y)) * (1.0 - smoothstep(wide, wide + 8.0, abs(p.z)));
        float sight = mix(Air.y, Air.z, pow(clamp(p.y / SUMMIT, 0.0, 1.0), 0.8));
        // milder among the trees of the side hall
        float view = exp(mix(sight, max(sight, log(WOODS)), smoothstep(105.0, 165.0, -p.z)));
        float drift = noise((Drift.xyz + dir * t) / vec3(15.0, 9.0, 15.0));
        float thick = 4.6 / view * deep * within * (0.45 + 1.1 * drift) * (1.0 - 0.72 * out_);
        float keep = exp(-thick * (next - was));
        light += left * (1.0 - keep) * (0.90 + 0.20 * drift);
        left *= keep;
        was = next;
        if (left < 0.004) break;
    }
    float alpha = (1.0 - left) * abs(Snow.a);
    // the water between a diver and the surface swallows it like everything else
    if (Air.w < 0.0) alpha *= pow(clamp(1.0 + begin / Air.w, 0.0, 1.0), 1.4);
    if (gusts) {
        vec3 p = Drift.xyz + dir * begin;
        alpha *= smoothstep(0.25, 0.80, 0.65 * noise(p / vec3(9.0, 60.0, 9.0)) + 0.35 * noise(p / vec3(2.6, 60.0, 2.6)));
    }
    if (alpha < 0.003) discard;
    vec3 color = Snow.rgb * light / max(1.0 - left, 0.001);
    if (gusts) color = mix(color, vec3(0.93, 0.97, 1.0), 0.6);
    // no bands
    color += (hash(vec3(gl_FragCoord.xy, 1.0)) - 0.5) / 255.0;
    fragColor = vec4(color, alpha);
}
