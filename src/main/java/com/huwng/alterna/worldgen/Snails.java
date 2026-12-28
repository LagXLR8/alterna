package com.huwng.alterna.worldgen;

import com.huwng.alterna.block.SnailBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;

/** Snails on the trunks of the rootshroom forest. They live nowhere else. */
final class Snails {
    private Snails() {}

    /** A few on one trunk, each at its own height and side and looking its own way. */
    static void onTrunk(WorldGenLevel level, BlockPos foot) {
        RandomSource r = RandomSource.create(level.getSeed() ^ foot.asLong() * 0x9E3779B97F4A7C15L);
        int left = r.nextInt(5);
        for (int tries = 0; tries < 24 && left > 0; tries++) {
            // mostly within sight of the ground
            int y = 1 + (int) (Math.pow(r.nextDouble(), 1.6) * 30.0);
            Direction out = Direction.Plane.HORIZONTAL.getRandomDirection(r), along = out.getClockWise();
            int beside = r.nextInt(3) - 1;
            // the trunk is a square at the foot and a cross above it, so look inwards for the bark
            BlockPos p = foot.above(y).relative(out, 2).relative(along, beside);
            for (int in = 0; in < 2; in++, p = p.relative(out.getOpposite())) {
                BlockPos bark = p.relative(out.getOpposite());
                if (!level.getBlockState(p).isAir()) break;
                if (!level.getBlockState(bark).is(SnailBlock.LIVES_ON) || !level.getBlockState(bark).isFaceSturdy(level, bark, out)) continue;
                level.setBlock(p, SnailBlock.wild(r, out.getOpposite()), Block.UPDATE_CLIENTS);
                left--;
                break;
            }
        }
    }
}
