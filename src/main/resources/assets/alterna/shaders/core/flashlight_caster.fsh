#version 330

uniform sampler2D Sampler0;

in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

void main() {
#ifdef FLASHLIGHT_TINT
    // stained glass and water: no shadow, but the light behind takes on their colour
    vec4 color = textureLod(Sampler0, texCoord0, 0.0) * vertexColor;
    if (color.a < 0.01) discard;
    float strongest = max(color.r, max(color.g, color.b)) + 0.001;
    // water is a grey texture coloured by the biome, and far less of a filter than glass is
    vec3 plain = textureLod(Sampler0, texCoord0, 0.0).rgb;
    float grey = 1.0 - smoothstep(0.03, 0.10, max(plain.r, max(plain.g, plain.b)) - min(plain.r, min(plain.g, plain.b)));
    fragColor = vec4(mix(vec3(1.0), color.rgb / strongest, sqrt(color.a) * mix(0.95, 0.22, grey)) * (1.0 - 0.2 * color.a), 1.0);
#else
    if (textureLod(Sampler0, texCoord0, 0.0).a < 0.5) discard;
    fragColor = vec4(1.0);
#endif
}
