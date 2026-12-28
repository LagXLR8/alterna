#version 330

#moj_import <minecraft:globals.glsl>
#moj_import <alterna:rift_rays.glsl>

// The net of light that the waves throw on whatever lies under them. Laid over the solid part of
// the picture, before the water: that is multiplied by twice what comes out of here.

// 60 frames of light caught on the floor under a patch of waves, a loop that also repeats in both
// directions: 4 by 5 tiles with three frames each in red, green and blue, as sqrt(light / 9)
uniform sampler2D CausticsSampler;
// how many blocks below the surface the first one is that keeps the light off what is under it
uniform sampler2D TopSampler;

flat in mat4 invViewProj;

out vec4 fragColor;

const float TEXEL = 1.0 / 16.0, FRAMES = 60.0, FRAMES_PER_SECOND = 8.0;
// a source block stands this high
const float FULL = 8.0 / 9.0;
// where the pattern gets lost in the distance
const float FADE_FROM = 40.0, FADE_TO = 62.0;

float frame(ivec2 texel, int n) {
    int tile = n / 3;
    float c = texelFetch(CausticsSampler, texel + 128 * ivec2(tile % 4, tile / 4), 0)[n % 3];
    return c * c * 9.0;
}

// p in texels, 128 of them until it repeats
float net(vec2 p, float time) {
    ivec2 texel = ivec2(mod(floor(p), 128.0));
    float at = mod(time * FRAMES_PER_SECOND, FRAMES);
    int n = int(at);
    return mix(frame(texel, n), frame(texel, (n + 1) % 60), fract(at));
}

// Two nets of different size, now the one, now the other, so that one does not see them repeat.
float caustics(vec2 p) {
    float which = smoothstep(0.38, 0.62, noise(p * 0.11 + vec2(0.012, -0.017) * Camera.w));
    float a = which < 1.0 ? net(p / TEXEL, Camera.w) : 0.0;
    float b = which > 0.0 ? net(vec2(p.x * 0.8 - p.y * 0.6, p.x * 0.6 + p.y * 0.8) / TEXEL * 0.74 + 37.0, Camera.w * 0.87 + 2.9) : 0.0;
    return mix(a, b, which);
}

// Which way the surface in this pixel faces.
vec3 facing(ivec2 pixel, vec3 here) {
    vec3 r = position(pixel + ivec2(1, 0), invViewProj) - here, l = here - position(pixel - ivec2(1, 0), invViewProj);
    vec3 u = position(pixel + ivec2(0, 1), invViewProj) - here, d = here - position(pixel - ivec2(0, 1), invViewProj);
    // over an edge the one of the two that stays on this side of it
    vec3 n = normalize(cross(dot(r, r) < dot(l, l) ? r : l, dot(u, u) < dot(d, d) ? u : d));
    if (dot(n, here) > 0.0) n = -n;
    // blocks face straight in one direction
    vec3 a = abs(n);
    float most = max(a.x, max(a.y, a.z));
    return most > 0.97 ? sign(n) * step(most, a) : n;
}

// How much of the light gets here past what is above, going up along it.
float open(vec3 p, float below) {
    float left = 1.0;
    float up = 0.0;
    for (int i = 0; i < 7; i++) {
        float top = textureLod(TopSampler, (p.xz + Shape.xy * up) / 128.0, 0.0).r * 255.0 + FULL;
        left = min(left, 1.0 - smoothstep(0.25, 1.1, below - up - top));
        up += 0.7 + 0.55 * float(i);
    }
    return left;
}

void main() {
    fragColor = vec4(0.5);
    ivec2 pixel = ivec2(gl_FragCoord.xy);
    vec3 here = position(pixel, invViewProj);
    float far = length(here), below = Camera.z - here.y;
    if (far > FADE_TO || below <= 0.0) return;

    vec3 normal = facing(pixel, here);
    float turned = clamp(0.12 + 1.05 * dot(normal, toLight()), 0.0, 1.0) * smoothstep(-0.5, 0.0, normal.y);
    if (turned <= 0.0) return;

    // the middle of the texel of the block that this is in
    vec3 p = vec3(Camera.x + here.x, FULL - below, Camera.y + here.z) + normal * 0.5 * TEXEL;
    p = (floor(p / TEXEL) + 0.5) * TEXEL - normal * TEXEL;
    below = FULL - p.y;
    vec2 entry = p.xz + Shape.xy * below;
    vec3 light = entering(entry);
    if (light.g < 0.004) return;
    vec3 off = p + normal * 0.55;
    light *= turned * open(off, FULL - off.y);

    // the waves need some water to bundle the light, and more of it blurs and swallows it again
    float sharp = smoothstep(0.0, 1.6, below) * smoothstep(FADE_TO, FADE_FROM, far);
    // where many texels fall into one pixel the net would only flicker
    float texels = far * far * 23.0 / (ScreenSize.y * max(abs(dot(normal, here)), 0.1));
    sharp /= 1.0 + 0.04 * texels * texels;
    float c = mix(1.0, min(caustics(entry), 5.0), sharp * (0.55 + 0.45 * exp(-below / 30.0)));
    light *= (0.55 + 0.9 * waves(entry)) * exp(-below * vec3(0.050, 0.030, 0.032)) * exp(-far / (1.2 * BayColor.w));
    // nearly white, whatever the colour of the water
    light = mix(light, vec3(light.g), 0.55);
    fragColor.rgb = 0.5 + 0.5 * light * max(c - 0.35, 0.0) * 0.62;
}
