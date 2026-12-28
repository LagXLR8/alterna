package com.huwng.alterna;

import net.neoforged.neoforge.common.ModConfigSpec;

public class Config {
    private static final ModConfigSpec.Builder COMMON_BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.Builder CLIENT_BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue SHOW_DEV_WARNING = COMMON_BUILDER
            .comment("Whether to show the development warning log when entering a world")
            .define("showDevWarning", true);

    public static final ModConfigSpec.DoubleValue RADIO_RANGE = COMMON_BUILDER
            .comment("How far radios reach, compared to about 1200 blocks in the open")
            .defineInRange("radioRange", 1.0, 0.1, 10.0);

    public static final ModConfigSpec.BooleanValue ENABLE_ENCHANTMENT_TINT = CLIENT_BUILDER
            .comment("Whether to enable custom item color tinting for Alterna enchantments")
            .define("enableEnchantmentTint", true);

    public static final ModConfigSpec.BooleanValue ENABLE_ENCHANTMENT_GLINT = CLIENT_BUILDER
            .comment("Whether to enable custom glint textures for Alterna enchantments")
            .define("enableEnchantmentGlint", true);

    public static final ModConfigSpec.BooleanValue MARINE_SNOW = CLIENT_BUILDER
            .comment("Whether pale flakes sink through the deep sea at the bottom of the rift")
            .define("marineSnow", true);

    public static final ModConfigSpec.BooleanValue LIGHT_RAYS = CLIENT_BUILDER
            .comment("Whether the sun shows through the surface of the sea at the bottom of the rift and sends shafts of light down")
            .define("lightRays", true);

    public static final ModConfigSpec.BooleanValue CLOUD_RAYS = CLIENT_BUILDER
            .comment("Whether sunbeams fall into the rift through the gaps in its clouds")
            .define("cloudRays", true);

    public static final ModConfigSpec.BooleanValue CAUSTICS = CLIENT_BUILDER
            .comment("Whether the waves on the sea at the bottom of the rift throw a moving net of light on the floor of the shallows")
            .define("caustics", true);

    public static final ModConfigSpec.BooleanValue SILT_CLOUDS = CLIENT_BUILDER
            .comment("Whether whatever walks on sandy or muddy ground under water, or swims close above it, stirs up clouds of silt")
            .define("siltClouds", true);

    /** Size of the shadow map all flashlights share. */
    public enum FlashlightShadows {
        OFF(0), LOW(1024), HIGH(2048);

        public final int resolution;

        FlashlightShadows(int resolution) {
            this.resolution = resolution;
        }
    }

    public static final ModConfigSpec.EnumValue<FlashlightShadows> FLASHLIGHT_SHADOWS = CLIENT_BUILDER
            .comment("How sharp the shadows in the light of a flashlight are, or none at all")
            .defineEnum("flashlightShadows", FlashlightShadows.HIGH);

    public static final ModConfigSpec.BooleanValue FLASHLIGHT_BEAM = CLIENT_BUILDER
            .comment("Whether the beam of a flashlight shows in dusty air and murky water")
            .define("flashlightBeam", true);

    public static final ModConfigSpec COMMON_SPEC = COMMON_BUILDER.build();
    public static final ModConfigSpec CLIENT_SPEC = CLIENT_BUILDER.build();
    public static final ModConfigSpec SPEC = COMMON_SPEC;
}
