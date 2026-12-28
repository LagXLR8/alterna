package com.huwng.alterna.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * The hidden lights of the Fungite Bay and the Rimstone Grove. Light fades one level per step along the axes, so the
 * grid has to be tight enough that no spot is more than about 11 steps from a lamp; wider ones leave dark blotches.
 */
final class BayLamps {
    private static final int GRID = 7, LOW = 3, STEP = 10, MIN_WATER = 5;

    private BayLamps() {}

    static boolean onGrid(int x, int z) {
        return Math.floorMod(x, GRID) == 3 && Math.floorMod(z, GRID) == 3;
    }

    /** Lights every stretch of open air and water in the column, going by the blocks that are there. */
    static void light(WorldGenLevel level, int x, int z, int ceilY, int floorY, int roofLight) {
        if (!onGrid(x, z)) return;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int kind = 0, from = floorY;
        for (int y = floorY; y <= ceilY + 1; y++) {
            BlockState s = level.getBlockState(p.set(x, y, z));
            int now = y > ceilY ? 0 : s.isAir() ? 1 : s.is(Blocks.WATER) && s.getFluidState().isSource() ? 2 : 0;
            if (now == kind) continue;
            if (kind != 0) stretch(level, p, x, z, from, y - 1, kind == 2, y > ceilY - 2, roofLight);
            kind = now;
            from = y;
        }
    }

    private static void stretch(WorldGenLevel level, BlockPos.MutableBlockPos p, int x, int z, int lo, int hi, boolean water, boolean roof, int roofLight) {
        int tall = hi - lo + 1;
        if (tall < (water ? MIN_WATER : 2)) return;
        BlockState lamp = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 15).setValue(LightBlock.WATERLOGGED, water);
        boolean dimRoof = roof && !water && tall > 22;
        int last = dimRoof ? hi - 16 : hi - 2;
        level.setBlock(p.set(x, Math.min(lo + LOW - 1, hi), z), lamp, 2);
        for (int y = lo + LOW - 1 + STEP; y <= last; y += STEP) level.setBlock(p.set(x, y, z), lamp, 2);
        if (dimRoof) level.setBlock(p.set(x, hi - 3, z), lamp.setValue(LightBlock.LEVEL, roofLight), 2);
    }

    static void clear(WorldGenLevel level, int x, int z, int fromY, int toY) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = fromY; y <= toY; y++) {
            BlockState s = level.getBlockState(p.set(x, y, z));
            if (s.is(Blocks.LIGHT)) level.setBlock(p, (s.getValue(LightBlock.WATERLOGGED) ? Blocks.WATER : Blocks.AIR).defaultBlockState(), 2);
        }
    }

    /** Takes a bay's biome back off the open rift in chunks made when it still reached out there. */
    static void unpaint(WorldGenLevel level, ChunkPos cp, ResourceKey<Biome> biome, int aboveY, boolean[] rift) {
        ChunkAccess chunk = level.getChunk(cp.x(), cp.z());
        int qx0 = QuartPos.fromBlock(cp.getMinBlockX()), qz0 = QuartPos.fromBlock(cp.getMinBlockZ()), qAbove = QuartPos.fromBlock(aboveY);
        chunk.fillBiomesFromNoise((qx, qy, qz, sampler) -> {
            Holder<Biome> current = chunk.getNoiseBiome(qx, qy, qz);
            return rift[(qx - qx0) * 4 + qz - qz0] && current.is(biome) ? chunk.getNoiseBiome(qx, qAbove, qz) : current;
        }, null);
        chunk.markUnsaved();
    }
}
