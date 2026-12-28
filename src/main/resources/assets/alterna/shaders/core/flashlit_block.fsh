#version 330

// The game's own block shader with flashlights added. In use only while one is lit nearby.

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <alterna:flashlight.glsl>
#moj_import <alterna:flashlight_surface.glsl>

uniform sampler2D Sampler0;

in float sphericalVertexDistance;
in float cylindricalVertexDistance;
in vec4 vertexColor;
in vec2 texCoord0;
in vec3 surfacePos;
in vec4 surfaceColor;

out vec4 fragColor;

void main() {
    vec4 texel = texture(Sampler0, texCoord0);
    vec4 color = texel * vertexColor * ColorModulator;
    vec3 surface = texel.rgb * surfaceColor.rgb * ColorModulator.rgb;
#ifdef ALPHA_CUTOUT
    if (color.a < ALPHA_CUTOUT) {
        discard;
    }
#endif
    fragColor = apply_fog(color, sphericalVertexDistance, cylindricalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);

    float clear = flashlight_clear(sphericalVertexDistance, cylindricalVertexDistance);
    fragColor.rgb = flashlight_apply(fragColor.rgb, surface, flashlight_irradiance(surfacePos, flashlight_normal(surfacePos), 1.0), clear);
}
