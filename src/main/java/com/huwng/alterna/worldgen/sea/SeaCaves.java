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
 * Shape of the flooded caves under the sea floor: three great halls held up by stone pillars, a ring of
 * smaller rooms branching off them, the tunnels between, and the Ember Rift, a cleft in the floor of the lowest
 * hall that opens into the volcanic cavern at the very bottom ({@link EmberDeep}).
 * {@link #fill} works out one chunk of it; nothing here touches the world.
 */
final class SeaCaves {
    /** Lowest block, and the last one the caves can reach upwards. */
    static final int BOTTOM = -1152, TOP = -557;
    /** Below this everything inside the outline is filled with rock by the caves, above it by the crack. */
    static final int ROCK_TOP = -648;
    /** Solid ground everywhere below this. */
    static final int GROUND = -1136;
    /** The cleft of the Ember Rift is widest at the first height and closes at the second. */
    private static final int RIFT_WIDEST = -985, RIFT_TOP = -913;

    // What a block of the box is. 1..9 is open water of a zone (ordinal + 1).
    static final byte ROCK = 0, SHAFT = 21, PILLAR = 40, CRUST_PALE = 50, CRUST_WARM = 51, CRUST_DARK = 52, VENT = 53,
            LAVA = 54, FALL = 55, GLOW = 56, SLAG = 57, BONE_X = 60, BONE_Y = 61, BONE_Z = 62;

    /** Water of the ways between the halls. */
    private static final byte TUNNEL = water(SeaZone.FLOODED_TUNNELS);

    static boolean isOpen(byte code) {
        return code > 0 && code < PILLAR;
    }

    static byte water(SeaZone zone) {
        return (byte) (zone.ordinal() + 1);
    }

    record Hall(double a, double b, double floorY, double ceilingY, double halfA, double halfB, SeaZone zone, boolean main, long seed) {}

    private record Pillar(double x, double z, double radius, double low, double high, double leanX, double leanZ, boolean broken, long seed) {}

    record Spire(double x, double z, int floorY, double height, double radius, long seed, boolean active) {}

    /** One ball of a tunnel. */
    private record Bead(double x, double y, double z, double radius, byte code, long seed) {}

    final SeaFrame frame;
    final long seed;
    final List<Hall> halls = new ArrayList<>();
    private final List<Pillar> pillars = new ArrayList<>();
    private final List<Bead> beads = new ArrayList<>();
    final List<Spire> spires = new ArrayList<>();
    /** Where the Abyss Lilies stand: x, height of the floor, z. */
    final List<double[]> lilies = new ArrayList<>();
    private final double[] rift = new double[RIFT_HALF * 2 + 1];
    private static final int RIFT_HALF = 410;
    final Leviathan leviathan;
    final EmberDeep deep;
    private final int flip;

    SeaCaves(SeaFloor floor, RandomGenerator random) {
        this.frame = floor.frame;
        this.seed = floor.seed;
        this.flip = floor.flip;
        SeaFloor.Basin toGrotto = floor.basins[0], toGrave = floor.basins[1], toFields = floor.basins[2];
        int f = this.flip;

        Hall grotto = new Hall(toGrotto.a() - 60 * f, clamp(toGrotto.b(), -60, 60), -738, -657, 158, 92, SeaZone.JADE_GROTTO, true, this.seed ^ 0xA11);
        Hall grave = new Hall(toGrave.a() - 22 * f, clamp(toGrave.b(), -60, 60) + 8, -957, -840, 178, 108, SeaZone.LEVIATHAN_GRAVE, true, this.seed ^ 0xB22);
        Hall fields = new Hall(toFields.a() + 27 * f, clamp(toFields.b(), -60, 60) + 12, -872, -752, 170, 104, SeaZone.SMOKER_FIELDS, true, this.seed ^ 0xC33);
        this.halls.add(grotto);
        this.halls.add(fields);
        this.halls.add(grave);

        // smaller rooms: along, across, floor, ceiling, half sizes, which hall they hang on
        double[][] rooms = {
                {-162, 30, -764, -722, 48, 38, 0}, {-30, 168, -757, -712, 62, 44, 0}, {85, -150, -784, -738, 58, 46, 0}, {180, 100, -800, -754, 54, 48, 0},
                {198, 30, -905, -852, 60, 50, 1}, {98, -170, -893, -842, 66, 44, 1}, {-82, 165, -880, -832, 58, 46, 1}, {-162, -60, -850, -806, 46, 42, 1}, {128, 140, -838, -798, 52, 40, 1},
                {-235, 20, -950, -896, 72, 56, 2}, {-105, 178, -944, -894, 62, 44, 2}, {105, 172, -960, -908, 58, 44, 2}, {25, -180, -948, -900, 64, 46, 2}, {-175, -150, -915, -868, 56, 42, 2}, {-315, -70, -900, -856, 54, 44, 2}};
        Hall[] small = new Hall[rooms.length];
        for (int i = 0; i < rooms.length; i++) {
            double[] r = rooms[i];
            Hall parent = this.halls.get((int) r[6]);
            double grow = 0.9 + random.nextDouble() * 0.25;
            small[i] = new Hall(parent.a + r[0] * f + (random.nextDouble() - 0.5) * 24, parent.b + r[1] + (random.nextDouble() - 0.5) * 24,
                    r[2], r[3] + random.nextDouble() * 5, r[4] * grow, r[5] * grow, parent.zone, false, this.seed ^ (0xD00 + i * 7L));
        }

        // the ways down
        this.shaft(toGrotto, new double[][]{{0, 0, -606, 32}, {-5 * f, 0, -632, 27}, {-14 * f, -4, -662, 25}, {-20 * f, -6, -690, 24}}, SeaZone.JADE_GROTTO, -640, 1);
        this.shaft(toFields, new double[][]{{0, 0, -606, 31}, {7 * f, 14, -652, 23}, {-9 * f, 4, -700, 21}, {9 * f, 8, -745, 25}, {11 * f, 8, -778, 26}}, SeaZone.SMOKER_FIELDS, -695, 2);
        this.shaft(toGrave, new double[][]{{0, 0, -606, 28}, {10 * f, 12, -660, 20}, {-14 * f, 22, -715, 18}, {2 * f, 4, -770, 19}, {-12 * f, 6, -825, 24}, {-12 * f, 6, -862, 26}}, SeaZone.LEVIATHAN_GRAVE, -705, 3);
        // glowing holes in the cliffs of the basins, which come out in the shaft or the hall below
        for (int k = 0; k < 3; k++) {
            SeaFloor.Basin basin = floor.basins[k];
            SeaZone zone = k == 0 ? SeaZone.JADE_GROTTO : k == 1 ? SeaZone.LEVIATHAN_GRAVE : SeaZone.SMOKER_FIELDS;
            for (int i = 0; i < 5; i++) {
                double turn = basin.angle() + Math.PI * 2 * i / 5 + (random.nextDouble() - 0.5) * 0.5, swing = turn + (random.nextBoolean() ? 0.7 : -0.7);
                double[][] way = new double[5][];
                double[] reach = {44, 62, 84, 70, k == 0 ? 34 : 14}, deep = {-621, -622, -632, -656, k == 0 ? -694 : -686}, wide = {6.2, 5.6, 5.2, 5.4, 6.5};
                for (int p = 0; p < 5; p++) {
                    double t = p < 2 ? turn : turn + (swing - turn) * (p - 1) / 3.0;
                    way[p] = new double[]{basin.a() + Math.cos(t) * reach[p], basin.b() + Math.sin(t) * reach[p], deep[p], wide[p]};
                }
                this.tunnel(way, SHAFT, zone == SeaZone.JADE_GROTTO ? water(zone) : TUNNEL, 0.5, this.seed ^ (0x800 + k * 16L + i));
            }
        }

        // every small room to its hall
        for (int i = 0; i < small.length; i++) {
            Hall p = small[i], h = this.halls.get((int) rooms[i][6]);
            double da = h.a - p.a, db = h.b - p.b, endA = p.a + da * 0.62, endB = p.b + db * 0.62;
            this.tunnel(new double[][]{{p.a, p.b, p.floorY + 16, 13},
                    {(p.a + endA) / 2 + (i % 2 == 0 ? -20 : 22), (p.b + endB) / 2 + (i % 3 == 0 ? 16 : -14), (p.floorY + h.floorY) / 2 + 14, 10.5},
                    {endA, endB, h.floorY + 22, 13},
                    {endA + (h.a - endA) * 0.4, endB + (h.b - endB) * 0.4, h.floorY + 24, 11}}, TUNNEL, TUNNEL, 1, this.seed ^ (0x500 + i * 3L));
        }
        // and from hall to hall
        this.link(small[2], new double[][]{{42 * f, 50, 11}, {7 * f, 20, 11}}, small[13], 1);
        this.link(small[3], new double[][]{{4 * f, 35, 11}}, small[10], 2);
        this.link(small[7], new double[][]{{-19 * f, 15, 12}}, grave, 3);
        this.link(small[6], new double[][]{{-24 * f, 5, 11}}, small[11], 4);
        this.link(small[0], new double[][]{{-8 * f, -20, 10}, {7 * f, -35, 11}}, small[14], 5);
        this.link(small[5], new double[][]{{-49 * f, -22, 10}, {-60 * f, -15, 10}}, small[12], 6);

        // Ember Rift
        for (int i = 0; i < this.rift.length; i++) {
            double a = i - RIFT_HALF, t = a * f;
            this.rift[i] = grave.b - 26 + 44 * Math.sin(t / 74.0) + 10 * Math.sin(t / 23.0)
                    + (t > 120 ? smooth(120, 300, t) * (fields.b - grave.b + 20) : 0);
        }
        this.deep = new EmberDeep(this.frame, this.rift, RIFT_HALF, this.seed, random);
        double[] cavern = new double[3];
        for (int gv = -2; gv <= 2; gv++) {
            for (int gu = -8; gu <= 8; gu++) {
                long s = this.seed ^ 0xCA7;
                double a = (gu + 0.5 * (gv & 1)) * 54 + (at(gu, 1, gv, s) - 0.5) * 34, off = gv * 38 + (at(gu, 2, gv, s) - 0.5) * 24;
                double b = this.deep.middle(a) + off;
                if (Math.abs(off) < 19 || !this.deep.shape(a, b, cavern) || cavern[2] > 0.8 || at(gu, 3, gv, s) < 0.12) continue;
                this.pillars.add(new Pillar(this.frame.x(a, b), this.frame.z(a, b), 6 + 9 * Math.pow(at(gu, 4, gv, s), 1.4), Math.max(EmberDeep.LAKE - 4, cavern[0]), cavern[1],
                        (at(gu, 6, gv, s) - 0.5) * 18, (at(gu, 7, gv, s) - 0.5) * 18, at(gu, 5, gv, s) < 0.16, s));
            }
        }
        for (int k = 0; k < 3; k++) {
            double a = fields.a + (k - 1) * 72, b = this.riftAt(a);
            this.tunnel(new double[][]{{a, b, -942, 9}, {a + 6, b + 4, -905, 7}, {a - 4, b + 2, -868, 9}}, TUNNEL, TUNNEL, 1, this.seed ^ (0x700 + k));
        }
        for (int k = -1; k <= 1; k += 2) {
            double a = grave.a + k * 120, b = this.riftAt(a);
            this.tunnel(new double[][]{{a, b, -944, 8}, {a + 3, b + 6, -925, 8}}, TUNNEL, TUNNEL, 1, this.seed ^ (0x710 + k));
        }

        // pillars
        List<double[]> keep = new ArrayList<>();
        keep.add(new double[]{toGrotto.a() - 14 * f, toGrotto.b(), 33});
        this.addPillars(grotto, 41, 6.5, 13.5, keep, 0.12);
        keep.clear();
        keep.add(new double[]{toFields.a() + 11 * f, toFields.b() + 8, 32});
        double[][] towers = {{-70, -26, 70, 11.5}, {62, 10, 60, 10.5}, {10, -64, 44, 8}, {-20, 46, 50, 8.5}, {108, -42, 42, 7.5}, {-118, 14, 38, 7},
                {-34, -72, 34, 6.5}, {70, 62, 40, 7}, {-84, 52, 32, 6}, {128, 18, 34, 6.5}, {-128, -38, 28, 5.5}, {28, -22, 30, 5.5}};
        for (double[] t : towers) keep.add(new double[]{fields.a + t[0], fields.b + t[1], t[3] * 2.4 + 12});
        this.addPillars(fields, 50, 8, 16, keep, 0.10);
        this.leviathan = new Leviathan(this.frame, grave.a + 66 * f, grave.b - 2, (int) grave.floorY + 4, f, this.seed ^ 0x3B);
        keep.clear();
        keep.add(new double[]{toGrave.a() - 12 * f, toGrave.b() + 6, 30});
        this.leviathan.keepClear(keep);
        this.addPillars(grave, 50, 9, 19, keep, 0.10);
        for (Hall h : small) this.addPillars(h, 36, 4.5, 9, List.of(), 0.2);
        this.halls.addAll(List.of(small));

        // lilies stand about the grave, clear of the bones and the pillars
        for (Hall h : this.halls) {
            if (h.zone != SeaZone.LEVIATHAN_GRAVE) continue;
            for (double a = -h.halfA; a < h.halfA; a += 23) {
                for (double b = -h.halfB; b < h.halfB; b += 23) {
                    double at = h.a + a + random.nextDouble() * 18, across = h.b + b + random.nextDouble() * 18;
                    boolean wanted = random.nextDouble() < 0.7;
                    if (!wanted || !shape(h, at, across, cavern) || cavern[2] > 0.78) continue;
                    double x = this.frame.x(at, across), z = this.frame.z(at, across);
                    boolean clear = true;
                    if (h.main) for (double[] k : keep) clear &= Math.hypot(at - k[0], across - k[1]) > k[2] * 0.62;
                    for (Pillar p : this.pillars) clear &= Math.hypot(p.x - x, p.z - z) > p.radius * 1.9 + 3 || p.high < h.floorY;
                    if (clear) this.lilies.add(new double[]{x, cavern[0], z});
                }
            }
        }

        // chimneys
        for (double[] t : towers) {
            this.addSpire(fields, fields.a + t[0], fields.b + t[1], t[2], t[3], true, random);
            int around = 8 + random.nextInt(6);
            for (int k = 0; k < around; k++) {
                double turn = random.nextDouble() * Math.PI * 2, d = t[3] * (1.2 + 1.7 * random.nextDouble()), high = t[2] * (0.14 + 0.38 * random.nextDouble());
                this.addSpire(fields, fields.a + t[0] + Math.cos(turn) * d, fields.b + t[1] + Math.sin(turn) * d, high, 1.8 + high * 0.09, high > 6, random);
            }
        }
        for (Hall h : small) {
            if (h.zone != SeaZone.SMOKER_FIELDS) continue;
            for (int k = 0; k < 7; k++) {
                double turn = random.nextDouble() * Math.PI * 2, d = 0.1 + 0.5 * random.nextDouble(), high = 10 + 18 * random.nextDouble();
                this.addSpire(h, h.a + Math.cos(turn) * d * h.halfA, h.b + Math.sin(turn) * d * h.halfB, high, 2.4 + high * 0.09, k < 5, random);
            }
        }
        // and small mouths all over the floor between them
        for (Hall h : this.halls) {
            if (h.zone != SeaZone.SMOKER_FIELDS) continue;
            double step = h.main ? 15 : 13;
            for (double a = -h.halfA; a <= h.halfA; a += step) {
                for (double b = -h.halfB; b <= h.halfB; b += step) {
                    double high = 3.5 + 8 * Math.pow(random.nextDouble(), 1.6);
                    if (random.nextDouble() < 0.62) {
                        this.addSpire(h, h.a + a + random.nextDouble() * step, h.b + b + random.nextDouble() * step, high, 1.7 + high * 0.13, true, random);
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ building blocks of the layout

    net.minecraft.core.BlockPos riftPlace() {
        double a = this.deep.chambers[1], b = this.deep.middle(a);
        return net.minecraft.core.BlockPos.containing(this.frame.x(a, b), EmberDeep.LAKE + 62, this.frame.z(a, b));
    }

    private double riftAt(double a) {
        double f = clamp(a + RIFT_HALF, 0, RIFT_HALF * 2 - 0.001);
        int i = (int) f;
        return this.rift[i] + (this.rift[i + 1] - this.rift[i]) * (f - i);
    }

    /** Points are relative to the basin; the last blocks above {@code zoneY} stay plain rock. */
    private void shaft(SeaFloor.Basin basin, double[][] points, SeaZone zone, double zoneY, int salt) {
        double[][] way = new double[points.length][];
        for (int i = 0; i < points.length; i++) way[i] = new double[]{basin.a() + points[i][0], basin.b() + points[i][1], points[i][2], points[i][3]};
        int from = this.beads.size();
        this.tunnel(way, SHAFT, SHAFT, 1, this.seed ^ salt);
        for (int i = from; i < this.beads.size(); i++) {
            Bead b = this.beads.get(i);
            if (b.y < zoneY) this.beads.set(i, new Bead(b.x, b.y, b.z, b.radius, water(zone), b.seed));
        }
    }

    /** A tunnel between two rooms that wanders off the straight line by {along, across, radius} on the way. */
    private void link(Hall from, double[][] middle, Hall to, int salt) {
        double[][] way = new double[middle.length + 2][];
        way[0] = new double[]{from.a, from.b, from.floorY + 17, 12};
        for (int i = 0; i < middle.length; i++) {
            double t = (i + 1.0) / (middle.length + 1);
            way[i + 1] = new double[]{from.a + (to.a - from.a) * t + middle[i][0], from.b + (to.b - from.b) * t + middle[i][1],
                    from.floorY + (to.floorY - from.floorY) * t + 16, middle[i][2]};
        }
        way[middle.length + 1] = new double[]{to.a, to.b, to.floorY + 18, 13};
        this.tunnel(way, TUNNEL, TUNNEL, 1, this.seed ^ (0x600 + salt));
    }

    /** A chain of balls along a smooth curve through the points {along, across, height, radius}. */
    private void tunnel(double[][] p, byte first, byte second, double change, long salt) {
        for (int i = 0; i + 1 < p.length; i++) {
            double[] p0 = p[Math.max(0, i - 1)], p1 = p[i], p2 = p[i + 1], p3 = p[Math.min(p.length - 1, i + 2)];
            double length = Math.sqrt(sq(p1[0] - p2[0]) + sq(p1[1] - p2[1]) + sq(p1[2] - p2[2]));
            int n = Math.max(2, (int) (length / 2.5));
            for (int q = 0; q < n || q == n && i + 2 == p.length; q++) {
                double t = q / (double) n;
                double[] v = new double[4];
                for (int k = 0; k < 4; k++) {
                    v[k] = 0.5 * (2 * p1[k] + (p2[k] - p0[k]) * t + (2 * p0[k] - 5 * p1[k] + 4 * p2[k] - p3[k]) * t * t
                            + (3 * p1[k] - p0[k] - 3 * p2[k] + p3[k]) * t * t * t);
                }
                this.beads.add(new Bead(this.frame.x(v[0], v[1]), v[2], this.frame.z(v[0], v[1]), v[3],
                        (i + t) / (p.length - 1) < change ? first : second, salt));
            }
        }
    }

    private void addPillars(Hall h, double spacing, double thin, double thick, List<double[]> keepClear, double brokenShare) {
        double[] shape = new double[3];
        long s = h.seed ^ 0x91;
        for (int gz = -9; gz <= 9; gz++) {
            for (int gx = -9; gx <= 9; gx++) {
                double a = h.a + (gx + 0.5 * (gz & 1)) * spacing + (at(gx, 1, gz, s) - 0.5) * spacing * 0.62;
                double b = h.b + gz * spacing * 0.86 + (at(gx, 2, gz, s) - 0.5) * spacing * 0.62;
                if (!shape(h, a, b, shape) || shape[2] > 0.86 || at(gx, 3, gz, s) < 0.1) continue;
                boolean blocked = false;
                for (double[] k : keepClear) if (Math.hypot(a - k[0], b - k[1]) < k[2]) blocked = true;
                if (blocked) continue;
                double radius = thin + (thick - thin) * Math.pow(at(gx, 4, gz, s), 1.6);
                this.pillars.add(new Pillar(this.frame.x(a, b), this.frame.z(a, b), radius, shape[0], shape[1],
                        (at(gx, 6, gz, s) - 0.5) * 14, (at(gx, 7, gz, s) - 0.5) * 14, at(gx, 5, gz, s) < brokenShare, h.seed));
            }
        }
    }

    private void addSpire(Hall h, double a, double b, double height, double radius, boolean active, RandomGenerator random) {
        double[] shape = new double[3];
        if (!shape(h, a, b, shape)) return;
        this.spires.add(new Spire(this.frame.x(a, b), this.frame.z(a, b), (int) Math.floor(shape[0]) - 2,
                Math.min(height, shape[1] - shape[0] - 12), radius, random.nextLong(), active));
    }

    /** Floor, ceiling and how far out (0 middle .. 1 wall) of a hall at a place; false outside. */
    private static boolean shape(Hall h, double a, double b, double[] out) {
        double reach = Math.pow(Math.pow(Math.abs((a - h.a) / h.halfA), 2.4) + Math.pow(Math.abs((b - h.b) / h.halfB), 2.4), 1 / 2.4);
        if (reach > 1.45) return false;
        long s = h.seed;
        double r = reach / (1 + 0.17 * noise(a, b, s, 46) + 0.10 * noise(a, b, s + 1, 19));
        if (r >= 1) return false;
        double height = h.ceilingY - h.floorY, dome = Math.pow(1 - r * r, 0.42), amount = h.main ? 1 : 0.5;
        double waves = h.zone == SeaZone.JADE_GROTTO ? 6.5 : h.zone == SeaZone.SMOKER_FIELDS ? 3.5 : 4;
        double floor = h.floorY + amount * (waves * 1.2 * noise(a, b, s + 2, 44) + 1.8 * noise(a, b, s + 3, 13))
                + 0.34 * height * Math.pow(smooth(0.52, 1, r), 1.6);
        double ceiling = h.floorY + 0.34 * height + 0.66 * height * dome + amount * (7 * noise(a, b, s + 4, 30) + 3 * noise(a, b, s + 5, 11)) * dome;
        if (h.zone == SeaZone.JADE_GROTTO && h.main) floor -= 9 * (1 - smooth(0.03, 0.16, Math.abs(noise(a, b, s + 6, 95))));
        out[0] = floor;
        out[1] = ceiling;
        out[2] = r;
        return ceiling > floor + 3;
    }

    // ------------------------------------------------------------------ one chunk

    /** The blocks of one chunk and a margin around it. */
    static final class Box {
        static final int MARGIN = 5, SIZE = 16 + MARGIN * 2, HEIGHT = TOP - BOTTOM + 1;
        final byte[] code = new byte[SIZE * SIZE * HEIGHT];
        int minX, minZ;
        /** Lowest and highest open block, if any. */
        int low, high;
        /** Distance out of the plan of the caves, per column; below 0 is inside. */
        final double[] outside = new double[SIZE * SIZE];

        int index(int x, int y, int z) {
            return ((y - BOTTOM) * SIZE + z - this.minZ) * SIZE + x - this.minX;
        }

        byte get(int x, int y, int z) {
            return y < BOTTOM || y > TOP ? ROCK : this.code[this.index(x, y, z)];
        }

        /** Puts something solid; what lies outside of the box is left out. */
        void solid(int x, int y, int z, byte what) {
            if (y > BOTTOM && y <= TOP) this.code[this.index(x, y, z)] = what;
        }

        void open(int x, int y, int z, byte what) {
            this.code[this.index(x, y, z)] = what;
            if (y < this.low) this.low = y;
            if (y > this.high) this.high = y;
        }
    }

    private static final ThreadLocal<Box> BOX = ThreadLocal.withInitial(Box::new);

    /** Blocks of rock kept around the caves; the outermost ones are bedrock. */
    static final double SHELL = 12;

    /** Works out the chunk with this corner. The box is reused by the next call on the same thread. */
    Box fill(int chunkMinX, int chunkMinZ) {
        Box box = BOX.get();
        java.util.Arrays.fill(box.code, ROCK);
        java.util.Arrays.fill(box.outside, 1e9);
        int m = Box.MARGIN, x0 = chunkMinX - m, z0 = chunkMinZ - m, x1 = x0 + Box.SIZE - 1, z1 = z0 + Box.SIZE - 1;
        box.minX = x0;
        box.minZ = z0;
        box.low = Integer.MAX_VALUE;
        box.high = Integer.MIN_VALUE;
        double midA = this.frame.a(chunkMinX + 8, chunkMinZ + 8), midB = this.frame.b(chunkMinX + 8, chunkMinZ + 8);

        for (Hall h : this.halls) {
            if (Math.abs(midA - h.a) > h.halfA * 1.35 + 34 || Math.abs(midB - h.b) > h.halfB * 1.35 + 34) continue;
            this.hall(box, h);
        }
        for (Bead b : this.beads) {
            double reach = b.radius * 1.5 + SHELL + 2;
            if (b.x < x0 - reach || b.x > x1 + reach || b.z < z0 - reach || b.z > z1 + reach) continue;
            bead(box, b);
        }
        if (Math.abs(midA) < RIFT_HALF + 40) {
            if (Math.abs(midB - this.deep.middle(midA)) < this.deep.half(midA) * 1.24 + 60) this.deep.fill(box);
            if (Math.abs(midB - this.riftAt(midA)) < 50) this.carveRift(box);
        }
        if (box.high < box.low) return box;
        for (Pillar p : this.pillars) {
            double reach = p.radius * 2.8 + 9;
            if (p.x < x0 - reach || p.x > x1 + reach || p.z < z0 - reach || p.z > z1 + reach) continue;
            pillar(box, p);
        }
        for (Spire s : this.spires) {
            double reach = s.radius * 2.2 + 7;
            if (s.x < x0 - reach || s.x > x1 + reach || s.z < z0 - reach || s.z > z1 + reach) continue;
            spire(box, s);
        }
        this.leviathan.fill(box);
        if (box.low < -1000) this.deep.pour(box);
        return box;
    }

    private void hall(Box box, Hall h) {
        double[] shape = new double[3];
        byte water = water(h.zone);
        for (int z = box.minZ; z < box.minZ + Box.SIZE; z++) {
            for (int x = box.minX; x < box.minX + Box.SIZE; x++) {
                double a = this.frame.a(x + 0.5, z + 0.5), b = this.frame.b(x + 0.5, z + 0.5);
                double reach = Math.pow(Math.pow(Math.abs((a - h.a) / h.halfA), 2.4) + Math.pow(Math.abs((b - h.b) / h.halfB), 2.4), 1 / 2.4);
                int column = (z - box.minZ) * Box.SIZE + x - box.minX;
                box.outside[column] = Math.min(box.outside[column], (reach / 1.2 - 1) * Math.min(h.halfA, h.halfB));
                if (!shape(h, a, b, shape)) continue;
                int from = Math.max(BOTTOM + 1, (int) Math.floor(shape[0]) + 1), to = Math.min(TOP, (int) Math.floor(shape[1]) + 5);
                for (int y = from; y <= to; y++) {
                    if (y > shape[1] - 6 || shape[2] > 0.9) {
                        double rough = 6 * noise(x, y, z, h.seed + 8, 17) + 2.4 * noise(x, y, z, h.seed + 9, 7);
                        if (y > shape[1] + rough * 0.9 || rough > (1 - shape[2]) * 70) continue;
                    }
                    box.open(x, y, z, water);
                }
            }
        }
    }

    private static void bead(Box box, Bead b) {
        double reach = b.radius * 1.5;
        int m = (int) Math.ceil(reach);
        int bx = (int) Math.floor(b.x), by = (int) Math.floor(b.y), bz = (int) Math.floor(b.z);
        for (int z = box.minZ; z < box.minZ + Box.SIZE; z++) {
            for (int x = box.minX; x < box.minX + Box.SIZE; x++) {
                double flat = sq(x + 0.5 - b.x) + sq(z + 0.5 - b.z);
                int column = (z - box.minZ) * Box.SIZE + x - box.minX;
                double out = Math.sqrt(flat) - reach;
                if (out < box.outside[column]) box.outside[column] = out;
                if (out > 0 || Math.abs(x - bx) > m || Math.abs(z - bz) > m) continue;
                for (int y = Math.max(BOTTOM + 1, by - m); y <= Math.min(TOP, by + m); y++) {
                    byte now = box.code[box.index(x, y, z)];
                    if (now != ROCK && (now != SHAFT || b.code == SHAFT)) continue;
                    double d = Math.sqrt(flat + sq(y + 0.5 - b.y));
                    if (d > reach) continue;
                    if (d > b.radius * 0.5 && d >= b.radius * (1 + 0.34 * noise(x, y, z, b.seed, 18) + 0.16 * noise(x, y, z, b.seed + 1, 7))) continue;
                    box.open(x, y, z, b.code);
                }
            }
        }
    }

    private void carveRift(Box box) {
        byte water = water(SeaZone.EMBER_RIFT);
        for (int z = box.minZ; z < box.minZ + Box.SIZE; z++) {
            for (int x = box.minX; x < box.minX + Box.SIZE; x++) {
                double a = this.frame.a(x + 0.5, z + 0.5);
                if (Math.abs(a) > RIFT_HALF) continue;
                double off = this.frame.b(x + 0.5, z + 0.5) - this.riftAt(a), end = Math.min(1, (RIFT_HALF - Math.abs(a)) / 40);
                int column = (z - box.minZ) * Box.SIZE + x - box.minX;
                box.outside[column] = Math.min(box.outside[column], Math.abs(off) - 15);
                if (Math.abs(off) > 20) continue;
                double wide = (8.5 + 3 * noise(a, 2, this.seed ^ 0x77, 40)) * (0.3 + 0.7 * end);
                // further down the walls lean together again in places, and leave bridges between them
                double gap = 0.30 + 0.75 * smooth(-0.30, 0.10, noise(a, 4, this.seed ^ 0x7A, 52));
                for (int y = (int) this.deep.ceiling(a) - 10; y < RIFT_TOP; y++) {
                    double t = (y - RIFT_WIDEST) / (double) (RIFT_TOP - RIFT_WIDEST);
                    if (t > 0.35 + 0.65 * end) break;
                    double half = t > 0 ? wide * (1.05 - 0.9 * t * t) : wide * 1.05 * (1 + (gap - 1) * smooth(0, 16, RIFT_WIDEST - y));
                    if (Math.abs(off - 6 * noise(a, y, this.seed ^ 0x78, 20)) + 1.6 * Math.min(1, half / 5) * noise(x, y, z, this.seed ^ 0x79, 6) >= half) continue;
                    byte now = box.code[box.index(x, y, z)];
                    if (now == ROCK || isOpen(now) && y < -955) box.open(x, y, z, water);
                }
            }
        }
    }

    private static void pillar(Box box, Pillar p) {
        double middle = (p.low + p.high) / 2, half = (p.high - p.low) / 2 + 4, reach = p.radius * 2.8 + 9;
        int from = Math.max(BOTTOM + 1, (int) p.low - 3), to = Math.min(TOP, (int) p.high + 8);
        for (int z = box.minZ; z < box.minZ + Box.SIZE; z++) {
            for (int x = box.minX; x < box.minX + Box.SIZE; x++) {
                double dx = x + 0.5 - p.x, dz = z + 0.5 - p.z;
                if (dx * dx + dz * dz > reach * reach) continue;
                double wave = 3 * noise(x, z, p.seed + 22, 22);
                for (int y = from; y <= to; y++) {
                    int i = box.index(x, y, z);
                    if (!isOpen(box.code[i])) continue;
                    double t = (y - middle) / half, far = Math.abs(t);
                    double d = Math.hypot(dx - p.leanX * t * 0.5, dz - p.leanZ * t * 0.5);
                    double r = p.radius * (0.84 + 1.02 * Math.pow(far, 4.2) + 0.18 * far);
                    if (p.broken) {
                        if (far < 0.16) continue;
                        r *= smooth(0.10, 0.58, far);
                    }
                    if (d > r + p.radius * 0.3 + 3.5) continue;
                    if (d > r - p.radius * 0.3 - 3.5) {
                        r += p.radius * 0.30 * noise(x, y, z, p.seed + 20, 15) + 1.5 * noise(x, y, z, p.seed + 21, 5.5) + 0.7 * Math.sin(y * 0.55 + wave);
                        if (d >= r) continue;
                    }
                    box.code[i] = PILLAR;
                }
            }
        }
    }

    private static boolean insideSpire(Spire s, int x, int y, int z) {
        double t = (y - s.floorY) / s.height;
        if (t < 0 || t > 1) return false;
        double dx = x + 0.5 - s.x, dz = z + 0.5 - s.z;
        double r = s.radius * (1.55 * Math.exp(-t * 7) + Math.pow(1 - t, 0.62) * 0.95);
        double d0 = Math.hypot(dx, dz);
        if (d0 > r * 1.6 + 4) return false;
        double turn = d0 < 0.01 ? 0 : 1 / d0;
        r *= 1 + 0.34 * noise(dx * turn * 6.6, y * 0.42, dz * turn * 6.6, s.seed, 3) + 0.22 * noise(x, y * 0.6, z, s.seed + 1, 6);
        r += 0.9 * noise(0, y, s.seed + 2, 3.3);
        return Math.hypot(dx - 3 * noise(y, 5, s.seed + 3, 26), dz - 3 * noise(y, 90, s.seed + 3, 26)) < r;
    }

    private static void spire(Box box, Spire s) {
        double reach = s.radius * 2.2 + 7;
        int from = Math.max(BOTTOM + 1, s.floorY), to = Math.min(TOP, s.floorY + (int) s.height + 1);
        for (int z = box.minZ; z < box.minZ + Box.SIZE; z++) {
            for (int x = box.minX; x < box.minX + Box.SIZE; x++) {
                if (sq(x + 0.5 - s.x) + sq(z + 0.5 - s.z) > reach * reach) continue;
                for (int y = from; y <= to; y++) {
                    int i = box.index(x, y, z);
                    if (!isOpen(box.code[i]) || !insideSpire(s, x, y, z)) continue;
                    double kind = noise(x, y, z, s.seed + 4, 9) + 0.5 * (y - s.floorY) / s.height + 0.25 * (at(x, y, z, s.seed) - 0.5);
                    box.code[i] = kind > 0.18 ? CRUST_PALE : kind > -0.02 ? CRUST_WARM : CRUST_DARK;
                }
            }
        }
        if (!s.active) return;
        int[] v = ventOf(s);
        if (v != null && v[0] >= box.minX && v[0] < box.minX + Box.SIZE && v[2] >= box.minZ && v[2] < box.minZ + Box.SIZE && v[1] > BOTTOM && v[1] < TOP
                && box.get(v[0], v[1] + 1, v[2]) > 0 && isOpen(box.get(v[0], v[1] + 1, v[2]))) {
            box.code[box.index(v[0], v[1], v[2])] = VENT;
        }
    }

    /** Where the smoke of a chimney comes out. */
    private static int[] ventOf(Spire s) {
        for (int y = s.floorY + (int) s.height; y > s.floorY + 2; y--) {
            int x = (int) Math.floor(s.x + 3 * noise(y, 5, s.seed + 3, 26)), z = (int) Math.floor(s.z + 3 * noise(y, 90, s.seed + 3, 26));
            if (insideSpire(s, x, y, z)) return new int[]{x, y, z};
        }
        return null;
    }

    /** The zone whose hall is closest: what the rock and the biome follow where there is no open water. */
    SeaZone zoneNear(int x, int y, int z) {
        double a = this.frame.a(x + 0.5, z + 0.5), b = this.frame.b(x + 0.5, z + 0.5);
        if (y < -975) return SeaZone.EMBER_RIFT;
        if (y < -958 && Math.abs(a) < RIFT_HALF && Math.abs(b - this.riftAt(a)) < 24) return SeaZone.EMBER_RIFT;
        double best = Double.MAX_VALUE;
        SeaZone zone = SeaZone.JADE_GROTTO;
        for (Hall h : this.halls) {
            double d = sq((a - h.a) / (h.halfA + 12)) + sq((b - h.b) / (h.halfB + 12)) + sq((y - (h.floorY + h.ceilingY) / 2) / ((h.ceilingY - h.floorY) / 2 + 12));
            if (d < best) {
                best = d;
                zone = h.zone;
            }
        }
        return zone;
    }
}
