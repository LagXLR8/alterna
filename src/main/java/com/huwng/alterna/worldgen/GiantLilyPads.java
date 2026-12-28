package com.huwng.alterna.worldgen;

import com.huwng.alterna.block.GiantLilyPadBlock;
import com.huwng.alterna.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;

/** Lays giant lily pads on the still water of a bay. Each stays within one chunk, so none is ever cut off. */
final class GiantLilyPads {
    interface Place {
        boolean fits(int x, int y, int z);
    }

    private GiantLilyPads() {}

    static void scatter(WorldGenLevel level, ChunkPos cp, RandomSource r, int tries, int low, int high, Place place) {
        for (int i = 0; i < tries; i++) {
            float roll = r.nextFloat();
            GiantLilyPadBlock pad = (roll < 0.36F ? ModBlocks.GIANT_LILY_PAD_2 : roll < 0.66F ? ModBlocks.GIANT_LILY_PAD_3 : roll < 0.87F ? ModBlocks.GIANT_LILY_PAD_4 : ModBlocks.GIANT_LILY_PAD_5).get();
            int n = pad.across(), x = cp.getMinBlockX() + r.nextInt(17 - n), z = cp.getMinBlockZ() + r.nextInt(17 - n);
            Direction facing = Direction.Plane.HORIZONTAL.getRandomDirection(r);
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
            for (int y = low; y <= high; y++) {
                if (!level.getBlockState(p.set(x, y, z)).isAir() || !level.getBlockState(p.set(x, y - 1, z)).is(Blocks.WATER)) continue;
                if (free(level, x, y, z, n, place)) pad.spread(level, new BlockPos(x, y, z), facing, Block.UPDATE_CLIENTS);
                break;
            }
        }
    }

    private static boolean free(WorldGenLevel level, int x, int y, int z, int n, Place place) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int a = x; a < x + n; a++) for (int b = z; b < z + n; b++) {
            if (!place.fits(a, y, b) || !level.getBlockState(p.set(a, y, b)).isAir() || !level.getBlockState(p.set(a, y + 1, b)).isAir()) return false;
            if (!level.getFluidState(p.set(a, y - 1, b)).isSourceOfType(Fluids.WATER) || !level.getBlockState(p).is(Blocks.WATER)) return false;
        }
        return true;
    }
}
