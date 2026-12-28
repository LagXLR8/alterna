package com.huwng.alterna.entity.crab;

import java.util.Random;
import net.minecraft.util.Mth;

/**
 * Where every crab of a Scuttleraft belongs. The raft is nothing but crabs holding on to each other, so
 * its shape is a list of places: a flat raft with nine arms, a net closing around someone, a stream
 * giving chase, a ball, a loose cloud. The server asks for the arms to place hitboxes, the client for
 * every single crab. All of it is relative to the middle of the raft, x left, y up, z forward, in blocks.
 */
public final class RaftShape {
    public enum Form { RAFT, NET, STREAM, BALL, CLOUD }

    public static final int DECK = 120, CORE = 40, ARMS = 9, PER_ARM = 17;
    public static final int COUNT = DECK + CORE + ARMS * PER_ARM;
    public static final double HALF_LENGTH = 9.0, HALF_WIDTH = 4.6;
    private static final double GOLDEN = 2.39996323;
    private static final int KNOTS = 5;

    private static final double[][] DECK_SLOTS = new double[DECK][], CORE_SLOTS = new double[CORE][];
    private static final double[][][] IDLE = new double[ARMS][KNOTS][3], FLARE = new double[ARMS][KNOTS][3];
    /** One random number per crab, and the order in which crabs are lost. */
    private static final double[] LOT = new double[COUNT], LOT2 = new double[COUNT];
    private static final int[] RANK = new int[COUNT];

    static {
        Random r = new Random(4);
        for (int k = 0; k < DECK; k++) {
            // shingled over an uneven slab, more of them on top than underneath
            double ph = k * GOLDEN, d = Math.sqrt((k + 0.5) / DECK), x = Math.sin(ph) * d, z = Math.cos(ph) * d;
            boolean top = k % 5 < 3;
            double edge = 1 + 0.16 * Math.sin(ph * 3) + 0.10 * Math.sin(ph * 5 + 1), h = Math.sqrt(Math.max(0, 1 - d * d));
            double bump = 0.35 * Math.sin(z * 5 + 1) * Math.cos(x * 4) * h;
            double a = r.nextDouble() * Math.PI * 2;
            DECK_SLOTS[k] = new double[]{x * HALF_WIDTH * edge, (1.25 * h + bump) * (top ? 1 : -0.75), z * HALF_LENGTH * edge,
                    x / HALF_WIDTH * 2.2, (top ? 0.9 : -1.0) * (h + 0.25), z / HALF_LENGTH * 2.2,
                    Math.sin(a) * 0.45 + x * 1.4, 0, Math.cos(a) * 0.45 + z * 1.4, 1.25 + r.nextDouble() * 0.45};
        }
        for (int k = 0; k < CORE; k++) {
            double ph = k * 2.4, d = Math.sqrt((k + 0.5) / CORE), a = r.nextDouble() * Math.PI * 2;
            CORE_SLOTS[k] = new double[]{Math.sin(ph) * d * HALF_WIDTH * 0.8, (r.nextDouble() - 0.5) * 0.5, Math.cos(ph) * d * HALF_LENGTH * 0.82,
                    0, k % 2 == 0 ? 1 : -1, 0, Math.sin(a), 0, Math.cos(a), 1.9 - 0.3 * d};
        }
        for (int k = 0; k < ARMS; k++) {
            double a = k / (double) ARMS * Math.PI * 2 + 0.3, x = Math.sin(a) * 3.2, z = Math.cos(a) * 7.0;
            double dx = Math.sin(a) * (1 + r.nextDouble() * 2.2), dz = Math.cos(a) * (1 + r.nextDouble() * 2.2), l = 10.5 * (0.62 + r.nextDouble() * 0.45), w = r.nextDouble() * 3.2 - 1.6;
            IDLE[k] = new double[][]{{x, -0.3, z}, {x + dx * 0.5 + w * 0.3, -l * 0.28, z + dz * 0.4}, {x + dx * 0.1 - w, -l * 0.58, z + dz * 0.9 + w * 0.5},
                    {x + dx * 0.9 - w * 0.2, -l * 0.86, z + dz * 0.6}, {x + dx * 1.6 + w * 0.8, -l * 0.92, z + dz * 1.5}};
            double ox = Math.sin(a) * 1.15, oz = Math.cos(a), n = Math.sqrt(ox * ox + oz * oz);
            ox /= n;
            oz /= n;
            FLARE[k] = new double[][]{{x, -0.3, z}, {x + ox * 2.6, -1.5, z + oz * 2.6}, {x + ox * 5.4, -1.7, z + oz * 5.4}, {x + ox * 7.6, -0.2, z + oz * 7.6}, {x + ox * 7.4, 1.9, z + oz * 7.4}};
        }
        Integer[] order = new Integer[COUNT];
        for (int i = 0; i < COUNT; i++) {
            LOT[i] = r.nextDouble();
            LOT2[i] = r.nextDouble();
            order[i] = i;
        }
        // tips of the arms and the outer deck go first, the core last
        java.util.Arrays.sort(order, java.util.Comparator.comparingDouble(i -> i < DECK ? 1.0 + 0.8 * (1.0 - i / (double) DECK) + LOT[i]
                : i < DECK + CORE ? 3.0 + LOT[i] : 0.4 + 1.2 * (1.0 - ((i - DECK - CORE) / ARMS) / (double) PER_ARM) + LOT[i]));
        for (int n = 0; n < COUNT; n++) RANK[order[n]] = COUNT - 1 - n;
    }

    // ---- what the shape depends on
    public double time;
    /** 0 = arms trailing, 1 = arms spread wide in threat. */
    public double flare;
    /** 0 = no arm reaching, 1 = the three reaching arms are at {@link #tip}. */
    public double reach;
    /** 0..1: the arms wind around what they hold. */
    public double coil;
    /** 0 = net wide open, 1 = shut. */
    public double close;
    public final double[] tip = new double[3];
    /** Middle one of the three arms that reach. */
    public int arm;
    /** How the raft moves, in its own frame; everything loose trails behind. */
    public final double[] drift = new double[3];
    private final double[][][] knots = new double[ARMS][KNOTS][3];
    private final double[] a = new double[3], b = new double[3];

    /** Crabs with a rank at or above the number still alive are gone. */
    public static int rank(int i) {
        return RANK[i];
    }

    public static double lot(int i) {
        return LOT[i];
    }

    public boolean reaching(int k) {
        int d = Math.floorMod(k - this.arm, ARMS);
        return d <= 1 || d == ARMS - 1;
    }

    /** The arm that has the shortest way to a place given in the raft's frame. */
    public static int armTowards(double x, double z) {
        return Math.floorMod((int) Math.round((Math.atan2(x / 3.2, z / 7.0) - 0.3) / (Math.PI * 2) * ARMS), ARMS);
    }

    /** Works out the arms for the current state; call once a tick before asking for places. */
    public void update() {
        for (int k = 0; k < ARMS; k++) {
            double[][] idle = IDLE[k], flared = FLARE[k];
            boolean out = this.reach > 0.001 && this.reaching(k);
            int side = Math.floorMod(k - this.arm + 1, ARMS) - 1;
            for (int j = 0; j < KNOTS; j++) {
                double u = j / (double) (KNOTS - 1), s = u * (1.0 - 0.5 * this.flare);
                double[] n = this.knots[k][j];
                n[0] = Mth.lerp(this.flare, idle[j][0], flared[j][0]) + Math.sin(this.time * 0.045 + k * 1.9 - u * 2.6) * s * 1.3 - this.drift[0] * u * u * 16;
                n[1] = Mth.lerp(this.flare, idle[j][1], flared[j][1]) + Math.sin(this.time * 0.061 + k * 1.3 - u * 3.1) * s * 0.7 - this.drift[1] * u * u * 10;
                n[2] = Mth.lerp(this.flare, idle[j][2], flared[j][2]) + Math.cos(this.time * 0.039 + k * 2.3 - u * 2.2) * s * 1.3 - this.drift[2] * u * u * 16;
                if (!out) continue;
                // a lash: straight to the tip, bulging to one side on the way there
                double rx = idle[0][0], ry = idle[0][1], rz = idle[0][2], bulge = Math.sin(u * Math.PI) * (1.3 - 0.9 * this.reach);
                double lx = Mth.lerp(u, rx, this.tip[0]), ly = Mth.lerp(u, ry, this.tip[1]), lz = Mth.lerp(u, rz, this.tip[2]);
                double wx = this.tip[2] - rz, wz = -(this.tip[0] - rx), l = Math.sqrt(wx * wx + wz * wz) + 1.0E-6;
                lx += wx / l * bulge * (side * 1.6 + 0.5 * Math.sin(this.time * 0.35 + k));
                lz += wz / l * bulge * (side * 1.6 + 0.5 * Math.sin(this.time * 0.35 + k));
                ly -= bulge * 0.9;
                double w = this.reach * (0.35 + 0.65 * u);
                w = Math.min(1.0, w * 1.35);
                n[0] = Mth.lerp(w, n[0], lx);
                n[1] = Mth.lerp(w, n[1], ly);
                n[2] = Mth.lerp(w, n[2], lz);
            }
        }
    }

    /** A point on an arm, u = 0 at the raft, 1 at the tip. */
    public void arm(int k, double u, double[] o) {
        double end = 1.0;
        if (this.coil > 0.0 && this.reaching(k)) end = Mth.lerp(this.coil, 1.0, 0.62);
        double[][] n = this.knots[k];
        if (u > end) {
            // wound around the catch
            double v = (u - end) / (1.0 - end), side = Math.floorMod(k - this.arm + 1, ARMS) - 1;
            double from = Math.atan2(n[KNOTS - 2][0] - this.tip[0], n[KNOTS - 2][2] - this.tip[2]);
            double ang = from + v * 7.6 * (side == 0 ? 1 : side), rad = 0.85 * this.coil;
            o[0] = this.tip[0] + Math.sin(ang) * rad;
            o[1] = this.tip[1] + side * 0.35 - 0.45 + v * 0.8;
            o[2] = this.tip[2] + Math.cos(ang) * rad;
            return;
        }
        double at = u / end * (KNOTS - 1);
        int j = Math.min(KNOTS - 2, (int) at);
        double t = at - j;
        double[] p0 = n[Math.max(0, j - 1)], p1 = n[j], p2 = n[j + 1], p3 = n[Math.min(KNOTS - 1, j + 2)];
        for (int c = 0; c < 3; c++) {
            o[c] = 0.5 * (2 * p1[c] + (p2[c] - p0[c]) * t + (2 * p0[c] - 5 * p1[c] + 4 * p2[c] - p3[c]) * t * t + (3 * p1[c] - p0[c] - 3 * p2[c] + p3[c]) * t * t * t);
        }
    }

    /** The place of crab i: position 0-2, up 3-5, forward 6-8, size 9. */
    public void place(int i, Form form, double[] o) {
        switch (form) {
            case RAFT -> this.raft(i, o);
            case NET -> this.net(i, o);
            case STREAM -> this.stream(i, o);
            case BALL -> this.ball(i, o);
            case CLOUD -> this.cloud(i, o);
        }
    }

    private void raft(int i, double[] o) {
        if (i < DECK) {
            System.arraycopy(DECK_SLOTS[i], 0, o, 0, 10);
            this.swell(o);
            return;
        }
        if (i < DECK + CORE) {
            int c = i - DECK;
            if (this.reach > 0.25) {
                // hands from the inside help out along the reaching arms
                this.onArm(Math.floorMod(this.arm + c % 3 - 1, ARMS), 0.08 + 0.88 * ((c / 3) + 0.5) / (CORE / 3 + 1.0), c * 1.7, 1.25, o);
                return;
            }
            System.arraycopy(CORE_SLOTS[c], 0, o, 0, 10);
            this.swell(o);
            return;
        }
        int m = i - DECK - CORE, k = m % ARMS, j = m / ARMS;
        double u = (j + 0.4) / PER_ARM;
        this.onArm(k, u, j * 1.15 + k, Mth.lerp(u, 1.6, 1.0) * (0.92 + 0.16 * LOT[i]), o);
    }

    /** The deck gives with the waves. */
    private void swell(double[] o) {
        o[1] += 0.16 * Math.sin(this.time * 0.06 + o[2] * 0.45) + 0.09 * Math.sin(this.time * 0.09 + o[0] * 0.9) - (o[0] * o[0] * 0.012 + o[2] * o[2] * 0.0035) * (0.6 + 0.4 * Math.sin(this.time * 0.05));
    }

    private void onArm(int k, double u, double turn, double size, double[] o) {
        this.arm(k, u, this.a);
        this.arm(k, Math.min(1.0, u + 0.04), this.b);
        double tx = this.b[0] - this.a[0], ty = this.b[1] - this.a[1], tz = this.b[2] - this.a[2], l = Math.sqrt(tx * tx + ty * ty + tz * tz);
        if (l < 1.0E-5) {
            ty = -1;
            l = 1;
        }
        tx /= l;
        ty /= l;
        tz /= l;
        // away from the arm's middle: the arm direction crossed with something that turns from crab to crab
        double sx = Math.sin(turn * 1.7), sy = 0.25, sz = Math.cos(turn * 1.7);
        double ux = ty * sz - tz * sy, uy = tz * sx - tx * sz, uz = tx * sy - ty * sx, n = Math.sqrt(ux * ux + uy * uy + uz * uz) + 1.0E-6;
        ux /= n;
        uy /= n;
        uz /= n;
        double off = 0.42 * (1.0 - u);
        o[0] = this.a[0] + ux * off;
        o[1] = this.a[1] + uy * off;
        o[2] = this.a[2] + uz * off;
        o[3] = ux;
        o[4] = uy;
        o[5] = uz;
        o[6] = tx;
        o[7] = ty;
        o[8] = tz;
        o[9] = size;
    }

    /** Two layers going round each other in opposite directions, open below until it shuts. */
    private void net(int i, double[] o) {
        double d = Math.sqrt((i + 0.5) / COUNT);
        boolean inner = i % 3 == 0;
        double ph = i * GOLDEN + this.time * (inner ? -0.045 : 0.06), a = d * Mth.lerp(this.close, 1.7, 3.0);
        double w = 1 + 0.12 * Math.sin(ph * 7) * d, r = Mth.lerp(this.close, 6.2, 3.3) * (inner ? 0.88 : 1.04) * w * (1 + 0.05 * Math.sin(this.time * 0.3 + i));
        double sx = Math.sin(ph) * Math.sin(a), sy = Math.cos(a), sz = Math.cos(ph) * Math.sin(a), f = inner ? -1 : 1;
        o[0] = sx * r;
        o[1] = sy * r * 1.05;
        o[2] = sz * r;
        o[3] = sx * f;
        o[4] = sy * f;
        o[5] = sz * f;
        o[6] = Math.cos(ph) * f;
        o[7] = 0.15;
        o[8] = -Math.sin(ph) * f;
        o[9] = 1.3 + 0.4 * LOT[i];
    }

    private void stream(int i, double[] o) {
        // everyone keeps swimming a little to and fro along the stream
        double v = Mth.clamp(LOT[i] + 0.04 * Math.sin(this.time * 0.11 + i), 0.0, 1.0), z = 9.0 - v * 21.0;
        double r = (1.5 * Math.pow(Math.sin(Mth.clamp(1.0 - v * 0.97, 0.0, 1.0) * Math.PI), 0.55) + 0.25) * (0.75 + 0.35 * (1.0 - v)) * Math.sqrt(0.25 + 0.75 * LOT2[i]);
        double ang = i * GOLDEN + this.time * 0.05 + v * 5.0, sx = Math.sin(ang), sy = Math.cos(ang);
        o[0] = sx * r + Math.sin(z * 0.32 + this.time * 0.28) * 1.5 * v;
        o[1] = sy * r + Math.sin(z * 0.27 + this.time * 0.21 + 1.0) * 0.8 * v;
        o[2] = z;
        o[3] = sx;
        o[4] = sy;
        o[5] = 0;
        o[6] = 0;
        o[7] = 0;
        o[8] = 1;
        o[9] = 1.15 + 0.4 * LOT[i];
    }

    private void ball(int i, double[] o) {
        double y = 1 - 2 * (i + 0.5) / COUNT, s = Math.sqrt(1 - y * y), ph = i * GOLDEN, r = i % 3 == 0 ? 1.7 : 2.5, roll = this.time * 0.12;
        double x = Math.sin(ph) * s, z = Math.cos(ph) * s, ry = y * Math.cos(roll) - z * Math.sin(roll), rz = y * Math.sin(roll) + z * Math.cos(roll);
        o[0] = x * r;
        o[1] = ry * r;
        o[2] = rz * r;
        o[3] = x;
        o[4] = ry;
        o[5] = rz;
        o[6] = z;
        o[7] = 0.2;
        o[8] = -x;
        o[9] = 1.3 + 0.4 * LOT[i];
    }

    private void cloud(int i, double[] o) {
        double y = 1 - 2 * LOT2[i], s = Math.sqrt(1 - y * y), ph = i * GOLDEN + this.time * 0.02 * (LOT[i] - 0.3), r = 4.0 + 6.5 * LOT[i];
        double x = Math.sin(ph) * s, z = Math.cos(ph) * s;
        o[0] = x * r * 1.2 + Math.sin(this.time * 0.13 + i) * 0.6;
        o[1] = y * r * 0.5 + Math.sin(this.time * 0.17 + i * 2.1) * 0.5;
        o[2] = z * r * 1.2 + Math.cos(this.time * 0.15 + i * 1.3) * 0.6;
        o[3] = 0.3 * x;
        o[4] = 1;
        o[5] = 0.3 * z;
        o[6] = x;
        o[7] = 0;
        o[8] = z;
        o[9] = 1.2 + 0.4 * LOT[i];
    }
}
