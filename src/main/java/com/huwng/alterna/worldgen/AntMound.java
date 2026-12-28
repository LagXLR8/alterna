package com.huwng.alterna.worldgen;

import com.huwng.alterna.block.HoneypotNestBlock;
import com.huwng.alterna.block.ModBlocks;
import com.huwng.alterna.entity.ModEntities;
import com.huwng.alterna.entity.ant.HoneypotAntEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * A mound of the Honeypot Ants, put together from ordinary blocks: a rounded hump with one or two smaller ones leaning on it,
 * of nest blocks and dried mud, with openings at the foot and a chamber full of honey inside. It stays within three
 * blocks of its middle, so a middle three blocks from the edge keeps it inside its chunk.
 */
public final class AntMound {
    private static final int R = 3;

    private AntMound() {}

    private record Cone(double x, double z, double r, double h) {
        /** How high it reaches over this column, or less than 1 where it does not. */
        double top(double px, double pz) {
            double d = Math.sqrt((px - this.x) * (px - this.x) + (pz - this.z) * (pz - this.z)) / this.r;
            return d >= 1.0 ? 0.0 : this.h * (1.0 - Math.pow(d, 1.5)) + 0.6;
        }
    }

    /** @param foot the lowest free block in the middle */
    public static void build(WorldGenLevel level, BlockPos foot, RandomSource r, ChunkPos chunk) {
        double turn = r.nextDouble() * Math.PI * 2.0, other = turn + 2.0 + r.nextDouble() * 1.6;
        Cone[] cones = {new Cone(0.0, 0.0, 2.9, 5.0 + r.nextDouble() * 1.6),
                new Cone(Math.cos(turn) * 1.7, Math.sin(turn) * 1.7, 1.75, 2.8 + r.nextDouble() * 1.4),
                new Cone(Math.cos(other) * 1.8, Math.sin(other) * 1.8, 1.5, r.nextInt(3) == 0 ? 0.0 : 1.7 + r.nextDouble() * 1.2)};
        for (int dx = -R; dx <= R; dx++) for (int dz = -R; dz <= R; dz++) {
            double t = 0.0;
            for (Cone c : cones) t = Math.max(t, c.h == 0.0 ? 0.0 : c.top(dx, dz));
            int high = (int) (t + (r.nextDouble() - 0.5) * 0.7);
            // bushes of leaves would hide it
            for (int y = Math.max(0, high); y < 7; y++) if (level.getBlockState(foot.offset(dx, y, dz)).is(BlockTags.LEAVES)) level.setBlock(foot.offset(dx, y, dz), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            if (high < 1) continue;
            // the ground is not level: reach down to it
            int low = 0;
            while (low > -4 && soft(level, foot.offset(dx, low - 1, dz))) low--;
            if (!level.getFluidState(foot.offset(dx, low - 1, dz)).isEmpty()) continue;
            for (int y = low; y < high; y++) {
                BlockPos p = foot.offset(dx, y, dz);
                if (!soft(level, p)) continue;
                double middle = Math.sqrt(dx * dx + dz * dz);
                BlockState s;
                if (middle < 1.1 && y >= 0 && y < 3 && high > y + 1) s = y == 0 ? Blocks.HONEYCOMB_BLOCK.defaultBlockState() : y == 1 || r.nextInt(3) == 0 ? Blocks.HONEY_BLOCK.defaultBlockState() : Blocks.AIR.defaultBlockState();
                else s = wall(r, y, high);
                level.setBlock(p, s, Block.UPDATE_CLIENTS);
            }
            BlockPos over = foot.offset(dx, high, dz);
            if (level.getBlockState(over).getBlock() instanceof DoublePlantBlock) level.setBlock(over, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        // ways in, from two or three sides, through to the chamber
        for (Direction d : Direction.Plane.HORIZONTAL.shuffledCopy(r).subList(0, 2 + r.nextInt(2))) {
            for (int i = 2; i <= R; i++) {
                BlockPos p = foot.relative(d, i).above(i == R ? 0 : r.nextInt(2));
                if (mound(level.getBlockState(p))) level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        ants(level, foot, r, chunk);
    }

    private static BlockState wall(RandomSource r, int y, int high) {
        int k = r.nextInt(100);
        // honey gathers low; the crust on top is bare mud
        if (y >= high - 1 && y > 1) return (k < 74 ? Blocks.PACKED_MUD.defaultBlockState() : nest(0));
        if (k < 72) return nest(y < 2 ? 1 + r.nextInt(3) : r.nextInt(3));
        return (k < 90 ? Blocks.PACKED_MUD : Blocks.HONEYCOMB_BLOCK).defaultBlockState();
    }

    private static BlockState nest(int honey) {
        return ModBlocks.HONEYPOT_NEST.get().defaultBlockState().setValue(HoneypotNestBlock.HONEY, honey);
    }

    private static boolean mound(BlockState s) {
        return s.is(ModBlocks.HONEYPOT_NEST.get()) || s.is(Blocks.PACKED_MUD) || s.is(Blocks.HONEYCOMB_BLOCK);
    }

    /** Air, plants and leaves give way; water and stone do not. */
    private static boolean soft(WorldGenLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        return s.getFluidState().isEmpty() && (s.isAir() || s.canBeReplaced() || s.is(BlockTags.LEAVES) || s.getCollisionShape(level, pos).isEmpty());
    }

    private static void ants(WorldGenLevel level, BlockPos foot, RandomSource r, ChunkPos chunk) {
        int want = 3 + r.nextInt(2);
        for (int tries = 0; tries < 60 && want > 0; tries++) {
            BlockPos p = foot.offset(r.nextInt(13) - 6, r.nextInt(4) - 2, r.nextInt(13) - 6);
            if (p.getX() >> 4 != chunk.x() || p.getZ() >> 4 != chunk.z() || !level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP) || mound(level.getBlockState(p.below()))
                    || !level.getFluidState(p).isEmpty() || !level.noCollision(new AABB(p).inflate(0.1, 0.0, 0.1))) continue;
            HoneypotAntEntity ant = ModEntities.HONEYPOT_ANT.get().create(level.getLevel(), EntitySpawnReason.CHUNK_GENERATION);
            if (ant == null) return;
            ant.snapTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, r.nextFloat() * 360.0F, 0.0F);
            ant.setHoney(r.nextInt(4));
            ant.setHomeTo(foot, 20);
            level.addFreshEntityWithPassengers(ant);
            want--;
        }
    }
}
