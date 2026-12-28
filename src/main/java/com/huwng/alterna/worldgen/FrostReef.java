package com.huwng.alterna.worldgen;

import com.huwng.alterna.block.frost.FrostFlora;
import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;

/** A table on the sea floor under the ice: a wide flat cap with seagrass on it, carried by trunks that stand on arching roots. */
final class FrostReef {
    static final int REACH = 32;
    private static final byte CAP = 1, WOOD = 2, ROOT = 3, GOLD = 4;

    /** What lies where, by BlockPos.asLong. */
    final Long2ByteOpenHashMap parts = new Long2ByteOpenHashMap();

    /**
     * @param bed  the floor at this column
     * @param high how far over the floor the cap may lie at most
     */
    FrostReef(int x, int bed, int z, int high, long seed) {
        RandomSource r = RandomSource.create(seed);
        int cap = bed + Math.min(high, 13 + r.nextInt(9));
        double a = 9 + r.nextDouble() * 9, b = a * (0.55 + 0.35 * r.nextDouble()), turn = r.nextDouble() * Math.PI, cos = Math.cos(turn), sin = Math.sin(turn);
        double tiltX = (r.nextDouble() - 0.5) * 0.10, tiltZ = (r.nextDouble() - 0.5) * 0.10;
        int trunks = a > 13 ? 2 : 1;
        for (int t = 0; t < trunks; t++) {
            double off = trunks == 1 ? 0 : (t == 0 ? -0.48 : 0.48) * a, tx = x + 0.5 + off * cos + r.nextGaussian(), tz = z + 0.5 + off * sin + r.nextGaussian();
            int knee = bed + 5 + r.nextInt(4), fork = Math.max(knee + 2, cap - 5 - r.nextInt(3));
            double fx = tx + r.nextGaussian() * 1.2, fz = tz + r.nextGaussian() * 1.2;
            line(tx, knee, tz, fx, fork, fz, WOOD);
            if (a > 12) line(tx + 1, knee, tz, fx + 1, fork - 1, fz, WOOD);
            // up into the cap
            int arms = 2 + r.nextInt(2);
            double first = r.nextDouble() * Math.PI * 2;
            for (int i = 0; i < arms; i++) {
                double w = first + i * Math.PI * 2 / arms, out = 2.5 + 2.5 * r.nextDouble();
                line(fx, fork, fz, fx + Math.cos(w) * out, cap + 0.5, fz + Math.sin(w) * out, WOOD);
            }
            // down in arches to the floor
            int legs = 7 + r.nextInt(4);
            first = r.nextDouble() * Math.PI * 2;
            for (int i = 0; i < legs; i++) {
                double w = first + (i + 0.5 * r.nextDouble()) * Math.PI * 2 / legs, out = 4.5 + 5 * r.nextDouble(), from = knee + r.nextInt(3) - 1;
                arch(tx, from, tz, w, out, from - bed, bed);
                // some split on the way
                if (r.nextInt(3) == 0) arch(tx + Math.cos(w) * out * 0.55, from - (from - bed) * 0.28, tz + Math.sin(w) * out * 0.55, w + (r.nextBoolean() ? 0.9 : -0.9), out * 0.6, (from - bed) * 0.72, bed);
            }
        }
        long salt = r.nextLong();
        int n = (int) a + 2;
        for (int dx = -n; dx <= n; dx++) for (int dz = -n; dz <= n; dz++) {
            double e = Math.hypot((dx * cos + dz * sin) / a, (-dx * sin + dz * cos) / b) + 0.10 * (FrostTrees.roll(x + dx >> 1, 0, z + dz >> 1, salt) - 0.5);
            if (e >= 1) continue;
            int top = cap + 1 + (int) Math.round(dx * tiltX + dz * tiltZ), under = top - (int) Math.round(3.1 * Math.sqrt(1 - e * e));
            for (int y = Math.min(under, top); y <= top; y++) parts.put(BlockPos.asLong(x + dx, y, z + dz), CAP);
        }
    }

    private void set(double x, double y, double z, byte part) {
        long at = BlockPos.asLong((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z));
        if (part != CAP && parts.get(at) == WOOD) return;
        parts.put(at, part);
    }

    private void line(double x0, double y0, double z0, double x1, double y1, double z1, byte part) {
        int n = (int) Math.ceil(Math.max(Math.abs(y1 - y0), Math.max(Math.abs(x1 - x0), Math.abs(z1 - z0))) * 2) + 1;
        for (int i = 0; i <= n; i++) {
            double t = i / (double) n;
            set(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t, z0 + (z1 - z0) * t, part);
        }
    }

    /** Rises a little, then bends down to the floor. Every step shares a face with the last, so that the pipes meet. */
    private void arch(double x, double y, double z, double way, double out, double fall, int bed) {
        int px = (int) Math.floor(x), py = (int) Math.floor(y), pz = (int) Math.floor(z);
        for (int i = 1; i <= 60; i++) {
            double t = i / 60.0, far = out * Math.sin(t * Math.PI / 2), down = y + 1.6 * Math.sin(Math.min(1, t * 2.2) * Math.PI) - (fall + 5) * t * t;
            int nx = (int) Math.floor(x + Math.cos(way) * far), ny = (int) Math.floor(down), nz = (int) Math.floor(z + Math.sin(way) * far);
            while (px != nx || py != ny || pz != nz) {
                if (px != nx) px += Integer.signum(nx - px);
                else if (pz != nz) pz += Integer.signum(nz - pz);
                else py += Integer.signum(ny - py);
                if (py < bed - 5) return;
                set(px, py, pz, py < bed + 4 ? GOLD : ROOT);
            }
        }
    }

    BlockState state(long at) {
        byte part = parts.get(at);
        if (part == CAP) return FrostFlora.REEFCAP.get().defaultBlockState();
        if (part == WOOD) return FrostFlora.STILTWOOD.get().defaultBlockState();
        BlockState s = (part == GOLD ? FrostFlora.GOLDEN_STILT_ROOT : FrostFlora.STILT_ROOT).get().defaultBlockState().setValue(FrostFlora.StiltRoot.WATERLOGGED, true);
        for (Direction d : Direction.values()) s = s.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(d), parts.containsKey(BlockPos.offset(at, d)));
        return s;
    }

    boolean isCap(long at) {
        return parts.get(at) == CAP;
    }
}
