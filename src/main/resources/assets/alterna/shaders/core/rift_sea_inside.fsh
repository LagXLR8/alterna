#version 330

#moj_import <minecraft:globals.glsl>

// The view of a diver in the rift sea, laid over the finished picture. The game's fog is the same
// in all directions, so whatever lies in thicker silt than the diver gets the rest of it here.
// Shader packs leave out that fog too; with one, this puts it back, ending at the surface.

layout(std140) uniform RiftSeaInfo {
    // rgb of the silt further down, how far the surface is above the camera
    vec4 SiltColor;
    // rgb, how far one sees
    vec4 SeaColor;
    // where the silt begins relative to the camera, over how many blocks it thickens, what a block
    // of the thickest takes away, whether the fog is missing
    // (1) and how much is swallowed even close by (on top of that 1)
    vec4 SeaParams;
};

uniform sampler2D DepthSampler;

flat in mat4 invViewProj;

out vec4 fragColor;

void main() {
    float depth = texelFetch(DepthSampler, ivec2(gl_FragCoord.xy), 0).r;
    vec4 unproj = invViewProj * vec4(gl_FragCoord.xy / ScreenSize * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    vec3 world = unproj.xyz / unproj.w;
    float water = length(world), fall = max(-world.y / water, 0.0001);
    float ahead = min(water, SeaColor.a); // nothing is seen beyond that

    // the silt between here and there that is thicker than around the camera
    float start = max(SeaParams.x, 0.0); // how deep in it the camera is
    float end = max(SeaParams.x + fall * ahead, start);
    float extra = exp(-start / SeaParams.y) * (end - start) - SeaParams.y * (exp(-start / SeaParams.y) - exp(-end / SeaParams.y));
    float silt = 1.0 - exp(-SeaParams.z * extra / fall);
    // the clear water in front of it is not perfectly clear
    silt *= 1.0 - clamp((start - SeaParams.x) / fall / SeaColor.a, 0.0, 1.0);

    if (world.y > SiltColor.a) water *= SiltColor.a / world.y;
    float fog = max(min(SeaParams.w, 1.0) * clamp(water / SeaColor.a, 0.0, 1.0), SeaParams.w - 1.0);
    float alpha = 1.0 - (1.0 - fog) * (1.0 - silt);
    // the fog lies in front of the silt
    fragColor = vec4(mix(SiltColor.rgb, SeaColor.rgb, alpha > 0.0 ? fog / alpha : 1.0), alpha);
}
