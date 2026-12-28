package com.huwng.alterna.worldgen.sea;

import static com.huwng.alterna.worldgen.sea.SeaNoise.clamp;
import static com.huwng.alterna.worldgen.sea.SeaNoise.smooth;
import static com.huwng.alterna.worldgen.sea.SeaNoise.sq;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The skeleton on the floor of the Leviathan Grave: a horned, eel-like giant lying on its belly, about 200
 * blocks from the snout to the tip of the tail. One can swim through its rib cage.
 */
final class Leviathan {
    private static final double LENGTH = 150, SKULL = 1.4;
    private final SeaFrame frame;
    /** Where the neck is, and the ground under it. */
    private final double startA, startB;
    private final int groundY, flip;
    private final long seed;
    /** Bones per chunk as {x, y, z, code} runs, worked out the first time a chunk near them asks. */
    private volatile Long2ObjectMap<int[]> chunks;

    Leviathan(SeaFrame frame, double startA, double startB, int groundY, int flip, long seed) {
        this.frame = frame;
        this.startA = startA;
        this.startB = startB;
        this.groundY = groundY;
        this.flip = flip;
        this.seed = seed;
    }

    /** Spine at t = 0 (neck) .. 1 (tail): along, across, height over the ground. */
    private double[] spine(double t) {
        double high = t < 0.72 ? 12 + 22 * Math.sin(Math.PI * Math.pow(clamp(t / 0.72, 0, 1), 0.75)) : 12 * (1 - smooth(0.72, 0.92, t)) + 1;
        return new double[]{this.startA - LENGTH * t * this.flip, this.startB + 22 * Math.sin(t * 4.4), high};
    }

    void keepClear(List<double[]> out) {
        for (double t = -0.44; t <= 1; t += 0.04) {
            double[] p = this.spine(t);
            out.add(new double[]{p[0], p[1], t < 0.05 ? 36 : t < 0.7 ? 34 : 20});
        }
    }

    double[] middle() {
        double[] p = this.spine(0.3);
        return new double[]{this.frame.x(p[0], p[1]), this.groundY + 6, this.frame.z(p[0], p[1])};
    }

    void fill(SeaCaves.Box box) {
        int x1 = box.minX + SeaCaves.Box.SIZE - 1, z1 = box.minZ + SeaCaves.Box.SIZE - 1;
        double a = this.frame.a(box.minX + 13, box.minZ + 13) - this.startA, b = this.frame.b(box.minX + 13, box.minZ + 13) - this.startB;
        if (Math.abs(a) > LENGTH + 60 || Math.abs(b) > 90) return;
        Long2ObjectMap<int[]> bones = this.bones();
        for (int cx = box.minX >> 4; cx <= x1 >> 4; cx++) {
            for (int cz = box.minZ >> 4; cz <= z1 >> 4; cz++) {
                int[] list = bones.get(key(cx, cz));
                if (list == null) continue;
                for (int i = 0; i < list.length; i += 4) {
                    int x = list[i], y = list[i + 1], z = list[i + 2];
                    if (x < box.minX || x > x1 || z < box.minZ || z > z1 || y <= SeaCaves.BOTTOM || y >= SeaCaves.TOP) continue;
                    int at = box.index(x, y, z);
                    if (SeaCaves.isOpen(box.code[at])) box.code[at] = (byte) list[i + 3];
                }
            }
        }
    }

    private static long key(int cx, int cz) {
        return cx & 0xFFFFFFFFL | (long) cz << 32;
    }

    private Long2ObjectMap<int[]> bones() {
        Long2ObjectMap<int[]> done = this.chunks;
        if (done != null) return done;
        synchronized (this) {
            if (this.chunks == null) this.chunks = this.build();
            return this.chunks;
        }
    }

    // ------------------------------------------------------------------ the bones

    private Map<Long, Integer> blocks;

    private static long pack(int x, int y, int z) {
        return (long) (x & 0x3FFFFFF) << 38 | (long) (z & 0x3FFFFFF) << 12 | y & 0xFFF;
    }

    /** A ball of bone around a point given in the crack's axes; the grain follows the way the bone runs. */
    private void ball(double a, double high, double b, double radius, int code) {
        double x = this.frame.x(a, b), z = this.frame.z(a, b), y = this.groundY + high;
        int r = (int) Math.ceil(radius);
        for (int dx = -r; dx <= r; dx++) for (int dy = -r; dy <= r; dy++) for (int dz = -r; dz <= r; dz++) {
            int bx = (int) Math.floor(x) + dx, by = (int) Math.floor(y) + dy, bz = (int) Math.floor(z) + dz;
            if (sq(bx + 0.5 - x) + sq(by + 0.5 - y) + sq(bz + 0.5 - z) <= radius * radius + 0.3) this.blocks.putIfAbsent(pack(bx, by, bz), code);
        }
    }

    private int grain(double da, double dy, double db) {
        double dx = this.frame.x(da, db) - this.frame.x(0, 0), dz = this.frame.z(da, db) - this.frame.z(0, 0);
        double ax = Math.abs(dx), ay = Math.abs(dy), az = Math.abs(dz);
        return ay >= ax && ay >= az ? SeaCaves.BONE_Y : ax >= az ? SeaCaves.BONE_X : SeaCaves.BONE_Z;
    }

    private Long2ObjectMap<int[]> build() {
        this.blocks = new HashMap<>(1 << 16);
        // back bone with its spines
        for (double t = 0; t < 1; t += 0.0025) {
            double[] p = this.spine(t), q = this.spine(t + 0.01);
            double thick = 3.3 - 2.4 * t;
            this.ball(p[0], p[2], p[1], thick, this.grain(q[0] - p[0], q[2] - p[2], q[1] - p[1]));
            if ((int) (t * LENGTH) % 5 == 0 && t < 0.86) {
                for (double u = 0; u < 4.5 * (1 - t); u += 0.5) this.ball(p[0] - u * 0.4 * this.flip, p[2] + thick + u, p[1], 0.7, SeaCaves.BONE_Y);
            }
        }
        // ribs, some of them broken off
        for (int k = 0; k < 17; k++) {
            double t = 0.05 + k * 0.034;
            double[] p = this.spine(t);
            double wide = 25 * Math.pow(Math.sin(Math.PI * clamp((t + 0.10) / 0.78, 0, 1)), 0.7);
            for (int side = -1; side <= 1; side += 2) {
                double end = SeaNoise.at(k, side, 0, this.seed) < 0.22 ? 0.35 + 0.27 * SeaNoise.at(k, side, 1, this.seed) : 1.01;
                double lastSide = 0, lastHigh = p[2];
                for (double s = 0; s < end; s += 0.01) {
                    double out = wide * Math.sin(Math.min(s * 2.05, 1.85)) * (1 + 0.04 * Math.sin(k * 3)), high = p[2] * (1 - Math.pow(s, 1.75) * 1.12);
                    this.ball(p[0] - (s * 7 - 1.5 * Math.sin(k * 2.1) * s) * this.flip, high, p[1] + side * out, 1.95 - 0.9 * s, this.grain(0, high - lastHigh, out - lastSide));
                    lastSide = out;
                    lastHigh = high;
                }
            }
        }
        this.skull();

        Long2ObjectOpenHashMap<it.unimi.dsi.fastutil.ints.IntArrayList> sorted = new Long2ObjectOpenHashMap<>();
        for (Map.Entry<Long, Integer> e : this.blocks.entrySet()) {
            long p = e.getKey();
            int x = (int) (p >> 38), z = (int) (p << 26 >> 38), y = (int) (p << 52 >> 52);
            it.unimi.dsi.fastutil.ints.IntArrayList list = sorted.computeIfAbsent(key(x >> 4, z >> 4), k -> new it.unimi.dsi.fastutil.ints.IntArrayList());
            list.add(x);
            list.add(y);
            list.add(z);
            list.add(e.getValue().intValue());
        }
        this.blocks = null;
        Long2ObjectOpenHashMap<int[]> out = new Long2ObjectOpenHashMap<>();
        sorted.long2ObjectEntrySet().forEach(e -> out.put(e.getLongKey(), e.getValue().toIntArray()));
        return out;
    }

    /** The skull in its own axes: u towards the snout, v to the side, w up. */
    private void skull() {
        double[] neck = this.spine(0), behind = this.spine(0.03);
        double ua = neck[0] - behind[0], ub = neck[1] - behind[1], length = Math.hypot(ua, ub);
        double fa = ua / length, fb = ub / length;
        for (double u = -4; u <= 44; u += 0.45) {
            double t = clamp(u / 44, 0, 1);
            double half = (13.5 - 8.3 * Math.pow(t, 1.25)) * (u < 2 ? smooth(-6, 2, u) : 1);
            if (u > 38) half *= Math.sqrt(Math.max(0, 1 - sq((u - 38) / 7)));
            double bottom = 6.5 + 2.5 * t, top = 21 - 11 * Math.pow(t, 1.05) - (u < 3 ? (3 - u) * 0.8 : 0);
            if (top <= bottom) continue;
            for (double w = bottom; w <= top; w += 0.45) {
                double high = (w - bottom) / (top - bottom), edge = half * Math.sqrt(Math.max(0, 1 - Math.pow(high, 2.6)));
                for (double v = -edge; v <= edge; v += 0.45) {
                    double side = Math.abs(v);
                    if (high < 0.62 && side < edge - 2.6 && u < 36) continue; // hollow
                    if (sq(u - 11) + sq((side - 10.5) * 1.1) + sq((w - 14) * 1.15) < 27) continue; // eyes
                    if (sq(u - 37) + sq(side - 2.6) + sq(w - 12.5) < 4) continue; // nostrils
                    this.head(fa, fb, neck, u, v, w, 0.6, SeaCaves.BONE_Y);
                }
            }
        }
        int along = this.grain(fa, 0, fb);
        for (int side = -1; side <= 1; side += 2) {
            for (int k = 0; k < 3; k++) {
                for (double t = 0; t < 1; t += 0.02) {
                    this.head(fa, fb, neck, 4 - k * 1.5 - t * (25 - k * 5), side * (4 + k * 3 + t * (7 + k * 4)), 18.5 - k * 2.2 + t * (13 - k * 4) - 5 * t * t, 2.1 - 1.5 * t, along);
                }
            }
            for (double u = 0; u <= 41; u += 0.45) {
                double t = u / 41, half = 12.5 - 7.9 * Math.pow(t, 1.2);
                for (double w = 0; w < 3.2; w += 0.5) for (double q = 0; q < 2.6; q += 0.5) this.head(fa, fb, neck, u, side * (half - q), -1.5 + w - 1.5 * t, 0.6, along);
            }
            for (int k = 0; k < 11; k++) {
                double u = 5 + k * 3.5, t = u / 44, upper = 13.5 - 8.3 * Math.pow(t, 1.25) - 1, lower = 12.5 - 7.9 * Math.pow(u / 41, 1.2) - 1;
                double fang = k > 7 ? 6.5 : 3 + k * 7 % 3, small = k > 8 ? 5 : 2.5;
                for (double q = 0; q < fang; q += 0.4) this.head(fa, fb, neck, u, side * upper, 6.5 + 2.5 * t - q, 0.95 - 0.65 * q / fang, SeaCaves.BONE_Y);
                for (double q = 0; q < small; q += 0.4) this.head(fa, fb, neck, u + 1.7, side * lower, 1.2 - 1.5 * t + q, 0.9 - 0.6 * q / small, SeaCaves.BONE_Y);
            }
        }
        for (double v = -4; v <= 4; v += 0.45) for (double w = 0; w < 3; w += 0.5) this.head(fa, fb, neck, 41.5, v, -3 + w, 0.7, along);
    }

    private void head(double fa, double fb, double[] neck, double u, double v, double w, double radius, int code) {
        this.ball(neck[0] + (fa * u - fb * v) * SKULL, 3 + w * SKULL, neck[1] + (fb * u + fa * v) * SKULL, radius * SKULL * 0.93, code);
    }
}
