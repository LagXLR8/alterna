package com.huwng.alterna.entity.fish;

import com.huwng.alterna.worldgen.FungiteBay;
import com.huwng.alterna.worldgen.RimstoneGrove;
import com.huwng.alterna.worldgen.sea.SeaZone;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ServerLevelAccessor;

/** Shared spawn rule for the fish of the Fungite Bay, the Rimstone Grove and the deep sea: anywhere in water, deep underground included. */
public final class BayFish {
    /** Nothing that lives in the upper water comes further down than this. */
    public static final int DEEPEST = -420;

    private BayFish() {}

    public static boolean checkBayWaterSpawn(EntityType<?> type, ServerLevelAccessor level, EntitySpawnReason reason,
                                            BlockPos pos, RandomSource random) {
        if (reason == EntitySpawnReason.NATURAL && pos.getY() <= DEEPEST) return false;
        return level.getFluidState(pos).is(FluidTags.WATER) && level.getFluidState(pos.above()).is(FluidTags.WATER)
                && (reason != EntitySpawnReason.NATURAL || level.getBiome(pos).is(FungiteBay.BIOME) || level.getBiome(pos).is(RimstoneGrove.BIOME) || level.getBiome(pos).is(com.huwng.alterna.worldgen.FrostlaceShelf.BIOME)
                || level.getBiome(pos).is(SeaZone.TAG));
    }
}
