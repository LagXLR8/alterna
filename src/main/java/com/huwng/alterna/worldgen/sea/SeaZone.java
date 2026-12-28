package com.huwng.alterna.worldgen.sea;

import com.huwng.alterna.Alterna;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import org.jspecify.annotations.Nullable;

/** The places of the deep sea. Each one is a biome of the same name. */
public enum SeaZone {
    // the open sea floor
    KELP_FOREST("colossal_kelp_forest"),
    SEAGRASS_MEADOW("seagrass_meadow"),
    PLATE_REEF("plate_reef"),
    TUBE_FLATS("tube_flats"),
    CANOPRA_FOREST("canopra_forest"),
    // the caves below it
    JADE_GROTTO("jade_grotto"),
    SMOKER_FIELDS("smoker_fields"),
    LEVIATHAN_GRAVE("leviathan_grave"),
    EMBER_RIFT("ember_rift"),
    FLOODED_TUNNELS("flooded_tunnels");

    /** All biomes of the deep sea. */
    public static final TagKey<Biome> TAG = TagKey.create(Registries.BIOME, Alterna.id("deep_sea"));

    private static final SeaZone[] ZONES = values();

    public final String id;
    public final ResourceKey<Biome> biome;

    SeaZone(String id) {
        this.id = id;
        this.biome = ResourceKey.create(Registries.BIOME, Alterna.id(id));
    }

    /** The zone whose biome this is, or null. */
    public static @Nullable SeaZone of(Holder<Biome> biome) {
        for (SeaZone zone : ZONES) if (biome.is(zone.biome)) return zone;
        return null;
    }

    /** Has a light of its own; everywhere else down there it is pitch dark. */
    public boolean isLit() {
        return this == JADE_GROTTO || this == EMBER_RIFT;
    }

    public boolean isCave() {
        return this.ordinal() >= JADE_GROTTO.ordinal();
    }
}
