package com.huwng.alterna.entity.wyrm;

import com.huwng.alterna.Alterna;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The shape of a stretch of Giant Vine, read from the blocks that are really there: for every layer the
 * middle of the vine, and in {@link #ANGLES} directions how far out its surface is, or that rock (or a
 * fruit) is in the way. A place on the vine is a height {@code y} and an angle {@code a} around it.
 */
public final class VinePath {
    /** What a Giant Vine is made of. */
    public static final TagKey<Block> VINE = TagKey.create(Registries.BLOCK, Alterna.id("giant_vine"));

    public static final int ANGLES = 24;
    private static final double STEP = Math.PI * 2.0 / ANGLES;
    /** Farther out than this it is not the vine any more but something stuck to it. */
    private static final double MAX_RADIUS = 3.4;
    /** Room a Vinewyrm needs above the surface. */
    private static final double ROOM = 1.3;
    private static final int GRID = 6, SIDE = GRID * 2 + 1;
    /** Fewer layers than this and it is some leaves, not a vine. */
    public static final int MIN_HEIGHT = 7;

    private final int bottom;
    private final double[] cx, cz;
    /** Surface distance per layer and angle, 0 where it cannot go. */
    private final float[][] radius;

    private VinePath(int bottom, double[] cx, double[] cz, float[][] radius) {
        this.bottom = bottom;
        this.cx = cx;
        this.cz = cz;
        this.radius = radius;
    }

    // ------------------------------------------------------------------ reading the blocks
    /** Follows the vine up and down from the vine blocks closest to {@code from}, or null if there is none. */
    public static @Nullable VinePath trace(Level level, Vec3 from, double search, int up, int down) {
        int y = Mth.floor(from.y);
        double[] start = null;
        for (int dy = 0; dy <= 2 && start == null; dy++) {
            start = closest(level, from.x, y + dy, from.z, search);
            if (start == null && dy > 0) start = closest(level, from.x, y - dy, from.z, search);
            if (start != null) y = (int) start[2];
        }
        if (start == null) return null;
        double[] c = settle(level, start[0], y, start[1]);
        if (c == null) return null;

        double[] xs = new double[up + down + 1], zs = new double[up + down + 1];
        xs[down] = c[0];
        zs[down] = c[1];
        int hi = follow(level, y, down, 1, up, xs, zs), lo = follow(level, y, down, -1, down, xs, zs);
        int n = hi + lo + 1;
        if (n < MIN_HEIGHT) return null;
        double[] cx = new double[n], cz = new double[n];
        for (int i = 0; i < n; i++) {
            // rounds off the steps between layers
            int j = down - lo + i, a = Math.max(j - 1, down - lo), b = Math.min(j + 1, down + hi);
            cx[i] = (xs[a] + xs[j] * 2.0 + xs[b]) * 0.25;
            cz[i] = (zs[a] + zs[j] * 2.0 + zs[b]) * 0.25;
        }
        int bottom = y - lo;
        float[][] raw = new float[n][ANGLES];
        boolean[][] solid = new boolean[n][];
        for (int i = 0; i < n; i++) solid[i] = grid(level, cx[i], bottom + i, cz[i]);
        for (int i = 0; i < n; i++) for (int a = 0; a < ANGLES; a++) raw[i][a] = surface(solid[i], cx[i], cz[i], a * STEP);
        return new VinePath(bottom, cx, cz, smooth(raw));
    }

    /** Middle of the vine blocks around the vine block closest to that spot: x, z, y. */
    private static double @Nullable [] closest(Level level, double x, int y, double z, double search) {
        int r = Mth.ceil(search);
        double best = search * search;
        double[] found = null;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                p.set(Mth.floor(x) + dx, y, Mth.floor(z) + dz);
                double ex = p.getX() + 0.5 - x, ez = p.getZ() + 0.5 - z, d = ex * ex + ez * ez;
                if (d >= best || !level.getBlockState(p).is(VINE)) continue;
                best = d;
                found = new double[]{p.getX() + 0.5, p.getZ() + 0.5, y};
            }
        }
        return found;
    }

    /** Slides to the middle of the vine blocks near that spot. */
    private static double @Nullable [] settle(Level level, double x, int y, double z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int pass = 0; pass < 3; pass++) {
            double sx = 0, sz = 0;
            int n = 0;
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    p.set(Mth.floor(x) + dx, y, Mth.floor(z) + dz);
                    double ex = p.getX() + 0.5 - x, ez = p.getZ() + 0.5 - z;
                    if (ex * ex + ez * ez > 2.8 * 2.8 || !level.getBlockState(p).is(VINE)) continue;
                    sx += p.getX() + 0.5;
                    sz += p.getZ() + 0.5;
                    n++;
                }
            }
            if (n < 2) return null;
            double nx = sx / n, nz = sz / n;
            boolean still = Math.abs(nx - x) + Math.abs(nz - z) < 0.05;
            x = nx;
            z = nz;
            if (still) break;
        }
        return new double[]{x, z};
    }

    /** Follows the vine one way, filling in its middle; returns how many layers it went on. */
    private static int follow(Level level, int y, int mid, int way, int max, double[] xs, double[] zs) {
        double x = xs[mid], z = zs[mid], vx = 0, vz = 0;
        int reached = 0;
        for (int i = 1; i <= max; i++) {
            double[] c = settle(level, x + vx, y + way * i, z + vz);
            int j = mid + way * i;
            if (c == null) {
                // a one-block hole does not end it
                if (i - reached > 1) break;
                xs[j] = x + vx;
                zs[j] = z + vz;
                continue;
            }
            vx = Mth.clamp((c[0] - x) / (i - reached), -1.5, 1.5) * 0.6;
            vz = Mth.clamp((c[1] - z) / (i - reached), -1.5, 1.5) * 0.6;
            x = xs[j] = c[0];
            z = zs[j] = c[1];
            reached = i;
        }
        return reached;
    }

    private static boolean[] grid(Level level, double x, int y, double z) {
        boolean[] solid = new boolean[SIDE * SIDE];
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int bx = Mth.floor(x), bz = Mth.floor(z);
        for (int dx = -GRID; dx <= GRID; dx++) {
            for (int dz = -GRID; dz <= GRID; dz++) {
                BlockState s = level.getBlockState(p.set(bx + dx, y, bz + dz));
                solid[(dx + GRID) * SIDE + dz + GRID] = !s.isAir() && !s.getCollisionShape(level, p).isEmpty();
            }
        }
        return solid;
    }

    private static float surface(boolean[] solid, double x, double z, double angle) {
        int bx = Mth.floor(x), bz = Mth.floor(z);
        double cos = Math.cos(angle), sin = Math.sin(angle), out = 0.0;
        for (double t = 0.0; t <= MAX_RADIUS + ROOM; t += 0.1) {
            int gx = Mth.floor(x + cos * t) - bx + GRID, gz = Mth.floor(z + sin * t) - bz + GRID;
            if (solid[gx * SIDE + gz]) {
                out = t + 0.1;
                if (out > MAX_RADIUS) return 0.0F;
            } else if (t - out > ROOM) break;
        }
        return (float) Math.max(out, 0.5);
    }

    /** Rounds the blocky surface off so that a body glides over it. */
    private static float[][] smooth(float[][] raw) {
        int n = raw.length;
        float[][] out = new float[n][ANGLES];
        for (int i = 0; i < n; i++) {
            for (int a = 0; a < ANGLES; a++) {
                if (raw[i][a] == 0.0F) continue;
                float sum = 0, weight = 0;
                for (int di = -2; di <= 2; di++) {
                    if (i + di < 0 || i + di >= n) continue;
                    for (int da = -2; da <= 2; da++) {
                        float r = raw[i + di][Math.floorMod(a + da, ANGLES)];
                        if (r == 0.0F) continue;
                        float w = (3 - Math.abs(di)) * (3 - Math.abs(da));
                        sum += r * w;
                        weight += w;
                    }
                }
                // never far under the blocks
                out[i][a] = Math.max(sum / weight, raw[i][a] - 0.3F);
            }
        }
        // a gap one step wide is too tight to use
        for (int i = 0; i < n; i++) {
            float[] row = out[i].clone();
            for (int a = 0; a < ANGLES; a++) {
                if (row[Math.floorMod(a - 1, ANGLES)] == 0.0F && row[(a + 1) % ANGLES] == 0.0F) out[i][a] = 0.0F;
            }
        }
        return out;
    }

    // ------------------------------------------------------------------ asking about it
    public double bottom() {
        return this.bottom + 0.5;
    }

    public double top() {
        return this.bottom + this.cx.length - 0.5;
    }

    public boolean covers(double y) {
        return y >= this.bottom() && y <= this.top();
    }

    public double clampY(double y, double margin) {
        double lo = this.bottom() + margin, hi = this.top() - margin;
        return lo > hi ? (lo + hi) * 0.5 : Mth.clamp(y, lo, hi);
    }

    private static double lerp(double[] v, double f) {
        int i = Mth.clamp(Mth.floor(f), 0, v.length - 1), j = Math.min(i + 1, v.length - 1);
        return Mth.lerp(Mth.clamp(f - i, 0.0, 1.0), v[i], v[j]);
    }

    public Vec3 centre(double y) {
        double f = y - this.bottom - 0.5;
        return new Vec3(lerp(this.cx, f), y, lerp(this.cz, f));
    }

    private int layer(double y) {
        return Mth.clamp(Mth.floor(y) - this.bottom, 0, this.cx.length - 1);
    }

    private static int slot(double a) {
        return Math.floorMod(Math.round((float) (a / STEP)), ANGLES);
    }

    public boolean open(double y, double a) {
        return this.radius[this.layer(y)][slot(a)] > 0.0F;
    }

    /** Distance from the middle to the surface, using the nearest open direction where that one is blocked. */
    public double radius(double y, double a) {
        double f = Mth.clamp(y - this.bottom - 0.5, 0.0, this.cx.length - 1.0);
        double g = a / STEP;
        int i = Mth.floor(f), k = Mth.floor(g);
        double sum = 0, weight = 0;
        for (int di = 0; di <= 1; di++) {
            float[] row = this.radius[Math.min(i + di, this.cx.length - 1)];
            double wi = di == 0 ? 1.0 - (f - i) : f - i;
            for (int dk = 0; dk <= 1; dk++) {
                float r = row[Math.floorMod(k + dk, ANGLES)];
                if (r == 0.0F) continue;
                double w = wi * (dk == 0 ? 1.0 - (g - k) : g - k) + 1.0E-6;
                sum += r * w;
                weight += w;
            }
        }
        if (weight > 0.0) return sum / weight;
        float[] row = this.radius[this.layer(y)];
        float r = row[slot(this.nearestOpen(y, a))];
        return r > 0.0F ? r : 1.8;
    }

    /** Whether anything at all is open at that height. */
    public boolean usable(double y) {
        for (float r : this.radius[this.layer(y)]) if (r > 0.0F) return true;
        return false;
    }

    public double nearestOpen(double y, double a) {
        float[] row = this.radius[this.layer(y)];
        int s = slot(a);
        if (row[s] > 0.0F) return a;
        double off = a / STEP - Math.round((float) (a / STEP));
        for (int d = 1; d <= ANGLES / 2; d++) {
            boolean plus = row[(s + d) % ANGLES] > 0.0F, minus = row[Math.floorMod(s - d, ANGLES)] > 0.0F;
            if (plus && (!minus || off >= 0.0)) return a + (d - off) * STEP;
            if (minus) return a - (d + off) * STEP;
        }
        return a;
    }

    /** Whether it can crawl around at that height from one angle to another going that way (+1 / -1). */
    public boolean wayAround(double y, double from, double to, int way) {
        float[] row = this.radius[this.layer(y)];
        int s = slot(from), e = slot(to);
        for (int i = 0; i < ANGLES; i++) {
            if (row[s] == 0.0F) return false;
            if (s == e) return true;
            s = Math.floorMod(s + way, ANGLES);
        }
        return true;
    }

    public double angleOf(Vec3 p) {
        Vec3 c = this.centre(Mth.clamp(p.y, this.bottom(), this.top()));
        return Math.atan2(p.z - c.z, p.x - c.x);
    }

    /** Point that far above the surface. */
    public Vec3 point(double y, double a, double lift) {
        Vec3 c = this.centre(y);
        double r = this.radius(y, a) + lift;
        return new Vec3(c.x + Math.cos(a) * r, y, c.z + Math.sin(a) * r);
    }

    /** Which way is up when standing on the surface there. */
    public Vec3 normal(double y, double a) {
        Vec3 out = new Vec3(Math.cos(a), 0.0, Math.sin(a));
        Vec3 along = this.point(Math.min(y + 0.8, this.top()), a, 0.0).subtract(this.point(Math.max(y - 0.8, this.bottom()), a, 0.0));
        Vec3 around = this.point(y, a + 0.25, 0.0).subtract(this.point(y, a - 0.25, 0.0));
        Vec3 n = along.cross(around);
        if (n.dot(out) < 0.0) n = n.scale(-1.0);
        if (n.lengthSqr() < 1.0E-6) return out;
        return n.normalize().scale(0.6).add(out.scale(0.4)).normalize();
    }

    /** Place on this stretch closest to a point: height, angle. */
    public double[] nearest(Vec3 p, double margin) {
        double best = Double.MAX_VALUE;
        double[] at = {this.clampY(p.y, margin), 0.0};
        double lo = this.clampY(this.bottom(), margin), hi = this.clampY(this.top(), margin);
        for (double y = lo; y <= hi + 0.01; y += 1.0) {
            if (!this.usable(y)) continue;
            double a = this.nearestOpen(y, this.angleOf(new Vec3(p.x, y, p.z)));
            double d = this.point(y, a, 0.4).distanceToSqr(p);
            if (d < best) {
                best = d;
                at = new double[]{y, a};
            }
        }
        return at;
    }
}
