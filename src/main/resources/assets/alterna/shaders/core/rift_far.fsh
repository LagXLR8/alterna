#version 330

#moj_import <minecraft:globals.glsl>

// What closes the rift where the loaded chunks end: a wall of haze standing at the edge of the
// view, as high as the rim of the rift. It hides the sky (and the black below the horizon) that
// would show there, and the last chunks in front of it fade into it. See RiftFar.java.

layout(std140) uniform RiftFarInfo {
    // rgb near the rim, how strong it all is; negative for the clouds only
    vec4 HighColor;
    // rgb at the bottom, how far away it stands
    vec4 LowColor;
    // camera (x and z wrapped), height of the rim
    vec4 Place;
    // which way the rift runs (x, z), how clearly it does, how open it is all around
    vec4 Run;
};

uniform sampler2D DepthSampler;

flat in mat4 invViewProj;

out vec4 fragColor;

const float BOTTOM = -330.0;

float hash(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * 0.1031);
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

float noise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x), mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), f.x), f.y);
}

void main() {
    float depth = texelFetch(DepthSampler, ivec2(gl_FragCoord.xy), 0).r;
    vec4 unproj = invViewProj * vec4(gl_FragCoord.xy / ScreenSize * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    vec3 at = unproj.xyz / unproj.w;
    float away = max(length(at.xz), 0.0001), far = LowColor.a;
    vec3 wall = at * (far / away); // where the same look meets the wall
    // along the rift its rock is much further off than the view goes, so more of the sky is left there
    float along = abs(dot(at.xz / away, Run.xy));
    wall.y *= 1.0 + Run.w * 0.5 + 1.7 * Run.z * along * along * along;
    float near = 1.0;
    bool beyond = depth >= 1.0 || away > far; // the sky, or a cloud further off than the wall
    if (HighColor.a < 0.0 && (depth >= 1.0 || away <= far * 1.02 || Place.y + at.y < 60.0)) discard; // second time: only the clouds, drawn since; no rock, the storm of the ice cave may lie over that
    if (beyond) {
        at = wall;
    } else {
        near = smoothstep(far * 0.70, far * 0.96, away);
        if (near <= 0.0) discard;
    }
    float height = Place.y + at.y, rim = Place.w;
    float alpha = near * abs(HighColor.a) * (1.0 - smoothstep(rim - 210.0, rim + 40.0, height));
    if (alpha <= 0.003) discard;

    float up = clamp((Place.y + wall.y - BOTTOM) / (rim - BOTTOM), 0.0, 1.0);
    vec3 color = mix(LowColor.rgb, HighColor.rgb, pow(up, 1.6));
    // faint columns and ledges, so that it looks like rock far off and not like a painted screen
    vec2 turn = normalize(at.xz) * far;
    float side = noise((turn + Place.xz) / 22.0) * 0.6 + noise((turn + Place.xz) / 7.0) * 0.4;
    float ledge = noise(vec2((Place.y + wall.y) / 26.0, side * 3.0));
    color *= 1.0 + (side - 0.5) * 0.42 + (ledge - 0.5) * 0.22;
    // no bands in the dark
    color += (hash(gl_FragCoord.xy) - 0.5) / 255.0;
    fragColor = vec4(max(color, 0.0), alpha);
}
