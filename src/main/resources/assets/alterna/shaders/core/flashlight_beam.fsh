#version 330

// The beam itself: light caught by dust in the air, and far more of it by murky water. Half the
// resolution of the screen, written as square roots because eight bits are few for something so dim.

#moj_import <alterna:flashlight.glsl>

uniform sampler2D DepthSampler;

flat in mat4 invViewProj;
flat in vec4 glare;

out vec4 fragColor;

const int STEPS = 16;

float hash(vec3 p) {
    p = fract(p * vec3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yxz + 33.33);
    return fract((p.x + p.y) * p.z);
}

float cloud(vec3 p) {
    vec3 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(hash(i), hash(i + vec3(1, 0, 0)), f.x), mix(hash(i + vec3(0, 1, 0)), hash(i + vec3(1, 1, 0)), f.x), f.y),
               mix(mix(hash(i + vec3(0, 0, 1)), hash(i + vec3(1, 0, 1)), f.x), mix(hash(i + vec3(0, 1, 1)), hash(i + vec3(1, 1, 1)), f.x), f.y), f.z);
}

// Which part of the view ray runs through the cone of light i. Empty when x > y.
vec2 inside_cone(int i, vec3 dir, float far) {
    vec3 co = -Flashlights[i].Origin.xyz, axis = Flashlights[i].Axis.xyz;
    float range = Flashlights[i].Origin.w;
    float cos2 = 1.0 / (1.0 + Flashlights[i].Axis.w * Flashlights[i].Axis.w);
    // never further than the light reaches
    float mid = -dot(co, dir);
    float reach = range * range - dot(co, co) + mid * mid;
    if (reach <= 0.0) return vec2(1.0, 0.0);
    reach = sqrt(reach);
    vec2 span = vec2(max(mid - reach, 0.0), min(mid + reach, far));
    float da = dot(dir, axis), ca = dot(co, axis);
    // in front of the lamp
    if (abs(da) > 1.0e-5) {
        float cross0 = -ca / da;
        if (da > 0.0) span.x = max(span.x, cross0); else span.y = min(span.y, cross0);
    } else if (ca < 0.0) return vec2(1.0, 0.0);
    float a = da * da - cos2, b = da * ca - dot(dir, co) * cos2, c = ca * ca - dot(co, co) * cos2;
    float disc = b * b - a * c;
    if (abs(a) < 1.0e-6) return span;
    if (disc <= 0.0) return a > 0.0 ? span : vec2(1.0, 0.0);
    disc = sqrt(disc);
    float t0 = (-b - disc) / a, t1 = (-b + disc) / a;
    if (a < 0.0) return vec2(max(span.x, min(t0, t1)), min(span.y, max(t0, t1)));
    float near = min(t0, t1), beyond = max(t0, t1);
    return da > 0.0 ? vec2(max(span.x, beyond), span.y) : vec2(span.x, min(span.y, near));
}

void main() {
    ivec2 pixel = ivec2(gl_FragCoord.xy) * 2 + 1;
    vec2 size = vec2(textureSize(DepthSampler, 0));
    float depth = texelFetch(DepthSampler, min(pixel, ivec2(size) - 1), 0).r;
    vec4 unproj = invViewProj * vec4(vec2(pixel) / size * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    vec3 dir = unproj.xyz / unproj.w;
    float far = length(dir);
    dir /= far;

    vec3 sum = vec3(0.0);
    float noise = flashlight_noise(gl_FragCoord.xy);
    for (int i = 0; i < int(FlashlightParams.x); i++) {
        vec3 color = Flashlights[i].Color.rgb;
        vec2 span = inside_cone(i, dir, far);
        if (span.y > span.x) {
            vec3 beam = vec3(0.0);
            float before = 0.0;
            for (int k = 0; k < STEPS; k++) {
                float t = (float(k) + noise) / float(STEPS);
                // closer together near the camera, where the beam is brightest
                t = t * mix(t, 1.0, 0.35);
                float at = mix(span.x, span.y, t);
                float next = (float(k) + 1.0) / float(STEPS);
                next *= mix(next, 1.0, 0.35);
                float width = (next - before) * (span.y - span.x);
                before = next;
                vec3 pos = dir * at, toPos = pos - Flashlights[i].Origin.xyz;
                float dist = length(toPos), along = dot(toPos, Flashlights[i].Axis.xyz);
                float light = flashlight_profile(flashlight_beam_coords(i, toPos, max(along, 0.001)));
                if (light < 0.004) continue;
                float edge = clamp(1.0 - dist / Flashlights[i].Origin.w, 0.0, 1.0);
                light *= edge * edge / (0.30 + dist * dist * 0.16);
                // small grains throw light mostly onwards: a lamp pointed at you glares, your own hardly shows
                float cosine = dot(toPos / max(dist, 0.001), -dir);
                float onwards = 0.75 / pow(1.25 - cosine, 1.5);
                // in water it is thrown about so often that it evens out
                light *= FlashlightMedium.r > 0.0 ? min(onwards, 0.45) : onwards;
                vec3 world = pos + FlashlightCamera.xyz;
                float drift = FlashlightCamera.w * 0.16;
                float dust = cloud(world * 1.3 + vec3(drift, -drift * 0.4, drift * 0.6));
                light *= 0.45 + 1.8 * dust * dust;
                beam += light * width * flashlight_visibility(i, pos) * exp(-FlashlightMedium.rgb * (dist + at));
            }
            sum += beam * color * FlashlightMedium.w;
        }
        // looking into the lamp
        if (glare[i] > 0.0) {
            vec3 toLamp = Flashlights[i].Origin.xyz;
            float lampDist = length(toLamp);
            toLamp /= lampDist;
            float angle = acos(clamp(dot(dir, toLamp), -1.0, 1.0));
            vec3 right = normalize(cross(toLamp, vec3(0.0, 1.0, 0.001))), up = cross(right, toLamp);
            float turn = atan(dot(dir, up), dot(dir, right));
            float rays = 0.55 + 0.45 * pow(abs(cos(turn * 3.0 + 0.4)), 14.0) + 0.25 * pow(abs(cos(turn * 7.0 + 1.9)), 22.0);
            float disc = 0.05 / lampDist;
            float flare = 1.6 * exp(-pow(angle / (disc + 0.006), 2.0)) + rays * 0.008 / (angle * 14.0 + 0.05) * exp(-angle * 9.0) + 0.010 * exp(-angle * 4.0);
            sum += color * glare[i] * flare * exp(-FlashlightMedium.rgb * lampDist * 1.5) / (1.0 + lampDist * 0.05) * 0.4;
        }
    }
    sum = 1.0 - exp(-sum);
    fragColor = vec4(sqrt(sum) + (noise - 0.5) / 255.0, 1.0);
}
