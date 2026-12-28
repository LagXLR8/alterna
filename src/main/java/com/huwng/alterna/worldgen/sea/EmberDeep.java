package com.huwng.alterna.worldgen.sea;

import static com.huwng.alterna.worldgen.sea.SeaNoise.at;
import static com.huwng.alterna.worldgen.sea.SeaNoise.clamp;
import static com.huwng.alterna.worldgen.sea.SeaNoise.noise;
import static com.huwng.alterna.worldgen.sea.SeaNoise.smooth;
import static com.huwng.alterna.worldgen.sea.SeaNoise.sq;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * The volcanic cavern the Ember Rift opens into. It follows the rift from end to end and swells into three
 * great chambers on the way, each with a volcano in it. Lakes and rivers of lava lie on its floor, lava
 * pours from the ceiling, and thick pillars carry the rock above.
 */
final class EmberDeep {
    /** Height of the lava, and of the dry floor around it. */
    static final int LAKE = -1118;
    private static final double FLOOR = -1114.5;
    /** Nothing of the cavern reaches higher, so that the floor of the grave above stays thick. */
    private static final double HIGHEST = -1003;

    private record Cone(double a, double b, double radius, double height, double crater, long seed) {}

    private record Fall(double x, double z, double radius, long seed) {}

    private final SeaFrame frame;
    private final long seed;
    private final double[] middle, half, ceiling;
    private final int reach;
    private final List<Cone> cones = new ArrayList<>();
    private final List<Fall> falls = new ArrayList<>();
    /** Along the crack, where the three chambers are. */
    final double[] chambers = new double[3];

    /** @param rift where the rift runs, for every block along the crack from -reach to reach */
    EmberDeep(SeaFrame frame, double[] rift, int reach, long seed, RandomGenerator random) {
        this.frame = frame;
        this.seed = seed ^ 0xE3BE;
        this.reach = reach;
        this.middle = new double[rift.length];
        this.half = new double[rift.length];
        this.ceiling = new double[rift.length];
        for (int k = 0; k < 3; k++) this.chambers[k] = (k - 1) * 232 + (random.nextDouble() - 0.5) * 50;
        for (int i = 0; i < rift.length; i++) {
            double sum = 0;
            int n = 0;
            for (int j = Math.max(0, i - 30); j <= Math.min(rift.length - 1, i + 30); j += 3, n++) sum += rift[j];
            this.middle[i] = sum / n;
            double a = i - reach, swell = 0;
            for (double c : this.chambers) swell = Math.max(swell, Math.exp(-sq((a - c) / 74)));
            double end = Math.sqrt(Math.max(0, 1 - sq(Math.max(0, Math.abs(a) - reach + 90) / 88)));
            this.half[i] = (34 + 50 * swell + 6 * noise(a, 1, this.seed, 60)) * end;
            this.ceiling[i] = Math.min(HIGHEST - 8, FLOOR + (58 + 50 * swell + 5 * noise(a, 2, this.seed, 50)) * (0.35 + 0.65 * end));
        }
        for (int k = 0; k < 3; k++) {
            double a = this.chambers[k] + (random.nextDouble() - 0.5) * 40, side = random.nextBoolean() ? 1 : -1;
            this.cones.add(new Cone(a, this.read(this.middle, a) + side * (24 + 12 * random.nextDouble()), 34 + 10 * random.nextDouble(),
                    42 + 14 * random.nextDouble(), 6 + 2.5 * random.nextDouble(), random.nextLong()));
        }
        for (int k = 0; k < 26; k++) {
            double a = (random.nextDouble() * 2 - 1) * (reach - 70), b = this.read(this.middle, a) + (random.nextDouble() * 2 - 1) * this.read(this.half, a) * 0.72;
            double high = 6 + 11 * random.nextDouble();
            this.cones.add(new Cone(a, b, high * (0.75 + 0.35 * random.nextDouble()), high, 1.5 + high * 0.07, random.nextLong()));
        }
        for (int k = 0; k < 70; k++) {
            double a = (random.nextDouble() * 2 - 1) * (reach - 60), side = random.nextBoolean() ? 1 : -1;
            double b = this.read(this.middle, a) + side * (17 + (this.read(this.half, a) * 0.86 - 17) * Math.sqrt(random.nextDouble()));
            boolean dry = false;
            for (Cone c : this.cones) dry |= Math.hypot(c.a - a, c.b - b) < c.radius + 4;
            if (!dry) this.falls.add(new Fall(frame.x(a, b), frame.z(a, b), 0.7 + 1.9 * Math.pow(random.nextDouble(), 3), random.nextLong()));
        }
    }

    private double read(double[] table, double a) {
        double f = clamp(a + this.reach, 0, this.reach * 2 - 0.001);
        int i = (int) f;
        return table[i] + (table[i + 1] - table[i]) * (f - i);
    }

    double middle(double a) {
        return this.read(this.middle, a);
    }

    double half(double a) {
        return this.read(this.half, a);
    }

    double ceiling(double a) {
        return this.read(this.ceiling, a);
    }

    /** Floor, ceiling and how far out (0 middle .. 1 wall); false outside. Without the small things on the floor. */
    boolean shape(double a, double b, double[] out) {
        if (Math.abs(a) >= this.reach) return false;
        double off = Math.abs(b - this.middle(a)), wide = this.half(a);
        if (wide < 4 || off > wide * 1.24) return false;
        double r = off / (wide * (1 + 0.15 * noise(a, b, this.seed + 1, 44) + 0.09 * noise(a, b, this.seed + 2, 17)));
        if (r >= 1) return false;
        double height = this.ceiling(a) - FLOOR, dome = Math.pow(1 - r * r, 0.42);
        double floor = FLOOR + 8.5 * noise(a, b, this.seed + 3, 46) + 2 * noise(a, b, this.seed + 4, 13)
                - 10 * (1 - smooth(0.05, 0.22, Math.abs(noise(a, b, this.seed + 5, 95))))
                + 0.42 * height * Math.pow(smooth(0.60, 1, r), 1.7);
        double ceiling = FLOOR + 0.42 * height + 0.58 * height * dome + (6 * noise(a, b, this.seed + 6, 28) + 3 * noise(a, b, this.seed + 7, 10)) * dome;
        out[0] = floor;
        out[1] = Math.min(HIGHEST, ceiling);
        out[2] = r;
        return out[1] > floor + 3;
    }

    /** Height the floor gains from columns of basalt standing side by side, where there are any. */
    private double columns(double a, double b, double r) {
        double amount = smooth(0.16, 0.34, noise(a, b, this.seed + 8, 50)) * smooth(0.25, 0.5, r);
        if (amount <= 0) return 0;
        // cells of a hexagonal grid
        double size = 3.6, v = b / (size * 0.866), u = a / size;
        int best = 0, bestV = 0;
        double near = 1e9;
        for (int gv = (int) Math.floor(v); gv <= Math.floor(v) + 1; gv++) {
            double shift = 0.5 * (gv & 1);
            int gu = (int) Math.round(u - shift);
            double d = sq((gu + shift - u) * size) + sq((gv - v) * size * 0.866);
            if (d < near) {
                near = d;
                best = gu;
                bestV = gv;
            }
        }
        return amount * (1 + 11 * Math.pow(at(best, 5, bestV, this.seed), 1.5));
    }

    void fill(SeaCaves.Box box) {
        double[] shape = new double[3];
        byte water = SeaCaves.water(SeaZone.EMBER_RIFT);
        for (int z = box.minZ; z < box.minZ + SeaCaves.Box.SIZE; z++) {
            for (int x = box.minX; x < box.minX + SeaCaves.Box.SIZE; x++) {
                double a = this.frame.a(x + 0.5, z + 0.5), b = this.frame.b(x + 0.5, z + 0.5);
                if (Math.abs(a) >= this.reach + 20) continue;
                int column = (z - box.minZ) * SeaCaves.Box.SIZE + x - box.minX;
                box.outside[column] = Math.min(box.outside[column],
                        Math.max(Math.abs(b - this.middle(a)) - this.half(a) * 1.24, Math.abs(a) - this.reach));
                if (!this.shape(a, b, shape)) continue;
                double floor = shape[0] + this.columns(a, b, shape[2]);
                byte top = 0;
                for (Cone c : this.cones) {
                    double d = Math.hypot(a - c.a, b - c.b);
                    if (d >= c.radius) continue;
                    double turn = 1 / Math.max(d, 0.01), gully = noise((a - c.a) * turn * 5, (b - c.b) * turn * 5, c.seed, 1.6);
                    double foot = Math.min(shape[0], LAKE + 6), rim = foot + c.height * (1 - Math.pow(c.crater / c.radius, 0.8));
                    double high = foot + c.height * (1 - Math.pow(d / c.radius, 0.8)) + 1.6 * gully * smooth(0, 6, c.radius - d);
                    if (d < c.crater) {
                        floor = Math.max(floor, rim - Math.min(3, c.crater * 0.8));
                        top = SeaCaves.LAVA;
                    } else if (high > floor) {
                        floor = high;
                        // lava runs down some of the gullies
                        if (c.height > 20 && gully < -0.36) top = SeaCaves.LAVA;
                        else if (d < c.crater + 1.6) top = SeaCaves.GLOW;
                    }
                }
                if (floor < LAKE + 0.5) {
                    floor = LAKE;
                    top = this.crust(a, b, LAKE - shape[0]);
                }
                int ground = (int) Math.floor(floor), to = Math.min((int) HIGHEST + 6, (int) Math.floor(shape[1]) + 5);
                for (int y = ground + 1; y <= to; y++) {
                    if (y > shape[1] - 6 || shape[2] > 0.92) {
                        double rough = 6 * noise(x, y, z, this.seed + 9, 17) + 2.4 * noise(x, y, z, this.seed + 10, 7);
                        if (y > shape[1] + rough * 0.9 || rough > (1 - shape[2]) * 70) continue;
                    }
                    box.open(x, y, z, water);
                }
                if (top != 0 && SeaCaves.isOpen(box.get(x, ground + 1, z))) {
                    box.solid(x, ground, z, top);
                    if (top == SeaCaves.LAVA) box.solid(x, ground - 1, z, top);
                }
            }
        }
    }

    /** What lies on a lake: open lava, or plates of rock that have cooled on it, more of them near the shore. */
    private byte crust(double a, double b, double depth) {
        double size = 6.5, near = 1e9, second = 1e9;
        int cu = (int) Math.floor(a / size), cv = (int) Math.floor(b / size), bestU = 0, bestV = 0;
        for (int gu = cu - 1; gu <= cu + 1; gu++) {
            for (int gv = cv - 1; gv <= cv + 1; gv++) {
                double d = Math.hypot((gu + at(gu, 1, gv, this.seed)) * size - a, (gv + at(gu, 2, gv, this.seed)) * size - b);
                if (d < near) {
                    second = near;
                    near = d;
                    bestU = gu;
                    bestV = gv;
                } else if (d < second) second = d;
            }
        }
        float h = at(bestU, 3, bestV, this.seed);
        if (second - near < 1.5 || h > 0.62 - 0.05 * depth) return SeaCaves.LAVA;
        return h < 0.16 ? SeaCaves.GLOW : SeaCaves.SLAG;
    }

    /** Lava pouring down from the ceiling. Runs last, once everything else stands. */
    void pour(SeaCaves.Box box) {
        double[] shape = new double[3];
        for (Fall f : this.falls) {
            int m = (int) Math.ceil(f.radius + 1.5), size = SeaCaves.Box.SIZE;
            if (f.x + m < box.minX || f.x - m > box.minX + size || f.z + m < box.minZ || f.z - m > box.minZ + size) continue;
            if (!this.shape(this.frame.a(f.x, f.z), this.frame.b(f.x, f.z), shape)) continue;
            int roof = (int) Math.min(HIGHEST + 6, shape[1] + 9);
            for (int z = Math.max(box.minZ, (int) Math.floor(f.z) - m); z <= Math.min(box.minZ + size - 1, (int) Math.floor(f.z) + m); z++) {
                for (int x = Math.max(box.minX, (int) Math.floor(f.x) - m); x <= Math.min(box.minX + size - 1, (int) Math.floor(f.x) + m); x++) {
                    double d = Math.hypot(x + 0.5 - f.x, z + 0.5 - f.z), wide = f.radius * (1 + 0.45 * noise(x, z, f.seed, 2.3));
                    if (d > wide + 1.3) continue;
                    // only where there is rock right above for it to come out of
                    int y = roof;
                    while (y > LAKE && !SeaCaves.isOpen(box.get(x, y, z))) y--;
                    if (y == roof) continue;
                    if (d <= wide) {
                        box.solid(x, y + 1, z, SeaCaves.FALL);
                        for (; y > LAKE && SeaCaves.isOpen(box.get(x, y, z)); y--) box.solid(x, y, z, SeaCaves.FALL);
                    } else {
                        while (y > LAKE && SeaCaves.isOpen(box.get(x, y, z))) y--;
                    }
                    if (y > LAKE - 1 && !SeaCaves.isOpen(box.get(x, y, z))) box.solid(x, y, z, SeaCaves.LAVA); // the pool at its foot
                }
            }
        }
    }
}
