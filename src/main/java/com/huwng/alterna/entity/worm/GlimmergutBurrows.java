package com.huwng.alterna.entity.worm;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.entity.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The holes Glimmerguts live in: short dead-end tunnels, one block across, in plain rock. Holes with a
 * worm have its glowing feelers trailing out; a good part of them are empty.
 */
public final class GlimmergutBurrows {
    /** Rock it can bore through (and that burrows generate in). */
    public static final TagKey<Block> BURROWABLE = TagKey.create(Registries.BLOCK, Alterna.id("glimmergut_burrowable"));
    public static final int DEPTH = 3;
    /** Below this it lives on every crack wall; in the bay sinkholes it goes up to {@link #SINKHOLE_TOP}. */
    public static final int DEEP_Y = -180;
    public static final int SINKHOLE_TOP = -70;
    /** Size of the scattered ones on the deep crack walls. */
    private static final float WALL_SCALE = 1.2F;

    /** @param cell first block of the tunnel  @param out the way the opening faces */
    public record Spot(BlockPos cell, Direction out) {}

    /** Tells a place that must be left alone. */
    public interface Keep {
        boolean out(int x, int y, int z);
    }

    private GlimmergutBurrows() {}

    static boolean isSolid(BlockGetter level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        return !s.isAir() && s.isCollisionShapeFullBlock(level, pos);
    }

    private static boolean isRock(BlockGetter level, BlockPos pos) {
        return level.getBlockState(pos).is(BURROWABLE);
    }

    /** Whether a tunnel fits here, closed on all sides but the front. */
    private static boolean fits(BlockGetter level, Spot spot) {
        if (!level.getBlockState(spot.cell.relative(spot.out)).isAir()) return false;
        Direction in = spot.out.getOpposite();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = 0; i < DEPTH; i++) {
            p.setWithOffset(spot.cell, in.getStepX() * i, in.getStepY() * i, in.getStepZ() * i);
            if (!isRock(level, p)) return false;
            BlockPos here = p.immutable();
            for (Direction d : Direction.values()) {
                if (d.getAxis() != spot.out.getAxis() && !isSolid(level, here.relative(d))) return false;
            }
        }
        return isSolid(level, spot.cell.relative(in, DEPTH));
    }

    static void dig(LevelAccessor level, Spot spot) {
        for (int i = 0; i < DEPTH; i++) level.setBlock(spot.cell.relative(spot.out.getOpposite(), i), Blocks.AIR.defaultBlockState(), 2);
    }

    /** The closest place to dig in around a loose worm. */
    static @Nullable Spot nearest(BlockGetter level, BlockPos around, Vec3 from, int radius) {
        Spot best = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos air : BlockPos.betweenClosed(around.offset(-radius, -radius, -radius), around.offset(radius, radius, radius))) {
            if (!level.getBlockState(air).isAir()) continue;
            double d = air.distToCenterSqr(from.x, from.y, from.z);
            if (d >= bestDist + 1.0) continue;
            for (Direction in : Direction.values()) {
                // prefers walls over floors and ceilings
                double score = d + (in.getAxis().isVertical() ? 0.9 : 0.0);
                if (score >= bestDist) continue;
                Spot spot = new Spot(air.relative(in), in.getOpposite());
                if (!fits(level, spot)) continue;
                best = spot;
                bestDist = score;
            }
        }
        return best;
    }

    // ------------------------------------------------------------------ world generation
    /** From an open spot, goes sideways to the first wall inside this chunk. */
    private static @Nullable Spot wallFrom(WorldGenLevel level, ChunkPos cp, int x, int y, int z, Direction dir) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, y, z);
        if (!level.getBlockState(p).isAir()) return null;
        for (int i = 0; i < 16; i++) {
            p.move(dir);
            BlockPos end = p.relative(dir, DEPTH - 1);
            // the whole tunnel stays in this chunk: a neighbour that is still to generate would fill it in again
            if (end.getX() >> 4 != cp.x() || end.getZ() >> 4 != cp.z()) return null;
            if (level.getBlockState(p).isAir()) continue;
            Spot spot = new Spot(p.immutable(), dir.getOpposite());
            return fits(level, spot) ? spot : null;
        }
        return null;
    }

    private static boolean place(WorldGenLevel level, Spot spot, boolean inhabited, float scale) {
        dig(level, spot);
        if (!inhabited) return true;
        GlimmergutEntity worm = ModEntities.GLIMMERGUT.get().create(level.getLevel(), EntitySpawnReason.CHUNK_GENERATION);
        if (worm == null) return false;
        worm.settle(spot.cell, spot.out, scale);
        level.addFreshEntityWithPassengers(worm);
        return true;
    }

    /** A sinkhole's share of burrows in this chunk: thin near the top, crowded below {@link #DEEP_Y}. */
    public static void inSinkhole(WorldGenLevel level, ChunkPos cp, RandomSource random, int bottom) {
        for (int y = bottom; y <= SINKHOLE_TOP; y += y < DEEP_Y ? 5 : 16) {
            Spot spot = null;
            for (int tries = 0; tries < 12 && spot == null; tries++) {
                spot = wallFrom(level, cp, cp.getMinBlockX() + random.nextInt(16), y + random.nextInt(5), cp.getMinBlockZ() + random.nextInt(16),
                        Direction.Plane.HORIZONTAL.getRandomDirection(random));
            }
            if (spot != null) place(level, spot, random.nextFloat() < 0.65F, 0.9F + random.nextFloat() * 0.15F);
        }
    }

    /** A few big ones on the walls of the crack itself. */
    public static void onDeepWalls(WorldGenLevel level, ChunkPos cp, RandomSource random, int bottom, Keep keep) {
        for (int i = 0; i < 10; i++) {
            int x = cp.getMinBlockX() + random.nextInt(16), z = cp.getMinBlockZ() + random.nextInt(16);
            int y = bottom + random.nextInt(DEEP_Y - bottom);
            if (keep.out(x, y, z)) continue;
            Spot spot = wallFrom(level, cp, x, y, z, Direction.Plane.HORIZONTAL.getRandomDirection(random));
            if (spot != null) place(level, spot, random.nextFloat() < 0.7F, WALL_SCALE);
        }
    }
}
