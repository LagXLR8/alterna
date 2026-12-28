#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>
#moj_import <alterna:flashlight.glsl>

// One triangle over the whole screen, see rift_fog.vsh. What is the same for every pixel is worked
// out here: how bright each lamp glares into the camera.

uniform sampler2D DepthSampler;

flat out mat4 invViewProj;
flat out vec4 glare;

void main() {
    vec2 pos = vec2(float((gl_VertexID & 1) << 2) - 1.0, float((gl_VertexID & 2) << 1) - 1.0);
    gl_Position = vec4(pos, 0.0, 1.0);
    mat4 viewProj = ProjMat * ModelViewMat;
    invViewProj = inverse(viewProj);

    glare = vec4(0.0);
    vec2 size = vec2(textureSize(DepthSampler, 0));
    for (int i = 0; i < int(FlashlightParams.x); i++) {
        vec3 toCamera = -Flashlights[i].Origin.xyz;
        float along = dot(toCamera, Flashlights[i].Axis.xyz);
        if (along < 0.3) continue;
        float strength = flashlight_profile(flashlight_beam_coords(i, toCamera, along));
        if (strength <= 0.0) continue;
        vec4 clip = viewProj * vec4(Flashlights[i].Origin.xyz, 1.0);
        if (clip.w <= 0.0) continue;
        vec2 uv = clip.xy / clip.w * 0.5 + 0.5;
        float seen = 0.0;
        for (int k = 0; k < 12; k++) {
            float r = sqrt((float(k) + 0.5) / 12.0) * 0.07 / clip.w, a = float(k) * 2.3999632;
            vec2 at = uv + vec2(cos(a) * size.y / size.x, sin(a)) * r;
            if (any(lessThan(at, vec2(0.0))) || any(greaterThan(at, vec2(1.0)))) continue;
            float depth = textureLod(DepthSampler, at, 0.0).r * 2.0 - 1.0;
            vec4 there = invViewProj * vec4(at * 2.0 - 1.0, depth, 1.0);
            seen += step(length(toCamera) - 0.35, length(there.xyz / there.w));
        }
        glare[i] = strength * seen / 12.0;
    }
}
