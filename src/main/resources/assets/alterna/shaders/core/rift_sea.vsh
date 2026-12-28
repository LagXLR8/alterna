#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>
#moj_import <minecraft:sample_lightmap.glsl>

in vec3 Position; // on the surface, relative to the mesh origin
in ivec2 UV2;

layout(std140) uniform RiftSeaInfo {
    // mesh origin relative to the camera, strength
    vec4 Origin;
    // rgb, and how much of it is left where the water is bottomless
    vec4 SeaColor;
    // where the silt begins relative to the camera, over how many blocks it thickens, what a block
    // of the thickest silt and one of clear water take away
    vec4 SeaParams;
};

uniform sampler2D Sampler2;

out vec3 surfacePos;
out vec3 light;
flat out mat4 invViewProj;

void main() {
    surfacePos = Position + Origin.xyz;
    light = sample_lightmap(Sampler2, UV2).rgb;
    invViewProj = inverse(ProjMat * ModelViewMat);
    gl_Position = ProjMat * ModelViewMat * vec4(surfacePos, 1.0);
}
