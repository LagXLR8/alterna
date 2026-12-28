#version 330

#moj_import <minecraft:globals.glsl>
#moj_import <alterna:rift_rays.glsl>

// Shafts of daylight in the rift sea, at half the resolution. Walks along the view through the
// water, looks up where the light at each point came in through the surface, and how the waves
// there bundled it.

flat in mat4 invViewProj;

out vec4 fragColor;

const int STEPS = 36;

void main() {
    vec3 world = position(ivec2(gl_FragCoord.xy) * 2 + 1, invViewProj);
    float far = length(world);
    vec3 dir = world / far;
    far = min(far, Shape.z);
    if (dir.y > 0.001) far = min(far, Camera.z / dir.y);

    // a little noise in where the walk starts hides its steps
    float start = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
    vec3 shafts = vec3(0.0), glow = vec3(0.0);
    for (int i = 0; i < STEPS; i++) {
        // short steps close by, longer ones further off
        float f = (float(i) + start) / float(STEPS);
        float t = far * f * (0.45 + 0.55 * f), stride = far * (0.45 + 1.1 * f) / float(STEPS);
        vec3 p = dir * t;
        float below = Camera.z - p.y;
        vec2 entry = Camera.xy + p.xz + Shape.xy * below;
        vec3 light = entering(entry);
        if (light.g < 0.004) continue;
        // not right in front of the eyes, and murkier with distance
        light *= smoothstep(0.0, 3.0, t) * (1.0 - t / Shape.z) * exp(-below / Shape.w) * stride;
        shafts += waves(entry) * light;
        glow += light;
    }
    float towards = max(dot(dir, toLight()), 0.0);
    float t2 = towards * towards, t8 = t2 * t2 * t2 * t2;
    vec3 sum = shafts / 24.0 * (0.9 + 1.2 * t2) + glow / 24.0 * (0.05 * t2 + 0.30 * t8 + 0.40 * t8 * t8 * t8);
    fragColor = vec4(sqrt(min(sum, 1.0)), 1.0);
}
