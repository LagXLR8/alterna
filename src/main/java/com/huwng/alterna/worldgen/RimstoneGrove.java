package com.huwng.alterna.worldgen;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.entity.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.ChunkAccess;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Rimstone Grove - a bright sea-cave in the crack wall facing the Fungite Bay. Turquoise pools held
 * in by curving rimstone dams climb in terraces from the rift sea (Y -350) to the back wall, spilling
 * into one another; giant fluted trunks stand among them and widen upward until they carry the roof.
 *
 * FIRST PASS: vanilla blocks only, like the Fungite Bay before it. Custom blocks once the shape is approved.
 *
 * Everything is a pure function of world position plus the grove's fixed layout (pools, trees, falls),
 * so every chunk builds only its own 16x16 columns and the seams line up. It runs in the late pass
 * (GiantCrackParams.placeGobletTrees) after every crack has finished carving.
 *
 * Layout: the floor is a bubble diagram. Each {@link Site} owns the columns that are closest to it
 * measured in its own radii, which makes the borders arcs; a border next to a pool becomes a dam as
 * high as the higher of the two waters. All water is placed at rest (pools are sources, falls are the
 * states vanilla settles on), so nothing starts to flow when a chunk is visited.
 */
public final class RimstoneGrove {
    public static final ResourceKey<Biome> BIOME = ResourceKey.create(Registries.BIOME, Alterna.id("rimstone_grove"));
    public static final int WATER_Y = FungiteBay.WATER_Y;
    private static final int SHELL = 7;         // shell thickness; the outer BEDROCK_SKIN blocks are bedrock
    private static final int BEDROCK_SKIN = 2;
    private static final double MASK_DV = 40;   // past this far behind the crack wall we are never inside the crack
    private static final double MOUTH = 42;     // how far in front of the (smoothed) wall leftover wall rock is cleared
    private static final double SKIN_MIN_DV = 6;
    private static final int NONE = Integer.MIN_VALUE;

    private enum Kind { SEA, POOL, GARDEN, TREE }

    private enum Zone { SEA, POOL, CREST, EDGE, SKIRT, LAND, ROCK, CHANNEL }

    /** One cell of the floor. level = height of its water (or ground) above WATER_Y. */
    private record Site(double x, double z, double r, Kind kind, int level) {}

    /** A trunk: waist radius rb just above the ground, rt under the roof. */
    private record Tree(double x, double z, int groundY, int topY, double rb, double rt, double leanX, double leanZ,
                        double phase, double warm, long seed, boolean big) {}

    /** A ragged curtain of water dropping out of the roof into a pool: r = half its length, (ax, az) = the way it runs. */
    private record RoofFall(double x, double z, double r, double ax, double az, double thick, int topY) {}

    /** A column changed by a spill between two pools: a notch in the dam, or the fall in front of it. */
    private record Spill(boolean channel, int waterY, int floorY, int fallTopY) {}

    /** Things that are easier to draw once than to test per block: roots, frond tufts, shelf fungi, small palms. */
    private static final byte ROOT = 1, FROND = 2, FROND_STEM = 3, SHELF = 4, PALM_STEM = 5, PALM_LEAF = 6;
    /** Replace the ground instead of filling open space. */
    private static final byte VENT = 10, CHIMNEY = 11, CRUST = 12;

    private record Details(Map<Long, Spill> spills, RoofFall[] roofFalls, Map<Long, Map<BlockPos, Byte>> extras, BlockPos lookout) {}

    private final double cx, cz, cosO, sinO;
    private final int side;
    private final double a0, halfLen;
    private final double wallA0;
    private final double[] wallB, backB;  // the wall at the mouth, and an evened-out copy the back of the cave follows
    private final double depthIn, front, dMid, dHalf, ceilH;
    private final long seed;
    private final double basinX, basinZ;
    private final double[][] mounds;     // {x, z, radius, height}
    private final Site[] sites;
    private final Tree[] trees;
    private final int minX, maxX, minZ, maxZ;
    private volatile Details details;
    private final FungiteBay.CrackMask mask;
    private final FungiteBay.RockPicker rock;

    /**
     * @param wallA0 local-A of wallB[0]
     * @param wallB  distance from the crack centre line to its wall on this side, sampled every block along A
     * @param mask   the open space of the crack itself
     * @param rock   the crack's own wall rock
     */
    public RimstoneGrove(double cx, double cz, double cosO, double sinO, int side, double a0, double halfLen,
                         double wallA0, double[] wallB, long seed, FungiteBay.CrackMask mask, FungiteBay.RockPicker rock) {
        this.cx = cx; this.cz = cz; this.cosO = cosO; this.sinO = sinO; this.side = side;
        this.a0 = a0; this.halfLen = halfLen; this.wallA0 = wallA0;
        this.wallB = smoothed(wallB, 8);
        this.backB = smoothed(wallB, 70);
        this.seed = seed;
        this.mask = mask;
        this.rock = rock;
        RandomSource r = RandomSource.create(seed);
        this.depthIn = 142 + r.nextDouble() * 12;
        this.front = 24;
        this.dMid = (depthIn - front) / 2.0;
        this.dHalf = (depthIn + front) / 2.0;
        this.ceilH = 72 + r.nextDouble() * 6;

        double[] b = at((r.nextDouble() * 2 - 1) * 0.16, 0.40 + r.nextDouble() * 0.05);
        this.basinX = b[0]; this.basinZ = b[1];
        this.mounds = new double[3][];
        for (int i = 0; i < mounds.length; i++) {
            double u = (i == 0 ? -1 : i == 1 ? 1 : r.nextBoolean() ? 1 : -1) * (0.36 + r.nextDouble() * 0.34);
            double[] m = at(u, 0.42 + r.nextDouble() * 0.28);
            mounds[i] = new double[]{m[0], m[1], 17 + r.nextDouble() * 9, 7 + r.nextDouble() * 5};
        }

        List<Site> sl = new ArrayList<>();
        List<Tree> tl = new ArrayList<>();
        // the big basin everything else is arranged around
        sl.add(new Site(basinX, basinZ, 30 + r.nextDouble() * 5, Kind.POOL, 3 + r.nextInt(3)));
        // the row of great trunks at the mouth, then the ones further in
        addTrees(r, sl, tl, 5, true, 0.10, 0.24);
        addTrees(r, sl, tl, 11, true, 0.26, 0.86);
        addTrees(r, sl, tl, 8, false, 0.12, 0.90);
        addSites(r, sl, 5, 19, 26, 0.24, 0.80, Kind.POOL);
        addSites(r, sl, 9, 7, 11, 0.26, 0.92, Kind.GARDEN);
        addSites(r, sl, 34, 11, 17, 0.12, 0.96, Kind.POOL);
        addSites(r, sl, 40, 13, 17, -0.24, 0.12, Kind.SEA);
        addSites(r, sl, 170, 6, 10, 0.08, 1.02, Kind.POOL);
        this.sites = sl.toArray(new Site[0]);
        this.trees = tl.toArray(new Tree[0]);

        double mnX = Double.MAX_VALUE, mxX = -Double.MAX_VALUE, mnZ = Double.MAX_VALUE, mxZ = -Double.MAX_VALUE;
        for (double la = a0 - halfLen - SHELL - 4; la <= a0 + halfLen + SHELL + 4; la += 4) {
            for (double dv = -MOUTH - 4; dv <= depthIn + SHELL + 8; dv += 8) {
                double[] p = world(la, dv);
                mnX = Math.min(mnX, p[0]); mxX = Math.max(mxX, p[0]); mnZ = Math.min(mnZ, p[1]); mxZ = Math.max(mxZ, p[1]);
            }
        }
        this.minX = (int) Math.floor(mnX) - 12; this.maxX = (int) Math.ceil(mxX) + 12;
        this.minZ = (int) Math.floor(mnZ) - 12; this.maxZ = (int) Math.ceil(mxZ) + 12;
    }

    // ------------------------------------------------------------------ layout
    private static double[] smoothed(double[] a, int reach) {
        double[] out = new double[a.length];
        for (int k = 0; k < a.length; k++) {
            double sum = 0; int n = 0;
            for (int q = Math.max(0, k - reach); q <= Math.min(a.length - 1, k + reach); q++) { sum += a[q]; n++; }
            out[k] = sum / n;
        }
        return out;
    }

    /** Depth behind the wall of a point b blocks from the crack's centre line; kinks in the wall fade out further in. */
    private double depthAt(double la, double b) {
        double near = sample(wallB, la);
        return b - near - (sample(backB, la) - near) * smoothstep(5, 115, b - near);
    }

    /** World position of (along the crack, depth behind its wall): depthAt() turned round. */
    private double[] world(double la, double dv) {
        double lo = sample(wallB, la) + dv - 90, hi = lo + 180;
        for (int i = 0; i < 24; i++) {
            double m = (lo + hi) / 2;
            if (depthAt(la, m) < dv) lo = m; else hi = m;
        }
        double lb = side * lo;
        return new double[]{cx + la * cosO - lb * sinO, cz + la * sinO + lb * cosO};
    }

    private double[] at(double u, double w) {
        return world(a0 + u * halfLen, w * depthIn);
    }

    /** 0 in the middle of the cave, 1 at its walls. */
    private double shape(double u, double w) {
        return Math.sqrt(sq(sq(u)) + sq((w * depthIn - dMid) / dHalf));
    }

    /** Height of the terraces above the sea, before it is cut into pools. */
    private double terraceHeight(double x, double z) {
        double dx = x - cx, dz = z - cz;
        double la = dx * cosO + dz * sinO, lb = -dx * sinO + dz * cosO;
        double t = clamp((depthAt(la, side * lb) / depthIn - 0.17) / 0.76, 0, 1.1);
        double h = (24 + 6 * noise(x, z, 0x101, 70)) * Math.pow(t, 1.25) + 2.5 * t * noise(x, z, 0x102, 26);
        double d2 = sq(x - basinX) + sq(z - basinZ);
        h *= 1 - 0.7 * Math.exp(-d2 / sq(46.0));
        for (double[] m : mounds) h += m[3] * Math.exp(-(sq(x - m[0]) + sq(z - m[1])) / sq(m[2])) * smoothstep(0.02, 0.2, t);
        return Math.max(0, h);
    }

    private boolean fits(List<Site> list, double x, double z, double r, double tight) {
        for (Site o : list) if (sq(o.x - x) + sq(o.z - z) < sq((o.r + r) * tight)) return false;
        return true;
    }

    private void addSites(RandomSource r, List<Site> out, int want, double rMin, double rMax, double w0, double w1, Kind kind) {
        int got = 0;
        for (int tries = 0; tries < want * 40 && got < want; tries++) {
            double u = (r.nextDouble() * 2 - 1), w = w0 + r.nextDouble() * (w1 - w0);
            double rad = rMin + r.nextDouble() * (rMax - rMin);
            if (shape(u, w) > 1.02) continue;
            double[] p = at(u, w);
            if (!fits(out, p[0], p[1], rad, 0.84)) continue;
            int level = kind == Kind.SEA ? 0 : (int) Math.round(terraceHeight(p[0], p[1]));
            if (kind == Kind.GARDEN) level += 1;
            out.add(new Site(p[0], p[1], rad, kind, level));
            got++;
        }
    }

    private void addTrees(RandomSource r, List<Site> out, List<Tree> tl, int want, boolean big, double w0, double w1) {
        int got = 0;
        for (int tries = 0; tries < want * 60 && got < want; tries++) {
            double u = (r.nextDouble() * 2 - 1) * 0.93, w = w0 + r.nextDouble() * (w1 - w0);
            double nr = shape(u, w);
            if (nr > 0.90) continue;
            double[] p = at(u, w);
            double rb = big ? 4.6 + r.nextDouble() * 2.2 : 2.2 + r.nextDouble() * 1.0;
            double rt = big ? 10.5 + r.nextDouble() * 5.5 : 5.5 + r.nextDouble() * 2.5;
            double cell = rb + (big ? 5.0 : 3.6) + r.nextDouble() * 2;
            if (!fits(out, p[0], p[1], cell, 0.92)) continue;
            boolean clash = false;
            for (Tree o : tl) if (Math.sqrt(sq(o.x - p[0]) + sq(o.z - p[1])) < (o.rt + rt) * 1.1 + 6) clash = true;
            if (clash) continue;
            int level = (int) Math.round(terraceHeight(p[0], p[1])) + 1 + r.nextInt(2);
            int top = WATER_Y + 1 + (int) (ceilH * dome(nr)) + 3;
            if (top - (WATER_Y + level) < 18 || !roofed(p[0], p[1], rt, top + 1)) continue;
            double a = r.nextDouble() * Math.PI * 2, lean = r.nextDouble() * (big ? 5 : 7);
            out.add(new Site(p[0], p[1], cell, Kind.TREE, level));
            tl.add(new Tree(p[0], p[1], WATER_Y + level, top, rb, rt, Math.cos(a) * lean, Math.sin(a) * lean,
                    r.nextDouble() * Math.PI * 2, r.nextDouble() * Math.PI * 2, r.nextLong(), big));
            got++;
        }
    }

    /** Is there rock over this spot, or does the crack open above it? */
    private boolean roofed(double x, double z, double reach, int y) {
        for (int k = 0; k < 9; k++) {
            double a = k * Math.PI / 4, d = k == 8 ? 0 : reach;
            if (mask.inside((int) Math.floor(x + Math.cos(a) * d), y, (int) Math.floor(z + Math.sin(a) * d))) return false;
        }
        return true;
    }

    private static double dome(double r) {
        return Math.pow(Math.max(0, 1 - r * r), 0.36);
    }

    private double sample(double[] wall, double la) {
        double f = la - wallA0;
        int i = (int) Math.floor(f);
        if (i < 0) return wall[0];
        if (i >= wall.length - 1) return wall[wall.length - 1];
        double t = f - i;
        return wall[i] * (1 - t) + wall[i + 1] * t;
    }

    /** A dam over the big basin with a view of the sea (for the /findgrove debug command). */
    public BlockPos center() { return details().lookout; }

    /** Along the grove and below its roof, on either side of the crack. */
    boolean besideMouth(double x, double y, double z) {
        return y <= WATER_Y + ceilH + 6 && Math.abs((x - cx) * cosO + (z - cz) * sinO - a0) <= halfLen + 6;
    }

    /** In the opening towards the crack or just in front of it; giant vines on the wall above stop here. */
    boolean coversMouth(double x, double y, double z) {
        double dx = x - cx, dz = z - cz;
        return besideMouth(x, y, z) && depthAt(dx * cosO + dz * sinO, side * (-dx * sinO + dz * cosO)) > -34;
    }

    /** Half of the grove's extent along the crack, in blocks (used to keep bridges/ledges away). */
    public double halfSpan() { return halfLen + SHELL + 10; }

    public boolean mightAffect(ChunkPos cp) {
        return cp.getMaxBlockX() >= minX && cp.getMinBlockX() <= maxX
                && cp.getMaxBlockZ() >= minZ && cp.getMinBlockZ() <= maxZ;
    }

    /** Inside the cave, for things that belong on the crack's own walls only. */
    public boolean occupies(int x, int y, int z) {
        if (x < minX || x > maxX || z < minZ || z > maxZ) return false;
        Col col = new Col(x, z, sites);
        return col.in && y <= col.ceilY + 1;
    }

    // ------------------------------------------------------------------ column shape
    private final class Col {
        final double r, rOuter, dv;
        final boolean in;
        final int ceilY, envTop;
        int envBot;
        int g, wt = NONE;       // top solid block; top water block
        Site site;
        Zone zone;
        double bd;              // rough distance to the nearest border of the cell
        double rim;             // half width of the dam here
        int fallTop = NONE;     // falling water above wt up to here

        Col(int x, int z, Site[] near) {
            double px = x + 0.5, pz = z + 0.5;
            double dx = px - cx, dz = pz - cz;
            double la = dx * cosO + dz * sinO;
            double lb = -dx * sinO + dz * cosO;
            dv = depthAt(la, side * lb);
            double wob = 1.0 + 0.06 * noise(x, z, 0x11, 45.0) + 0.03 * noise(x, z, 0x12, 14.0);
            // towards the crack the cave keeps the height it has at the wall, so its mouth is always open
            double d = Math.max(dv, 0) - dMid;
            boolean reached = dv > -MOUTH;
            r = reached ? Math.sqrt(sq(sq((la - a0) / halfLen)) + sq(d / dHalf)) / wob : 9;
            rOuter = reached ? Math.sqrt(sq(sq((la - a0) / (halfLen + SHELL))) + sq(d / (dHalf + SHELL))) / wob : 9;
            in = r <= 1.0;
            double cn = noise(x, z, 0x33, 9.0) * 2.2 + noise(x, z, 0x34, 28.0) * 3.0;
            ceilY = (int) Math.floor(WATER_Y + 1 + (ceilH + cn) * dome(r));
            int ceilOuter = (int) Math.floor(WATER_Y + 1 + (ceilH + SHELL + cn) * dome(rOuter));
            envTop = in ? Math.max(ceilY + SHELL, ceilOuter) : Math.max(ceilOuter, WATER_Y + 2);
            // the rock under the terraces follows them, deep enough to hold every pool
            double h = terraceHeight(px, pz);
            envBot = WATER_Y - 24 + (int) Math.floor(Math.max(0, h - 8) * 0.75);
            if (!in) {
                g = envTop;
                zone = Zone.LAND;
                return;
            }
            floor(x, z, px, pz, near);
        }

        private void floor(int x, int z, double px, double pz, Site[] near) {
            double wx = px + 4.2 * noise(x, z, 0x41, 19.0) + 1.3 * noise(x, z, 0x42, 7.0);
            double wz = pz + 4.2 * noise(x, z, 0x43, 19.0) + 1.3 * noise(x, z, 0x44, 7.0);
            Site s1 = null, s2 = null;
            double q1 = 1e18, q2 = 1e18;
            for (Site s : near) {
                double q = (sq(s.x - wx) + sq(s.z - wz)) / (s.r * s.r);
                if (q < q1) { q2 = q1; s2 = s1; q1 = q; s1 = s; }
                else if (q < q2) { q2 = q; s2 = s; }
            }
            if (s1 == null || s2 == null || dv < 5) {
                sea(x, z);
                if (s1 != null && s1.kind == Kind.SEA) site = s1;
                return;
            }
            site = s1;
            bd = (Math.sqrt(q2) - Math.sqrt(q1)) / (1 / s1.r + 1 / s2.r);
            boolean wet1 = s1.kind == Kind.POOL || s1.kind == Kind.SEA, wet2 = s2.kind == Kind.POOL || s2.kind == Kind.SEA;
            rim = 1.25 + 1.5 * smoothstep(-0.7, 0.8, noise(x, z, 0x45, 17.0));
            int hi = Math.max(s1.level, s2.level);
            boolean seaBorder = s1.kind == Kind.SEA && s2.kind == Kind.SEA;
            if ((wet1 || wet2) && !seaBorder && bd < rim) {
                boolean crest = bd < rim * (0.52 + 0.2 * noise(x, z, 0x46, 5.0));
                int add = crest ? 1 : 0;
                if (hi == 0) {
                    // reef rings around the pools at sea level are worn through in places
                    double worn = noise(x, z, 0x47, 11.0);
                    add = worn < -0.25 ? -2 : worn < 0.05 ? -1 : add;
                }
                g = WATER_Y + hi + add;
                zone = crest ? Zone.CREST : Zone.EDGE;
                if (add < 0) { wt = WATER_Y; zone = Zone.POOL; }
                return;
            }
            if (s1.kind == Kind.SEA) { sea(x, z); return; }
            double over = Math.max(0, bd - rim);
            // foot of the dam on its low side
            int skirt = NONE;
            int drop = hi - s1.level;
            if (wet2 && drop >= 2) {
                double sw = Math.min(5.0, 0.32 * drop + 0.7) * (0.65 + 0.55 * (0.5 + 0.5 * noise(x, z, 0x48, 3.5)));
                double t = over / sw;
                if (t < 1) skirt = WATER_Y + s1.level + (int) Math.round(drop * Math.pow(1 - t, 1.5)) - 1;
            }
            if (s1.kind == Kind.POOL) {
                int level = WATER_Y + s1.level;
                double deep = clamp(1.5 + s1.r * 0.30, 2, 11);
                double inner = smoothstep(0, s1.r * 0.55, over);
                int depth = Math.max(1, (int) Math.round(1 + deep * inner + 1.2 * inner * noise(x, z, 0x49, 8.0)));
                g = level - depth;
                wt = level;
                zone = Zone.POOL;
                if (skirt > g) {
                    g = skirt;
                    if (g >= level) { wt = NONE; zone = Zone.SKIRT; }
                }
                // knots of pale rock breaking the surface of the larger pools
                if (s1.r > 13 && over > 2.5) {
                    double k = noise(x, z, 0x4A, 6.5) + 0.75 * noise(x, z, 0x4B, 21.0);
                    if (k > 0.78) {
                        int top = level - 2 + (int) Math.round((k - 0.78) * 12);
                        if (top > g) { g = Math.min(top, level + 2); zone = Zone.ROCK; if (g >= level) wt = NONE; }
                    }
                }
                return;
            }
            // dry ground: gardens and the mounds the trees stand on
            zone = Zone.LAND;
            double swell = s1.kind == Kind.GARDEN ? 1.6 * smoothstep(0, 5, over) + 0.9 * noise(x, z, 0x4C, 6.0) : 0;
            if (s1.kind == Kind.TREE) swell = 2.4 * Math.exp(-(sq(s1.x - px) + sq(s1.z - pz)) / sq(s1.r * 0.75)) + 0.5 * noise(x, z, 0x4C, 5.0);
            g = Math.max(WATER_Y + s1.level + (int) Math.round(swell), skirt);
        }

        private void sea(int x, int z) {
            // a shallow shelf inside, a reef slope in front of the wall that sinks out of sight towards the open rift
            double d = 3.0 + 6.0 * (1 - smoothstep(4, 30, dv)) + 30.0 * smoothstep(6, -MOUTH, dv)
                    + 24.0 * smoothstep(0.84, 1.0, r) * smoothstep(26, 2, dv)
                    + (1.6 + 2.4 * smoothstep(4, -20, dv)) * noise(x, z, 0x4D, 11.0);
            g = WATER_Y - Math.max(1, (int) Math.round(d));
            envBot = Math.min(envBot, g - 27);
            wt = WATER_Y;
            zone = Zone.SEA;
            bd = 10;
        }

        /** How deep the reef reaches where it stands free in the rift: a thinning ledge, ragged underneath. */
        boolean reef(int x, int y, int z) {
            return y > g - (7 + 15 * smoothstep(-MOUTH, 8, dv) + 4 * noise(x, z, 0x4E, 7.0));
        }

        boolean open(int y) { return in && y > g && y <= ceilY; }
    }

    /** Pool water may only touch rock or water of its own height; anything else turns the column into dam. */
    private static boolean leaks(Col c, Col... around) {
        if (!c.in || c.wt == NONE || c.wt <= WATER_Y) return false;
        for (Col n : around) {
            boolean holds = n.in ? n.g >= c.wt || n.wt == c.wt : n.dv >= MASK_DV;
            if (!holds) return true;
        }
        return false;
    }

    private static void makeDam(Col c) {
        c.g = c.wt;
        c.wt = NONE;
        c.zone = Zone.EDGE;
    }

    /** Columns looked up while the falls and roots are laid out: as shaped, and with leaks closed. */
    private final class Survey {
        private final Map<Long, Col> raw = new HashMap<>(), finished = new HashMap<>();

        Col raw(int x, int z) {
            return raw.computeIfAbsent(key(x, z), k -> new Col(x, z, sites));
        }

        Col at(int x, int z) {
            Col done = finished.get(key(x, z));
            if (done != null) return done;
            Col c = raw(x, z);
            if (leaks(c, raw(x + 1, z), raw(x - 1, z), raw(x, z + 1), raw(x, z - 1))) {
                c = new Col(x, z, sites);
                makeDam(c);
            }
            finished.put(key(x, z), c);
            return c;
        }
    }

    private static long key(int x, int z) { return ((long) x << 32) ^ (z & 0xFFFFFFFFL); }

    // ------------------------------------------------------------------ falls, roots, fronds (built on first use)
    private Details details() {
        Details d = details;
        if (d != null) return d;
        synchronized (this) {
            if (details == null) details = buildDetails();
            return details;
        }
    }

    private Details buildDetails() {
        RandomSource r = RandomSource.create(seed ^ 0xD37A115L);
        Survey survey = new Survey();
        Map<Long, Spill> spills = new HashMap<>();
        RoofFall[] roof = buildRoofFalls(r, survey);
        buildSpills(r, survey, spills);
        Map<Long, Map<BlockPos, Byte>> extras = new HashMap<>();
        for (Tree t : trees) buildTreeExtras(t, survey, extras);
        buildPalms(r, survey, extras);
        buildVents(r, survey, extras, roof, spills);
        return new Details(spills, roof, extras, findLookout(survey));
    }

    private BlockPos findLookout(Survey survey) {
        // from behind the basin, on the first dam that has open air over it
        double[] in = world(0, 1), out = world(0, 0);
        double ix = in[0] - out[0], iz = in[1] - out[1];
        for (double d = 26; d < 60; d += 1) for (double s = 0; s < 14; s += 2) {
            int x = (int) Math.floor(basinX + ix * d - iz * s), z = (int) Math.floor(basinZ + iz * d + ix * s);
            Col c = survey.at(x, z);
            if ((c.zone == Zone.CREST || c.zone == Zone.EDGE) && c.ceilY - c.g > 20 && nearestTrunk(x, z) > 9) {
                return new BlockPos(x, c.g + 1, z);
            }
        }
        return BlockPos.containing(basinX, WATER_Y + 8, basinZ);
    }

    private double nearestTrunk(double x, double z) {
        double best = 1e9;
        for (Tree t : trees) best = Math.min(best, Math.sqrt(sq(t.x - x) + sq(t.z - z)) - t.rb);
        return best;
    }

    private RoofFall[] buildRoofFalls(RandomSource r, Survey survey) {
        List<RoofFall> out = new ArrayList<>();
        for (Site s : sites) {
            if (s.kind != Kind.POOL || s.r < 11 || s.level < 1 || out.size() >= 9) continue;
            boolean main = out.isEmpty() && s.x == basinX;
            if (!main && r.nextFloat() > 0.5f) continue;
            for (int tries = 0; tries < 14; tries++) {
                double rad = main ? 5.5 : 2.0 + r.nextDouble() * 2.6;
                double a = r.nextDouble() * Math.PI * 2, d = r.nextDouble() * s.r * 0.6;
                double x = s.x + Math.cos(a) * d, z = s.z + Math.sin(a) * d;
                if (!roofFallFits(s, x, z, rad, survey)) continue;
                int hi = NONE, lo = Integer.MAX_VALUE;
                for (int qx = -7; qx <= 7; qx++) for (int qz = -7; qz <= 7; qz++) {
                    if (qx * qx + qz * qz > sq(rad + 1.5)) continue;
                    int c = survey.raw((int) Math.floor(x) + qx, (int) Math.floor(z) + qz).ceilY;
                    hi = Math.max(hi, c); lo = Math.min(lo, c);
                }
                if (hi - lo > SHELL - 3 || lo - WATER_Y - s.level < 16 || !roofed(x, z, rad + 2, hi + 1)) continue;
                double run = r.nextDouble() * Math.PI;
                out.add(new RoofFall(x, z, rad, Math.cos(run), Math.sin(run), main ? 0.95 : 0.55 + r.nextDouble() * 0.35, hi + 1));
                break;
            }
        }
        return out.toArray(new RoofFall[0]);
    }

    private boolean roofFallFits(Site s, double x, double z, double rad, Survey survey) {
        for (Tree t : trees) if (Math.sqrt(sq(t.x + t.leanX - x) + sq(t.z + t.leanZ - z)) < t.rt * 1.45 + rad + 2) return false;
        int k = (int) Math.ceil(rad + 2);
        for (int qx = -k; qx <= k; qx++) for (int qz = -k; qz <= k; qz++) {
            if (qx * qx + qz * qz > sq(rad + 1.8)) continue;
            Col c = survey.raw((int) Math.floor(x) + qx, (int) Math.floor(z) + qz);
            if (!c.in || c.site != s || c.wt == NONE || c.wt - c.g < 2) return false;
        }
        return true;
    }

    private boolean inCurtain(RoofFall f, double fx, double fz, int x, int z) {
        double along = fx * f.ax + fz * f.az, across = -fx * f.az + fz * f.ax;
        across += 1.1 * Math.sin(along * 0.45 + f.x); // a gentle curve
        double end = Math.abs(along) / f.r;
        if (end > 1) return false;
        return Math.abs(across) < f.thick * (1.15 - 0.6 * end * end) + 0.5 * noise(x, z, 0x58, 1.6)
                && noise(x, z, 0x5D, 1.9) > -0.30 + 0.4 * end;
    }

    /** Notches in the dams with water running over them, wherever the next pool is a good step lower. */
    private void buildSpills(RandomSource r, Survey survey, Map<Long, Spill> spills) {
        int made = 0;
        for (Site a : sites) {
            if (a.kind != Kind.POOL || a.level < 1) continue;
            for (Site b : sites) {
                if (b.kind != Kind.POOL && b.kind != Kind.SEA) continue;
                int drop = a.level - b.level;
                double gap = Math.sqrt(sq(a.x - b.x) + sq(a.z - b.z));
                if (drop < 2 || gap > (a.r + b.r) * 1.35 || made >= 90) continue;
                if (r.nextFloat() > (drop >= 4 ? 0.95f : 0.7f)) continue;
                for (int tries = 0; tries < 5; tries++) {
                    double w = Math.min(1.6 + r.nextDouble() * 2.4 + (a.r > 24 ? 2 : 0), Math.min(a.r, b.r) * 0.5);
                    if (trySpill(a, b, w, (r.nextDouble() * 2 - 1) * Math.min(a.r, b.r) * 0.35, survey, spills)) { made++; break; }
                }
            }
        }
    }

    private boolean trySpill(Site a, Site b, double width, double shift, Survey survey, Map<Long, Spill> spills) {
        double dx = b.x - a.x, dz = b.z - a.z, len = Math.sqrt(dx * dx + dz * dz);
        dx /= len; dz /= len;
        double mid = len * a.r / (a.r + b.r);
        double ox = a.x + dx * mid - dz * shift, oz = a.z + dz * mid + dx * shift;
        int hi = WATER_Y + a.level, lo = WATER_Y + b.level;
        Map<Long, int[]> channel = new HashMap<>(), low = new HashMap<>();
        boolean fromPool = false;
        int reach = 13;
        for (int qx = -reach; qx <= reach; qx++) for (int qz = -reach; qz <= reach; qz++) {
            int x = (int) Math.floor(ox) + qx, z = (int) Math.floor(oz) + qz;
            double lx = x + 0.5 - ox, lz = z + 0.5 - oz;
            double along = lx * dx + lz * dz, across = Math.abs(-lx * dz + lz * dx);
            if (across > width * 0.5 || Math.abs(along) > reach - 2) continue;
            Col c = survey.at(x, z);
            if (!c.in || spills.containsKey(key(x, z)) || nearestTrunk(x, z) < 3) return false;
            if (c.wt == hi && c.site == a) { fromPool = true; continue; }
            if (c.g >= hi) {
                if (c.site != a && c.site != b || c.zone == Zone.LAND || c.zone == Zone.ROCK) return false;
                channel.put(key(x, z), new int[]{x, z});
            } else {
                if (c.site != b && !(b.kind == Kind.SEA && c.zone == Zone.SEA)) return false;
                low.put(key(x, z), new int[]{x, z});
            }
        }
        if (!fromPool || channel.isEmpty() || channel.size() > 60) return false;
        // whatever the notch touches must hold the water, or be the lip it falls over
        Map<Long, int[]> lip = new HashMap<>();
        boolean fed = false;
        for (int[] p : channel.values()) for (Direction dir : Direction.Plane.HORIZONTAL) {
            int x = p[0] + dir.getStepX(), z = p[1] + dir.getStepZ();
            if (channel.containsKey(key(x, z))) continue;
            Col n = survey.at(x, z);
            if (!n.in || spills.containsKey(key(x, z))) return false;
            if (n.wt == hi) { fed = true; continue; }
            if (n.g >= hi) continue;
            if (n.site != b && !(b.kind == Kind.SEA && n.zone == Zone.SEA)) return false;
            lip.put(key(x, z), new int[]{x, z});
        }
        if (!fed || lip.isEmpty()) return false;
        low.putAll(lip);
        for (int[] p : low.values()) for (Direction dir : Direction.Plane.HORIZONTAL) {
            int x = p[0] + dir.getStepX(), z = p[1] + dir.getStepZ();
            if (low.containsKey(key(x, z)) || channel.containsKey(key(x, z))) continue;
            Col n = survey.at(x, z);
            if (!n.in || !(n.wt == lo || n.g >= lo)) return false;
        }
        for (int[] p : channel.values()) spills.put(key(p[0], p[1]), new Spill(true, hi, hi - 1, NONE));
        for (int[] p : low.values()) {
            int floor = Math.min(survey.at(p[0], p[1]).g, lo - 2);
            spills.put(key(p[0], p[1]), new Spill(false, lo, floor, lip.containsKey(key(p[0], p[1])) ? hi : NONE));
        }
        return true;
    }

    private static void put(Map<Long, Map<BlockPos, Byte>> extras, double x, double y, double z, byte what) {
        BlockPos p = BlockPos.containing(x, y, z);
        extras.computeIfAbsent(key(p.getX() >> 4, p.getZ() >> 4), k -> new HashMap<>()).merge(p, what, (o, n) -> o <= n ? o : n);
    }

    private void buildTreeExtras(Tree t, Survey survey, Map<Long, Map<BlockPos, Byte>> extras) {
        RandomSource r = RandomSource.create(t.seed);
        double scale = t.big ? 1.0 : 0.62;
        // roots leaving the foot of the trunk and arching down to the ground around it
        int roots = t.big ? 5 + r.nextInt(3) : 3 + r.nextInt(2);
        double spin = r.nextDouble() * Math.PI * 2;
        for (int i = 0; i < roots; i++) {
            double a = spin + (i + r.nextDouble() * 0.6) / roots * Math.PI * 2;
            double far = t.rb * 1.6 + (6 + r.nextDouble() * 9) * scale;
            double ys = t.groundY + (4 + r.nextDouble() * 6) * scale;
            int ex = (int) Math.floor(t.x + Math.cos(a) * far), ez = (int) Math.floor(t.z + Math.sin(a) * far);
            Col end = survey.raw(ex, ez);
            if (!end.in) continue;
            double ye = end.g, bend = (r.nextDouble() - 0.5) * 0.7, thick = 1.15 * scale + 0.25;
            for (double s = 0; s <= 1; s += 0.02) {
                double d = t.rb * 0.5 + (far - t.rb * 0.5) * s, aa = a + bend * s * s;
                double y = ye + (ys - ye) * (1 - Math.pow(s, 1.9)) + Math.sin(s * Math.PI) * 1.8 * scale;
                double x = t.x + Math.cos(aa) * d, z = t.z + Math.sin(aa) * d;
                ball(extras, x, y, z, Math.max(0.62, thick * (1 - 0.6 * s)), ROOT);
            }
        }
        // tufts of long drooping fronds high on the trunk
        int tufts = t.big ? 3 + r.nextInt(4) : 1 + r.nextInt(2);
        for (int i = 0; i < tufts; i++) {
            double u = 0.38 + r.nextDouble() * 0.5, a = r.nextDouble() * Math.PI * 2;
            double y = t.groundY + (t.topY - t.groundY) * u;
            double rad = trunkRadius(t, y);
            double[] c = trunkCentre(t, y);
            double bx = c[0] + Math.cos(a) * (rad + 0.8), bz = c[1] + Math.sin(a) * (rad + 0.8);
            int arms = 7 + r.nextInt(4);
            for (int k = 0; k < arms; k++) {
                double aa = a + ((k + 0.5) / arms - 0.5) * Math.PI * 1.25;
                double len = (5 + r.nextDouble() * 5) * (t.big ? 1 : 0.75), rise = 0.5 + r.nextDouble() * 1.4;
                for (double s = 0; s <= len; s += 0.4) {
                    double f = s / len, out = s * (0.92 - 0.45 * f);
                    double fy = y + rise * s * 0.55 - 0.16 * s * s;
                    put(extras, bx + Math.cos(aa) * out, fy, bz + Math.sin(aa) * out, FROND);
                    if (f > 0.3 && f < 0.7 && k % 2 == 0) put(extras, bx + Math.cos(aa) * out, fy - 1, bz + Math.sin(aa) * out, FROND);
                }
            }
            ball(extras, bx, y, bz, 1.3, FROND_STEM);
        }
        // fan-shaped shelf fungi near the foot of some trunks
        int shelves = t.big && r.nextFloat() < 0.75f ? 2 + r.nextInt(3) : 0;
        double a = r.nextDouble() * Math.PI * 2;
        for (int i = 0; i < shelves; i++) {
            a += (r.nextDouble() - 0.5) * 1.1;
            double y = t.groundY + 5 + i * 4 + r.nextInt(3), size = 2.4 + r.nextDouble() * 1.6;
            double[] c = trunkCentre(t, y);
            double rad = trunkRadius(t, y);
            double bx = c[0] + Math.cos(a) * rad, bz = c[1] + Math.sin(a) * rad;
            for (double qx = -5; qx <= 5; qx += 0.5) for (double qz = -5; qz <= 5; qz += 0.5) {
                double d = Math.sqrt(qx * qx + qz * qz);
                if (d <= size && qx * Math.cos(a) + qz * Math.sin(a) > -1.5) put(extras, bx + qx, y, bz + qz, SHELF);
            }
        }
    }

    private static void ball(Map<Long, Map<BlockPos, Byte>> extras, double x, double y, double z, double rad, byte what) {
        int k = (int) Math.ceil(rad);
        for (int qx = -k; qx <= k; qx++) for (int qy = -k; qy <= k; qy++) for (int qz = -k; qz <= k; qz++) {
            double bx = Math.floor(x) + qx + 0.5, by = Math.floor(y) + qy + 0.5, bz = Math.floor(z) + qz + 0.5;
            if (sq(bx - x) + sq(by - y) + sq(bz - z) <= rad * rad) put(extras, bx, by, bz, what);
        }
    }

    /** Hydrothermal vents: clusters on the floor of the pools, a few on dry ground, each in a ring of mineral crust. */
    private void buildVents(RandomSource r, Survey survey, Map<Long, Map<BlockPos, Byte>> extras, RoofFall[] roof, Map<Long, Spill> spills) {
        for (Site s : sites) {
            boolean pool = s.kind == Kind.POOL;
            if (!(pool && s.r > 7.5 || s.kind == Kind.GARDEN) || r.nextFloat() > (pool ? 0.62f : 0.4f)) continue;
            int want = pool ? 1 + r.nextInt(s.r > 18 ? 5 : s.r > 12 ? 3 : 2) : 1;
            for (int tries = 0; tries < want * 6 && want > 0; tries++) {
                double a = r.nextDouble() * Math.PI * 2, d = r.nextDouble() * s.r * 0.62;
                int x = (int) Math.floor(s.x + Math.cos(a) * d), z = (int) Math.floor(s.z + Math.sin(a) * d);
                Col c = survey.at(x, z);
                if (!c.in || c.site != s || spills.containsKey(key(x, z)) || nearestTrunk(x, z) < 5) continue;
                if (pool ? c.zone != Zone.POOL || c.wt == NONE || c.wt - c.g < 3 : c.zone != Zone.LAND) continue;
                boolean under = false;
                for (RoofFall f : roof) under |= sq(f.x - x) + sq(f.z - z) < sq(f.r + 2);
                if (under) continue;
                int h = pool ? r.nextInt(Math.max(1, Math.min(4, c.wt - c.g - 2))) : r.nextInt(2);
                for (int k = 1; k <= h; k++) put(extras, x + 0.5, c.g + k, z + 0.5, CHIMNEY);
                put(extras, x + 0.5, c.g + h + 1, z + 0.5, VENT);
                for (int qx = -3; qx <= 3; qx++) for (int qz = -3; qz <= 3; qz++) {
                    double q = Math.sqrt(qx * qx + qz * qz) + r.nextDouble() * 0.9;
                    if (q > 3.1) continue;
                    Col n = survey.at(x + qx, z + qz);
                    if (!n.in || n.site != s || n.zone != c.zone || spills.containsKey(key(x + qx, z + qz))) continue;
                    put(extras, x + qx + 0.5, n.g, z + qz + 0.5, CRUST);
                    if (h > 0 && q < 1.5 && (qx != 0 || qz != 0) && r.nextBoolean() && (!pool || n.wt - n.g > 2)) put(extras, x + qx + 0.5, n.g + 1, z + qz + 0.5, CHIMNEY);
                }
                want--;
            }
        }
    }

    /** Knee-high to man-high feathery palms on the dry ground. */
    private void buildPalms(RandomSource r, Survey survey, Map<Long, Map<BlockPos, Byte>> extras) {
        for (Site s : sites) {
            if (s.kind != Kind.GARDEN && s.kind != Kind.TREE) continue;
            int n = s.kind == Kind.GARDEN ? 1 + r.nextInt(3) : r.nextInt(2);
            for (int i = 0; i < n; i++) {
                double a = r.nextDouble() * Math.PI * 2, d = s.kind == Kind.GARDEN ? r.nextDouble() * s.r * 0.6 : s.r * 0.8;
                int x = (int) Math.floor(s.x + Math.cos(a) * d), z = (int) Math.floor(s.z + Math.sin(a) * d);
                Col c = survey.at(x, z);
                if (!c.in || c.zone != Zone.LAND || nearestTrunk(x, z) < 3 || c.ceilY - c.g < 9) continue;
                int h = 1 + r.nextInt(4);
                for (int k = 1; k <= h; k++) put(extras, x + 0.5, c.g + k, z + 0.5, PALM_STEM);
                int arms = 6 + r.nextInt(3);
                double spin = r.nextDouble() * Math.PI, len = 2.6 + h * 0.5 + r.nextDouble();
                for (int k = 0; k < arms; k++) {
                    double aa = spin + k * Math.PI * 2 / arms;
                    for (double q = 0; q <= len; q += 0.4) {
                        put(extras, x + 0.5 + Math.cos(aa) * q, c.g + h + 1 + 0.75 * q - 0.24 * q * q, z + 0.5 + Math.sin(aa) * q, PALM_LEAF);
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ trunks
    private static double[] trunkCentre(Tree t, double y) {
        double u = clamp((y - t.groundY) / (t.topY - t.groundY), 0, 1);
        double sway = 1.4 * Math.sin(u * 3.4 + t.phase) - 1.4 * Math.sin(t.phase);
        return new double[]{t.x + t.leanX * u * u + sway, t.z + t.leanZ * u * u - sway * 0.6};
    }

    /** Pinched just above the roots, then opening all the way up, fastest right under the roof. */
    private static double trunkRadius(Tree t, double y) {
        double h = y - t.groundY, u = clamp(h / (t.topY - t.groundY), 0, 1);
        double foot = t.rb * 0.55 * Math.exp(-Math.max(0, h) / (t.big ? 2.6 : 1.7));
        return t.rb + (t.rt - t.rb) * Math.pow(u, 1.45) + foot + t.rt * 0.42 * sq(smoothstep(0.78, 1.0, u));
    }

    private BlockState trunkBlock(Tree t, int x, int y, int z) {
        if (y < t.groundY - 7 || y > t.topY + 4) return null;
        double[] c = trunkCentre(t, y);
        double dx = x + 0.5 - c[0], dz = z + 0.5 - c[1];
        double d = Math.sqrt(dx * dx + dz * dz), rad = trunkRadius(t, y);
        if (d > rad * 1.22 + 1) return null;
        double ang = Math.atan2(dz, dx), u = clamp((double) (y - t.groundY) / (t.topY - t.groundY), 0, 1);
        double ca = Math.cos(ang), sa = Math.sin(ang);
        int k = t.big ? 7 : 5;
        double twist = t.phase + y * 0.012;
        double flute = 0.095 * Math.sin(ang * k + twist) + 0.05 * Math.sin(ang * (k * 2 + 1) - twist * 1.7);
        double lump = 0.05 * noise(ca * 9 + y * 0.12, sa * 9 - y * 0.09, 0x51 ^ (long) t.x, 2.6);
        rad *= 1 + flute * (0.75 + 0.6 * u) + lump;
        if (d > rad) return null;
        if (d < rad - 2.2) return Blocks.PALE_OAK_WOOD.defaultBlockState();
        // long vertical streaks of bark, warmer on the side that catches the light
        double streak = noise(ca * 11 + 40, sa * 11 + y * 0.035, 0x52 ^ (long) t.z, 2.2);
        double warm = 0.5 * Math.cos(ang - t.warm) + 0.35 * noise(ca * 5, sa * 5 + y * 0.05, 0x53, 2.5) + 0.25 * (1 - u) - 0.1;
        // a ribbon of golden growth climbing one side
        double ribbon = Math.abs(wrap(ang - t.warm - 0.5 - 0.5 * Math.sin(y * 0.09 + t.phase)));
        if (ribbon * rad < 1.7 && u < 0.85 && hash01(x, y, z, 0x54) < 0.62f * (1 - u * 0.6)) return maple(x, y, z);
        if (flute < -0.085) return (warm > 0.45 ? Blocks.MANGROVE_WOOD : Blocks.CHERRY_WOOD).defaultBlockState();
        if (warm > 0.40 && streak > 0.0) {
            boolean lit = warm > 0.6 && streak > 0.30;
            return (lit ? (hash01(x, y / 3, z, 0x5C) < 0.4f ? Blocks.STRIPPED_MANGROVE_WOOD : Blocks.GRANITE) : Blocks.MANGROVE_WOOD).defaultBlockState();
        }
        if (streak < -0.42) return Blocks.PALE_OAK_WOOD.defaultBlockState();
        if (streak > 0.5) return Blocks.JUNGLE_WOOD.defaultBlockState();
        return (streak < -0.12 && hash01(x, y, z, 0x55) < 0.5f ? Blocks.PALE_OAK_WOOD : Blocks.ACACIA_WOOD).defaultBlockState();
    }

    private static double wrap(double a) {
        while (a > Math.PI) a -= Math.PI * 2;
        while (a < -Math.PI) a += Math.PI * 2;
        return a;
    }

    /** Whole crowns lean red, orange or gold and run into each other at the edges. */
    private BlockState maple(int x, int y, int z) {
        double n = noise(x, z, 0x75, 30.0) + 0.45 * noise(x + y * 0.6, z - y * 0.6, 0x76, 6.0) + 0.55 * (hash01(x, y, z, 0x77) - 0.5);
        return leaves(n > 0.12 ? com.huwng.alterna.block.ModBlocks.RED_MAPLE_LEAVES.get()
                : n > -0.38 ? com.huwng.alterna.block.ModBlocks.ORANGE_MAPLE_LEAVES.get() : com.huwng.alterna.block.ModBlocks.GOLDEN_MAPLE_LEAVES.get());
    }

    private static BlockState leaves(Block b) {
        return b.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    }

    /** Foliage and boughs spreading over the roof from the top of each trunk: how far down they hang here. */
    private double canopy(List<Tree> near, int x, int z) {
        double best = 0;
        for (Tree t : near) {
            double d = Math.sqrt(sq(t.x + t.leanX - x - 0.5) + sq(t.z + t.leanZ - z - 0.5));
            double spread = t.rt * 1.35 + (t.big ? 8 : 5);
            best = Math.max(best, (t.big ? 6 : 4) * smoothstep(spread, t.rt * 1.1, d));
        }
        if (best <= 0) return 0;
        return best + 2.6 * noise(x, z, 0x56, 4.5) + 1.5 * noise(x, z, 0x57, 2.2);
    }

    // ------------------------------------------------------------------ materials
    private BlockState wallRock(int x, int y, int z) {
        return rock.pick(x, y, z);
    }

    /** Rimstone: bright at the lip, greyer and stained further down the face. */
    private BlockState rimstone(int x, int y, int z, int below) {
        double v = below + 1.5 * noise(x, z, 0x61, 6.0) + 0.9 * noise(x + y * 0.9, z - y * 0.7, 0x62, 3.2);
        if (noise(x, z, 0x63, 2.1) > 0.74) return (v < 2.5 ? Blocks.TERRACOTTA : Blocks.DRIPSTONE_BLOCK).defaultBlockState();
        if (v < 0.9) return Blocks.CALCITE.defaultBlockState();
        if (v < 2.3) return Blocks.MUSHROOM_STEM.defaultBlockState();
        if (v < 3.2) return Blocks.DEAD_HORN_CORAL_BLOCK.defaultBlockState();
        int band = Math.floorMod((int) Math.floor((y + 1.3 * noise(x, z, 0x5F, 11.0)) / 2.0), 4);
        return switch (band) {
            case 0 -> Blocks.DEAD_BRAIN_CORAL_BLOCK.defaultBlockState();
            case 1 -> Blocks.MUSHROOM_STEM.defaultBlockState();
            case 2 -> Blocks.DEAD_TUBE_CORAL_BLOCK.defaultBlockState();
            default -> (v < 6 ? Blocks.ANDESITE : Blocks.TUFF).defaultBlockState();
        };
    }

    /** The vault: grey rock low on the walls, paling into a hazy blue high up, so that the roof reads as open sky. */
    private BlockState vault(int x, int y, int z) {
        double h = y - WATER_Y + 5 * noise(x, z, 0x71, 12.0) + 2.5 * noise(x + y, z - y, 0x72, 4.0);
        if (h < 22) return rimstone(x, y, z, 6);
        if (h < 30) return Blocks.DIORITE.defaultBlockState();
        double cloud = noise(x, z, 0x73, 26.0) + 0.55 * noise(x, z, 0x74, 9.0) - (h - 40) * 0.012;
        return (cloud > 0.12 ? Blocks.CALCITE : Blocks.PACKED_ICE).defaultBlockState();
    }

    /** Where moss and flowers have taken over a dam (higher = lusher), shared by the ground and the plants on it. */
    private double growth(int x, int z) {
        return noise(x, z, 0x64, 24.0) + 0.45 * noise(x, z, 0x65, 6.0);
    }

    private BlockState groundBlock(Col c, int x, int y, int z) {
        int below = c.g - y;
        switch (c.zone) {
            case CREST, EDGE, SKIRT -> {
                double grow = growth(x, z);
                if (below == 0 && c.zone == Zone.CREST) {
                    if (grow > 0.30) return (hash01(x, 1, z, 0x66) < 0.35f ? Blocks.PODZOL : Blocks.GRASS_BLOCK).defaultBlockState();
                    double n = noise(x, z, 0x67, 9.0) + 0.5 * (hash01(x, 2, z, 0x66) - 0.5);
                    if (n > 0.62) return Blocks.YELLOW_TERRACOTTA.defaultBlockState();
                    if (n > -0.15) return Blocks.ORANGE_TERRACOTTA.defaultBlockState();
                    if (n > -0.50) return Blocks.TERRACOTTA.defaultBlockState();
                    return rimstone(x, y, z, below);
                }
                if (below == 0 && c.zone == Zone.EDGE && noise(x, z, 0x67, 9.0) > 0.3) return Blocks.TERRACOTTA.defaultBlockState();
                if (below == 1 && c.zone == Zone.CREST && hash01(x, y, z, 0x68) < 0.45f) return Blocks.TERRACOTTA.defaultBlockState();
                return rimstone(x, y, z, below);
            }
            case CHANNEL -> {
                return below == 0 ? Blocks.CALCITE.defaultBlockState() : rimstone(x, y, z, below);
            }
            case ROCK -> {
                float h = hash01(x, y, z, 0x69);
                if (y > WATER_Y + c.site.level - 1) return h < 0.4f ? Blocks.CALCITE.defaultBlockState()
                        : h < 0.75f ? Blocks.DEAD_FIRE_CORAL_BLOCK.defaultBlockState() : Blocks.DIORITE.defaultBlockState();
                return h < 0.25f ? CORAL_BLOCKS[(int) (h * 20)].defaultBlockState() : Blocks.DEAD_TUBE_CORAL_BLOCK.defaultBlockState();
            }
            case LAND -> {
                double grow = growth(x, z);
                if (below == 0) {
                    float h = hash01(x, 1, z, 0x66);
                    if (grow < -0.45) return (h < 0.5f ? Blocks.TERRACOTTA : Blocks.COARSE_DIRT).defaultBlockState();
                    if (grow < -0.05) return (h < 0.55f ? Blocks.PODZOL : Blocks.COARSE_DIRT).defaultBlockState();
                    return (h < 0.2f ? Blocks.PODZOL : Blocks.GRASS_BLOCK).defaultBlockState();
                }
                return below <= 2 ? Blocks.ROOTED_DIRT.defaultBlockState() : rimstone(x, y, z, below);
            }
            case POOL -> {
                int depth = c.wt - c.g;
                if (below > 1) return rimstone(x, y, z, below);
                double n = noise(x, z, 0x6A, 10.0) + 0.5 * (hash01(x, y, z, 0x6B) - 0.5);
                double q = depth + 1.6 * n;
                if (q < 3.0) return (n > 0.35 ? Blocks.SMOOTH_SANDSTONE : n < -0.45 ? Blocks.MUSHROOM_STEM : Blocks.CALCITE).defaultBlockState();
                if (q < 4.6) return (n > 0.2 ? Blocks.DIORITE : Blocks.MUSHROOM_STEM).defaultBlockState();
                if (q < 6.6) return (n > 0.1 ? Blocks.ANDESITE : Blocks.DEAD_TUBE_CORAL_BLOCK).defaultBlockState();
                return (n > 0.3 ? Blocks.TUBE_CORAL_BLOCK : n > -0.3 ? Blocks.TUFF : Blocks.ANDESITE).defaultBlockState();
            }
            default -> {
                int deep = WATER_Y - y;
                if (deep > 11 + 4 * noise(x, z, 0x6C, 9.0)) {
                    double q = noise(x + y, z - y, 0x5E, 5.0) + 0.5 * (hash01(x, y, z, 0x69) - 0.5);
                    if (below == 0 && q > 0.35) return Blocks.SAND.defaultBlockState();
                    return (q > 0.1 ? Blocks.DEAD_BRAIN_CORAL_BLOCK : q > -0.3 ? Blocks.ANDESITE : Blocks.TUFF).defaultBlockState();
                }
                if (below >= 3) return Blocks.SANDSTONE.defaultBlockState();
                double n = noise(x, z, 0x6C, 9.0);
                if (n > 0.55) return Blocks.CALCITE.defaultBlockState();
                return (n < -0.6 ? Blocks.SMOOTH_SANDSTONE : Blocks.SAND).defaultBlockState();
            }
        }
    }

    private BlockState extraBlock(byte what, int x, int y, int z) {
        float h = hash01(x, y, z, 0x6D);
        return switch (what) {
            case ROOT -> (h < 0.5f ? Blocks.ACACIA_WOOD : h < 0.75f ? Blocks.MANGROVE_WOOD : Blocks.PALE_OAK_WOOD).defaultBlockState();
            case FROND_STEM -> Blocks.MANGROVE_WOOD.defaultBlockState();
            case FROND -> h < 0.22f ? Blocks.MANGROVE_ROOTS.defaultBlockState() : maple(x, y, z);
            case SHELF -> com.huwng.alterna.block.ModBlocks.SPRINGCAP.get().defaultBlockState();
            case PALM_STEM -> Blocks.STRIPPED_ACACIA_WOOD.defaultBlockState();
            default -> maple(x, y, z);
        };
    }

    // ------------------------------------------------------------------ main entry
    public void generate(WorldGenLevel level, ChunkPos cp) {
        int x0 = cp.getMinBlockX(), z0 = cp.getMinBlockZ();
        double midX = x0 + 8, midZ = z0 + 8;
        Site[] near = sitesNear(midX, midZ);
        // one ring wider than the chunk: water has to know what stands next to it
        Col[] cols = new Col[18 * 18];
        boolean any = false;
        for (int lx = 0; lx < 18; lx++) for (int lz = 0; lz < 18; lz++) {
            Col c = new Col(x0 + lx - 1, z0 + lz - 1, near);
            cols[lx * 18 + lz] = c;
            any |= c.in || c.rOuter <= 1.0;
        }
        if (!any) return;
        Details det = details();
        boolean[] dam = new boolean[256];
        for (int i = 0; i < 256; i++) {
            int at = (i / 16 + 1) * 18 + i % 16 + 1;
            dam[i] = leaks(cols[at], cols[at - 1], cols[at + 1], cols[at - 18], cols[at + 18]);
        }
        for (int i = 0; i < 256; i++) {
            Col c = cols[(i / 16 + 1) * 18 + i % 16 + 1];
            if (dam[i]) makeDam(c);
            Spill s = det.spills.get(key(x0 + i / 16, z0 + i % 16));
            if (s == null) continue;
            c.g = s.floorY; c.wt = s.waterY; c.fallTop = s.fallTopY;
            c.zone = s.channel ? Zone.CHANNEL : c.zone == Zone.SEA ? Zone.SEA : Zone.POOL;
        }

        List<Tree> chunkTrees = new ArrayList<>();
        for (Tree t : trees) {
            double reach = t.rt * 1.9 + Math.max(Math.abs(t.leanX), Math.abs(t.leanZ)) + 26;
            if (Math.abs(t.x - midX) < reach && Math.abs(t.z - midZ) < reach) chunkTrees.add(t);
        }
        List<RoofFall> falls = new ArrayList<>();
        for (RoofFall f : det.roofFalls) if (Math.abs(f.x - midX) < 18 && Math.abs(f.z - midZ) < 18) falls.add(f);
        Map<BlockPos, Byte> extras = det.extras.getOrDefault(key(cp.x(), cp.z()), Map.of());

        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        BlockState air = Blocks.AIR.defaultBlockState(), water = Blocks.WATER.defaultBlockState();
        BlockState falling = water.setValue(LiquidBlock.LEVEL, 8), lip = water.setValue(LiquidBlock.LEVEL, 1);
        double skinR = 1.0 - (BEDROCK_SKIN + 0.5) / (dHalf + SHELL);
        List<Tree> colTrees = new ArrayList<>();
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int x = x0 + lx, z = z0 + lz;
            Col col = cols[(lx + 1) * 18 + lz + 1];
            if (!col.in && col.rOuter > 1.0) continue;
            boolean sideSkin = !col.in && col.rOuter > skinR;
            RoofFall roof = null;
            double hang = 0;
            colTrees.clear();
            if (col.in) {
                for (Tree t : chunkTrees) {
                    double reach = t.rt * 1.8 + Math.max(Math.abs(t.leanX), Math.abs(t.leanZ)) + 4;
                    if (Math.abs(t.x - x) < reach && Math.abs(t.z - z) < reach) colTrees.add(t);
                }
                for (RoofFall f : falls) {
                    double fx = x + 0.5 - f.x, fz = z + 0.5 - f.z;
                    if (Math.sqrt(fx * fx + fz * fz) < f.r + 2) hang = -1;
                    if (col.wt != NONE && inCurtain(f, fx, fz, x, z)) roof = f;
                }
                hang = hang < 0 ? 0 : canopy(chunkTrees, x, z);
                if (hang > 0 && col.dv < MASK_DV && mask.inside(x, col.ceilY + 1, z)) hang = 0;
            }
            int clear = Math.max(Math.max(col.g, col.wt), col.fallTop) + 5; // foliage never hangs into pools and falls
            int top = Math.max(col.envTop, roof != null ? roof.topY : NONE);
            for (int y = col.envBot; y <= top; y++) {
                p.set(x, y, z);
                if (roof != null && y > col.wt && y <= roof.topY) {
                    level.setBlock(p, y == roof.topY ? water : falling, 2);
                    continue;
                }
                if (col.open(y)) {
                    BlockState s = null;
                    for (int i = 0; i < colTrees.size() && s == null && y > col.fallTop; i++) s = trunkBlock(colTrees.get(i), x, y, z);
                    if (s == null && !extras.isEmpty()) {
                        Byte what = extras.get(p);
                        if (what != null && what < VENT && (y > col.wt || what == ROOT) && y > col.fallTop) s = extraBlock(what, x, y, z);
                    }
                    if (s == null && y > col.ceilY - hang && y > clear) s = canopyBlock(x, y, z);
                    if (s == null && y <= col.wt) s = water;
                    if (s == null && y <= col.fallTop) s = y == col.fallTop ? lip : falling;
                    // in front of the wall only what is left of it goes; the crack itself stays as it is
                    if (col.dv < 0 && (s == null || s == water) && mask.inside(x, y, z)) continue;
                    level.setBlock(p, s == null ? air : s, 2);
                } else if (col.in && y <= col.g && y > col.envBot + BEDROCK_SKIN - 1) {
                    if (col.zone == Zone.SEA && col.dv < MASK_DV && !col.reef(x, y, z) && mask.inside(x, y, z)) continue; // open water under the reef
                    if (y > col.g - 6) {
                        level.setBlock(p, groundBlock(col, x, y, z), 2);
                    } else fillHoles(level, p, true);
                } else if (y > (col.in ? col.ceilY : WATER_Y - 14) && col.r < 1.07 && y <= col.envTop - BEDROCK_SKIN && !sideSkin
                        && (col.dv >= MASK_DV || !mask.inside(x, y, z))) {
                    level.setBlock(p, vault(x, y, z), 2);
                } else {
                    seal(level, p, col, sideSkin || y >= col.envTop - (BEDROCK_SKIN - 1) || y <= col.envBot + BEDROCK_SKIN - 1);
                }
            }
        }

        extras.forEach((at, what) -> {
            if (what < VENT) return;
            float h = hash01(at.getX(), at.getY(), at.getZ(), 0x78);
            BlockState s = what == CRUST ? (h < 0.35f ? Blocks.YELLOW_TERRACOTTA : h < 0.6f ? Blocks.ORANGE_TERRACOTTA : h < 0.8f ? Blocks.SMOOTH_BASALT : Blocks.CALCITE).defaultBlockState()
                    : what == CHIMNEY ? (h < 0.7f ? Blocks.SMOOTH_BASALT : Blocks.TUFF).defaultBlockState()
                    : com.huwng.alterna.block.ModBlocks.HYDROTHERMAL_VENT.get().defaultBlockState()
                            .setValue(BlockStateProperties.WATERLOGGED, level.getFluidState(at).is(net.minecraft.world.level.material.Fluids.WATER));
            level.setBlock(at, s, 2);
        });

        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            Col col = cols[(lx + 1) * 18 + lz + 1];
            if (col.in) decorateColumn(level, x0 + lx, z0 + lz, col, chunkTrees);
        }
        spawnLife(level, cp, cols);
        settle(level, cp, cols);
        paintBiome(level, cp, near);
    }

    private Site[] sitesNear(double x, double z) {
        List<Site> out = new ArrayList<>();
        for (Site s : sites) if (Math.sqrt(sq(s.x - x) + sq(s.z - z)) < s.r * 2.2 + 50) out.add(s);
        return out.toArray(new Site[0]);
    }

    private BlockState canopyBlock(int x, int y, int z) {
        double n = noise(x + y * 3, z - y * 2, 0x6F, 3.5);
        if (n > 0.55) return Blocks.MANGROVE_WOOD.defaultBlockState();
        if (n < -0.6) return Blocks.MANGROVE_ROOTS.defaultBlockState();
        return maple(x, y, z);
    }

    /** Rock wherever there is air, fluid or the crack's own bedrock wall. */
    private void fillHoles(WorldGenLevel level, BlockPos.MutableBlockPos p, boolean bedrockToo) {
        BlockState cur = level.getBlockState(p);
        if (cur.isAir() || !cur.getFluidState().isEmpty() || bedrockToo && cur.is(Blocks.BEDROCK)) {
            level.setBlock(p, wallRock(p.getX(), p.getY(), p.getZ()), 2);
        }
    }

    /** Closes the envelope around the cave; its outermost layers are bedrock where they face the void. */
    private void seal(WorldGenLevel level, BlockPos.MutableBlockPos p, Col col, boolean skin) {
        if (col.dv < MASK_DV && mask.inside(p.getX(), p.getY(), p.getZ())) return;
        BlockState cur = level.getBlockState(p);
        if (skin && col.dv > SKIN_MIN_DV) {
            // where the deep sea reaches under the terraces its roof is rock, not bedrock
            boolean sea = !cur.getFluidState().isEmpty();
            if (sea) level.setBlock(p, wallRock(p.getX(), p.getY(), p.getZ()), 2);
            else if (!cur.is(Blocks.BEDROCK)) level.setBlock(p, Blocks.BEDROCK.defaultBlockState(), 2);
            return;
        }
        if (cur.is(Blocks.BEDROCK)) {
            level.setBlock(p, wallRock(p.getX(), p.getY(), p.getZ()), 2);
            return;
        }
        fillHoles(level, p, false);
    }

    // ------------------------------------------------------------------ decoration
    private static final Block[] CORAL_PLANTS = {Blocks.TUBE_CORAL, Blocks.BRAIN_CORAL, Blocks.BUBBLE_CORAL, Blocks.FIRE_CORAL, Blocks.HORN_CORAL,
            Blocks.TUBE_CORAL_FAN, Blocks.BRAIN_CORAL_FAN, Blocks.BUBBLE_CORAL_FAN, Blocks.FIRE_CORAL_FAN, Blocks.HORN_CORAL_FAN};
    private static final Block[] CORAL_BLOCKS = {Blocks.TUBE_CORAL_BLOCK, Blocks.BRAIN_CORAL_BLOCK, Blocks.BUBBLE_CORAL_BLOCK, Blocks.FIRE_CORAL_BLOCK, Blocks.HORN_CORAL_BLOCK};

    private void decorateColumn(WorldGenLevel level, int x, int z, Col col, List<Tree> chunkTrees) {
        RandomSource r = RandomSource.create(seed ^ (x * 3129871L) ^ (z * 116129781L));
        placeLights(level, x, z, col);
        placeBarkLichen(level, x, z, col, chunkTrees);
        BlockPos up = new BlockPos(x, col.g + 1, z);
        BlockState on = level.getBlockState(up);
        if (col.wt != NONE) {
            if (on.is(Blocks.WATER) && on.getFluidState().isSource() && col.zone != Zone.CHANNEL) plantPool(level, up, col, r);
            return;
        }
        if (!on.isAir()) return;
        BlockState ground = level.getBlockState(up.below());
        if (!ground.isFaceSturdy(level, up.below(), Direction.UP)) return;
        double grow = growth(x, z);
        float f = r.nextFloat();
        boolean soil = ground.is(BlockTags.DIRT) || ground.is(Blocks.GRASS_BLOCK) || ground.is(Blocks.PODZOL);
        if (col.zone == Zone.LAND && soil) {
            if (f < 0.10f) plant(level, up, Blocks.WILDFLOWERS.defaultBlockState()
                    .setValue(BlockStateProperties.FLOWER_AMOUNT, 1 + r.nextInt(4)).setValue(BlockStateProperties.HORIZONTAL_FACING, side(r)));
            else if (f < 0.16f) plantDouble(level, up, Blocks.LARGE_FERN);
            else if (f < 0.28f) plant(level, up, Blocks.FERN.defaultBlockState());
            else if (f < 0.34f) plantDouble(level, up, Blocks.TALL_DRY_GRASS);
            else if (f < 0.40f) plant(level, up, Blocks.SHORT_DRY_GRASS.defaultBlockState());
            else if (f < 0.44f) plant(level, up, Blocks.CRIMSON_ROOTS.defaultBlockState());
            else if (f < 0.47f) plant(level, up, Blocks.FIREFLY_BUSH.defaultBlockState());
            else if (f < 0.52f) shrub(level, up, r);
            else if (f < 0.62f) plant(level, up, Blocks.SHORT_GRASS.defaultBlockState());
            else if (f < 0.86f) plant(level, up, litter(r));
            return;
        }
        if (soil) {
            // overgrown dam: yellow flowers and low golden shrubs
            if (f < 0.42f) plant(level, up, Blocks.WILDFLOWERS.defaultBlockState()
                    .setValue(BlockStateProperties.FLOWER_AMOUNT, 2 + r.nextInt(3)).setValue(BlockStateProperties.HORIZONTAL_FACING, side(r)));
            else if (f < 0.42f + 0.30f * smoothstep(0.35, 0.8, grow)) shrub(level, up, r);
            else if (f < 0.78f) plant(level, up, Blocks.FERN.defaultBlockState());
            else if (f < 0.84f) plant(level, up, Blocks.DANDELION.defaultBlockState());
            return;
        }
        if (col.zone == Zone.CREST || col.zone == Zone.EDGE) {
            if (f < 0.05f) plant(level, up, Blocks.SHORT_DRY_GRASS.defaultBlockState());
            else if (f < 0.065f) plant(level, up, Blocks.DEAD_BUSH.defaultBlockState());
            else if (f < 0.13f && grow > 0) plant(level, up, litter(r));
        }
    }

    private static Direction side(RandomSource r) { return Direction.from2DDataValue(r.nextInt(4)); }

    private static BlockState litter(RandomSource r) {
        return Blocks.LEAF_LITTER.defaultBlockState().setValue(BlockStateProperties.SEGMENT_AMOUNT, 1 + r.nextInt(4))
                .setValue(BlockStateProperties.HORIZONTAL_FACING, side(r));
    }

    private static void plant(WorldGenLevel level, BlockPos pos, BlockState s) {
        if (s.canSurvive(level, pos)) level.setBlock(pos, s, 2);
    }

    private static void plantDouble(WorldGenLevel level, BlockPos pos, Block b) {
        BlockState s = b.defaultBlockState();
        if (!s.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) { plant(level, pos, s); return; }
        if (!level.getBlockState(pos.above()).isAir()) return;
        s = s.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER);
        if (!s.canSurvive(level, pos)) return;
        level.setBlock(pos, s, 2);
        level.setBlock(pos.above(), s.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER), 2);
    }

    private void shrub(WorldGenLevel level, BlockPos pos, RandomSource r) {
        BlockState s = maple(pos.getX(), pos.getY(), pos.getZ());
        level.setBlock(pos, s, 2);
        if (r.nextInt(4) == 0 && level.getBlockState(pos.above()).isAir()) level.setBlock(pos.above(), s, 2);
    }

    private void plantPool(WorldGenLevel level, BlockPos up, Col col, RandomSource r) {
        int depth = col.wt - col.g;
        if (!level.getBlockState(up.below()).isFaceSturdy(level, up.below(), Direction.UP)) return; // never plant over open water
        float f = r.nextFloat() * (depth > 14 ? 1 + (depth - 14) * 0.12f : 1); // thinner down the slope
        double reef = noise(up.getX(), up.getZ(), 0x59, 9.0);
        if (col.zone == Zone.ROCK || reef > 0.35) {
            if (f < 0.26f) level.setBlock(up, CORAL_PLANTS[r.nextInt(CORAL_PLANTS.length)].defaultBlockState(), 2);
            else if (f < 0.32f && depth >= 3) {
                level.setBlock(up, CORAL_BLOCKS[r.nextInt(CORAL_BLOCKS.length)].defaultBlockState(), 2);
                if (depth >= 4) level.setBlock(up.above(), CORAL_PLANTS[r.nextInt(CORAL_PLANTS.length)].defaultBlockState(), 2);
            } else if (f < 0.35f) level.setBlock(up, Blocks.SEA_PICKLE.defaultBlockState().setValue(SeaPickleBlock.PICKLES, 1 + r.nextInt(4)), 2);
        } else if (f < (col.zone == Zone.SEA ? 0.22f : 0.05f)) {
            level.setBlock(up, Blocks.SEAGRASS.defaultBlockState(), 2);
        } else if (f < 0.24f && f > 0.23f) {
            level.setBlock(up, Blocks.SEA_PICKLE.defaultBlockState().setValue(SeaPickleBlock.PICKLES, 1 + r.nextInt(3)), 2);
        }
    }

    /** Lacy pale lichen in patches over the bark. */
    private void placeBarkLichen(WorldGenLevel level, int x, int z, Col col, List<Tree> chunkTrees) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(), q = new BlockPos.MutableBlockPos();
        for (Tree t : chunkTrees) {
            double d = Math.sqrt(sq(x + 0.5 - t.x) + sq(z + 0.5 - t.z));
            if (d > t.rt + 9 || d < t.rb - 2) continue;
            for (int y = Math.max(col.g, col.wt) + 1; y < Math.min(col.ceilY, t.groundY + 44); y++) {
                double[] c = trunkCentre(t, y);
                double gap = Math.sqrt(sq(x + 0.5 - c[0]) + sq(z + 0.5 - c[1])) - trunkRadius(t, y);
                if (gap < -2.5 || gap > 3) continue;
                if (noise(x + z * 0.7, y * 0.6, 0x5A ^ (long) t.x, 6.0) < 0.28 || hash01(x, y, z, 0x5B) > 0.6f) continue;
                p.set(x, y, z);
                if (!level.getBlockState(p).isAir()) continue;
                BlockState s = Blocks.GLOW_LICHEN.defaultBlockState();
                boolean held = false;
                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    q.setWithOffset(p, dir);
                    if ((q.getX() >> 4) != (x >> 4) || (q.getZ() >> 4) != (z >> 4)) continue;
                    if (level.getBlockState(q).is(BlockTags.LOGS)) { s = s.setValue(MultifaceBlock.getFaceProperty(dir), true); held = true; }
                }
                if (held) level.setBlock(p, s, 2);
            }
        }
    }

    /** Daylight without visible sources: light blocks on a loose grid, in layers from the ground to the roof. */
    private void placeLights(WorldGenLevel level, int x, int z, Col col) {
        if (!BayLamps.onGrid(x, z) || col.dv < MASK_DV && mask.inside(x, WATER_Y, z)) return; // none over the open rift
        BayLamps.light(level, x, z, col.ceilY, Math.max(col.g, WATER_Y - 40) + 1, 10);
    }

    /** Redoes the hidden lights and the edge of the biome in a chunk that already exists (/fixbays). */
    public void relight(WorldGenLevel level, ChunkPos cp) {
        boolean[] rift = new boolean[16];
        for (int i = 0; i < 16; i++) rift[i] = openRift(cp.getMinBlockX() + (i >> 2) * 4 + 2, cp.getMinBlockZ() + (i & 3) * 4 + 2);
        BayLamps.unpaint(level, cp, BIOME, WATER_Y + (int) ceilH + 28, rift);
        for (int x = cp.getMinBlockX(); x <= cp.getMaxBlockX(); x++) for (int z = cp.getMinBlockZ(); z <= cp.getMaxBlockZ(); z++) {
            Col col = new Col(x, z, sites);
            if (!col.in) continue;
            BayLamps.clear(level, x, z, WATER_Y - 60, col.ceilY + 2);
            placeLights(level, x, z, col);
        }
    }

    private boolean openRift(int x, int z) {
        Col col = new Col(x, z, sites);
        return col.dv < MASK_DV && mask.inside(x, WATER_Y, z);
    }


    // ------------------------------------------------------------------ life
    private void spawnLife(WorldGenLevel level, ChunkPos cp, Col[] cols) {
        RandomSource r = RandomSource.create(seed ^ (cp.x() * 341873128712L) ^ (cp.z() * 132897987541L) ^ 0xF15L);
        int lx = r.nextInt(16), lz = r.nextInt(16);
        Col col = cols[(lx + 1) * 18 + lz + 1];
        if (!col.in) return;
        int x = cp.getMinBlockX() + lx, z = cp.getMinBlockZ() + lz;
        float f = r.nextFloat();
        if (col.wt != NONE && col.wt - col.g >= 3) {
            int y = col.g + 1 + r.nextInt(col.wt - col.g - 1);
            if (!level.getBlockState(new BlockPos(x, y, z)).is(Blocks.WATER)) return;
            if (f < 0.32f) spawn(level, EntityType.TROPICAL_FISH, x, y, z, 2 + r.nextInt(4), r);
            else if (f < 0.55f) spawn(level, ModEntities.RIBBONFIN.get(), x, y, z, 3 + r.nextInt(4), r);
            else if (f < 0.66f) spawn(level, ModEntities.SPINEHORN.get(), x, y, z, 1 + r.nextInt(2), r);
            else if (f < 0.76f && col.wt == WATER_Y) spawn(level, ModEntities.STARGLIDER.get(), x, y, z, 2 + r.nextInt(3), r);
        } else if (col.wt == NONE && f < 0.10f) {
            if (level.getBlockState(new BlockPos(x, col.g + 1, z)).isAir()) spawn(level, EntityType.FROG, x, col.g + 1, z, 1 + r.nextInt(2), r);
        }
    }

    /** The gardens belong to somebody: two out of three to Honeypot Ants. Dragonflies fly over the pools. */
    private void settle(WorldGenLevel level, ChunkPos cp, Col[] cols) {
        RandomSource r = RandomSource.create(seed ^ (cp.x() * 132897987541L) ^ (cp.z() * 341873128712L) ^ 0xFA0AL);
        int garden = -1;
        for (Site s : sites) {
            if (s.kind != Kind.GARDEN) continue;
            garden++;
            int sx = (int) Math.floor(s.x), sz = (int) Math.floor(s.z);
            if (sx >> 4 != cp.x() || sz >> 4 != cp.z()) continue;
            if (garden % 3 == 0) continue;
            BlockPos nest = null;
            double best = 1e9;
            int edge = 3; // a mound is seven blocks wide
            for (int lx = edge; lx < 16 - edge; lx++) for (int lz = edge; lz < 16 - edge; lz++) {
                Col col = cols[(lx + 1) * 18 + lz + 1];
                if (!col.in || col.wt != NONE || col.zone != Zone.LAND) continue;
                BlockPos p = new BlockPos(cp.getMinBlockX() + lx, col.g + 1, cp.getMinBlockZ() + lz);
                double d = sq(p.getX() - s.x) + sq(p.getZ() - s.z);
                if (d < best && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP) && level.getBlockState(p).getCollisionShape(level, p).isEmpty()
                        && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty() && level.getBlockState(p.above(2)).isAir()) {
                    best = d;
                    nest = p;
                }
            }
            if (nest == null) continue;
            if (level.getBlockState(nest.above()).getBlock() instanceof net.minecraft.world.level.block.DoublePlantBlock) level.setBlock(nest.above(), Blocks.AIR.defaultBlockState(), 2);
            AntMound.build(level, nest, r, cp);
        }
        int lx = r.nextInt(16), lz = r.nextInt(16);
        Col col = cols[(lx + 1) * 18 + lz + 1];
        if (!col.in || col.wt == NONE) return;
        int x = cp.getMinBlockX() + lx, z = cp.getMinBlockZ() + lz, y = col.wt + 3 + r.nextInt(4);
        if (!level.getBlockState(new BlockPos(x, y, z)).isAir() || !level.getBlockState(new BlockPos(x, y + 1, z)).isAir()) return;
        float f = r.nextFloat();
        if (f < 0.05f) spawn(level, ModEntities.ATOMIC_DRAGONFLY.get(), x, y, z, 1, r);
        else if (f < 0.24f) spawn(level, ModEntities.RIFT_DARTER.get(), x, y, z, 2 + r.nextInt(3), r);
    }

    private static void spawn(WorldGenLevel level, EntityType<? extends Mob> type, int x, int y, int z, int count, RandomSource r) {
        for (int i = 0; i < count; i++) {
            Mob e = type.create(level.getLevel(), EntitySpawnReason.CHUNK_GENERATION);
            if (e == null) continue;
            e.snapTo(x + 0.5, y + 0.1, z + 0.5, r.nextFloat() * 360.0F, 0.0F);
            e.setPersistenceRequired();
            e.finalizeSpawn(level, level.getCurrentDifficultyAt(new BlockPos(x, y, z)), EntitySpawnReason.CHUNK_GENERATION, null);
            level.addFreshEntityWithPassengers(e);
        }
    }

    // ------------------------------------------------------------------ biome
    private void paintBiome(WorldGenLevel level, ChunkPos cp, Site[] near) {
        Holder<Biome> biome = level.registryAccess().lookupOrThrow(Registries.BIOME).get(BIOME).orElse(null);
        if (biome == null) return;
        ChunkAccess chunk = level.getChunk(cp.x(), cp.z());
        int yMin = WATER_Y - 20, yMax = WATER_Y + (int) ceilH + 10;
        boolean[] colsIn = new boolean[16];
        boolean any = false;
        for (int qx = 0; qx < 4; qx++) for (int qz = 0; qz < 4; qz++) {
            Col col = new Col(cp.getMinBlockX() + qx * 4 + 2, cp.getMinBlockZ() + qz * 4 + 2, near);
            // ends where the open rift begins, or the bay's water colour spills over the sea outside
            boolean rift = col.dv < MASK_DV && mask.inside(cp.getMinBlockX() + qx * 4 + 2, WATER_Y, cp.getMinBlockZ() + qz * 4 + 2);
            colsIn[qx * 4 + qz] = col.r <= 1.05 && !rift;
            any |= colsIn[qx * 4 + qz];
        }
        if (!any) return;
        int qMinX = QuartPos.fromBlock(cp.getMinBlockX()), qMinZ = QuartPos.fromBlock(cp.getMinBlockZ());
        chunk.fillBiomesFromNoise((qx, qy, qz, sampler) -> {
            Holder<Biome> current = chunk.getNoiseBiome(qx, qy, qz);
            int by = QuartPos.toBlock(qy);
            int at = (qx - qMinX) * 4 + (qz - qMinZ);
            return by >= yMin && by <= yMax && colsIn[at] ? biome : current;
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

    private float hash01(int x, int y, int z, long salt) {
        long h = mix64(seed ^ salt ^ (x * 0x632BE59BD9B4E019L));
        h = mix64(h ^ (y * 0x9E3779B97F4A7C15L));
        h = mix64(h ^ (z * 0x85157AF5L));
        return ((h >>> 40) & 0xFFFFFFL) / (float) 0x1000000;
    }

    private double lattice(int x, int z, long salt) {
        long h = mix64(seed ^ salt ^ (x * 0x632BE59BD9B4E019L));
        h = mix64(h ^ (z * 0x85157AF5L));
        return ((h >>> 40) & 0xFFFFFFL) / (double) 0xFFFFFFL * 2.0 - 1.0;
    }

    /** 2D value noise in [-1, 1]. */
    private double noise(double x, double z, long salt, double scale) {
        double gx = x / scale, gz = z / scale;
        int x0 = (int) Math.floor(gx), z0 = (int) Math.floor(gz);
        double sx = gx - x0, sz = gz - z0;
        sx = sx * sx * (3 - 2 * sx);
        sz = sz * sz * (3 - 2 * sz);
        double a = lattice(x0, z0, salt), b = lattice(x0 + 1, z0, salt);
        double c0 = lattice(x0, z0 + 1, salt), d = lattice(x0 + 1, z0 + 1, salt);
        return (a + (b - a) * sx) + ((c0 + (d - c0) * sx) - (a + (b - a) * sx)) * sz;
    }
}
