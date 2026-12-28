package com.huwng.alterna.worldgen.sea;

import static com.huwng.alterna.worldgen.sea.SeaNoise.clamp;
import static com.huwng.alterna.worldgen.sea.SeaNoise.fbm;
import static com.huwng.alterna.worldgen.sea.SeaNoise.noise;
import static com.huwng.alterna.worldgen.sea.SeaNoise.smooth;
import static com.huwng.alterna.worldgen.sea.SeaNoise.sq;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Shape of the open sea floor: a valley winds from one end of the crack to the other, terraces climb from
 * it to broad shelves along the walls, stone towers rise out of it, and where the valley has caved in the
 * way down to the caves is open. A pure function of the crack's seed and (x, z).
 */
final class SeaFloor {
    /** Half length of the tables below, in blocks along the crack. */
    static final int HALF = 650;
    static final double PLAIN_Y = -604, SHELF_RISE = 104;
    /** Radius and depth of the caved-in basins around the ways down. */
    static final double BASIN = 60, BASIN_DROP = 24;

    /** Where the wide noise puts the kelp (about half of the floor) and, on the shelves, the Canopra trees. */
    private static final double KELP = 0.02, CANOPRA = -0.08;

    interface Walls {
        /** Whether the open crack covers this block. */
        boolean inside(int x, int y, int z);
    }

    record Tower(double a, double b, double radius, double topY) {}

    record Arch(double a, double b, double halfSpan, double height, double width, double turn) {}

    /** A caved-in spot with a shaft in its middle. */
    record Basin(double a, double b, double angle) {}

    final SeaFrame frame;
    final long seed;
    private final Walls walls;
    private final double[] high = new double[HALF * 2 + 1], low = new double[HALF * 2 + 1], valley = new double[HALF * 2 + 1];
    final Tower[] towers;
    final Arch[] arches;
    /** To the grotto, the grave and the smoker fields, in this order. */
    final Basin[] basins;
    /** Which end of the crack the grotto is at. */
    final int flip;

    SeaFloor(SeaFrame frame, long seed, Walls walls, RandomGenerator random) {
        this.frame = frame;
        this.seed = seed;
        this.walls = walls;
        double[] rawHigh = new double[HALF * 2 + 1], rawLow = new double[HALF * 2 + 1];
        for (int i = 0; i <= HALF * 2; i += 2) {
            double a = i - HALF;
            for (int side = -1; side <= 1; side += 2) {
                int reach = 0;
                for (int step = 16; step >= 1; step /= 2) {
                    while (reach < 400 && this.open(walls, a, side * (reach + step))) reach += step;
                }
                if (side > 0) rawHigh[i] = reach;
                else rawLow[i] = -reach;
            }
            if (i > 0) {
                rawHigh[i - 1] = (rawHigh[i] + rawHigh[i - 2]) / 2;
                rawLow[i - 1] = (rawLow[i] + rawLow[i - 2]) / 2;
            }
        }
        blur(rawHigh, this.high, 18);
        blur(rawLow, this.low, 18);

        double phase = random.nextDouble() * Math.PI * 2;
        double[] raw = new double[HALF * 2 + 1];
        for (int i = 0; i <= HALF * 2; i++) {
            double a = i - HALF, middle = (this.high[i] + this.low[i]) / 2, half = (this.high[i] - this.low[i]) / 2;
            raw[i] = middle + half * (0.52 * Math.sin(a / 430 * Math.PI * 1.6 + phase) + 0.16 * noise(a, 7, seed ^ 11, 70));
        }
        blur(raw, this.valley, 24);

        this.flip = random.nextBoolean() ? 1 : -1;
        double[] at = {-235, -60, 205};
        this.basins = new Basin[3];
        for (int k = 0; k < 3; k++) {
            double bestA = at[k] * this.flip, bestRoom = -1;
            for (int d = -30; d <= 30; d += 10) {
                double a = at[k] * this.flip + d, room = this.width(a) - Math.abs(d) * 0.4;
                if (room > bestRoom) {
                    bestRoom = room;
                    bestA = a;
                }
            }
            double middle = (this.wall(bestA, 1) + this.wall(bestA, -1)) / 2;
            this.basins[k] = new Basin(bestA, (this.valleyAt(bestA) + middle) / 2, random.nextDouble() * Math.PI * 2);
        }

        List<Tower> towerList = new ArrayList<>();
        for (int tries = 0; tries < 300 && towerList.size() < 4; tries++) {
            double a = -430 + 860 * random.nextDouble();
            double up = this.wall(a, 1) - this.valleyAt(a), down = this.valleyAt(a) - this.wall(a, -1);
            double room = Math.max(up, down), radius = 20 + random.nextDouble() * 16;
            double b = this.valleyAt(a) + (up > down ? 1 : -1) * room * (0.35 + 0.35 * random.nextDouble());
            boolean ok = room > 70;
            for (Tower t : towerList) if (Math.hypot(t.a - a, t.b - b) < 150) ok = false;
            for (Basin s : this.basins) if (Math.hypot(s.a - a, s.b - b) < radius * 2 + BASIN + 10) ok = false;
            if (ok) towerList.add(new Tower(a, b, radius, -425 + random.nextDouble() * 40));
        }
        this.towers = towerList.toArray(new Tower[0]);

        List<Arch> archList = new ArrayList<>();
        for (int tries = 0; tries < 60 && archList.size() < 5; tries++) {
            double a = -420 + 840 * random.nextDouble(), b = this.valleyAt(a);
            boolean ok = this.width(a) > 90;
            for (Arch o : archList) if (Math.abs(o.a - a) < 110) ok = false;
            for (Basin s : this.basins) if (Math.hypot(s.a - a, s.b - b) < BASIN + 45) ok = false;
            if (ok) archList.add(new Arch(a, b, 34 + random.nextDouble() * 16, 34 + random.nextDouble() * 22, 5 + random.nextDouble() * 3.5, (random.nextDouble() - 0.5) * 1.6));
        }
        this.arches = archList.toArray(new Arch[0]);
    }

    private boolean open(Walls walls, double a, double b) {
        return walls.inside((int) Math.floor(this.frame.x(a, b)), -580, (int) Math.floor(this.frame.z(a, b)));
    }

    private static void blur(double[] from, double[] to, int radius) {
        double[] sum = new double[from.length + 1];
        for (int i = 0; i < from.length; i++) sum[i + 1] = sum[i] + from[i];
        for (int i = 0; i < from.length; i++) {
            int lo = Math.max(0, i - radius), hi = Math.min(from.length - 1, i + radius);
            to[i] = (sum[hi + 1] - sum[lo]) / (hi - lo + 1);
        }
    }

    private static double read(double[] table, double a) {
        double f = clamp(a + HALF, 0, HALF * 2 - 0.001);
        int i = (int) f;
        return table[i] + (table[i + 1] - table[i]) * (f - i);
    }

    /** Where the crack wall stands (side 1 or -1). */
    double wall(double a, int side) {
        return read(side > 0 ? this.high : this.low, a);
    }

    double width(double a) {
        return this.wall(a, 1) - this.wall(a, -1);
    }

    double valleyAt(double a) {
        return read(this.valley, a);
    }

    /** One column of the sea floor. */
    static final class Column {
        /** Top solid block. */
        int floorY;
        SeaZone zone;
        /** 0 on the plain, 1 on top of the shelves. */
        double rise;
        /** Bare rock instead of sand: cliffs, towers, terrace fronts. */
        boolean rocky;
        /** Inside a caved-in basin. */
        boolean basin;
        /** Solid blocks of a stone arch over this column, if archTop > archBottom. */
        int archBottom, archTop;
    }

    Column column(int x, int z) {
        Column c = new Column();
        long s = this.seed;
        double a = this.frame.a(x + 0.5, z + 0.5), b = this.frame.b(x + 0.5, z + 0.5);
        double wa = a + 16 * noise(a, b, s ^ 21, 60) + 6 * noise(a, b, s ^ 22, 22);
        double wb = b + 16 * noise(a, b, s ^ 23, 60) + 6 * noise(a, b, s ^ 24, 22);

        double middle = this.valleyAt(wa);
        int side = wb > middle ? 1 : -1;
        double room = Math.max(12, side * (this.wall(wa, side) - middle));
        double out = clamp(Math.abs(wb - middle) / room, 0, 1.2);

        double plain = PLAIN_Y + 9 * fbm(a, b, s ^ 31, 95) + 2.2 * noise(a, b, s ^ 32, 14);
        double ripple = 1.1 * Math.sin((a * 0.55 + b * 0.83) / 3.4 + 3 * noise(a, b, s ^ 33, 30));

        double open = 0, basin = 1e9;
        for (Basin h : this.basins) {
            double d = Math.hypot(a - h.a, b - h.b);
            open = Math.max(open, 1 - smooth(74, 122, d));
            basin = Math.min(basin, d + 9 * noise(a, b, s ^ 34, 34) + 3 * noise(a, b, s ^ 35, 11));
        }
        double wide = smooth(40, 110, this.width(wa)); // at the two ends of the crack the walls close in
        double shelf = smooth(-0.10, 0.22, noise(a, 3, s ^ 41, 170) + 0.32 - (room < 55 ? 0.5 : 0)) * (1 - open) * wide;
        double climb = smooth(0.18, 0.80, out + 0.10 * fbm(a, b, s ^ 42, 50)) * shelf;
        double steps = climb * 4, step = Math.floor(steps);
        double rise = (step + smooth(0.42, 0.94, steps - step)) / 4;
        double floor = plain + rise * (SHELF_RISE + 14 * fbm(a, b, s ^ 43, 80)) + (rise > 0.05 ? 2.4 * noise(a, b, s ^ 44, 17) : 0);
        boolean front = steps - step > 0.45 && steps - step < 0.92 && climb > 0.02;

        // rubble leaning against the walls
        double toWall = Math.max(0, (1 - out) * room);
        double rubble = 26 * Math.pow(1 - smooth(0, 34, toWall + 8 * noise(a, b, s ^ 45, 25)), 1.6) * (1 - climb * 0.7) * wide;
        floor += rubble;

        boolean tower = false;
        for (Tower t : this.towers) {
            double d = Math.hypot(wa - t.a, wb - t.b);
            if (d >= t.radius * 2.4) continue;
            double foot = 1 - smooth(0, 1, d / (t.radius * 2.4)), core = 1 - smooth(0.35, 1.0, d / t.radius);
            double top = plain + (t.topY - plain) * (0.22 * foot + 0.78 * Math.pow(core, 0.8)) + 4 * noise(a, b, s ^ 51, 9) * core;
            if (top > floor + 1) {
                floor = top;
                tower = core > 0.02 || foot > 0.55;
            }
        }
        if (rise < 0.1 && !tower) floor += ripple;
        c.basin = basin < BASIN;
        boolean edge = basin < BASIN + 3 && basin > BASIN - 9;
        // two ledges on the way down into a basin
        double drop = 0.5 * (1 - smooth(BASIN - 4, BASIN + 1, basin)) + 0.5 * (1 - smooth(BASIN - 17, BASIN - 12, basin));
        floor -= BASIN_DROP * drop;

        c.floorY = (int) Math.floor(floor);
        c.rise = rise;
        c.rocky = front || tower || edge || rubble > 7 + 5 * noise(a, b, s ^ 46, 9);

        for (Arch h : this.arches) {
            double cos = Math.cos(h.turn), sin = Math.sin(h.turn), da = a - h.a, db = b - h.b;
            double u = Math.abs(db * cos + da * sin), v = -db * sin + da * cos + 5 * Math.sin((db * cos + da * sin) / 17 + h.a);
            if (u >= h.halfSpan) continue;
            double t = u / h.halfSpan, half = h.width * (0.62 + 1.1 * Math.pow(t, 2.2)) + 2.4 * noise(a, b, s ^ 64, 11);
            if (Math.abs(v) >= half) continue;
            double top = PLAIN_Y + h.height * (1 - Math.pow(t, 2.4)) + 2 * noise(a, b, s ^ 65, 7);
            double thick = (6 + 9 * t * t) * (1 - 0.35 * sq(v / half));
            c.archTop = (int) Math.floor(top);
            c.archBottom = (int) Math.floor(top - thick);
        }

        c.zone = this.zone(x, z, a, b, rise, c.floorY);
        return c;
    }

    private SeaZone zone(int x, int z, double a, double b, double rise, int floorY) {
        double wander = 7 * noise(a, b, this.seed ^ 71, 13);
        double what = fbm(a + wander, b - wander, this.seed ^ 72, 105);
        // Canopra trees need height above them, which there is not everywhere under the sloping walls
        if (rise > 0.35 && what > CANOPRA && this.walls.inside(x, floorY + 66, z)) return SeaZone.CANOPRA_FOREST;
        if (what < KELP) return SeaZone.KELP_FOREST;
        double which = noise(a + wander * 1.5, b + wander, this.seed ^ 73, 120) + 0.35 * noise(a, b, this.seed ^ 74, 40);
        if (rise > 0.3) return which > 0.1 ? SeaZone.PLATE_REEF : SeaZone.SEAGRASS_MEADOW;
        return which > 0.17 ? SeaZone.PLATE_REEF : which < -0.17 ? SeaZone.TUBE_FLATS : SeaZone.SEAGRASS_MEADOW;
    }
}
