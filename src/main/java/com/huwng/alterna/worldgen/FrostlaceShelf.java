package com.huwng.alterna.worldgen;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.block.frost.ModFrost;
import com.huwng.alterna.block.frost.FrostBlocks;
import com.huwng.alterna.block.frost.FrostFlora;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * Frostlace Shelf - a frozen sea in a huge cave beyond one tip of the giant crack, at the level of the rift sea.
 *
 * From the crack inwards: drifting floes, a turquoise lake covered in rings of ice with a frozen waterfall beside it,
 * a thick ice sheet with great round basins sunk into it, and a mountain of permafrost that stands on the sea floor and
 * rises in terraces almost to the roof. On its terraces stand towers of stacked ice, some hollow with a garden inside.
 *
 * Coordinates: v runs away from the crack (0 = just inside its tip), w across. Everything is a pure function of the
 * position and the fixed lists made in the constructor, so every chunk builds only its own columns.
 */
public final class FrostlaceShelf {
    public static final ResourceKey<Biome> BIOME = ResourceKey.create(Registries.BIOME, Alterna.id("frostlace_shelf"));
    public static final int WATER_Y = FungiteBay.WATER_Y;
    private static final int SHELL = 7, BEDROCK_SKIN = 2, NONE = Integer.MIN_VALUE;
    private static final double FRONT = -36, BACK = 450, HALF_WIDTH = 160, ROOF = 320;
    /** How much further the cave reaches on the left hand of whoever comes in: a side hall with a white forest and, behind it, a red one. */
    private static final double SIDE_HALL = 200;
    /** Past this far from the tip the crack itself, wider further down, is never met. */
    private static final double MASK_V = 130;
    private static final int LIFT = 22;
    /** How deep the sea under the ice is. */
    private static final int DEPTH = 62;
    private static final double DRY = -1000;
    /** Where the ordinary world begins: from here up the shell is plain rock, without bedrock. */
    private static final int WORLD_FLOOR = -64;

    /** Whether something else already lives here. */
    public interface Neighbour { boolean at(int x, int y, int z); }

    private record Ring(double x, double z, double r, double thick, boolean laced) {}

    /**
     * A round basin sunk into the sheet. ramp = angle at which its way up starts, or NaN; bridge = direction of the span over it, or NaN;
     * beach = where its low shelf is widest; partner = the basin it runs into, or -1.
     */
    private record Basin(double x, double z, double r, double ramp, double bridge, double beach, int partner) {}

    /** A narrow crack in the sheet. */
    private record Crevasse(double x, double z, double dx, double dz, double half, double wide) {}

    /** One step of the mountain: its middle, its two half axes and how high it lifts the ground. */
    private record Tier(double v, double w, double rv, double rw, double rise, double run) {}

    private record Slab(int y0, int tall, double r, double ox, double oz, double cos, double sin, double flat) {}

    /** A tower of slabs. door = where the way into its garden is, NaN when it is solid. */
    private record Tower(double x, double z, double r, int baseY, int topY, Slab[] slabs, double door, double tiltX, double tiltZ) {}

    /** A frozen waterfall on the wall at side (+1/-1). */
    private record Fall(double v, int side, double half, double thick, boolean hollow) {}

    private final double cx, cz, cosO, sinO, a0, b0;
    private final int end;
    private final long seed;
    private final FungiteBay.CrackMask mask;
    private final FungiteBay.RockPicker rock;
    private final Neighbour neighbour;
    /** Which side of the cave the first basins are on. */
    private final double lakeSide;
    private final Ring[] rings;
    private final Basin[] basins;
    private final Crevasse[] crevasses;
    private final Tier[] tiers;
    private final Tier[][] summits;
    private final Tower[] towers;
    private final Fall[] falls;
    private final int minX, maxX, minZ, maxZ;

    /**
     * @param end which end of the crack: +1 or -1 along its axis
     * @param a0  distance of the crack's tip from its middle, already pulled back a little so the two overlap
     * @param b0  where across the crack the tip is
     */
    public FrostlaceShelf(double cx, double cz, double cosO, double sinO, int end, double a0, double b0, long seed,
                          FungiteBay.CrackMask mask, FungiteBay.RockPicker rock, Neighbour neighbour) {
        this.cx = cx; this.cz = cz; this.cosO = cosO; this.sinO = sinO; this.end = end; this.a0 = a0; this.b0 = b0;
        this.seed = seed; this.mask = mask; this.rock = rock; this.neighbour = neighbour;
        RandomSource r = RandomSource.create(seed);
        int fallSide = r.nextBoolean() ? 1 : -1;
        this.falls = new Fall[]{new Fall(70 + r.nextDouble() * 8, fallSide, 27, 14, true), new Fall(88 + r.nextDouble() * 12, -fallSide, 13, 7, false),
                // red ones at the far end of the side hall; the river comes out from under the biggest
                new Fall(196 + 8 * hash(1, 0, 0, 0xD1), -end, 30, 16, true), new Fall(258 + 10 * hash(2, 0, 0, 0xD1), -end, 17, 10, false), new Fall(306 + 8 * hash(3, 0, 0, 0xD1), -end, 11, 7, false)};
        this.lakeSide = -fallSide * (14 + r.nextDouble() * 22);
        // three terraces from wall to wall, and on them the summits: a high one in the middle, a lower one to either side
        double side = (r.nextDouble() - 0.5) * 36, wide = 1e6;
        this.tiers = new Tier[]{new Tier(332, 0, 98, wide, 54, 10), new Tier(350, 0, 84, wide, 52, 9), new Tier(362, 0, 64, wide, 46, 9)};
        this.summits = new Tier[3][];
        for (int i = 0; i < 3; i++) {
            double w = i == 0 ? side : side + (i == 1 ? 1 : -1) * (88 + r.nextDouble() * 16), v = 370 + (i == 0 ? 0 : (r.nextDouble() - 0.5) * 16), big = i == 0 ? 1 : 0.68 + r.nextDouble() * 0.14;
            this.summits[i] = new Tier[]{new Tier(v, w, 42 * big, 54 * big, i == 0 ? 40 : 18 + r.nextDouble() * 8, 8), new Tier(v + 6, w, 22 * big, 25 * big, i == 0 ? 36 : 12 + r.nextDouble() * 6, 20 * big)};
        }
        this.basins = digBasins(r);
        this.crevasses = splitCrevasses(r);
        this.towers = raiseTowers(r);
        this.rings = layRings(r);
        double mnX = Double.MAX_VALUE, mxX = -Double.MAX_VALUE, mnZ = Double.MAX_VALUE, mxZ = -Double.MAX_VALUE;
        for (int i = 0; i < 4; i++) {
            double[] p = world(i < 2 ? FRONT : BACK, i % 2 == 0 ? end * HALF_WIDTH : -end * (HALF_WIDTH + SIDE_HALL));
            mnX = Math.min(mnX, p[0]); mxX = Math.max(mxX, p[0]); mnZ = Math.min(mnZ, p[1]); mxZ = Math.max(mxZ, p[1]);
        }
        this.minX = (int) mnX - 24; this.maxX = (int) mxX + 24; this.minZ = (int) mnZ - 24; this.maxZ = (int) mxZ + 24;
    }

    // ------------------------------------------------------------------ layout
    private double[] world(double v, double w) {
        double la = end * (v + a0), lb = w + b0;
        return new double[]{cx + la * cosO - lb * sinO, cz + la * sinO + lb * cosO};
    }

    /** Its place, for the storm that is drawn into it. */
    public com.huwng.alterna.block.frost.StormCave stormCave() {
        double[] mouth = world(0, 0);
        return new com.huwng.alterna.block.frost.StormCave(mouth[0], mouth[1], (float) (end * cosO), (float) (end * sinO));
    }

    private double vAt(double x, double z) { return end * ((x - cx) * cosO + (z - cz) * sinO) - a0; }

    private double wAt(double x, double z) { return -(x - cx) * sinO + (z - cz) * cosO - b0; }

    /** Half the width of the cave: a narrow mouth that opens into a wide hall. */
    private double width(double v, double w) { return 36 + (HALF_WIDTH - 36) * smoothstep(-6, 118, v) + (left(w) > 0 ? SIDE_HALL * smoothstep(70, 170, v) : 0); }

    /** How far to the left of the middle line, seen from the mouth. */
    private double left(double w) { return -end * w; }

    /** Where the forests are: 0 in the main hall, 1 in the side hall. Also tells how much milder the storm is there. */
    public static double forest(double left) { return smoothstep(105, 165, left); }

    /** How red the ice is here, and how many of the trees are. */
    private double redIce(double x, double z, double left) { return smoothstep(185, 300, left + 14 * noise(x, z, 0xA1, 37) + 6 * noise(x, z, 0xA2, 11)); }

    private double redTrees(double x, double z, double left) { return smoothstep(210, 275, left + 12 * noise(x, z, 0xA3, 29)); }

    /** How far this spot is from the bank of the river that winds through the side hall; negative on the water. */
    private double river(double v, double w) {
        double left = left(w), half = 8.5 * smoothstep(150, 196, left) + 2.2 * noise(v, w, 0xA4, 13) - 1.2;
        double run = 194 + 25 * Math.sin(left / 27 + 5 * noise(1, 7, 0xA5, 3)) + 6 * noise(w, 3, 0xA6, 19);
        return left < 140 ? 99 : Math.abs(v - run) * 0.8 - half;
    }

    private double wobble(double x, double z) { return 6 * noise(x, z, 0x11, 40) + 2.5 * noise(x, z, 0x12, 13); }

    /** 0 on the middle line, 1 at the walls. */
    private double reach(double x, double z, double v, double w, double more) {
        if (v < FRONT) return 9;
        double side = Math.abs(w) / (width(v, w) + more + wobble(x, z) * smoothstep(0, 40, v));
        double back = Math.max(0, v - 330) / (BACK - 330 + more + wobble(x, z));
        return Math.cbrt(side * side * side + back * back * back);
    }

    /** Where the open lake ends and the ice sheet begins. */
    private double cliff(double w) { return 126 + 11 * noise(w, 0, 0x21, 44) + 4 * noise(w, 9, 0x22, 13); }

    /** Where the sheet ends again, before the open water around the mountain. */
    private double brink(double w) { return 262 + 16 * noise(w, 0, 0x23, 37) + 5 * noise(w, 9, 0x24, 11); }

    private Basin[] digBasins(RandomSource r) {
        List<Basin> out = new ArrayList<>();
        for (int tries = 0; tries < 900 && out.size() < 7; tries++) {
            boolean first = out.isEmpty() || out.size() == 4;
            double rad = first ? 31 + r.nextDouble() * 6 : 21 + r.nextDouble() * 15, x, z;
            int partner = -1;
            if (first) {
                double[] p = world(168 + r.nextDouble() * 36, (out.isEmpty() ? 1 : -1) * Math.signum(lakeSide) * (10 + r.nextDouble() * 90) * (out.isEmpty() ? 0.5 : 1));
                x = p[0]; z = p[1];
            } else {
                partner = r.nextInt(out.size());
                Basin o = out.get(partner);
                double a = r.nextDouble() * Math.PI * 2, far = (o.r + rad) * (0.80 + r.nextDouble() * 0.14);
                x = o.x + Math.cos(a) * far; z = o.z + Math.sin(a) * far;
            }
            double v = vAt(x, z), w = wAt(x, z);
            if (reach(x, z, v, w + Math.copySign(rad, w), 0) > 0.95 || v - rad < cliff(w) + 7 || v + rad > 268) continue;
            boolean ok = true;
            for (int i = 0; i < out.size(); i++) if (i != partner && Math.hypot(out.get(i).x - x, out.get(i).z - z) < out.get(i).r + rad + 6) ok = false;
            if (ok) out.add(new Basin(x, z, rad, r.nextDouble() * Math.PI * 2, out.isEmpty() ? r.nextDouble() * Math.PI : Double.NaN, r.nextDouble() * Math.PI * 2, partner));
        }
        // the small ones in between
        for (int tries = 0, n = 0; tries < 500 && n < 11; tries++) {
            double rad = 4 + r.nextDouble() * r.nextDouble() * 9, v = 138 + r.nextDouble() * 110, w = (r.nextDouble() * 2 - 1) * 140;
            double[] p = world(v, w);
            if (reach(p[0], p[1], v, w + Math.copySign(rad, w), 0) > 0.93 || v - rad < cliff(w) + 7 || v + rad > brink(w) - 5) continue;
            boolean ok = true;
            for (Basin o : out) if (Math.hypot(o.x - p[0], o.z - p[1]) < o.r + rad + 6) ok = false;
            if (!ok) continue;
            out.add(new Basin(p[0], p[1], rad, Double.NaN, Double.NaN, r.nextDouble() * Math.PI * 2, -1));
            n++;
        }
        return out.toArray(new Basin[0]);
    }

    private Crevasse[] splitCrevasses(RandomSource r) {
        List<Crevasse> out = new ArrayList<>();
        for (int tries = 0; tries < 300 && out.size() < 7; tries++) {
            double v = 140 + r.nextDouble() * 105, w = (r.nextDouble() * 2 - 1) * 130, half = 9 + r.nextDouble() * 15, a = (r.nextDouble() - 0.5) * 1.1;
            double[] p = world(v, w), q = world(v + Math.sin(a), w + Math.cos(a));
            if (v < cliff(w) + 12 || v > brink(w) - 12 || reach(p[0], p[1], v, w + Math.copySign(half, w), 0) > 0.93) continue;
            boolean ok = true;
            for (Basin o : basins) if (Math.hypot(o.x - p[0], o.z - p[1]) < o.r + half * 0.8 + 3) ok = false;
            if (ok) out.add(new Crevasse(p[0], p[1], q[0] - p[0], q[1] - p[1], half, 1.1 + r.nextDouble() * 1.3));
        }
        return out.toArray(new Crevasse[0]);
    }

    // ------------------------------------------------------------------ the mountain
    /** Blocks from the edge of a tier inwards; negative outside. The lowest one runs on into the back wall. */
    private double inside(Tier t, double v, double w, double rough) {
        double dv = v - t.v - 14 * noise(w, 0, 0x91, 58) - 5 * noise(w, 9, 0x92, 21);
        if (t == tiers[0] && dv > 0) return t.rv;
        return (1 - Math.hypot(dv / t.rv, (w - t.w) / t.rw)) * Math.min(t.rv, t.rw) + rough * Math.min(1, t.rv / 80);
    }

    /** The same for the summits together: the one this spot is deepest in. */
    private double insideSummit(double v, double w, double rough) {
        double e = -999;
        for (Tier[] s : summits) e = Math.max(e, inside(s[0], v, w, rough));
        return e;
    }

    private double rough(double x, double z) {
        return 7 * noise(x, z, 0x81, 33) + 3.4 * noise(x, z, 0x82, 12) + 4.5 * Math.abs(noise(x, z, 0x83, 7)) - 2;
    }

    /** How far the ground of the mountain is above the water (below: negative), or DRY where there is none. shift moves inwards. */
    private double massif(double v, double w, double rough, double shift) {
        double e = inside(tiers[0], v, w, rough) + shift;
        if (e < 0) return e < -22 ? DRY : e * 4.4;
        double h = 0;
        for (int i = 0; i < tiers.length; i++) {
            if (i > 0) e = inside(tiers[i], v, w, rough) + shift;
            if (e <= 0) return h;
            h += step(tiers[i], e);
        }
        double most = 0;
        for (Tier[] s : summits) {
            e = inside(s[0], v, w, rough) + shift;
            if (e <= 0) continue;
            double up = step(s[0], e);
            e = inside(s[1], v, w, rough) + shift;
            most = Math.max(most, e <= 0 ? up : up + s[1].rise * Math.pow(clamp(e / s[1].run, 0, 1), 0.85));
        }
        return h + most;
    }

    private static double step(Tier t, double e) {
        return t.rise * smoothstep(0, t.run, e) + Math.min(5, Math.max(0, e - t.run) * 0.13);
    }

    /** The level ground of a terrace at this spot, or NONE where it is too uneven or not on the mountain. */
    private int terrace(double x, double z, double rad) {
        double lo = 1e9, hi = -1e9;
        for (int i = 0; i <= 8; i++) {
            double a = i * Math.PI / 4, px = x + (i == 8 ? 0 : Math.cos(a) * rad), pz = z + (i == 8 ? 0 : Math.sin(a) * rad);
            double h = massif(vAt(px, pz), wAt(px, pz), rough(px, pz), 0);
            lo = Math.min(lo, h);
            hi = Math.max(hi, h);
        }
        return lo < 20 || hi - lo > 5.5 ? NONE : WATER_Y + (int) Math.round((lo + hi) / 2);
    }

    private Tower[] raiseTowers(RandomSource r) {
        List<Tower> out = new ArrayList<>();
        for (int k = 0; k < 34; k++) for (int tries = 0; tries < 400; tries++) {
            boolean garden = k < 5;
            double rad = garden ? 11.5 + r.nextDouble() * 4 : 5.5 + r.nextDouble() * 4.5, v = 232 + r.nextDouble() * 200, w = (r.nextDouble() * 2 - 1) * 150;
            double[] p = world(v, w);
            double rr = reach(p[0], p[1], v, w, 0);
            int base = terrace(p[0], p[1], garden ? rad * 1.05 : rad * 0.9);
            if (base == NONE || rr > 0.95) continue;
            boolean ok = true;
            for (Tower o : out) if (Math.hypot(o.x - p[0], o.z - p[1]) < (o.r + rad) * 1.08 + 4) ok = false;
            if (!ok) continue;
            int room = ceiling(p[0], p[1], v, rr) - base - 4;
            int top = base + Math.min(room, (int) (rad * 1.5 + 14 + r.nextDouble() * 16));
            if (top - base < 18) continue;
            List<Slab> slabs = new ArrayList<>();
            for (int y = garden ? base - 2 : base - 9; y < top + 8; ) {
                boolean foot = garden && y < base + 11;
                int tall = foot ? 13 : 4 + r.nextInt(4) + (r.nextInt(3) == 0 ? 5 : 0);
                double t = (y - base) / (double) (top - base), a = r.nextDouble() * Math.PI, turn = r.nextDouble() * Math.PI * 2;
                double size = foot ? rad * 1.24 : rad * (0.62 + 0.62 * r.nextDouble() + 0.22 * t), off = foot ? 0 : rad * 0.46 * r.nextDouble();
                slabs.add(new Slab(y, tall, size, Math.cos(turn) * off, Math.sin(turn) * off, Math.cos(a), Math.sin(a), foot ? 1 : 0.52 + 0.42 * r.nextDouble()));
                y += tall;
            }
            double door = Double.NaN;
            if (garden) {
                // the way in is along the terrace, neither into the cliff behind nor straight over its edge
                double[] mid = world(v + 60, w);
                door = Math.atan2(mid[1] - p[1], mid[0] - p[0]) + (r.nextBoolean() ? 1 : -1) * (1.35 + r.nextDouble() * 0.4);
            }
            double lean = r.nextDouble() * Math.PI * 2, steep = 0.10 + r.nextDouble() * 0.24;
            out.add(new Tower(p[0], p[1], rad, base, top, slabs.toArray(new Slab[0]), door, Math.cos(lean) * steep, Math.sin(lean) * steep));
            break;
        }
        return out.toArray(new Tower[0]);
    }

    private Ring[] layRings(RandomSource r) {
        List<Ring> out = new ArrayList<>();
        for (int tries = 0; tries < 1600 && out.size() < 150; tries++) {
            double v = 42 + r.nextDouble() * 86, w = (r.nextDouble() * 2 - 1) * 146, rad = 3.2 + 10.5 * r.nextDouble() * r.nextDouble() + (r.nextInt(6) == 0 ? 5 : 0);
            double[] p = world(v, w);
            if (reach(p[0], p[1], v, w, 0) > 0.88 || v + rad > cliff(w) + 4) continue;
            // rings lean on each other but none sits right inside another
            boolean ok = true;
            for (Ring o : out) if (Math.hypot(o.x - p[0], o.z - p[1]) < Math.max(o.r, rad) * 0.72 + Math.min(o.r, rad) * 0.55) ok = false;
            if (ok) out.add(new Ring(p[0], p[1], rad, 0.75 + r.nextDouble() * 0.55 + rad * 0.03, r.nextInt(4) == 0));
        }
        return out.toArray(new Ring[0]);
    }

    /** A spot at the edge of the sheet above the lake, looking over the sinkholes (for /findfrost). */
    public BlockPos center() {
        double v = cliff(summits[0][0].w) + 9;
        double[] p = world(v, summits[0][0].w);
        return BlockPos.containing(p[0], new Col((int) Math.floor(p[0]), (int) Math.floor(p[1])).top + 2, p[1]);
    }

    /** Points worth looking at, for tests: the lake, a sinkhole, the towers, a garden. */
    public List<BlockPos> sights() {
        List<BlockPos> out = new ArrayList<>();
        double[] lake = world(34, 0);
        out.add(BlockPos.containing(lake[0], WATER_Y + 12, lake[1]));
        double[] outside = world(-70, 0);
        out.add(BlockPos.containing(outside[0], WATER_Y + 18, outside[1]));
        double[] foot = world(falls[0].v, falls[0].side * 40);
        out.add(BlockPos.containing(foot[0], WATER_Y + 14, foot[1]));
        out.add(center());
        for (int i = 0; i < Math.min(3, basins.length); i++) out.add(BlockPos.containing(basins[i].x, WATER_Y + LIFT + 14, basins[i].z));
        double[] front = world(170, summits[0][0].w), top = world(summits[0][1].v, summits[0][1].w);
        out.add(BlockPos.containing(front[0], WATER_Y + 70, front[1]));
        out.add(BlockPos.containing(top[0], WATER_Y + 250, top[1]));
        for (double[] q : new double[][]{{225, 168, 34}, {212, 290, 36}, {194, 250, 8}, {190, 232, -38}, {262, 300, 90}, {170, 215, 60}}) {
            double[] side = world(q[0], -end * q[1]);
            out.add(BlockPos.containing(side[0], WATER_Y + q[2], side[1]));
        }
        for (Tower t : towers) if (!Double.isNaN(t.door)) out.add(BlockPos.containing(t.x, t.baseY + 3, t.z));
        return out;
    }

    public boolean mightAffect(ChunkPos cp) {
        return cp.getMaxBlockX() >= minX && cp.getMinBlockX() <= maxX && cp.getMaxBlockZ() >= minZ && cp.getMinBlockZ() <= maxZ;
    }

    /** Inside the cave or its shell, for things that belong on the crack's own walls only. */
    public boolean occupies(int x, int y, int z) {
        if (x < minX || x > maxX || z < minZ || z > maxZ || y < WATER_Y - DEPTH - 34 || y > WATER_Y + ROOF + 20) return false;
        double v = vAt(x + 0.5, z + 0.5);
        return reach(x, z, v, wAt(x + 0.5, z + 0.5), SHELL) <= 1 && y <= ceiling(x, z, v, 0.4) + SHELL;
    }

    // ------------------------------------------------------------------ shape of a column
    private static double dome(double r) { return Math.pow(Math.max(0, 1 - r * r), 0.34); }

    private int ceiling(double x, double z, double v, double rr) {
        double tall = 58 + 52 * smoothstep(-10, 90, v) + (ROOF - 110) * smoothstep(100, 240, v) + 6 * noise(x, z, 0x33, 31) + 2.4 * noise(x, z, 0x34, 10);
        return (int) Math.floor(WATER_Y + 2 + tall * dome(rr));
    }

    private int sheetTop(double x, double z, double rr, double v) {
        return WATER_Y + (int) Math.round(LIFT + 3.0 * noise(x, z, 0x35, 52) + 1.2 * noise(x, z, 0x36, 17) + 7 * smoothstep(0.86, 1, rr));
    }

    private final class Col {
        final int x, z;
        final double v, w, rr, outer;
        final boolean in, blocked;
        int ceilY, bed, envTop, envBot;
        /** Ice from bottom to top, both included; NONE when the column is open water. */
        int top = NONE, bottom = NONE;
        /** A second piece above it: a snow bridge or the lip of a sinkhole. */
        int spanTop = NONE, spanBottom = NONE;
        /** Ice hanging from the roof down to here. */
        int hang = Integer.MAX_VALUE;
        int hangKind;
        boolean laced, lake, nearFall;
        /** The side hall: whether it is forest, and how red its ice is. */
        double forest, red;
        /** Distance to the nearest edge of the sheet, for the look of its cliffs. */
        double rim = 99;
        /** Ground of the mountain, how high it is one step further out, and the ice draped over the cliff here. */
        int rockTop = NONE, rockNext = NONE, drapeTop = NONE, drapeBottom = NONE;
        Tower tower;
        double towerD;
        Fall fall;
        double fallIn;      // how deep inside the frozen fall, measured from the rock behind it

        Col(int x, int z) {
            this.x = x; this.z = z;
            double px = x + 0.5, pz = z + 0.5;
            v = vAt(px, pz); w = wAt(px, pz);
            rr = reach(px, pz, v, w, 0);
            outer = v < -8 ? 9 : reach(px, pz, v, w, SHELL);
            blocked = v < 260 && taken(x, z);
            in = rr <= 1 && !blocked;
            if (blocked || rr > 1 && outer > 1) return;
            ceilY = ceiling(px, pz, v, Math.min(rr, 1));
            int over = ceiling(px, pz, v, Math.min(outer, 1)) + SHELL;
            envTop = in ? Math.max(ceilY + SHELL, over) : Math.max(over, WATER_Y + 2);
            double deep = (DEPTH + 6 * noise(x, z, 0x37, 25) + 2 * noise(x, z, 0x38, 8)) * (1 - 0.45 * smoothstep(0.84, 1, rr)) + 16 * smoothstep(30, -22, v);
            bed = WATER_Y - (int) Math.round(deep);
            envBot = bed - 9;
            forest = forest(left(w));
            if (forest > 0) red = redIce(px, pz, left(w));
            if (in) ice(px, pz);
        }

        private void ice(double px, double pz) {
            double edge = cliff(w);
            lake = v < edge;
            if (lake) openLake(px, pz, edge);
            else sheet(px, pz, edge);
            if (v > 215) mountain(px, pz);
            if (forest > 0.9) for (Fall f : falls) flow(f, px, pz);
            roof(px, pz);
        }

        private void openLake(double px, double pz, double edge) {
            if (v < 46) floes(0.16 + 0.6 * smoothstep(-24, 30, v));
            if (v > 34) {
                int layers = 0;
                for (Ring o : rings) {
                    double d = Math.hypot(o.x - px, o.z - pz);
                    if (d > o.r + 4) continue;
                    d *= 1 + 0.10 * noise(x, z, 0x41, 7);
                    if (Math.abs(d - o.r) < o.thick) layers++;
                    else if (o.laced && d < o.r) laced = true;
                }
                if (layers > 0) {
                    top = WATER_Y + Math.min(layers - 1, 1);
                    bottom = WATER_Y - 5 - layers * 2 - (int) (4 * hash(x >> 2, 0, z >> 2, 0x44));
                    laced = false;
                }
            }
            // banks of snow along the walls, wide enough to walk on
            double bank = smoothstep(0.86, 0.985, rr + 0.02 * noise(x, z, 0x42, 9)) * smoothstep(30, 60, v);
            if (bank > 0.04) {
                top = Math.max(top, WATER_Y + 1 + (int) Math.round(9 * bank * bank));
                bottom = Math.min(bottom == NONE ? WATER_Y : bottom, WATER_Y - 3 - (int) (22 * bank));
                laced = false;
            }
            for (Fall f : falls) flow(f, px, pz);
        }

        /** Broken plates: cells of a jittered grid, fewer of them towards the open sea. */
        private void floes(double share) {
            double size = 9, gx = x / size, gz = z / size, d1 = 9, d2 = 9;
            int ix = (int) Math.floor(gx), iz = (int) Math.floor(gz), bx = 0, bz = 0;
            for (int i = ix - 1; i <= ix + 1; i++) for (int j = iz - 1; j <= iz + 1; j++) {
                double d = Math.hypot(i + 0.15 + 0.7 * hash(i, 0, j, 0x51) - gx, j + 0.15 + 0.7 * hash(i, 1, j, 0x51) - gz);
                if (d < d1) { d2 = d1; d1 = d; bx = i; bz = j; } else if (d < d2) d2 = d;
            }
            double shore = (d2 - d1) * size;
            if (shore < 1.7 || hash(bx, 2, bz, 0x51) > share) return;
            top = WATER_Y + (hash(bx, 3, bz, 0x51) < 0.3 ? 1 : 0);
            // most of a floe is under water: a keel that gets deeper towards its middle
            bottom = WATER_Y - 2 - (int) (Math.min(shore, 6) * (1.2 + 2.6 * hash(bx, 4, bz, 0x51)));
        }

        private void sheet(double px, double pz, double edge) {
            double brink = brink(w);
            if (v > brink) {
                // open water around the mountain
                double bank = smoothstep(0.88, 0.985, rr + 0.02 * noise(x, z, 0x42, 9));
                if (bank > 0.04) {
                    top = WATER_Y + 1 + (int) Math.round(12 * bank * bank);
                    bottom = WATER_Y - 10 - (int) (40 * bank);
                } else floes(0.62);
                return;
            }
            int upper = sheetTop(px, pz, rr, v);
            if (forest > 0) {
                // rolling ground, and a river cut down through it
                upper += (int) Math.round(forest * (3 + 6 * noise(x, z, 0xA7, 36) + 2.5 * noise(x, z, 0xA8, 13)));
                double off = river(v, w);
                if (off < 0) {
                    if (off > -1.6 && noise(x, z, 0xA9, 5) > 0.1) { top = WATER_Y; bottom = WATER_Y - 2; }
                    return;
                }
                upper = Math.min(upper, WATER_Y + 1 + (int) Math.round(off * (0.75 + 0.35 * noise(x, z, 0xAA, 9)) + 1.5 * Math.abs(noise(x, z, 0xAB, 4))));
            }
            rim = Math.min(brink - v, v - edge);
            double in = -99, low = 0;
            Basin at = null;
            for (int i = 0; i < basins.length; i++) {
                Basin o = basins[i];
                double dx = px - o.x, dz = pz - o.z, d = Math.hypot(dx, dz);
                if (d > o.r + 24) continue;
                double turn = Math.atan2(dz, dx);
                // fluted walls: shallow bays with sharp edges between them
                double here = o.r * (1 + 0.10 * noise(x, z, 0x46, 23)) + 1.3 * noise(x, z, 0x47, 6) + 1.7 * Math.abs(Math.sin(turn * o.r / 4.3)) - d;
                if (here > in) { in = here; at = o; }
                // the narrow bar of ice left standing between two basins that ran into each other
                if (o.partner >= 0) {
                    Basin b = basins[o.partner];
                    double apart = Math.hypot(b.x - o.x, b.z - o.z), db = Math.hypot(px - b.x, pz - b.z);
                    double off = Math.abs((d * d - o.r * o.r - db * db + b.r * b.r) / (2 * apart) + 3 * noise(x, z, 0x48, 13));
                    if (d < o.r + 5 && db < b.r + 5 && off < 2.1 + 0.9 * noise(x, z, 0x49, 7)) low = Math.max(low, off < 1.2 ? 2 : 1);
                }
            }
            rim = Math.min(rim, -in);
            if (in <= 0) {
                for (Crevasse c : crevasses) {
                    double dx = px - c.x, dz = pz - c.z, on = (dx * c.dx + dz * c.dz) / c.half, off = Math.abs(-dx * c.dz + dz * c.dx + 2.2 * noise(x, z, 0x4F, 9));
                    if (Math.abs(on) >= 1) continue;
                    double gap = c.wide * Math.sqrt(1 - on * on) + 0.35;
                    rim = Math.min(rim, off - gap);
                    if (off < gap) upper = Math.min(upper, WATER_Y + 3 + (int) (LIFT * 0.8 * on * on * on * on));
                }
                top = upper;
                double under = 23 + 7 * noise(x, z, 0x44, 24) + 3 * Math.abs(noise(x, z, 0x45, 8));
                // the edges are undercut, the middle hangs deep
                if (rim < 9) under = Math.min(under, 9 + Math.max(0, rim) * 1.7);
                bottom = rr > 0.95 ? bed : Math.max(bed, WATER_Y - (int) Math.round(under));
                return;
            }
            double dx = px - at.x, dz = pz - at.z, turn = Math.atan2(dz, dx);
            double shelf = 1.0 + 2.2 * (0.4 + noise(x, z, 0x4A, 12)) + 0.30 * at.r * Math.pow(Math.max(0, Math.cos(turn - at.beach)), 5);
            if (in < shelf) low = Math.max(low, in < shelf * 0.45 ? 2 : 1);
            if (low > 0) { top = WATER_Y + (int) low - 1; bottom = WATER_Y - 6 - (int) (3 * hash(x >> 1, 0, z >> 1, 0x44)); }
            if (!Double.isNaN(at.ramp)) {
                double along = turn - at.ramp;
                along -= Math.floor(along / (Math.PI * 2)) * Math.PI * 2;
                double arc = along * at.r, climb = Math.min(62, at.r * 2.6);
                if (in < 5.2 + 0.8 * noise(x, z, 0x4B, 5) && arc < climb) { top = Math.max(top, WATER_Y + 1 + (int) Math.round((upper - WATER_Y - 1) * arc / climb)); bottom = WATER_Y - 10; }
            }
            // snow leaning out over the edge
            if (in < 1.6 && top < upper - 7) { spanTop = upper; spanBottom = upper - 2 - (int) (hash(x, 0, z, 0x4C) * 2); }
            if (!Double.isNaN(at.bridge)) {
                double across = -dx * Math.sin(at.bridge) + dz * Math.cos(at.bridge) + 4 * noise(x, z, 0x4D, 26), on = Math.min(1, Math.hypot(dx, dz) / at.r);
                if (Math.abs(across) < 2.0 + 3.2 * Math.pow(on, 4) + 0.6 * noise(x, z, 0x4E, 6)) {
                    spanTop = upper + (int) Math.round(3.2 * (1 - on * on));
                    spanBottom = spanTop - 2 - (int) Math.round(13 * Math.pow(on, 5));
                }
            }
        }

        private void mountain(double px, double pz) {
            double rough = rough(px, pz), h = massif(v, w, rough, 0);
            if (h == DRY && inside(tiers[0], v, w, rough) < -23) return;
            if (h != DRY) {
                double next = massif(v, w, rough, -1.6);
                for (Tower t : towers) {
                    double d = Math.hypot(t.x - px, t.z - pz);
                    if (d > t.r * 1.9) continue;
                    double blend = smoothstep(1.25, 1.9, d / t.r), flat = t.baseY - WATER_Y;
                    // only evens the terrace out; the cliff behind it stays
                    if (Math.abs(h - flat) < 9) { h = flat + (h - flat) * blend; next = h - (h - next) * blend; }
                    if (tower == null || d < towerD) { tower = t; towerD = d; }
                }
                rockTop = WATER_Y + (int) Math.round(h);
                rockNext = next == DRY ? NONE + 1 : WATER_Y + (int) Math.round(next);
            }
            // frozen falls hanging over the cliffs: thick at the lip, drawn out into points below
            for (int k = tiers.length; k >= 0; k--) {
                Tier t = k == tiers.length ? summits[0][0] : tiers[k];
                double e = k == tiers.length ? insideSummit(v, w, rough) : inside(t, v, w, rough);
                if (e > 3 || e < -8) continue;
                double flow = noise(px, pz, 0x84, 15) + 0.45 * noise(px, pz, 0x85, 5);
                double thick = 8.5 * smoothstep(-0.05, 0.85, flow);
                if (thick < 1 || -e >= thick) continue;
                double lip = massif(v, w, rough, t.run * 0.8 - e), out = Math.max(0, -e) / thick;
                double len = t.rise * (1.25 - 1.1 * Math.pow(out, 0.8)) * (0.55 + 0.75 * hash(x, 0, z, 0x86) * (0.5 + 0.5 * noise(px, pz, 0x87, 3)) + 0.45 * smoothstep(0.1, 0.9, flow));
                drapeTop = WATER_Y + (int) Math.round(lip - 5 * out * out);
                drapeBottom = Math.max(WATER_Y - 4, drapeTop - (int) len);
                break;
            }
        }

        private void flow(Fall f, double px, double pz) {
            if (Math.abs(v - f.v) > f.half + 9 || w * f.side < 0) return;
            double depth = (1 - rr) * (width(v, w) + wobble(px, pz)), at = (v - f.v) / f.half, k = 1 - at * at;
            double thick = k <= 0 ? 0 : f.thick * Math.sqrt(k) + 1.7 * Math.abs(Math.sin(v * 0.47 + 2 * noise(x, z, 0x4A, 14))) + 0.8 * noise(x, z, 0x4B, 4);
            if (k > 0 && depth < thick + 7) nearFall = true;
            if (depth < thick) {
                fall = f;
                fallIn = thick - depth;
            } else if (k > 0 && depth < thick + 2.4) {
                // loose strands in front of the fall
                double strand = hash(x, 0, z, 0x4C) * 0.45 + 0.5 * (0.5 + 0.5 * noise(x, z, 0x4D, 3.5));
                if (strand > 0.3) { hang = (int) (ceilY - (ceilY - WATER_Y) * Math.min(0.95, strand)); hangKind = 1; }
            }
            double foot = depth - thick;
            double mound = 7.5 * Math.exp(-foot * foot / 26) * (0.62 + 0.5 * noise(x, z, 0x4E, 5)) * smoothstep(1.35, 0.7, Math.abs(at));
            if (foot > -1.5 && mound > 0.8) { top = Math.max(top, WATER_Y + (int) Math.round(mound)); bottom = WATER_Y - 4; laced = false; }
        }

        /** Big icicles in the roof. */
        private void roof(double px, double pz) {
            double size = 11;
            int ix = (int) Math.floor(px / size), iz = (int) Math.floor(pz / size);
            for (int i = ix - 1; i <= ix + 1; i++) for (int j = iz - 1; j <= iz + 1; j++) {
                float roll = hash(i, 5, j, 0x52);
                if (roll > 0.55) continue;
                // nothing hangs where the roof is missing, out in the mouth
                if (v < MASK_V && !roofed()) return;
                double d = Math.hypot((i + 0.2 + 0.6 * hash(i, 6, j, 0x52)) * size - px, (j + 0.2 + 0.6 * hash(i, 7, j, 0x52)) * size - pz);
                double rad = 1.0 + 3.0 * roll / 0.55, len = 8 + (v > 150 ? 34 : 20) * hash(i, 8, j, 0x52);
                if (d < rad) {
                    int to = ceilY - (int) (len * (1 - d / rad)) - 1;
                    if (to < hang) hang = Math.max(to, Math.max(WATER_Y + 26, rockTop == NONE ? NONE : rockTop + 16));
                }
            }
        }

        private boolean roofed() {
            for (int up = 1; up <= 13; up += 4) for (int i = 0; i < 9; i++)
                if (mask.inside(x + (i % 3 - 1) * 4, ceilY + up, z + (i / 3 - 1) * 4)) return false;
            return !mask.inside(x, ceilY - 3, z);
        }

        /** What stands here, or null for open space. Only for columns that are in. */
        BlockState solid(int y) {
            BlockState s = ice(y);
            return red > 0 && s != null ? redden(s, y) : s;
        }

        /** From blue ice over a blush to deep red. */
        BlockState redden(BlockState s, int y) {
            double p = red * 1.5 - 0.28 + 0.34 * noise(x + y * 0.6, z - y * 0.6, 0xAC, 7) + 0.16 * (hash(x, y, z, 0xAD) - 0.5);
            if (s.is(Blocks.PACKED_ICE)) return p < 0.2 ? s : (p < 0.55 ? FrostFlora.BLUSH_ICE : FrostFlora.CRIMSON_ICE).get().defaultBlockState();
            if (s.is(Blocks.BLUE_ICE)) return p < 0.1 ? s : (p < 0.4 ? FrostFlora.BLUSH_ICE : p < 0.8 ? FrostFlora.CRIMSON_ICE : FrostFlora.DEEP_CRIMSON_ICE).get().defaultBlockState();
            if (s.is(ModFrost.DEEP_ICE.get())) return p < 0.3 ? s : FrostFlora.DEEP_CRIMSON_ICE.get().defaultBlockState();
            if (s.is(ModFrost.GLACIER_ICE.get())) return p < 0.3 ? s : FrostFlora.CRIMSON_GLACIER_ICE.get().defaultBlockState();
            return s;
        }

        private BlockState ice(int y) {
            if (fall != null) {
                double back = f(fall.thick) - fallIn;           // distance from the rock
                if (fall.hollow && y > WATER_Y + 1 && back < 7.2 && Math.abs(v - fall.v) < 21
                        && y < WATER_Y + 2 + 11 * Math.sqrt(Math.max(0, 1 - sq((v - fall.v) / 21))) * Math.sqrt(Math.max(0.05, 1 - sq((back - 3.2) / 4.4)))) return null;
                if (fall.hollow && v > fall.v + 8 && back > 1.5 && back < 5.5 && y > WATER_Y + 1 && y < WATER_Y + 6) return null;
                if (y > WATER_Y - 7) return fallBlock(y, back);
            }
            if (y >= hang) return hangKind == 1 ? fallBlock(y, 9) : ((y - ceilY & 3) == 0 && hash(x, y, z, 0x53) < 0.18 ? Blocks.SNOW_BLOCK : hash(x, y / 3, z, 0x54) < 0.35 ? Blocks.BLUE_ICE : Blocks.PACKED_ICE).defaultBlockState();
            // a garden comes before the ground it stands on: its floor is moss, not snow
            if (tower != null && !Double.isNaN(tower.door) && y >= tower.baseY && y < tower.baseY + 11) {
                BlockState s = towerBlock(y);
                if (s != null) return s == Blocks.AIR.defaultBlockState() ? null : s;
            }
            if (y <= rockTop) return rockBlock(y);
            if (drapeTop != NONE && y <= drapeTop && y >= drapeBottom && !(tower != null && towerD < tower.r * 1.5)) return drapeBlock(y);
            if (tower != null) {
                BlockState s = towerBlock(y);
                if (s != null) return s == Blocks.AIR.defaultBlockState() ? null : s;
            }
            if (spanTop != NONE && y <= spanTop && y >= spanBottom) return sheetBlock(y, spanTop);
            if (top != NONE && y <= top && y >= bottom) return sheetBlock(y, top);
            return null;
        }

        /** The highest block here if a tree can stand on it, or NONE. */
        int footing() {
            if (!in || lake || fall != null || spanTop != NONE || tower != null && towerD < tower.r * 2.1) return NONE;
            boolean rocky = rockTop != NONE && rockTop > top;
            if (rocky && (rockTop - rockNext > 3 || rockTop < WATER_Y + 3) || !rocky && (top == NONE || top < WATER_Y + 3)) return NONE;
            int ground = rocky ? rockTop : top;
            return Math.min(hang, ceilY) - ground < 34 || drapeTop > ground ? NONE : ground;
        }

        private double f(double thick) { return fallIn + (1 - rr) * (width(v, w) + wobble(x + 0.5, z + 0.5)); }

        private BlockState fallBlock(int y, double back) {
            double streak = noise(v * 1.0, w * 0.35, 0x55, 2.6) + 0.35 * noise(x + y * 0.13, z, 0x56, 6);
            if (y > ceilY - 5 + 3 * noise(x, z, 0x57, 5) || streak > 0.62 + 0.25 * red) return Blocks.SNOW_BLOCK.defaultBlockState();
            if (streak > 0.30) return Blocks.PACKED_ICE.defaultBlockState();
            return (streak < -0.72 ? ModFrost.CLEAR_ICE.get() : ModFrost.GLACIER_ICE.get()).defaultBlockState();
        }

        private BlockState towerBlock(int y) {
            Tower t = tower;
            if (y < t.baseY - 2 || y > t.topY || towerD > t.r * 1.9) return null;
            double dx = x + 0.5 - t.x, dz = z + 0.5 - t.z;
            boolean garden = !Double.isNaN(t.door);
            if (garden) {
                int up = y - t.baseY;
                double room = towerD / (t.r * 0.86), high = up / 9.5;
                boolean inside = up > 0 && room * room + high * high < 1;
                double ahead = dx * Math.cos(t.door) + dz * Math.sin(t.door), aside = -dx * Math.sin(t.door) + dz * Math.cos(t.door);
                boolean door = ahead > 0 && Math.abs(aside) < 1.9 && up > 0 && up < 4 + (Math.abs(aside) < 1 ? 1 : 0);
                if (inside || door) return Blocks.AIR.defaultBlockState();
                if (up == 0 && (room < 1.02 || ahead > 0 && Math.abs(aside) < 2.6 && towerD < t.r * 1.5)) return ModFrost.MOSSY_ICE.get().defaultBlockState();
                double turn = Math.atan2(dz, dx) - t.door;
                if (up > 1 && up < 9 && room >= 1 - high * 0.2 && towerD < t.r * 1.34 && Math.cos(turn * 5) < -0.15 + 0.3 * noise(x + y, z - y, 0x58, 4) && slab(t, y, dx, dz) != null)
                    return ModFrost.CLEAR_ICE.get().defaultBlockState();
            }
            Slab s = slab(t, y, dx, dz);
            if (s == null) return null;
            Slab above = slab(t, y + 1, dx, dz);
            if (above == null) return Blocks.SNOW_BLOCK.defaultBlockState();
            boolean belly = slab(t, y - 1, dx, dz) == null && y > t.baseY;
            double n = noise(x + y * 0.7, z - y * 0.7, 0x59, 6) + 0.5 * noise(x, y, 0x5A, 3) - 0.9 * (y - s.y0) / (double) s.tall + 0.25;
            if (belly || n > 0.62) return ModFrost.DEEP_ICE.get().defaultBlockState();
            return (n > -0.18 ? Blocks.BLUE_ICE : Blocks.PACKED_ICE).defaultBlockState();
        }

        private Slab slab(Tower t, int y, double dx, double dz) {
            if (y > t.topY) return null;
            // the slabs of a tower all lie at the same slant; only the foot around a garden is level
            boolean level = !Double.isNaN(t.door) && y < t.baseY + 11;
            double at = y + 0.5 - (level ? 0 : dx * t.tiltX + dz * t.tiltZ);
            if (!level && !Double.isNaN(t.door)) at = Math.max(at, t.baseY + 11.01);
            for (Slab s : t.slabs) {
                if (at < s.y0 || at >= s.y0 + s.tall) continue;
                double q = (at - s.y0) / s.tall, ex = dx - s.ox, ez = dz - s.oz;
                double e = Math.hypot(ex * s.cos + ez * s.sin, (-ex * s.sin + ez * s.cos) / s.flat) / s.r + 0.13 * noise(x + s.y0 * 7, z - s.y0 * 5, 0x5B, 6);
                double limit = 0.66 + 0.34 * smoothstep(0, 0.55, q) - (q > 0.85 ? 0.05 : 0);
                return e < limit || Math.hypot(dx, dz) < t.r * 0.36 ? s : null;
            }
            return null;
        }

        private BlockState sheetBlock(int y, int upper) {
            int down = upper - y;
            double n = noise(x, z, 0x5C, 12);
            boolean high = upper > WATER_Y + 12;
            // the wind has swept it bare in places
            if (high && rim > 5 && noise(x, z * 1.7, 0x65, 17) + 0.4 * noise(x, z, 0x66, 4) > 0.72 && down < 2) return Blocks.PACKED_ICE.defaultBlockState();
            if (down <= (high ? 1 : 0) + (n > 0.2 ? 1 : 0)) return Blocks.SNOW_BLOCK.defaultBlockState();
            if (high && rim < 7) {
                // cliffs: tall streaks, pale at the top, darker and darker towards the water
                double streak = noise(x, z, 0x5E, 3.4) + 0.5 * noise(x, z, 0x5F, 1.7) + 0.25 * noise(x + z, y, 0x60, 6), low = clamp(down / 20.0, 0, 1.4);
                double tone = streak + 1.15 * low - 0.45;
                if (tone < -0.75) return Blocks.SNOW_BLOCK.defaultBlockState();
                if (tone < -0.05) return Blocks.PACKED_ICE.defaultBlockState();
                if (tone < 0.62) return Blocks.BLUE_ICE.defaultBlockState();
                return (streak > 0.72 ? ModFrost.GLACIER_ICE : ModFrost.DEEP_ICE).get().defaultBlockState();
            }
            if (y < WATER_Y - 5) return (hash(x, y, z, 0x5D) < 0.3 ? Blocks.BLUE_ICE.defaultBlockState() : ModFrost.DEEP_ICE.get().defaultBlockState());
            return (hash(x, y, z, 0x5D) < 0.25 ? Blocks.BLUE_ICE : Blocks.PACKED_ICE).defaultBlockState();
        }

        /** The mountain: permafrost, snow wherever it can lie, and a skin of ice running down its faces. */
        private BlockState rockBlock(int y) {
            boolean ledge = rockTop - rockNext < 3;
            int down = rockTop - y;
            if (y > WATER_Y && (down == 0 && (ledge || noise(x, z, 0x8E, 6) > 0.15) || ledge && down < 3 && down <= 1 + (noise(x, z, 0x88, 9) > 0 ? 1 : 0))) return Blocks.SNOW_BLOCK.defaultBlockState();
            if (!ledge && y >= rockNext - 1 && y > WATER_Y - 14) {
                double ice = noise(x, z, 0x89, 4.5) + 0.5 * noise(x, z, 0x8A, 2) + 0.3 * noise(x + z, y, 0x8B, 9);
                if (ice > 0.95) return Blocks.SNOW_BLOCK.defaultBlockState();
                if (ice > 0.58) return Blocks.PACKED_ICE.defaultBlockState();
                if (ice > 0.44) return Blocks.BLUE_ICE.defaultBlockState();
            }
            return ModFrost.PERMAFROST.get().defaultBlockState();
        }

        private BlockState drapeBlock(int y) {
            double streak = noise(x, z, 0x8C, 2.6) + 0.35 * noise(x + z, y, 0x8D, 7);
            if (drapeTop - y < 2 || streak > 0.55) return Blocks.SNOW_BLOCK.defaultBlockState();
            if (streak > -0.25) return Blocks.PACKED_ICE.defaultBlockState();
            return (streak > -0.7 ? Blocks.BLUE_ICE.defaultBlockState() : ModFrost.GLACIER_ICE.get().defaultBlockState());
        }
    }

    /** Too close to a bay of the crack: its own shell stays untouched. */
    private boolean taken(int x, int z) {
        int y = WATER_Y + 4;
        if (neighbour.at(x, y, z)) return true;
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            if (neighbour.at(x + (int) Math.round(9 * Math.cos(a)), y, z + (int) Math.round(9 * Math.sin(a)))) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ generation
    public void generate(WorldGenLevel level, ChunkPos cp) {
        int x0 = cp.getMinBlockX(), z0 = cp.getMinBlockZ();
        Col[] cols = new Col[256];
        boolean any = false;
        for (int i = 0; i < 256; i++) {
            Col c = cols[i] = new Col(x0 + i / 16, z0 + i % 16);
            any |= c.in || !c.blocked && c.outer <= 1;
        }
        if (!any) return;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        BlockState air = Blocks.AIR.defaultBlockState(), water = Blocks.WATER.defaultBlockState();
        for (Col c : cols) {
            if (c.blocked || !c.in && c.outer > 1) continue;
            boolean sideSkin = !c.in && c.outer > 1 - (BEDROCK_SKIN + 0.5) / width(c.v, c.w);
            for (int y = c.envBot; y <= c.envTop; y++) {
                p.set(c.x, y, c.z);
                boolean rift = c.v < MASK_V && mask.inside(c.x, y, c.z);
                if (c.in && y > c.bed && y <= c.ceilY) {
                    BlockState s = c.solid(y);
                    if (s == null) {
                        if (rift) continue;     // open already, and whatever grows there may stay
                        s = y <= WATER_Y ? water : air;
                    }
                    level.setBlock(p, s, 2);
                } else if (rift) {
                    continue;                   // the deep sea below, the crack above
                } else if (c.in && y <= c.bed && y > c.bed - 4) {
                    level.setBlock(p, c.redden(floorBlock(c, y), y), 2);
                } else if (y > WATER_Y - 12 && c.rr < 1.09 && y <= c.envTop - BEDROCK_SKIN && !sideSkin) {
                    level.setBlock(p, c.red > 0 ? c.redden(wallBlock(c, y), y) : wallBlock(c, y), 2);
                } else {
                    seal(level, p, c.v, y < WORLD_FLOOR && (sideSkin || y >= c.envTop - (BEDROCK_SKIN - 1)) && !exposed(c, y));
                }
            }
        }
        plantForest(level, cp);
        standTables(level, cp);
        for (Col c : cols) if (c.in) decorate(level, c);
        paintBiome(level, cp);
    }

    // ------------------------------------------------------------------ the side hall
    /** Trees stand in a jittered grid. Every chunk works out all those that reach into it and puts down its own part of each. */
    private void plantForest(WorldGenLevel level, ChunkPos cp) {
        int size = 5, reach = FrostTrees.REACH;
        for (int i = Math.floorDiv(cp.getMinBlockX() - reach, size); i <= Math.floorDiv(cp.getMaxBlockX() + reach, size); i++)
            for (int j = Math.floorDiv(cp.getMinBlockZ() - reach, size); j <= Math.floorDiv(cp.getMaxBlockZ() + reach, size); j++) {
                int x = i * size + (int) (hash(i, 0, j, 0xB1) * size), z = j * size + (int) (hash(i, 1, j, 0xB1) * size);
                double left = left(wAt(x + 0.5, z + 0.5)), share = forest(left - 12 + 12 * noise(x, z, 0xB2, 23));
                if (share <= 0) continue;
                boolean red = hash(i, 2, j, 0xB1) < redTrees(x, z, left);
                // the red firs stand close together with clearings in between, the white trees apart
                double thick = red ? 0.66 * smoothstep(-0.75, -0.25, noise(x, z, 0xB3, 26)) : 0.34 * smoothstep(-0.8, -0.2, noise(x, z, 0xB4, 21));
                if (hash(i, 3, j, 0xB1) > share * thick) continue;
                Col c = new Col(x, z);
                int ground = c.footing();
                if (ground == NONE) continue;
                FrostTrees.grow(red, new BlockPos(x, ground + 1, z), mix64(seed ^ i * 0x632BE59BD9B4E019L ^ j * 0x85157AF5L), (at, state, wood) -> {
                    if (at.getX() < cp.getMinBlockX() || at.getX() > cp.getMaxBlockX() || at.getZ() < cp.getMinBlockZ() || at.getZ() > cp.getMaxBlockZ()) return;
                    BlockState there = level.getBlockState(at);
                    if (there.isAir() || wood && there.is(net.minecraft.tags.BlockTags.LEAVES)) level.setBlock(at, state, 2);
                });
            }
    }

    /** The tables on the sea floor: everywhere under the ice, most of them below the side hall. */
    private void standTables(WorldGenLevel level, ChunkPos cp) {
        int size = 40, reach = FrostReef.REACH;
        for (int i = Math.floorDiv(cp.getMinBlockX() - reach, size); i <= Math.floorDiv(cp.getMaxBlockX() + reach, size); i++)
            for (int j = Math.floorDiv(cp.getMinBlockZ() - reach, size); j <= Math.floorDiv(cp.getMaxBlockZ() + reach, size); j++) {
                int x = i * size + 4 + (int) (hash(i, 0, j, 0xC1) * (size - 8)), z = j * size + 4 + (int) (hash(i, 1, j, 0xC1) * (size - 8));
                if (hash(i, 2, j, 0xC1) > 0.55 + 0.4 * forest(left(wAt(x, z)))) continue;
                int bed = NONE, high = Integer.MAX_VALUE;
                boolean room = true;
                for (int k = 0; k < 9 && room; k++) {
                    double a = k * Math.PI / 4;
                    Col c = new Col(x + (k == 0 ? 0 : (int) (12 * Math.cos(a))), z + (k == 0 ? 0 : (int) (12 * Math.sin(a))));
                    room = c.in && c.v > 32 && c.fall == null && (c.rockTop == NONE || c.rockTop <= c.bed);
                    if (!room) break;
                    if (k == 0) bed = c.bed;
                    high = Math.min(high, (c.top == NONE ? WATER_Y - 4 : c.bottom) - 4 - bed);
                }
                if (!room || high < 11) continue;
                FrostReef reef = new FrostReef(x, bed, z, high, mix64(seed ^ i * 0x9E3779B97F4A7C15L ^ j * 0x632BE59BD9B4E019L));
                BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
                for (long at : reef.parts.keySet()) {
                    p.set(at);
                    if (p.getX() < cp.getMinBlockX() || p.getX() > cp.getMaxBlockX() || p.getZ() < cp.getMinBlockZ() || p.getZ() > cp.getMaxBlockZ()) continue;
                    if (level.getBlockState(p).is(Blocks.WATER)) level.setBlock(p, reef.state(at), 2);
                }
            }
    }

    /** Seagrass in meadows, and the tall kelp with the round leaves in groups. */
    private void onSeaFloor(WorldGenLevel level, BlockPos at, boolean table, Col c, RandomSource r) {
        double meadow = noise(c.x, c.z, 0xC2, 15) + 0.4 * noise(c.x, c.z, 0xC3, 5) + (table ? 0.75 : 0.35 * c.forest);
        float f = r.nextFloat();
        if (!level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP)) return;
        if (noise(c.x, c.z, 0xC4, 10) > (table ? 0.45 : 0.2) && f < 0.10F && level.getBlockState(at.above()).is(Blocks.WATER)) {
            if (f < 0.045F) FrostFlora.GIANT_PADDLE_KELP.get().plant(level, at, Direction.UP, table ? 3 + r.nextInt(3) : 4 + r.nextInt(8));
            else for (int i = 0; i < 2; i++) level.setBlock(at.above(i), FrostFlora.PADDLE_KELP.get().half(i == 1), 2);
        } else if (meadow > 0.1 && f > 0.42F) {
            // short at the edge of a meadow, ribbons as tall as houses in its middle
            double high = meadow - (table ? 0.4 : 0) + 0.5 * noise(c.x, c.z, 0xC5, 11);
            if (high > 0.62 && f > 0.80F) FrostFlora.GIANT_PALE_SEAGRASS.get().plant(level, at, Direction.UP, table ? 3 + r.nextInt(4) : 6 + r.nextInt(10));
            else if (high > 0.35 && f > 0.66F && level.getBlockState(at.above()).is(Blocks.WATER)) for (int i = 0; i < 2; i++) level.setBlock(at.above(i), FrostFlora.TALL_PALE_SEAGRASS.get().half(i == 1), 2);
            else level.setBlock(at, FrostFlora.PALE_SEAGRASS.get().defaultBlockState(), 2);
        }
    }

    /** Close to the open crack or to a bay, where bedrock would show. */
    private boolean exposed(Col c, int y) {
        if (c.v > MASK_V + 20) return false;
        for (int far = 3; far <= 9; far += 3) for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            int x = c.x + (int) Math.round(far * Math.cos(a)), z = c.z + (int) Math.round(far * Math.sin(a));
            if (mask.inside(x, y, z) || far == 9 && neighbour.at(x, y, z)) return true;
        }
        return mask.inside(c.x, y + 4, c.z) || mask.inside(c.x, y - 4, c.z);
    }

    private BlockState wallRock(int x, int y, int z) { return rock.pick(x, y, z); }

    private BlockState floorBlock(Col c, int y) {
        double n = noise(c.x, c.z, 0x61, 9) + 0.4 * noise(c.x, c.z, 0x62, 3);
        if (y < c.bed - 1) return wallRock(c.x, y, c.z);
        return n > 0.45 ? Blocks.GRAVEL.defaultBlockState() : n > 0.1 ? Blocks.CALCITE.defaultBlockState() : n > -0.35 ? Blocks.PACKED_ICE.defaultBlockState() : wallRock(c.x, y, c.z);
    }

    /** Dark rock with ice in its cracks and snow on it; all ice up in the roof. */
    private BlockState wallBlock(Col c, int y) {
        double high = smoothstep(30, 105, y - WATER_Y), n = noise(c.x + y * 0.22, c.z - y * 0.22, 0x63, 11) + 0.5 * noise(c.x - y * 0.16, c.z + y * 0.2, 0x64, 3.6);
        if (n > 0.55 - 0.45 * high) return Blocks.SNOW_BLOCK.defaultBlockState();
        if (n > 0.12 - 1.1 * high) return Blocks.PACKED_ICE.defaultBlockState();
        if (n > -0.02 - 1.1 * high) return Blocks.BLUE_ICE.defaultBlockState();
        return wallRock(c.x, y, c.z);
    }

    /** Closes the shell around the cave; its outermost layers are bedrock where they face the void. */
    private void seal(WorldGenLevel level, BlockPos.MutableBlockPos p, double v, boolean skin) {
        BlockState cur = level.getBlockState(p);
        boolean fluid = !cur.getFluidState().isEmpty();
        if (skin && v > 14 && !fluid) {
            if (!cur.is(Blocks.BEDROCK)) level.setBlock(p, Blocks.BEDROCK.defaultBlockState(), 2);
        } else if (cur.isAir() || fluid || cur.is(Blocks.BEDROCK)) {
            level.setBlock(p, wallRock(p.getX(), p.getY(), p.getZ()), 2);
        }
    }

    // ------------------------------------------------------------------ things that grow
    private void decorate(WorldGenLevel level, Col c) {
        RandomSource r = RandomSource.create(seed ^ c.x * 3129871L ^ c.z * 116129781L);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        double patch = noise(c.x, c.z, 0x71, 8);
        BlockState before = level.getBlockState(p.set(c.x, c.bed, c.z));
        for (int y = c.bed + 1; y <= c.ceilY + 1; y++) {
            BlockState here = level.getBlockState(p.set(c.x, y, c.z));
            boolean open = here.isAir();
            if (open && !before.isAir()) {
                if (before.is(Blocks.WATER)) {
                    if (y == WATER_Y + 1) onWater(level, p, c, r, patch);
                } else onGround(level, p.immutable(), before, c, r, patch);
            } else if (!open && before.isAir() && y > WATER_Y + 5 && here.isFaceSturdy(level, p, Direction.DOWN)) {
                if (r.nextFloat() < (y == c.ceilY + 1 ? 0.045F : 0.02F + 0.16F * (float) smoothstep(-0.1, 0.7, patch)) * (1 + 1.2F * (float) c.red)) icicle(level, p.below(), here, r);
            } else if (here.is(Blocks.WATER) && y < WATER_Y - 6 && (y == c.bed + 1 || before.is(FrostFlora.REEFCAP.get()))) {
                onSeaFloor(level, p.immutable(), y > c.bed + 1, c, r);
            } else if (here.is(Blocks.WATER) && y < WATER_Y - 9 && r.nextFloat() < 0.055F && noise(c.x + y * 0.7, c.z - y * 0.7, 0xC6, 12) > 0.1) {
                // out of the walls as well
                Direction out = Direction.from2DDataValue(r.nextInt(4));
                BlockPos wall = p.relative(out.getOpposite());
                if (level.getBlockState(wall).isFaceSturdy(level, wall, out)) FrostFlora.GIANT_PADDLE_KELP.get().plant(level, p.immutable(), out, 3 + r.nextInt(5));
            } else if (here.is(Blocks.WATER) && y > WATER_Y - 15 && y < WATER_Y - 1 && noise(c.x + y, c.z - y, 0x72, 9) > 0.05 && r.nextFloat() < 0.20F) {
                Direction out = Direction.from2DDataValue(r.nextInt(4));
                BlockPos wall = p.relative(out.getOpposite());
                BlockState on = level.getBlockState(wall);
                if (on.is(Blocks.PACKED_ICE) || on.is(Blocks.BLUE_ICE) || on.is(ModFrost.DEEP_ICE.get()) || on.is(Blocks.SNOW_BLOCK))
                    level.setBlock(p, ModFrost.COLD_CORAL_SHELF.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, out).setValue(BlockStateProperties.WATERLOGGED, true), 2);
            }
            before = here;
        }
        if (BayLamps.onGrid(c.x, c.z) && !(c.v < MASK_V && mask.inside(c.x, WATER_Y, c.z))) lamps(level, p, c);
        // the strands in front of a frozen fall keep the light of the grid out
        if (c.nearFall && Math.floorMod(c.x, 3) == 1 && Math.floorMod(c.z, 3) == 1) for (int y = c.ceilY - 3; y > WATER_Y + 14; y -= 9)
            if (level.getBlockState(p.set(c.x, y, c.z)).isAir()) level.setBlock(p, Blocks.LIGHT.defaultBlockState().setValue(BlockStateProperties.LEVEL, 13), 2);
    }

    /** Hidden lights along everything there is to see. The wide open middle of the cave gets none, and the sea only just under its surface. */
    private void lamps(WorldGenLevel level, BlockPos.MutableBlockPos p, Col c) {
        int tall = NONE, low = Integer.MAX_VALUE;      // the highest ground and the lowest roof around here
        for (int i = 0; i < 4; i++) {
            double x = c.x + 0.5 + (i == 0 ? 8 : i == 1 ? -8 : 0), z = c.z + 0.5 + (i == 2 ? 8 : i == 3 ? -8 : 0), v = vAt(x, z), w = wAt(x, z), rr = reach(x, z, v, w, 0);
            low = Math.min(low, rr >= 1 ? WATER_Y : ceiling(x, z, v, rr));
            if (v > 215) tall = Math.max(tall, WATER_Y + (int) massif(v, w, rough(x, z), 5));
        }
        if (c.tower != null && c.towerD < c.tower.r * 2.3) tall = Math.max(tall, c.tower.topY + 4);
        BlockState lamp = Blocks.LIGHT.defaultBlockState();
        // more of them further down, for what grows there
        for (int y = c.bed + 4; y < WATER_Y - 20; y += 8) if (level.getBlockState(p.set(c.x, y, c.z)).is(Blocks.WATER))
            level.setBlock(p, lamp.setValue(BlockStateProperties.LEVEL, 14).setValue(BlockStateProperties.WATERLOGGED, true), 2);
        int floor = NONE;
        for (int y = Math.max(c.bed + 1, WATER_Y - 16); y <= c.ceilY; y++) {
            BlockState s = level.getBlockState(p.set(c.x, y, c.z));
            if (s.is(Blocks.WATER)) {
                if (y == WATER_Y - 5 || y == WATER_Y - 16) level.setBlock(p, lamp.setValue(BlockStateProperties.LEVEL, y == WATER_Y - 5 ? 11 : 8).setValue(BlockStateProperties.WATERLOGGED, true), 2);
                floor = y;
                continue;
            }
            if (!s.isAir()) { floor = y; continue; }
            int up = y - floor;
            if (floor == NONE || up % 10 != 3) continue;
            if (up == 3 || up == 13 || y <= tall || y >= low - 4 || y > c.ceilY - 12) level.setBlock(p, lamp.setValue(BlockStateProperties.LEVEL, up == 3 ? 15 : 14), 2);
        }
        int y = c.ceilY - 3;
        if (level.getBlockState(p.set(c.x, y, c.z)).isAir()) level.setBlock(p, lamp.setValue(BlockStateProperties.LEVEL, 11), 2);
    }

    private void onWater(WorldGenLevel level, BlockPos.MutableBlockPos p, Col c, RandomSource r, double patch) {
        if (c.laced && noise(c.x, c.z, 0x73, 5) > -0.55) level.setBlock(p, ModFrost.FROSTLACE.get().defaultBlockState(), 2);
        else if (c.v > 30 && patch > 0.42 && r.nextFloat() < 0.10F) level.setBlock(p, ModFrost.DRIFT_BLOSSOM.get().defaultBlockState(), 2);
    }

    private void onGround(WorldGenLevel level, BlockPos at, BlockState ground, Col c, RandomSource r, double patch) {
        float f = r.nextFloat();
        if (ground.is(ModFrost.MOSSY_ICE.get())) {
            Block plant = f < 0.30F ? ModFrost.FROST_SEDGE.get() : f < 0.48F ? ModFrost.RIME_FERN.get() : f < 0.60F ? ModFrost.STAR_BLOSSOM.get() : f < 0.67F ? ModFrost.ICE_ORCHID.get() : null;
            if (f > 0.96F) level.setBlock(at, ModFrost.RIME_ROOT_CROP.get().defaultBlockState().setValue(BlockStateProperties.AGE_3, 1 + r.nextInt(3)), 2);
            else if (plant != null && c.towerD < c.tower.r * 0.85) level.setBlock(at, plant.defaultBlockState(), 2);
            if (noise(c.x, c.z, 0x74, 4) > -0.1) for (int i = 1 + r.nextInt(3), n = i + 2 + r.nextInt(5); i < n; i++) ivy(level, at.above(i));
            return;
        }
        if (!ground.is(Blocks.SNOW_BLOCK) || at.getY() > WATER_Y + LIFT + 12 && c.rockTop == NONE) return;
        if (c.forest > 0.4) {
            double red = redTrees(c.x, c.z, left(c.w));
            if (patch > -0.2 && f < 0.10F) level.setBlock(at, (r.nextFloat() < red ? FrostFlora.SANGFIR_SHRUB : FrostFlora.HOAR_TWIGS).get().defaultBlockState(), 2);
            else if (f > 0.9985F) level.setBlock(at, ModFrost.FROSTCUP.get().defaultBlockState(), 2);
            return;
        }
        boolean shore = c.lake && c.rr > 0.80 && c.v > 24;
        if (shore ? patch > 0.12 && f < 0.42F : patch > 0.66 && f < 0.20F) level.setBlock(at, ModFrost.SNOW_FOAM.get().defaultBlockState(), 2);
        else if (patch < -0.25 && f > (shore ? 0.985F : 0.9965F)) level.setBlock(at, ModFrost.FROSTCUP.get().defaultBlockState(), 2);
    }

    /** Ivy on whatever wall stands beside this spot. */
    private static void ivy(WorldGenLevel level, BlockPos at) {
        if (!level.getBlockState(at).isAir()) return;
        BlockState s = ModFrost.FROST_IVY.get().defaultBlockState();
        boolean any = false;
        for (Direction d : Direction.values()) {
            if (d == Direction.DOWN || !level.getBlockState(at.relative(d)).isFaceSturdy(level, at.relative(d), d.getOpposite())) continue;
            s = s.setValue(MultifaceBlock.getFaceProperty(d), true);
            any = true;
        }
        if (any) level.setBlock(at, s, 2);
    }

    private static void icicle(WorldGenLevel level, BlockPos at, BlockState from, RandomSource r) {
        boolean red = from.is(FrostFlora.CRIMSON_ICE.get()) || from.is(FrostFlora.DEEP_CRIMSON_ICE.get()) || from.is(FrostFlora.CRIMSON_GLACIER_ICE.get()) || from.is(FrostFlora.BLUSH_ICE.get());
        int len = 1 + r.nextInt(red ? 5 : 3) + (r.nextInt(4) == 0 ? 1 : 0);
        for (int i = 0; i < len; i++) if (!level.getBlockState(at.below(i)).isAir()) { len = i; break; }
        for (int i = 0; i < len; i++) level.setBlock(at.below(i), (red ? FrostFlora.CRIMSON_ICICLE : ModFrost.ICICLE).get().part(i, len), 2);
    }

    private void paintBiome(WorldGenLevel level, ChunkPos cp) {
        Holder<Biome> biome = level.registryAccess().lookupOrThrow(Registries.BIOME).get(BIOME).orElse(null);
        if (biome == null) return;
        ChunkAccess chunk = level.getChunk(cp.x(), cp.z());
        boolean[] here = new boolean[16];
        boolean any = false;
        for (int i = 0; i < 16; i++) {
            int x = cp.getMinBlockX() + (i >> 2) * 4 + 2, z = cp.getMinBlockZ() + (i & 3) * 4 + 2;
            Col c = new Col(x, z);
            // ends where the open rift begins, so the lake's colour does not spill over the sea outside
            here[i] = !c.blocked && c.rr <= 1.05 && !(c.v < MASK_V && mask.inside(x, WATER_Y, z));
            any |= here[i];
        }
        if (!any) return;
        int qx0 = QuartPos.fromBlock(cp.getMinBlockX()), qz0 = QuartPos.fromBlock(cp.getMinBlockZ()), lo = WATER_Y - DEPTH - 6, hi = WATER_Y + (int) ROOF + 12;
        chunk.fillBiomesFromNoise((qx, qy, qz, sampler) -> {
            int y = QuartPos.toBlock(qy);
            return y >= lo && y <= hi && here[(qx - qx0) * 4 + qz - qz0] ? biome : chunk.getNoiseBiome(qx, qy, qz);
        }, null);
    }

    // ------------------------------------------------------------------ math
    private static double sq(double v) { return v * v; }

    private static double clamp(double v, double lo, double hi) { return v < lo ? lo : v > hi ? hi : v; }

    /** Also works with e0 > e1 (falling edge). */
    private static double smoothstep(double e0, double e1, double v) {
        double t = clamp((v - e0) / (e1 - e0), 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static long mix64(long z) {
        z += 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    private float hash(int x, int y, int z, long salt) {
        long h = mix64(seed ^ salt ^ x * 0x632BE59BD9B4E019L);
        h = mix64(h ^ y * 0x9E3779B97F4A7C15L);
        h = mix64(h ^ z * 0x85157AF5L);
        return ((h >>> 40) & 0xFFFFFFL) / (float) 0x1000000;
    }

    /** 2D value noise in [-1, 1]. */
    private double noise(double x, double z, long salt, double scale) {
        double gx = x / scale, gz = z / scale;
        int x0 = (int) Math.floor(gx), z0 = (int) Math.floor(gz);
        double sx = gx - x0, sz = gz - z0;
        sx = sx * sx * (3 - 2 * sx);
        sz = sz * sz * (3 - 2 * sz);
        double a = hash(x0, 0, z0, salt), b = hash(x0 + 1, 0, z0, salt), c = hash(x0, 0, z0 + 1, salt), d = hash(x0 + 1, 0, z0 + 1, salt);
        double near = a + (b - a) * sx, far = c + (d - c) * sx;
        return (near + (far - near) * sz) * 2 - 1;
    }
}
