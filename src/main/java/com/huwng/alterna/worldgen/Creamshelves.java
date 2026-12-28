package com.huwng.alterna.worldgen;

import com.huwng.alterna.block.CreamshelfBlock;
import com.huwng.alterna.block.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import org.jspecify.annotations.Nullable;

/** Creamshelf: bracket fungi on the walls of the crack, the big ones wide enough to stand on, one above the other. They grow in a few patches, thickest in the middle, and leave the rest of the wall bare. */
public final class Creamshelves {
    private static final int TOP = -72, BOTTOM = -296;
    /** How many patches a crack has, and how far each reaches along the wall and up it. */
    private static final int PATCHES = 4;
    private static final double WIDE = 46.0, TALL = 34.0;

    private Creamshelves() {}

    /** Finds the face of the wall: x and z at this height, this far along the crack (-1 to 1), on this side; null = leave it alone. */
    interface Wall {
        double @Nullable [] at(int y, double along, int side);
    }

    /** @param ax,az along the wall  @param ox,oz away from it  @param half how far it reaches along  @param reach how far it sticks out */
    private record Shelf(double x, int y, double z, double ax, double az, double ox, double oz, double half, double reach, boolean high, long seed, double along, int side) {}

    record Cluster(List<Shelf> shelves, int x, int z) {
        boolean near(ChunkPos cp) {
            return Math.abs(this.x - cp.getMinBlockX() - 8) < 24 && Math.abs(this.z - cp.getMinBlockZ() - 8) < 24;
        }
    }

    static List<Cluster> plan(long seed, double length, double cos, double sin, Wall wall) {
        List<Cluster> out = new ArrayList<>();
        RandomSource r = RandomSource.create(seed ^ 0xC4EA45L);
        List<double[]> middles = new ArrayList<>();
        for (int tries = 0; tries < 60 && middles.size() < PATCHES; tries++) {
            double along = (r.nextDouble() * 2.0 - 1.0) * 0.72 * length, y = BOTTOM + TALL * 0.6 + r.nextDouble() * (TOP - BOTTOM - TALL * 1.4);
            int side = r.nextBoolean() ? 1 : -1;
            boolean clash = false;
            for (double[] m : middles) if (m[2] == side && Math.abs(m[0] - along) < WIDE * 3.0 || Math.abs(m[0] - along) < WIDE) clash = true;
            if (!clash) middles.add(new double[]{along, y, side});
        }
        for (double[] m : middles) for (int i = 0; i < 26; i++) {
            RandomSource own = RandomSource.create(r.nextLong());
            double turn = own.nextDouble() * Math.PI * 2.0, off = Math.pow(own.nextDouble(), 0.65);
            double along = (m[0] + Math.cos(turn) * off * WIDE) / length;
            int at = (int) Math.min(TOP, m[1] + Math.sin(turn) * off * TALL), count = 2 + own.nextInt(3), side = (int) m[2];
            boolean crowded = false;
            for (Cluster c : out) for (Shelf s : c.shelves) if (s.side == side && Math.abs(s.y - at) < 9 && Math.abs(s.along - along * length) < 13.0) crowded = true;
            if (crowded) continue;
            List<Shelf> shelves = new ArrayList<>();
            double ox = sin * side, oz = -cos * side, big = (3.0 + own.nextDouble() * 2.6) * (1.2 - 0.35 * off); // the oldest stand in the middle
            for (int k = 0; k < count; k++) {
                double[] w = wall.at(at, along + (own.nextDouble() - 0.5) * 9.0 / length, side);
                if (w == null) break;
                double half = big * (1.0 - 0.17 * k) + own.nextDouble();
                shelves.add(new Shelf(w[0], at, w[1], cos, sin, ox, oz, half, half * (0.75 + own.nextDouble() * 0.35), own.nextBoolean(), own.nextLong(), along * length, side));
                at += 2 + own.nextInt(3);
            }
            if (!shelves.isEmpty()) out.add(new Cluster(shelves, (int) shelves.get(0).x, (int) shelves.get(0).z));
        }
        return out;
    }

    static void place(WorldGenLevel level, ChunkPos cp, List<Cluster> clusters) {
        for (Cluster c : clusters) {
            if (!c.near(cp)) continue;
            for (Shelf s : c.shelves) shelf(level, cp, s);
            small(level, cp, c);
        }
    }

    private static void shelf(LevelAccessor level, @Nullable ChunkPos cp, Shelf s) {
        int span = (int) Math.ceil(Math.max(s.half, s.reach)) + 2, cx = (int) Math.floor(s.x), cz = (int) Math.floor(s.z);
        BlockState slab = ModBlocks.CREAMSHELF_SLAB.get().defaultBlockState().setValue(SlabBlock.TYPE, s.high ? SlabType.TOP : SlabType.BOTTOM);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = cx - span; x <= cx + span; x++) for (int z = cz - span; z <= cz + span; z++) {
            if (cp != null && (x >> 4 != cp.x() || z >> 4 != cp.z())) continue;
            double dx = x + 0.5 - s.x, dz = z + 0.5 - s.z, a = (dx * s.ax + dz * s.az) / s.half, b = dx * s.ox + dz * s.oz;
            if (b < -3.0) continue;
            double e = a * a + Math.max(0.0, b) * Math.max(0.0, b) / (s.reach * s.reach) + (RandomSource.create(s.seed ^ x * 341873128712L ^ z * 132897987541L).nextDouble() - 0.5) * 0.12;
            if (e > 1.0) continue;
            // a wedge: one half block thin at the rim, thicker step by step towards the wall, with no gap in between
            int halves = 1 + (s.half > 2.6 && e < 0.42 ? 1 : 0) + (s.half > 3.4 && e < 0.17 ? 1 : 0) + (s.half > 4.6 && e < 0.07 ? 1 : 0);
            for (int top = s.y * 2 + (s.high ? 1 : 0), k = top; k > top - halves; ) {
                boolean upper = (k & 1) == 1, both = upper && k - 1 > top - halves;
                p.set(x, Math.floorDiv(k, 2), z);
                if (level.getBlockState(p).canBeReplaced() && level.getFluidState(p).isEmpty()) level.setBlock(p, slab.setValue(SlabBlock.TYPE, both ? SlabType.DOUBLE : upper ? SlabType.TOP : SlabType.BOTTOM), Block.UPDATE_ALL);
                k -= both ? 2 : 1;
            }
            if (cp != null && s.high && e > 0.15 && e < 0.8) {
                p.setY(s.y + 1);
                if (RandomSource.create(s.seed + x * 7919L + z * 104729L).nextFloat() < 0.05F && level.getBlockState(p).isAir()) level.setBlock(p, ModBlocks.CREAMCAP.get().defaultBlockState(), Block.UPDATE_ALL);
            }
        }
    }

    /** Little ones all around the big ones. Only on rock of this very chunk: the next one may still be carved away. */
    private static void small(WorldGenLevel level, ChunkPos cp, Cluster c) {
        RandomSource r = RandomSource.create(cp.pack() ^ c.shelves.get(0).seed);
        for (int i = 0; i < 90; i++) {
            Shelf s = c.shelves.get(r.nextInt(c.shelves.size()));
            double a = (r.nextDouble() - 0.5) * 2.0 * (s.half + 5.0), b = r.nextDouble() * 5.0 - 2.0;
            BlockPos p = BlockPos.containing(s.x + s.ax * a + s.ox * b, s.y + r.nextInt(9) - 5, s.z + s.az * a + s.oz * b);
            if (p.getX() >> 4 != cp.x() || p.getZ() >> 4 != cp.z() || !level.getBlockState(p).isAir()) continue;
            for (Direction d : Direction.Plane.HORIZONTAL.shuffledCopy(r)) {
                BlockPos wall = p.relative(d);
                if (wall.getX() >> 4 != cp.x() || wall.getZ() >> 4 != cp.z()) continue;
                BlockState rock = level.getBlockState(wall);
                if (!rock.isFaceSturdy(level, wall, d.getOpposite()) || rock.is(ModBlocks.CREAMSHELF_BLOCK.get())) continue;
                level.setBlock(p, ModBlocks.CREAMSHELF.get().defaultBlockState().setValue(CreamshelfBlock.FACING, d.getOpposite()), Block.UPDATE_CLIENTS);
                break;
            }
        }
    }

    /** Bone meal: the small one at this spot turns into a shelf. */
    public static void grow(LevelAccessor level, BlockPos pos, Direction out, RandomSource random) {
        level.removeBlock(pos, false);
        double half = 2.0 + random.nextDouble() * 1.6;
        Direction along = out.getClockWise();
        shelf(level, null, new Shelf(pos.getX() + 0.5 - out.getStepX() * 0.5, pos.getY(), pos.getZ() + 0.5 - out.getStepZ() * 0.5, along.getStepX(), along.getStepZ(), out.getStepX(), out.getStepZ(),
                half, half * (0.9 + random.nextDouble() * 0.3), random.nextBoolean(), random.nextLong(), 0.0, 0));
    }
}
