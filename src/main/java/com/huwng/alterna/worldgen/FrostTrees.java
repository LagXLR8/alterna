package com.huwng.alterna.worldgen;

import com.huwng.alterna.block.frost.FrostFlora;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The two trees of the ice cave. The same seed always gives the same tree, so every chunk can build its own part of one. */
public final class FrostTrees {
    /** No part of a tree is further from its foot than this. */
    public static final int REACH = 16;

    private FrostTrees() {}

    public interface Put {
        void at(BlockPos pos, BlockState state, boolean wood);
    }

    public static void grow(boolean red, BlockPos foot, long seed, Put put) {
        if (red) fir(foot, RandomSource.create(seed), put);
        else hoarwood(foot, RandomSource.create(seed), put);
    }

    private static BlockState leaf(Block block) {
        return block.defaultBlockState().setValue(LeavesBlock.DISTANCE, 4);
    }

    /** Tall and slender, a little askew; above the middle it opens like a vase into clouds of rime. */
    private static void hoarwood(BlockPos foot, RandomSource r, Put put) {
        int tall = 15 + r.nextInt(11);
        double way = r.nextDouble() * Math.PI * 2, lean = r.nextDouble() * r.nextDouble() * 5.5;
        BlockState leaves = leaf(FrostFlora.HOARWOOD_LEAVES.get());
        double[] top = {foot.getX() + 0.5 + Math.cos(way) * lean, foot.getY() + tall - 3, foot.getZ() + 0.5 + Math.sin(way) * lean};
        double[] base = {foot.getX() + 0.5, foot.getY(), foot.getZ() + 0.5};
        int arms = 5 + r.nextInt(4);
        double turn = r.nextDouble() * Math.PI * 2;
        for (int i = 0; i < arms; i++) {
            double at = 0.50 + 0.42 * i / arms, a = turn + i * 2.4 + r.nextDouble() * 0.5, out = (2.6 + 3.2 * r.nextDouble()) * (1.15 - 0.55 * i / arms), up = 3.0 + 3.5 * r.nextDouble();
            double[] from = mix(base, top, at), to = {from[0] + Math.cos(a) * out, from[1] + up, from[2] + Math.sin(a) * out};
            cloud(to, 2.3 + 1.2 * r.nextDouble(), leaves, r, put);
            // a little one on the way, so that the crown is no ring of balls
            cloud(mix(from, to, 0.55), 1.5 + 0.7 * r.nextDouble(), leaves, r, put);
            limb(from, to, FrostFlora.HOARWOOD_LOG.get(), put);
        }
        cloud(new double[]{top[0], top[1] + 1.5, top[2]}, 2.9 + 0.8 * r.nextDouble(), leaves, r, put);
        limb(base, top, FrostFlora.HOARWOOD_LOG.get(), put);
    }

    private static double[] mix(double[] a, double[] b, double t) {
        return new double[]{a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t};
    }

    private static void cloud(double[] at, double rad, BlockState leaves, RandomSource r, Put put) {
        long salt = r.nextLong();
        int n = (int) Math.ceil(rad) + 1, cx = (int) Math.floor(at[0]), cy = (int) Math.floor(at[1]), cz = (int) Math.floor(at[2]);
        for (int x = cx - n; x <= cx + n; x++) for (int y = cy - n; y <= cy + n; y++) for (int z = cz - n; z <= cz + n; z++) {
            double dx = x + 0.5 - at[0], dy = (y + 0.5 - at[1]) * (y < at[1] ? 1.75 : 1.3), dz = z + 0.5 - at[2];
            if (Math.sqrt(dx * dx + dy * dy + dz * dz) < rad - 0.9 * roll(x, y, z, salt)) put.at(new BlockPos(x, y, z), leaves, false);
        }
    }

    /** A line of logs, each lying the way the line mostly goes, without gaps. */
    private static void limb(double[] from, double[] to, Block log, Put put) {
        double dx = to[0] - from[0], dy = to[1] - from[1], dz = to[2] - from[2];
        Direction.Axis axis = Math.abs(dy) >= Math.max(Math.abs(dx), Math.abs(dz)) * 0.8 ? Direction.Axis.Y : Math.abs(dx) > Math.abs(dz) ? Direction.Axis.X : Direction.Axis.Z;
        int n = (int) Math.ceil(Math.max(Math.abs(dy), Math.max(Math.abs(dx), Math.abs(dz))) * 2);
        for (int i = 0; i <= n; i++) {
            double[] p = mix(from, to, i / (double) Math.max(n, 1));
            put.at(BlockPos.containing(p[0], p[1], p[2]), log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis), true);
        }
    }

    /** A tall narrow fir: whorls of drooping branches, longer towards the ground, with snow lying on them. */
    private static void fir(BlockPos foot, RandomSource r, Put put) {
        int tall = 17 + r.nextInt(12) + r.nextInt(12), bare = 2 + r.nextInt(5);
        double wide = Math.min(6.6, 2.0 + tall * (0.10 + 0.04 * r.nextDouble()));
        long salt = r.nextLong();
        BlockState needles = leaf(FrostFlora.SANGFIR_NEEDLES.get()), snowy = leaf(FrostFlora.SNOWY_SANGFIR_NEEDLES.get());
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = tall + 1; y >= bare; y--) {
            int down = tall + 1 - y, whorl = down % 3;
            double full = wide * Math.pow(down / (double) (tall + 1 - bare), 0.85), rad = down < 2 ? 0.1 : Math.max(1.3, 0.45 + full * (0.55 + 0.22 * whorl));
            int n = (int) Math.ceil(rad);
            for (int x = -n; x <= n; x++) for (int z = -n; z <= n; z++) {
                double d = Math.hypot(x, z);
                if (d > rad + 0.25 - 0.75 * roll(x, y, z, salt)) continue;
                // snow stays where nothing hangs right above
                boolean open = down < 2 || d > 0.45 + wide * Math.pow((down - 1) / (double) (tall + 1 - bare), 0.85) * (0.55 + 0.22 * ((down - 1) % 3)) - 0.3;
                put.at(p.set(foot.getX() + x, foot.getY() + y, foot.getZ() + z).immutable(), open && roll(x, y + 99, z, salt) < 0.55 ? snowy : needles, false);
            }
        }
        BlockState log = FrostFlora.SANGFIR_LOG.get().defaultBlockState();
        for (int y = 0; y < tall - 1; y++) put.at(foot.above(y), log, true);
        // the big ones spread their foot
        if (tall > 25) for (Direction d : Direction.Plane.HORIZONTAL) for (int y = -1, high = r.nextInt(4); y < high; y++) put.at(foot.relative(d).above(y), log, true);
    }

    static float roll(int x, int y, int z, long salt) {
        long h = salt ^ x * 0x632BE59BD9B4E019L ^ y * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL;
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return ((h ^ (h >>> 31)) >>> 40 & 0xFFFFFF) / (float) 0x1000000;
    }
}
