#version 330

// Light of the flashlights in view. Everything is relative to the camera, in blocks, and all light
// is added up in linear colour: that is what makes a bright spot roll off softly instead of clipping.

#define MAX_FLASHLIGHTS 4

struct Flashlight {
    // camera-relative position -> place in the shadow atlas and depth
    mat4 ToShadow;
    // xyz where the bulb is, w how far it reaches
    vec4 Origin;
    // xyz where it points, w tangent of the half angle of the cone
    vec4 Axis;
    // xyz to the right of the holder, w 1 when it has a shadow map
    vec4 Side;
    // rgb linear, w how much of the beam is seen in the air
    vec4 Color;
    // part of the atlas that belongs to this light: min xy, max xy
    vec4 Tile;
    // light thrown back by whatever the beam hits: xyz where, w radius of the lit spot
    vec4 BounceOrigin;
    vec4 BounceNormal;
    vec4 BounceColor;
};

#define MAX_GLOW_LIGHTS 24

// Small, coloured, and shining to all sides.
struct GlowLight {
    // xyz where it is, w how far it reaches
    vec4 Origin;
    // rgb linear, w its place in the picture of what the lights see, less than nothing for one without shadows
    vec4 Color;
    // xyz the corner of the cube of blocks round it
    vec4 Corner;
};

layout(std140) uniform FlashlightInfo {
    // number of lights, near and far plane of the shadow maps, size of one tile in pixels
    vec4 FlashlightParams;
    // rgb what water swallows per block (nothing in air), w how murky the air or water is
    vec4 FlashlightMedium;
    // xyz camera position (wrapped, for the dust), w seconds
    vec4 FlashlightCamera;
    // x light in the finished picture that is only there for flashlight_overlay to go by, y how much
    // further than the fog allows a lamp makes things visible, z how much of the picture the overlay leaves
    vec4 FlashlightPicture;
    Flashlight Flashlights[MAX_FLASHLIGHTS];
    // glow lights: x how many there are, y blocks along each side of the cube of blocks round one
    vec4 GlowParams;
    GlowLight GlowLights[MAX_GLOW_LIGHTS];
};

uniform sampler2D FlashlightShadow;
uniform sampler2D FlashlightTint;

// Plain squares: close enough to the real curve, and there and back again changes nothing.
vec3 flashlight_to_linear(vec3 c) {
    return c * c;
}

vec3 flashlight_to_gamma(vec3 c) {
    return sqrt(max(c, vec3(0.0)));
}

// Differs from pixel to pixel in a way the eye reads as smooth.
float flashlight_noise(vec2 pixel) {
    return fract(52.9829189 * fract(dot(pixel, vec2(0.06711056, 0.00583715))));
}

// What a reflector behind a filament throws on a wall: a hot centre, a corona round it, faint rings
// from the ripples of the reflector and a wide dim spill that ends where the rim cuts it off.
float flashlight_profile(vec2 p) {
    float r = length(p);
    if (r >= 1.0) return 0.0;
    vec2 q = p * vec2(4.1, 4.7);
    float hot = exp(-dot(q, q));
    float corona = 0.26 * exp(-r * r * 7.0);
    float rings = 1.0 + (0.16 * sin(r * 41.0 + 0.8) + 0.08 * sin(r * 23.0 - 1.1)) * smoothstep(0.16, 0.34, r) * (1.0 - r);
    float spill = 0.075 * (1.0 - smoothstep(0.80, 1.0, r));
    return hot + corona * rings * (1.0 - smoothstep(0.7, 1.0, r)) + spill * rings;
}

// Place in the beam, 1 at the rim of the cone.
vec2 flashlight_beam_coords(int i, vec3 toPos, float along) {
    vec3 side = Flashlights[i].Side.xyz;
    vec3 up = cross(side, Flashlights[i].Axis.xyz);
    return vec2(dot(toPos, side), dot(toPos, up)) / (along * Flashlights[i].Axis.w);
}

float flashlight_falloff(float dist, float range) {
    float edge = dist / range;
    edge *= edge;
    edge = clamp(1.0 - edge * edge, 0.0, 1.0);
    return edge * edge / (1.0 + dist * dist * 0.022);
}

float flashlight_linear_depth(float depth) {
    float near = FlashlightParams.y, far = FlashlightParams.z;
    return 2.0 * near * far / (far + near - (depth * 2.0 - 1.0) * (far - near));
}

// How much of light i arrives at a point, one lookup. For the beam in the air.
vec3 flashlight_visibility(int i, vec3 pos) {
    if (Flashlights[i].Side.w < 0.5) return vec3(1.0);
    vec4 s = Flashlights[i].ToShadow * vec4(pos, 1.0);
    s.xyz /= s.w;
    vec2 uv = clamp(s.xy, Flashlights[i].Tile.xy, Flashlights[i].Tile.zw);
    if (flashlight_linear_depth(textureLod(FlashlightShadow, uv, 0.0).r) < s.w - 0.05) return vec3(0.0);
    return flashlight_to_linear(textureLod(FlashlightTint, uv, 0.0).rgb);
}
