#version 330

#moj_import <minecraft:globals.glsl>

// The rift sea from above. This fragment lies on the surface; the depth buffer tells what is
// behind it. The more water in between, the more of the sea's own colour.

layout(std140) uniform RiftSeaInfo {
    // mesh origin relative to the camera, strength
    vec4 Origin;
    // rgb, and how much of it is left where the water is bottomless
    vec4 SeaColor;
    // where the silt begins relative to the camera, over how many blocks it thickens, what a block
    // of the thickest silt and one of clear water take away
    vec4 SeaParams;
};

uniform sampler2D DepthSampler;

in vec3 surfacePos;
in vec3 light;
flat in mat4 invViewProj;

out vec4 fragColor;

void main() {
    float depth = texelFetch(DepthSampler, ivec2(gl_FragCoord.xy), 0).r;
    vec4 unproj = invViewProj * vec4(gl_FragCoord.xy / ScreenSize * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    vec3 behind = unproj.xyz / unproj.w;
    float water = max(length(behind) - length(surfacePos), 0.0);

    // Clear water down to where the silt begins; from there on it gets thicker with every block.
    float below = max(SeaParams.x - behind.y, 0.0);
    float silt = below - SeaParams.y * (1.0 - exp(-below / SeaParams.y));
    silt *= water / max(surfacePos.y - behind.y, 0.01);
    float murk = 1.0 - exp(-SeaParams.z * silt - SeaParams.w * water);
    vec3 color = SeaColor.rgb * mix(1.0, SeaColor.a, 1.0 - exp(-below / SeaParams.y)) * light;
    fragColor = vec4(color, murk * Origin.w);
}
