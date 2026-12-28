package com.huwng.alterna.worldgen;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.block.ColossalKelpBlock;
import com.huwng.alterna.block.CoralSandBlock;
import com.huwng.alterna.block.GiantClamBlock;
import com.huwng.alterna.block.GiantSeagrassBlock;
import com.huwng.alterna.block.ModBlocks;
import com.huwng.alterna.block.ShellClusterBlock;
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
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.List;

/**
 * Fungite Bay - a tropical sea-cave that bulges sideways out of the crack wall right at the
 * water line (Y -350). Above the water: a sloping beach, mushroom-shaped rock islands, palms.
 * Below the water: a kelp / seagrass / coral floor that drops off into the deep crack sea.
 *
 * FIRST PASS (test build): vanilla blocks only. Custom blocks (pink sand, Golden/Giant kelp,
 * Lumen Bulb...) come later once the shape is approved.
 *
 * Everything here is a pure function of world position (plus the bay's fixed parameters), so
 * every chunk carves and decorates only its own 16x16 columns and the seams line up. It runs in
 * the late pass (GiantCrackParams.placeGobletTrees) after every crack has finished carving.
 */
public final class FungiteBay {
    public static final ResourceKey<Biome> BIOME = ResourceKey.create(Registries.BIOME, Alterna.id("fungite_bay"));
    public static final int WATER_Y = -350;
    private static final int SHELL = 7;      // shell thickness; the outer BEDROCK_SKIN blocks are bedrock
    private static final int BEDROCK_SKIN = 2;
    // Past this far behind the crack wall we are never inside the crack.
    private static final double MASK_DV = 18;
    // Outer skin turns to bedrock once this far behind the crack wall (it is buried in wall rock there anyway,
    // and it guarantees no bay rock is ever left facing the void past the crack's bedrock wall).
    private static final double SKIN_MIN_DV = 6;

    /** True where the open crack interior is (we never seal or floor over that). */
    public interface CrackMask {
        boolean inside(int x, int y, int z);
    }

    /** The crack's own wall rock (gneiss / trench stone at this depth) so the bay shell matches the wall. */
    public interface RockPicker {
        BlockState pick(int x, int y, int z);
    }

    private RockPicker rock = null;

    /** Mushroom-table mesa: flat vegetated cap on a pinched stem that flares out again at the water. */
    private record Mesa(double x, double z, double stemR, double capR, double baseR, int topY, int capK, boolean big) {}

    /** Sinkhole: a near-vertical shaft from the surface straight down into the bay ceiling. */
    private record Sinkhole(double x, double z, double r) {}

    /** One giant kelp: stalk from the sea floor to the surface, frond clumps, glowing bulbs, surface canopy. */

    /** Pile of rock lumps stacked on top of each other, near the back wall. */
    private record Stack(double[] cx, double[] cy, double[] cz, double[] rh, double[] rv) {}

    /** Slab of sea floor shoved up above the water; its exposed base is bedrock. */
    private record Uplift(double x, double z, double r, int topY, double tiltX, double tiltZ, int floorY) {}

    /** Rock ridge running along the land (a long, low, jagged outcrop). */
    private record Ridge(double ax, double az, double bx, double bz, double width, double height) {}

    // Crack frame at the water line: centre (cx, cz), long axis (cosO, sinO). The bay hugs one side
    // wall: 'la' runs along the crack, 'dv' is depth measured from the (smoothed) wall into the rock.
    private final double cx, cz, cosO, sinO;
    private final int side;
    private final double a0, halfLen;              // centre / half length along the crack
    private final double wallA0;                    // wallB[] is sampled every block from wallA0
    private final double[] wallB;
    private final double depthIn, front, dMid, dHalf, ceilH;
    private final int depth;
    private final long seed;
    private final Mesa[] mesas;
    private final Ridge[] ridges;
    private final Sinkhole[] sinkholes;
    private final Stack[] stacks;
    private final Uplift[] uplifts;
    private final CavyWarren[] warrens;
    /** Where the burrows of a shaft go: lowest height, and the direction from straight away from the crack. None reaches the old world floor. */
    private static final double[][] WARRENS = {{16, 1.0}, {16, -1.0}, {-16, 0.0}, {-48, 1.0}, {-48, -1.0}};
    private final int minX, maxX, minZ, maxZ;

    /**
     * @param wallA0 local-A of wallB[0]
     * @param wallB  distance from the crack centre line to its wall on this side, sampled every block along A
     */
    public FungiteBay(double cx, double cz, double cosO, double sinO, int side, double a0, double halfLen,
                      double wallA0, double[] wallB, long seed) {
        this.cx = cx; this.cz = cz; this.cosO = cosO; this.sinO = sinO; this.side = side;
        this.a0 = a0; this.halfLen = halfLen; this.wallA0 = wallA0; this.wallB = wallB;
        this.seed = seed;
        RandomSource r = RandomSource.create(seed);
        this.depthIn = 170 + r.nextDouble() * 30;  // back wall 170-200 blocks inside the rock
        this.front = 24;                            // the mouth reaches this far back over the open crack
        this.dMid = (depthIn - front) / 2.0;
        this.dHalf = (depthIn + front) / 2.0;
        this.ceilH = 52 + r.nextDouble() * 8;       // 52-60 above water
        this.depth = 20 + r.nextInt(11);            // 20-30 below water

        List<Mesa> list = new ArrayList<>();
        // a handful of huge mushroom mesas, then a ring of small ones
        int wantBig = 4 + r.nextInt(4), wantSmall = 10 + r.nextInt(8);
        for (int tries = 0; tries < 600 && list.size() < wantBig + wantSmall; tries++) {
            boolean big = list.size() < wantBig;
            double capR = big ? 18 + r.nextDouble() * 12 : 6 + r.nextDouble() * 6;
            double u = (r.nextDouble() * 2 - 1) * 0.88;
            double dv = 4 + r.nextDouble() * (depthIn * (big ? 0.55 : 0.7));
            double dn = (dv - dMid) / dHalf;
            double nr = Math.sqrt(sq(sq(u)) + sq(dn));
            if (nr > (big ? 0.72 : 0.85)) continue;
            double la = a0 + u * halfLen;
            double lb = side * (wallAt(la) + dv);
            double ix = cx + la * cosO - lb * sinO, iz = cz + la * sinO + lb * cosO;
            boolean clash = false;
            for (Mesa o : list) {
                double minD = o.capR + capR + (big || o.big ? 14 : 6);
                if (sq(o.x - ix) + sq(o.z - iz) < minD * minD) clash = true;
            }
            if (clash) continue;
            double ceilAt = WATER_Y + 1 + ceilH * Math.pow(Math.max(0, 1 - nr * nr), 0.42);
            int top = big ? WATER_Y + 24 + r.nextInt(14) : WATER_Y + 10 + r.nextInt(10);
            top = Math.min(top, (int) ceilAt - (big ? 14 : 8));
            if (top < WATER_Y + (big ? 16 : 7)) continue;
            int capK = big ? 6 + r.nextInt(4) : 3 + r.nextInt(2);
            double stemR = capR * (0.36 + r.nextDouble() * 0.12);
            double baseR = capR * (0.62 + r.nextDouble() * 0.18);
            list.add(new Mesa(ix, iz, stemR, capR, baseR, top, capK, big));
        }
        this.mesas = list.toArray(new Mesa[0]);

        List<Ridge> rl = new ArrayList<>();
        int wantRidges = 10 + r.nextInt(8);
        for (int tries = 0; tries < 200 && rl.size() < wantRidges; tries++) {
            double u = (r.nextDouble() * 2 - 1) * 0.85;
            double dv = depthIn * (0.38 + r.nextDouble() * 0.45);
            double la = a0 + u * halfLen;
            double lb = side * (wallAt(la) + dv);
            double ax = cx + la * cosO - lb * sinO, az = cz + la * sinO + lb * cosO;
            double ang = r.nextDouble() * Math.PI * 2, len = 14 + r.nextDouble() * 30;
            rl.add(new Ridge(ax, az, ax + Math.cos(ang) * len, az + Math.sin(ang) * len,
                    3 + r.nextDouble() * 4, 4 + r.nextDouble() * 9));
        }
        this.ridges = rl.toArray(new Ridge[0]);

        List<Sinkhole> sl = new ArrayList<>();
        int wantHoles = 1;
        for (int tries = 0; tries < 60 && sl.size() < wantHoles; tries++) {
            double rad = 30 + r.nextDouble() * 10;
            double u = (r.nextDouble() * 2 - 1) * 0.7;
            double dv = depthIn * (0.35 + r.nextDouble() * 0.35);
            double nr = Math.sqrt(sq(sq(u)) + sq((dv - dMid) / dHalf));
            if (nr > 0.75 || dv - rad < 25) continue;
            double la = a0 + u * halfLen;
            double lb = side * (wallAt(la) + dv);
            double hx = cx + la * cosO - lb * sinO, hz = cz + la * sinO + lb * cosO;
            boolean clash = false;
            for (Sinkhole o : sl) if (Math.sqrt(sq(o.x - hx) + sq(o.z - hz)) < o.r + rad + 40) clash = true;
            if (clash) continue;
            sl.add(new Sinkhole(hx, hz, rad));
        }
        this.sinkholes = sl.toArray(new Sinkhole[0]);

        // herds of cavies live all the way down the wall of each shaft, on the side away from the crack: two, one, two
        this.warrens = new CavyWarren[sinkholes.length * WARRENS.length];
        for (int i = 0; i < warrens.length; i++) {
            Sinkhole h = sinkholes[i / WARRENS.length];
            double[] slot = WARRENS[i % WARRENS.length];
            RandomSource q = RandomSource.create(seed ^ 0xCA77L * (i + 1));
            int y = (int) slot[0] + q.nextInt(9);
            double turn = Math.atan2(side * cosO, -side * sinO) + slot[1] + (q.nextDouble() - 0.5) * 0.4, dirX = Math.cos(turn), dirZ = Math.sin(turn);
            double[] c = holeCentre(h, y + 3);
            warrens[i] = new CavyWarren(c[0] + dirX * h.r, y, c[1] + dirZ * h.r, dirX, dirZ, q.nextLong(), (bx, by, bz) -> {
                double[] at = holeCentre(h, by);
                return Math.sqrt(sq(bx + 0.5 - at[0]) + sq(bz + 0.5 - at[1])) < holeRadius(h, bx, by, bz);
            }, this::wallRock);
        }

        // stacked rock mountains along the back, against the gneiss
        List<Stack> stl = new ArrayList<>();
        int wantStacks = 6 + r.nextInt(5);
        for (int tries = 0; tries < 120 && stl.size() < wantStacks; tries++) {
            double u = (r.nextDouble() * 2 - 1) * 0.85;
            double dv = depthIn * (0.74 + r.nextDouble() * 0.16);
            double la = a0 + u * halfLen;
            double lb = side * (wallAt(la) + dv);
            double bx = cx + la * cosO - lb * sinO, bz = cz + la * sinO + lb * cosO;
            boolean clash = false;
            for (Stack o : stl) if (sq(o.cx[0] - bx) + sq(o.cz[0] - bz) < 26 * 26) clash = true;
            if (clash) continue;
            int floor = new Col((int) Math.floor(bx), (int) Math.floor(bz)).floorY;
            int n = 3 + r.nextInt(4);
            double[] sx = new double[n], sy = new double[n], sz = new double[n], rh = new double[n], rv = new double[n];
            double x = bx, z = bz, y = floor, rad = 7 + r.nextDouble() * 5;
            for (int k = 0; k < n; k++) {
                double hgt = rad * (0.65 + r.nextDouble() * 0.25);
                sx[k] = x; sz[k] = z; sy[k] = y + hgt * 0.55; rh[k] = rad; rv[k] = hgt;
                double a = r.nextDouble() * Math.PI * 2;
                x += Math.cos(a) * rad * 0.35; z += Math.sin(a) * rad * 0.35;
                y += hgt * 0.95;
                rad *= 0.72 + r.nextDouble() * 0.12;
            }
            stl.add(new Stack(sx, sy, sz, rh, rv));
        }
        this.stacks = stl.toArray(new Stack[0]);

        // uplifted sea floor slabs with a bedrock base
        List<Uplift> ul = new ArrayList<>();
        int wantUp = 0; // (removed: not what was wanted)
        for (int tries = 0; tries < 120 && ul.size() < wantUp; tries++) {
            double u = (r.nextDouble() * 2 - 1) * 0.8;
            double dv = depthIn * (0.05 + r.nextDouble() * 0.17);
            double rad = 9 + r.nextDouble() * 13;
            double la = a0 + u * halfLen;
            double lb = side * (wallAt(la) + dv);
            double ux = cx + la * cosO - lb * sinO, uz = cz + la * sinO + lb * cosO;
            boolean clash = false;
            for (Uplift o : ul) if (Math.sqrt(sq(o.x - ux) + sq(o.z - uz)) < o.r + rad + 12) clash = true;
            for (Mesa m : mesas) if (Math.sqrt(sq(m.x - ux) + sq(m.z - uz)) < m.capR + rad + 6) clash = true;
            if (clash) continue;
            int floor = new Col((int) Math.floor(ux), (int) Math.floor(uz)).floorY;
            if (floor > WATER_Y - 3) continue;
            double ta = r.nextDouble() * Math.PI * 2, tilt = 0.15 + r.nextDouble() * 0.25;
            ul.add(new Uplift(ux, uz, rad, WATER_Y + 4 + r.nextInt(9), Math.cos(ta) * tilt, Math.sin(ta) * tilt, floor));
        }
        this.uplifts = ul.toArray(new Uplift[0]);

        // bounding box: walk the outline in crack space
        double mnX = Double.MAX_VALUE, mxX = -Double.MAX_VALUE, mnZ = Double.MAX_VALUE, mxZ = -Double.MAX_VALUE;
        for (double la = a0 - halfLen - SHELL - 4; la <= a0 + halfLen + SHELL + 4; la += 4) {
            for (double dv = -front - SHELL - 4; dv <= depthIn + SHELL + 8; dv += 8) {
                double lb = side * (wallAt(la) + dv);
                double x = cx + la * cosO - lb * sinO, z = cz + la * sinO + lb * cosO;
                mnX = Math.min(mnX, x); mxX = Math.max(mxX, x); mnZ = Math.min(mnZ, z); mxZ = Math.max(mxZ, z);
            }
        }
        for (CavyWarren w : warrens) { mnX = Math.min(mnX, w.minX); mxX = Math.max(mxX, w.maxX); mnZ = Math.min(mnZ, w.minZ); mxZ = Math.max(mxZ, w.maxZ); }
        this.minX = (int) Math.floor(mnX) - 12; this.maxX = (int) Math.ceil(mxX) + 12;
        this.minZ = (int) Math.floor(mnZ) - 12; this.maxZ = (int) Math.ceil(mxZ) + 12;
    }

    private double wallAt(double la) {
        double f = la - wallA0;
        int i = (int) Math.floor(f);
        if (i < 0) return wallB[0];
        if (i >= wallB.length - 1) return wallB[wallB.length - 1];
        double t = f - i;
        return wallB[i] * (1 - t) + wallB[i + 1] * t;
    }

    /** Middle of the bay at the water line (for the /findbay debug command). */
    public BlockPos center() {
        double lb = side * (wallAt(a0) + depthIn * 0.35);
        return BlockPos.containing(cx + a0 * cosO - lb * sinO, WATER_Y + 3, cz + a0 * sinO + lb * cosO);
    }

    /** Half of the bay's extent along the crack, in blocks (used to keep bridges/ledges away). */
    public double halfSpan() { return halfLen + SHELL + 10; }

    public int minChunkX() { return minX >> 4; }
    public int maxChunkX() { return maxX >> 4; }
    public int minChunkZ() { return minZ >> 4; }
    public int maxChunkZ() { return maxZ >> 4; }

    public boolean mightAffect(ChunkPos cp) {
        return cp.getMaxBlockX() >= minX && cp.getMinBlockX() <= maxX
                && cp.getMaxBlockZ() >= minZ && cp.getMinBlockZ() <= maxZ;
    }

    // ------------------------------------------------------------------ column shape
    private final class Col {
        double r, w, dv, rOuter;
        int floorY, ceilY, envTop, envBot, ridgeH;
        double holeD = 1e9, holeR = 0; // distance to nearest sinkhole axis and its radius

        Col(int x, int z) {
            double dx = x + 0.5 - cx, dz = z + 0.5 - cz;
            double la = dx * cosO + dz * sinO;
            double lb = -dx * sinO + dz * cosO;
            dv = side * lb - wallAt(la);
            double wob = 1.0 + 0.06 * noise(x, z, 0x11, 45.0) + 0.03 * noise(x, z, 0x12, 14.0);
            // super-ellipse: long straight run along the crack, rounded ends
            double u = (la - a0) / halfLen, dn = (dv - dMid) / dHalf;
            r = Math.sqrt(sq(sq(u)) + sq(dn)) / wob;
            double uo = (la - a0) / (halfLen + SHELL), dno = (dv - dMid) / (dHalf + SHELL);
            rOuter = Math.sqrt(sq(sq(uo)) + sq(dno)) / wob;
            w = clamp(dv / depthIn, 0, 1);
            // ragged coastline: coves and peninsulas
            double coast = 0.30 + 0.10 * noise(x, z, 0x21, 70.0) + 0.05 * noise(x, z, 0x25, 22.0);
            double sb = smoothstep(coast - 0.04, coast + 0.10, w);
            // inland: stepped plateaus with short cliffs between the steps
            double inland = smoothstep(coast + 0.06, coast + 0.40, w);
            double hRaw = inland * (6.0 + 14.0 * (0.5 + 0.5 * noise(x, z, 0x24, 55.0)) + 4.0 * noise(x, z, 0x26, 18.0));
            hRaw = Math.max(0, hRaw);
            double step = 4.0;
            double k = Math.floor(hRaw / step), fr = hRaw / step - k;
            double terr = step * (k + smoothstep(0.7, 1.0, fr));
            // sea side: deep water near the mouth; in patches, a shallow lagoon in front of the beach,
            // closed off by long sand bars / spits running out from the shore
            double lagoonMask = smoothstep(-0.15, 0.25, noise(x, z, 0x92, 90.0));
            double lagoonBand = smoothstep(coast - 0.30, coast - 0.18, w) * lagoonMask;
            double seaFloor = WATER_Y - depth + (1 - sb) * noise(x, z, 0x23, 14.0) * 3.0;
            double lagoonFloor = WATER_Y - 3 + noise(x, z, 0x93, 10.0) * 1.5;
            seaFloor = seaFloor + (lagoonFloor - seaFloor) * lagoonBand;
            double ridged = 1.0 - Math.abs(noise(x, z, 0x91, 48.0));
            double barBand = smoothstep(coast - 0.34, coast - 0.26, w) * (1 - smoothstep(coast - 0.10, coast - 0.02, w));
            double bar = smoothstep(0.86, 0.95, ridged) * barBand * Math.max(lagoonMask, 0.35);
            double level = seaFloor; // the sea floor without its sand bars
            if (bar > 0.05) seaFloor = Math.max(seaFloor, seaFloor + (WATER_Y + 1.5 - seaFloor) * bar);
            double landFloor = WATER_Y + 2 + terr;
            double rough = noise(x, z, 0x22, 11.0) * (0.5 + 0.5 * sb);
            floorY = (int) Math.floor(seaFloor + (landFloor - seaFloor) * sb + rough);
            int bed = (int) Math.floor(level + (landFloor - level) * sb + rough);
            for (Sinkhole h : sinkholes) {
                double d = Math.sqrt(sq(x + 0.5 - h.x) + sq(z + 0.5 - h.z)) * (1.0 + 0.08 * noise(x, z, 0xA1, 12.0));
                if (d - h.r < holeD - holeR) { holeD = d; holeR = h.r; }
            }
            ridgeH = 0;
            if (floorY > WATER_Y + 1) {
                for (Ridge rd : ridges) {
                    double d = segDist(x + 0.5, z + 0.5, rd);
                    if (d >= rd.width) continue;
                    double hh = rd.height * (1 - sq(d / rd.width)) * (0.65 + 0.35 * noise(x, z, 0x27, 4.0));
                    ridgeH = Math.max(ridgeH, (int) Math.round(hh));
                }
            }
            double dome = Math.pow(Math.max(0, 1 - r * r), 0.42);
            double cn = noise(x, z, 0x33, 7.0) * 2.5;
            ceilY = (int) Math.floor(WATER_Y + 1 + ceilH * dome + cn * dome);
            // outer envelope = the same shape grown by SHELL blocks in every direction
            double domeO = Math.pow(Math.max(0, 1 - rOuter * rOuter), 0.42);
            int ceilOuter = (int) Math.floor(WATER_Y + 1 + (ceilH + SHELL) * domeO + cn * domeO);
            envTop = r <= 1.0 ? Math.max(ceilY + SHELL, ceilOuter) : Math.max(ceilOuter, WATER_Y + 2);
            // a sand bar rises out of the sea floor alone: the bedrock stays where it is and the inside of the bar is rock
            envBot = Math.min(bed, floorY) - SHELL;
            if (ridgeH > 0 && floorY + ridgeH + 3 > ceilY) ridgeH = Math.max(0, ceilY - floorY - 3);
        }

        boolean in() { return r <= 1.0; }

        boolean inHole() { return holeD < holeR; }
    }

    private static double segDist(double px, double pz, Ridge rd) {
        double vx = rd.bx - rd.ax, vz = rd.bz - rd.az;
        double t = clamp(((px - rd.ax) * vx + (pz - rd.az) * vz) / (vx * vx + vz * vz), 0, 1);
        return Math.sqrt(sq(px - (rd.ax + vx * t)) + sq(pz - (rd.az + vz * t)));
    }

    /** Layered grey stone, the way the mesas in the concept art are banded. */
    private BlockState strata(int x, int y, int z) {
        double band = y + 2.0 * noise(x, z, 0x81, 20.0);
        int b = Math.floorMod((int) Math.floor(band / 3.0), 5);
        float h = hash01(x, y, z, 0x15);
        if (h < 0.08f) return Blocks.COBBLESTONE.defaultBlockState();
        return switch (b) {
            case 0 -> Blocks.STONE.defaultBlockState();
            case 1 -> Blocks.ANDESITE.defaultBlockState();
            case 2 -> Blocks.TUFF.defaultBlockState();
            case 3 -> Blocks.STONE.defaultBlockState();
            default -> Blocks.CALCITE.defaultBlockState();
        };
    }

    private BlockState stackBlock(int x, int y, int z) {
        for (Stack st : stacks) {
            if (Math.abs(x + 0.5 - st.cx[0]) > st.rh[0] * 1.6 + 8 || Math.abs(z + 0.5 - st.cz[0]) > st.rh[0] * 1.6 + 8) continue;
            for (int k = 0; k < st.cx.length; k++) {
                double e = sq((x + 0.5 - st.cx[k]) / st.rh[k]) + sq((y + 0.5 - st.cy[k]) / (st.rv[k] * 0.6)) + sq((z + 0.5 - st.cz[k]) / st.rh[k]);
                if (e < 1.0 + 0.18 * noise(x + y * 7, z - y * 3, 0xB1 + k, 4.0)) {
                    float h = hash01(x, y, z, 0xB2);
                    if (h < 0.12f) return Blocks.COBBLESTONE.defaultBlockState();
                    return wallRock(x, y, z);
                }
            }
        }
        return null;
    }

    private BlockState upliftBlock(int x, int y, int z) {
        for (Uplift u : uplifts) {
            double dx = x + 0.5 - u.x, dz = z + 0.5 - u.z;
            if (Math.abs(dx) > u.r + 4 || Math.abs(dz) > u.r + 4) continue;
            double d = Math.sqrt(dx * dx + dz * dz) * (1.0 + 0.14 * noise(x, z, 0xB3, 6.0));
            int top = (int) Math.floor(u.topY + dx * u.tiltX + dz * u.tiltZ + noise(x, z, 0xB4, 5.0));
            if (y > top || y <= u.floorY - 1) continue;
            // steep cliffs, slightly undercut near the water
            double rr = u.r * (y < WATER_Y + 2 ? 0.92 : 1.0);
            if (d > rr) continue;
            if (y == top) return top - WATER_Y <= 3 ? coralSand(2) : Blocks.GRASS_BLOCK.defaultBlockState();
            if (y >= top - 1 && top - WATER_Y > 3) return Blocks.DIRT.defaultBlockState();
            // the shoved-up base shows bedrock
            if (y <= WATER_Y + 2 + 2.5 * noise(x + y, z, 0xB5, 4.0)) return Blocks.BEDROCK.defaultBlockState();
            return strata(x, y, z);
        }
        return null;
    }

    private record Spike(double x, double z, int ceil, double len, double rad) {}
    private record Boulder(double x, double y, double z, double r) {}

    /** Stalactites on the roof, sampled on a grid so every chunk sees the same ones. */
    private List<Spike> spikesForChunk(ChunkPos cp) {
        List<Spike> out = new ArrayList<>();
        final int cell = 9, reach = 7;
        for (int gx = Math.floorDiv(cp.getMinBlockX() - reach, cell); gx <= Math.floorDiv(cp.getMaxBlockX() + reach, cell); gx++)
            for (int gz = Math.floorDiv(cp.getMinBlockZ() - reach, cell); gz <= Math.floorDiv(cp.getMaxBlockZ() + reach, cell); gz++) {
                long h = mix64(seed ^ 0x5717L ^ (gx * 0x632BE59BD9B4E019L) ^ (gz * 0x85157AF5L));
                if (((h >>> 3) & 0xFF) > 140) continue;
                int ax = gx * cell + (int) ((h >>> 12) & 0xFF) % cell, az = gz * cell + (int) ((h >>> 24) & 0xFF) % cell;
                Col c = new Col(ax, az);
                if (!c.in() || c.r > 0.82) continue;
                boolean nearHole = false;
                for (Sinkhole sh : sinkholes) if (Math.sqrt(sq(ax - sh.x) + sq(az - sh.z)) < sh.r + 22) nearHole = true;
                if (nearHole) continue;
                double t = ((h >>> 36) & 0xFF) / 255.0;
                double len = 3 + t * t * 24;
                // the roof must be roughly level around the spike, or the cone would hang free on one side
                double probe = 1.5 + len * 0.17;
                int hi = c.ceilY, lo = c.ceilY;
                for (int q = 0; q < 8; q++) {
                    double a = q * Math.PI / 4;
                    int cc = new Col((int) Math.floor(ax + Math.cos(a) * probe), (int) Math.floor(az + Math.sin(a) * probe)).ceilY;
                    hi = Math.max(hi, cc); lo = Math.min(lo, cc);
                }
                if (hi - lo > 4) continue;
                int room = c.ceilY - Math.max(c.floorY, WATER_Y);
                if (room < len + 6) len = room - 6;
                if (len < 3) continue;
                out.add(new Spike(ax + 0.5, az + 0.5, c.ceilY, len, 0.9 + len * 0.17));
            }
        return out;
    }

    /** Granite boulders lying on the beach and in the shallows. */
    private List<Boulder> bouldersForChunk(ChunkPos cp) {
        List<Boulder> out = new ArrayList<>();
        final int cell = 9, reach = 5;
        for (int gx = Math.floorDiv(cp.getMinBlockX() - reach, cell); gx <= Math.floorDiv(cp.getMaxBlockX() + reach, cell); gx++)
            for (int gz = Math.floorDiv(cp.getMinBlockZ() - reach, cell); gz <= Math.floorDiv(cp.getMaxBlockZ() + reach, cell); gz++) {
                long h = mix64(seed ^ 0xB01DL ^ (gx * 0x632BE59BD9B4E019L) ^ (gz * 0x85157AF5L));
                if (((h >>> 3) & 0xFF) > 95) continue;
                int ax = gx * cell + (int) ((h >>> 12) & 0xFF) % cell, az = gz * cell + (int) ((h >>> 24) & 0xFF) % cell;
                Col c = new Col(ax, az);
                if (!c.in() || c.floorY < WATER_Y - 2 || c.floorY > WATER_Y + 5) continue;
                double t = ((h >>> 36) & 0xFF) / 255.0;
                double rad = 1.0 + t * t * 3.5;
                out.add(new Boulder(ax + 0.5, c.floorY + 0.5 + rad * 0.25, az + 0.5, rad));
            }
        return out;
    }

    private BlockState landformBlock(int x, int y, int z, List<Spike> spikes, List<Boulder> boulders) {
        double px = x + 0.5, py = y + 0.5, pz = z + 0.5;
        for (Spike sp : spikes) {
            double t = sp.ceil - y;
            if (t < -10 || t > sp.len) continue;
            double rr = sp.rad * Math.pow(Math.max(0, 1 - Math.max(0, t) / sp.len), 1.3);
            double d = Math.sqrt(sq(px - sp.x) + sq(pz - sp.z)) * (1.0 + 0.12 * noise(x + y * 3, z, 0xB6, 3.0));
            if (d < rr) return wallRock(x, y, z);
        }
        for (Boulder b : boulders) {
            double e = sq((px - b.x) / b.r) + sq((py - b.y) / (b.r * 0.8)) + sq((pz - b.z) / b.r);
            if (e < 1.0 + 0.15 * noise(x + y * 5, z, 0xB7, 2.0)) {
                return hash01(x, y, z, 0xB8) < 0.2f ? Blocks.POLISHED_GRANITE.defaultBlockState() : Blocks.GRANITE.defaultBlockState();
            }
        }
        BlockState s1 = upliftBlock(x, y, z);
        if (s1 != null) return s1;
        return stackBlock(x, y, z);
    }

    private BlockState mesaBlock(int x, int y, int z) {
        for (Mesa m : mesas) {
            double d0 = Math.sqrt(sq(x + 0.5 - m.x) + sq(z + 0.5 - m.z));
            if (d0 > m.capR * 1.25 + 2) continue;
            // lobed outline
            double d = d0 * (1.0 + 0.12 * noise(x, z, 0x77, m.big ? 9.0 : 5.0));
            int capBot = m.topY - m.capK;
            int topSurf = m.topY + (int) Math.round(1.2 * Math.max(0, 1 - sq(d / m.capR)));
            if (y > topSurf) continue;
            double rad;
            if (y >= capBot) {
                // cap: rounded rim at the top edge
                rad = m.capR - Math.max(0, y - (m.topY - 1)) * 1.5;
            } else if (y >= capBot - (m.big ? 10 : 4)) {
                // concave underside sweeping into the stem
                double t = (capBot - y) / (double) (m.big ? 10 : 4);
                rad = m.stemR + (m.capR - m.stemR) * sq(1 - t);
            } else {
                // stem, flaring out again toward the water and spreading under it
                double t = clamp((capBot - (m.big ? 10 : 4) - y) / (double) Math.max(1, capBot - (m.big ? 10 : 4) - WATER_Y), 0, 1.6);
                rad = m.stemR + (m.baseR - m.stemR) * smoothstep(0.35, 1.0, t);
            }
            rad *= 1.0 + 0.06 * noise(x + y * 7, z, 0x78, 3.0);
            if (d > rad) continue;
            if (y == topSurf) return Blocks.GRASS_BLOCK.defaultBlockState();
            if (y >= topSurf - 2) return Blocks.DIRT.defaultBlockState();
            if (y <= WATER_Y + 1 && hash01(x, y, z, 0x16) < 0.4f) return Blocks.MOSSY_COBBLESTONE.defaultBlockState();
            return strata(x, y, z);
        }
        return null;
    }

    private BlockState wallRock(int x, int y, int z) {
        if (rock != null) return rock.pick(x, y, z);
        float h = hash01(x, y, z, 0x99);
        return h < 0.6f ? Blocks.STONE.defaultBlockState() : h < 0.85f ? Blocks.TUFF.defaultBlockState() : Blocks.ANDESITE.defaultBlockState();
    }

    private BlockState coralSand(int pink) {
        return ModBlocks.CORAL_SAND.get().defaultBlockState().setValue(CoralSandBlock.PINKNESS, Math.max(0, Math.min(3, pink)));
    }

    private BlockState floorBlock(Col col, int x, int y, int z) {
        int below = col.floorY - y; // 0 = top
        int above = col.floorY - WATER_Y; // height of this column's ground above the water
        // one muddy stretch of shore per bay
        if (above >= -4 && above <= 3 && noise(x, z, 0xD1, 140.0) > 0.30 + 0.08 * noise(x, z, 0xD2, 9.0)) {
            return below <= 1 ? Blocks.MUD.defaultBlockState() : below == 2 ? Blocks.PACKED_MUD.defaultBlockState() : Blocks.SANDSTONE.defaultBlockState();
        }
        if (above > 0) {
            boolean grassy = above >= 5 && noise(x, z, 0x44, 16.0) > -0.35;
            if (grassy) return below == 0 ? Blocks.GRASS_BLOCK.defaultBlockState() : Blocks.DIRT.defaultBlockState();
            if (below >= 3) return Blocks.SANDSTONE.defaultBlockState();
            // closer to the water = pinker
            int jitter = hash01(x, 0, z, 0x46) < 0.25f ? 1 : 0;
            int pink = above <= 1 ? 3 : above == 2 ? 2 : above <= 3 ? 1 : 0;
            return coralSand(pink + (pink < 3 ? jitter : 0));
        }
        if (below >= 3) return Blocks.SANDSTONE.defaultBlockState();
        double n = noise(x, z, 0x45, 8.0);
        if (n > 0.5) return Blocks.GRAVEL.defaultBlockState();
        if (n < -0.6) return Blocks.CLAY.defaultBlockState();
        return coralSand(3);
    }

    /**
     * Fills the envelope around the bay so it never opens into the void past the crack's bedrock
     * wall: inside = rock wherever there is air, outermost layers = bedrock (only past the old wall).
     */
    private void seal(WorldGenLevel level, BlockPos.MutableBlockPos p, CrackMask mask, Col col, boolean skin) {
        BlockState cur = level.getBlockState(p);
        boolean bedrockSkin = skin && col.dv > SKIN_MIN_DV;
        // the crack's own bedrock wall the bay cut through: never leave it showing inside the shell
        // (checked before the crack mask - the crack interior never holds bedrock)
        if (!bedrockSkin && cur.is(Blocks.BEDROCK)) {
            level.setBlock(p, wallRock(p.getX(), p.getY(), p.getZ()), 2);
            return;
        }
        if (col.dv < MASK_DV && mask.inside(p.getX(), p.getY(), p.getZ())) return;
        if (skin && col.dv > SKIN_MIN_DV) {
            if (!cur.is(Blocks.BEDROCK)) level.setBlock(p, Blocks.BEDROCK.defaultBlockState(), 2);
            return;
        }
        // inside the shell: fill void, and swap out the old crack bedrock wall the bay cut through
        if (cur.isAir() || !cur.getFluidState().isEmpty() || cur.is(Blocks.BEDROCK)) {
            level.setBlock(p, wallRock(p.getX(), p.getY(), p.getZ()), 2);
        }
    }

    private static boolean keep(BlockState s) {
        return s.is(BlockTags.LOGS) || s.is(BlockTags.LEAVES);
    }

    /** The columns of a chunk. Next to a steep drop the rock under a column reaches below the sea floor beside it. */
    private Col[] columns(ChunkPos cp) {
        int x0 = cp.getMinBlockX(), z0 = cp.getMinBlockZ();
        Col[] cols = new Col[256];
        for (int i = 0; i < 256; i++) cols[i] = new Col(x0 + (i >> 4), z0 + (i & 15));
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) for (Direction d : Direction.Plane.HORIZONTAL) {
            int nx = lx + d.getStepX(), nz = lz + d.getStepZ();
            Col next = nx >= 0 && nx < 16 && nz >= 0 && nz < 16 ? cols[nx * 16 + nz] : new Col(x0 + nx, z0 + nz), col = cols[lx * 16 + lz];
            if (next.in()) col.envBot = Math.min(col.envBot, next.floorY - 4);
        }
        return cols;
    }

    /** Closes the holes to the void that sand bars used to have on both sides, in a chunk that is already there. */
    public void mend(WorldGenLevel level, ChunkPos cp, CrackMask mask, RockPicker rockPicker) {
        this.rock = rockPicker;
        double skinR = 1.0 - (BEDROCK_SKIN + 0.5) / (dHalf + SHELL);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        Col[] cols = columns(cp);
        for (int x = cp.getMinBlockX(); x <= cp.getMaxBlockX(); x++) for (int z = cp.getMinBlockZ(); z <= cp.getMaxBlockZ(); z++) {
            Col col = cols[(x & 15) * 16 + (z & 15)];
            if (col.envBot >= col.floorY - SHELL || col.rOuter > 1.0 && !col.in()) continue;
            boolean sideSkin = !col.in() && col.rOuter > skinR;
            for (int y = col.envBot; y <= col.floorY - SHELL + BEDROCK_SKIN - 1; y++) seal(level, p.set(x, y, z), mask, col, sideSkin || y <= col.envBot + (BEDROCK_SKIN - 1));
        }
    }

    // ------------------------------------------------------------------ main entry
    public void generate(WorldGenLevel level, ChunkPos cp, CrackMask mask, RockPicker rockPicker) {
        this.rock = rockPicker;
        int x0 = cp.getMinBlockX(), z0 = cp.getMinBlockZ();
        Col[] cols = columns(cp);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        double skinR = 1.0 - (BEDROCK_SKIN + 0.5) / (dHalf + SHELL);
        List<Spike> chunkSpikes = spikesForChunk(cp);
        List<Boulder> chunkBoulders = bouldersForChunk(cp);
        int yBot = WATER_Y - depth - SHELL - 8;
        int yTop = WATER_Y + (int) ceilH + SHELL + 8;
        boolean any = false;

        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int x = x0 + lx, z = z0 + lz;
            Col col = cols[lx * 16 + lz];
            if (col.rOuter > 1.0 && !col.in()) continue;
            any = true;
            boolean in = col.in();
            boolean sideSkin = !in && col.rOuter > skinR;
            for (int y = Math.max(yBot, col.envBot); y <= Math.min(yTop, col.envTop); y++) {
                p.set(x, y, z);
                if (in && y > col.floorY && y <= col.ceilY) {
                    BlockState isl = mesaBlock(x, y, z);
                    if (isl == null && y <= col.floorY + col.ridgeH && col.ridgeH > 0) {
                        isl = y >= col.floorY + col.ridgeH ? (col.ridgeH < 4 ? Blocks.MOSS_BLOCK.defaultBlockState() : strata(x, y, z)) : strata(x, y, z);
                    }
                    if (isl == null) isl = landformBlock(x, y, z, chunkSpikes, chunkBoulders);
                    if (isl != null) { level.setBlock(p, isl, 2); continue; }
                    BlockState cur = level.getBlockState(p);
                    if (keep(cur)) continue;
                    BlockState fill = y <= WATER_Y ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
                    level.setBlock(p, fill, 2);
                } else if (in && y <= col.floorY && y > col.floorY - 4) {
                    if (col.dv < MASK_DV && mask.inside(x, y, z)) continue; // the deep-sea drop-off stays open
                    level.setBlock(p, floorBlock(col, x, y, z), 2);
                } else {
                    boolean skin = sideSkin || y >= col.envTop - (BEDROCK_SKIN - 1) || y <= col.envBot + (BEDROCK_SKIN - 1);
                    seal(level, p, mask, col, skin);
                }
            }
        }
        if (!any) {
            for (CavyWarren w : warrens) w.generate(level, cp, mask);
            return;
        }

        carveSinkholes(level, cp, cols, mask);
        for (CavyWarren w : warrens) w.generate(level, cp, mask);
        placeWormBurrows(level, cp);
        placeMesaTrees(level, cp);
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            Col col = cols[lx * 16 + lz];
            if (col.in()) decorateColumn(level, x0 + lx, z0 + lz, col, mask);
        }
        spawnLife(level, cp, cols);
        settleEmberquills(level, cp, cols);
        paintBiome(level, cp, mask);
    }

    // ------------------------------------------------------------------ decoration
    private void decorateColumn(WorldGenLevel level, int x, int z, Col col, CrackMask mask) {
        RandomSource r = RandomSource.create(seed ^ (x * 3129871L) ^ (z * 116129781L));
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();

        placeLights(level, x, z, col, mask);

        // dry ground (beach or island top): scan down from the ceiling
        for (int y = col.ceilY - 1; y > WATER_Y; y--) {
            p.set(x, y, z);
            BlockState s = level.getBlockState(p);
            if (s.isAir()) continue;
            if (!level.getBlockState(p.above()).isAir()) return;
            BlockPos up = p.above();
            if (s.is(Blocks.GRASS_BLOCK)) {
                float f = r.nextFloat();
                double lush = 0.5 + 0.5 * noise(x, z, 0x52, 9.0);
                if (f < 0.03f && level.getBlockState(up.above()).isAir()) {
                    placeDouble(level, up, Blocks.LARGE_FERN.defaultBlockState());
                } else if (f < 0.05f && level.getBlockState(up.above()).isAir()) {
                    placeDouble(level, up, Blocks.PITCHER_PLANT.defaultBlockState());
                } else if (f < 0.10f) {
                    level.setBlock(up, Blocks.FERN.defaultBlockState(), 2);
                } else if (f < 0.10f + 0.10f * lush) {
                    level.setBlock(up, Blocks.ORANGE_TULIP.defaultBlockState(), 2);
                } else if (f < 0.22f) {
                    level.setBlock(up, Blocks.RED_TULIP.defaultBlockState(), 2);
                } else if (f < 0.25f) {
                    level.setBlock(up, Blocks.TORCHFLOWER.defaultBlockState(), 2);
                } else if (f < 0.28f) {
                    level.setBlock(up, (r.nextBoolean() ? Blocks.AZALEA : Blocks.FLOWERING_AZALEA).defaultBlockState(), 2);
                } else if (f < 0.31f) {
                    level.setBlock(up, Blocks.BUSH.defaultBlockState(), 2);
                } else if (f < 0.36f) {
                    level.setBlock(up, Blocks.PINK_PETALS.defaultBlockState(), 2);
                } else if (f < 0.55f) {
                    level.setBlock(up, Blocks.SHORT_GRASS.defaultBlockState(), 2);
                }
            } else if (s.is(ModBlocks.CORAL_SAND.get())) {
                if (r.nextFloat() < 0.05f && y <= WATER_Y + 2 && nextToWater(level, p)) {
                    int h = 1 + r.nextInt(3);
                    for (int i = 0; i < h && level.getBlockState(up.above(i)).isAir(); i++) {
                        level.setBlock(up.above(i), Blocks.SUGAR_CANE.defaultBlockState(), 2);
                    }
                }
            }
            return;
        }

        // sea floor
        if (col.floorY >= WATER_Y) return;
        p.set(x, col.floorY, z);
        BlockState floor = level.getBlockState(p);
        if (floor.isAir() || !floor.getFluidState().isEmpty()) return;
        BlockPos up = p.above();
        if (!level.getBlockState(up).is(Blocks.WATER)) return;
        int water = WATER_Y - col.floorY; // water blocks above the floor
        float f = r.nextFloat();
        if (water <= 6) {
            // shallow reef
            if (f < 0.16f) {
                level.setBlock(up, pick(r, CORAL_PLANTS), 2);
            } else if (f < 0.24f) {
                level.setBlock(up, pick(r, CORAL_FANS), 2);
            } else if (f < 0.28f && water >= 3) {
                level.setBlock(p, pick(r, CORAL_BLOCKS), 2);
                if (level.getBlockState(up).is(Blocks.WATER) && r.nextBoolean()) level.setBlock(up, pick(r, CORAL_PLANTS), 2);
            } else if (f < 0.45f) {
                level.setBlock(up, Blocks.SEAGRASS.defaultBlockState(), 2);
            } else if (f < 0.47f) {
                level.setBlock(up, Blocks.SEA_PICKLE.defaultBlockState().setValue(SeaPickleBlock.PICKLES, 1 + r.nextInt(4)), 2);
            }
        } else {
            if (water >= 12 && placeKelp(level, x, col.floorY, z)) return;
            if (f < 0.42f) {
                level.setBlock(up, Blocks.SEAGRASS.defaultBlockState(), 2);
            } else if (f < 0.48f && level.getBlockState(up.above()).is(Blocks.WATER)) {
                level.setBlock(up, Blocks.TALL_SEAGRASS.defaultBlockState()
                        .setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER), 2);
                level.setBlock(up.above(), Blocks.TALL_SEAGRASS.defaultBlockState()
                        .setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER), 2);
            } else if (f < 0.56f && noise(x, z, 0xC7, 24.0) > 0.1) {
                BlockState grass = ModBlocks.GIANT_SEAGRASS.get().defaultBlockState().setValue(GiantSeagrassBlock.TURN, r.nextInt(4));
                int tall = 3 + r.nextInt(6), room = 0;
                while (room < tall && level.getBlockState(up.above(room)).is(Blocks.WATER)) room++;
                for (int k = 0; k < room; k++) level.setBlock(up.above(k), grass.setValue(GiantSeagrassBlock.TIP, k == room - 1).setValue(GiantSeagrassBlock.BASE, k == 0), 2);
            } else if (f > 0.997f) {
                level.setBlock(up, ModBlocks.GIANT_CLAM.get().defaultBlockState().setValue(GiantClamBlock.FACING, Direction.from2DDataValue(r.nextInt(4)))
                        .setValue(GiantClamBlock.PEARL, r.nextInt(4) == 0), 2);
            } else if (f > 0.98f) {
                level.setBlock(up, ModBlocks.SCALLOPS.get().defaultBlockState().setValue(ShellClusterBlock.SHELLS, 1 + r.nextInt(4)), 2);
            } else if (f > 0.975f) {
                level.setBlock(up, Blocks.SEA_PICKLE.defaultBlockState().setValue(SeaPickleBlock.PICKLES, 2 + r.nextInt(3)), 2);
            } else if (f > 0.969f) {
                com.huwng.alterna.worldgen.sea.SeaCritters.put(level, up, Direction.DOWN, r.nextInt(3) == 0, false, r);
            }
        }
    }

    private static final Block[] CORAL_PLANTS = {Blocks.TUBE_CORAL, Blocks.BRAIN_CORAL, Blocks.BUBBLE_CORAL, Blocks.FIRE_CORAL, Blocks.HORN_CORAL};
    private static final Block[] CORAL_FANS = {Blocks.TUBE_CORAL_FAN, Blocks.BRAIN_CORAL_FAN, Blocks.BUBBLE_CORAL_FAN, Blocks.FIRE_CORAL_FAN, Blocks.HORN_CORAL_FAN};
    private static final Block[] CORAL_BLOCKS = {Blocks.TUBE_CORAL_BLOCK, Blocks.BRAIN_CORAL_BLOCK, Blocks.BUBBLE_CORAL_BLOCK, Blocks.FIRE_CORAL_BLOCK, Blocks.HORN_CORAL_BLOCK};

    private static BlockState pick(RandomSource r, Block[] arr) {
        return arr[r.nextInt(arr.length)].defaultBlockState();
    }

    private static void placeDouble(WorldGenLevel level, BlockPos pos, BlockState base) {
        level.setBlock(pos, base.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER), 2);
        level.setBlock(pos.above(), base.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER), 2);
    }

    private static boolean nextToWater(WorldGenLevel level, BlockPos p) {
        return level.getBlockState(p.north()).is(Blocks.WATER) || level.getBlockState(p.south()).is(Blocks.WATER)
                || level.getBlockState(p.east()).is(Blocks.WATER) || level.getBlockState(p.west()).is(Blocks.WATER);
    }

    // ------------------------------------------------------------------ trees (deterministic, chunk-clipped)
    private void setTree(WorldGenLevel level, ChunkPos cp, int x, int y, int z, BlockState s, boolean log) {
        if (x < cp.getMinBlockX() || x > cp.getMaxBlockX() || z < cp.getMinBlockZ() || z > cp.getMaxBlockZ()) return;
        BlockPos q = new BlockPos(x, y, z);
        BlockState cur = level.getBlockState(q);
        if (cur.isAir() || cur.canBeReplaced() || (log && cur.is(BlockTags.LEAVES))) level.setBlock(q, s, 2);
    }

    /**
     * "Natural" daylight: invisible light blocks on a sparse grid, a few blocks above the ground,
     * under the mesa caps, and halfway down the water column. No visible light sources.
     */
    private void placeLights(WorldGenLevel level, int x, int z, Col col, CrackMask mask) {
        if (!BayLamps.onGrid(x, z) || col.dv < MASK_DV && mask.inside(x, WATER_Y, z)) return; // none over the open rift
        BayLamps.light(level, x, z, col.ceilY, Math.max(col.floorY, WATER_Y - 40) + 1, 9);
    }

    /** Redoes the hidden lights and the edge of the biome in a chunk that already exists (/fixbays). */
    public void relight(WorldGenLevel level, ChunkPos cp, CrackMask mask) {
        boolean[] rift = new boolean[16];
        for (int i = 0; i < 16; i++) rift[i] = openRift(cp.getMinBlockX() + (i >> 2) * 4 + 2, cp.getMinBlockZ() + (i & 3) * 4 + 2, mask);
        BayLamps.unpaint(level, cp, BIOME, WATER_Y + (int) ceilH + 28, rift);
        for (int x = cp.getMinBlockX(); x <= cp.getMaxBlockX(); x++) for (int z = cp.getMinBlockZ(); z <= cp.getMaxBlockZ(); z++) {
            Col col = new Col(x, z);
            if (col.r > 1.0) continue;
            BayLamps.clear(level, x, z, WATER_Y - 60, col.ceilY + 2);
            placeLights(level, x, z, col, mask);
        }
    }

    private boolean openRift(int x, int z, CrackMask mask) {
        Col col = new Col(x, z);
        return col.dv < MASK_DV && mask.inside(x, WATER_Y, z);
    }



    /** A few flat-crowned trees on the big mesas. */
    private void placeMesaTrees(WorldGenLevel level, ChunkPos cp) {
        BlockState log = Blocks.ACACIA_LOG.defaultBlockState();
        BlockState leaves = Blocks.ACACIA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (Mesa m : mesas) {
            if (!m.big) continue;
            RandomSource r = RandomSource.create(seed ^ ((long) m.x * 31L) ^ ((long) m.z * 17L));
            int n = 1 + r.nextInt(3);
            for (int t = 0; t < n; t++) {
                double a = r.nextDouble() * Math.PI * 2, rr = r.nextDouble() * m.capR * 0.55;
                int ix = (int) Math.floor(m.x + Math.cos(a) * rr), iz = (int) Math.floor(m.z + Math.sin(a) * rr);
                int h = 3 + r.nextInt(3);
                if (ix + 6 < cp.getMinBlockX() || ix - 6 > cp.getMaxBlockX() || iz + 6 < cp.getMinBlockZ() || iz - 6 > cp.getMaxBlockZ()) continue;
                int g = m.topY + 2;
                for (int i = 0; i < h; i++) setTree(level, cp, ix, g + i, iz, log, true);
                int top = g + h;
                for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
                    int d2 = dx * dx + dz * dz;
                    if (d2 <= 10) setTree(level, cp, ix + dx, top, iz + dz, leaves, false);
                    if (d2 <= 3) setTree(level, cp, ix + dx, top + 1, iz + dz, leaves, false);
                }
            }
        }
    }

    // ------------------------------------------------------------------ colossal kelp
    private static final int KELP_CELL = 7;

    /** Grows a colossal kelp on this block of the sea floor if it is the one of its grid cell. */
    private boolean placeKelp(WorldGenLevel level, int x, int floorY, int z) {
        int gx = Math.floorDiv(x, KELP_CELL), gz = Math.floorDiv(z, KELP_CELL);
        long h = mix64(seed ^ 0x6E1BL ^ (gx * 0x632BE59BD9B4E019L) ^ (gz * 0x85157AF5L));
        if (x - gx * KELP_CELL != ((h >>> 12) & 0xFF) % KELP_CELL || z - gz * KELP_CELL != ((h >>> 24) & 0xFF) % KELP_CELL) return false;
        if ((h >>> 3 & 0xFF) > 150 + 90 * noise(x, z, 0xC5, 40.0)) return false;
        // the tops stay a little under the surface, not all at the same height
        int top = WATER_Y - 2 - (int) (h >>> 50 & 7) % 5, blocks = 0;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        while (floorY + 1 + blocks <= top) {
            BlockState there = level.getBlockState(p.set(x, floorY + 1 + blocks, z));
            if (!there.is(Blocks.WATER) && !there.is(Blocks.LIGHT)) break;
            blocks++;
        }
        int pieces = blocks / ColossalKelpBlock.PIECE;
        if (pieces < 3) return false;
        ColossalKelpBlock kelp = (noise(x, z, 0xC6, 60.0) > 0.05 ? ModBlocks.GOLDEN_COLOSSAL_KELP : ModBlocks.COLOSSAL_KELP).get();
        BlockPos root = new BlockPos(x, floorY + 1, z);
        for (int k = 0; k < pieces * ColossalKelpBlock.PIECE; k++) level.setBlock(p.set(x, floorY + 1 + k, z), kelp.grown(root, k, pieces), 2);
        return true;
    }

    // ------------------------------------------------------------------ sinkholes
    private static final int RIM = 26; // width of the slumped ground around the mouth

    /** Centre drift of a shaft with height, so it wanders instead of being a straight tube. */
    private double[] holeCentre(Sinkhole h, int y) {
        return new double[]{h.x + 4.0 * noise(y, 0, 0xA2 ^ (long) h.x, 60.0), h.z + 4.0 * noise(0, y, 0xA3 ^ (long) h.z, 60.0)};
    }

    private double holeRadius(Sinkhole h, int x, int y, int z) {
        return h.r * (1.0 + 0.05 * noise(y, 0, 0xA4 ^ (long) h.r, 24.0))
                + 1.6 * noise(x + y * 2, z - y, 0xA5, 9.0)
                + 0.6 * noise(x, z + y * 3, 0xA6, 4.0);
    }

    /** The ledges in front of the cavy burrows. */
    List<BlockPos> warrens() {
        return java.util.Arrays.stream(warrens).map(CavyWarren::entrance).toList();
    }

    /**
     * Opens the shafts from the surface down through the bay roof. Inside the shaft everything
     * (rock, water, lava, trees, ores) is cleared; around it a rock lining (bedrock skin below the old
     * world floor) replaces air AND fluids, so oceans and lava lakes are walled off instead of pouring in.
     * The walls are jagged and wander; the top flares into a funnel and the ground around it slumps.
     */
    private void carveSinkholes(WorldGenLevel level, ChunkPos cp, Col[] cols, CrackMask mask) {
        if (sinkholes.length == 0) return;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int x0 = cp.getMinBlockX(), z0 = cp.getMinBlockZ();
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            Col col = cols[lx * 16 + lz];
            int x = x0 + lx, z = z0 + lz;
            Sinkhole h = null;
            double best = 1e9;
            for (Sinkhole s : sinkholes) {
                double d = Math.sqrt(sq(x + 0.5 - s.x) + sq(z + 0.5 - s.z)) - s.r;
                if (d < best) { best = d; h = s; }
            }
            if (h == null || best > 7 + SHELL + RIM + 12) continue;
            int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
            int bottom = col.in() ? col.ceilY + 1 : WATER_Y + 1;
            int top = surface + 32; // clears trees and other features above the old ground
            for (int y = bottom; y <= top; y++) {
                double[] c = holeCentre(h, y);
                double d = Math.sqrt(sq(x + 0.5 - c[0]) + sq(z + 0.5 - c[1]));
                // jagged walls: ledges and bulges
                double rad = holeRadius(h, x, y, z);
                // funnel near the top
                rad += Math.max(0, y - (surface - 18)) * 0.9;
                p.set(x, y, z);
                BlockState cur = level.getBlockState(p);
                if (d < rad) {
                    if (!cur.isAir()) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                    continue;
                }
                double out = d - rad;
                // slumped rim: the ground sags toward the hole
                if (y >= surface - 14 && out < RIM) {
                    double sag = 14.0 * sq(1.0 - out / RIM) + 1.5 * noise(x, z, 0xA7, 5.0);
                    if (y > surface - sag) {
                        if (!cur.isAir()) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                        continue;
                    }
                }
                if (y >= surface) {
                    // nothing should float above the hole or its rim
                    if (out < RIM && !cur.isAir()) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                    continue;
                }
                if (out < SHELL) {
                    // lining: wall off water/lava/void; leave solid rock as it is
                    boolean replace = cur.isAir() || !cur.getFluidState().isEmpty() || cur.canBeReplaced()
                            || cur.is(BlockTags.LEAVES) || cur.is(BlockTags.LOGS);
                    if (!replace || mask.inside(x, y, z)) continue;
                    boolean skin = out >= SHELL - BEDROCK_SKIN && y < -60;
                    level.setBlock(p, skin ? Blocks.BEDROCK.defaultBlockState() : wallRock(x, y, z), 2);
                }
            }
        }
    }

    /** Glimmergut holes in the walls of the shaft. */
    private void placeWormBurrows(WorldGenLevel level, ChunkPos cp) {
        for (Sinkhole h : sinkholes) {
            double dx = cp.getMiddleBlockX() - h.x, dz = cp.getMiddleBlockZ() - h.z;
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d > h.r + 22 || d < h.r - 22) continue;
            RandomSource r = RandomSource.create(seed ^ (cp.x() * 341873128712L) ^ (cp.z() * 132897987541L) ^ 0x3A07L);
            com.huwng.alterna.entity.worm.GlimmergutBurrows.inSinkhole(level, cp, r, WATER_Y + (int) ceilH + SHELL + 2);
        }
    }

    /** Inside the cave or its sinkhole, for things that belong on the crack's own walls only. */
    public boolean occupies(int x, int y, int z) {
        if (x < minX || x > maxX || z < minZ || z > maxZ) return false;
        Col col = new Col(x, z);
        return col.in() && y <= col.ceilY + 1 || col.holeD < col.holeR + 12;
    }

    // ------------------------------------------------------------------ life (vanilla stand-ins for now)
    private void spawnLife(WorldGenLevel level, ChunkPos cp, Col[] cols) {
        RandomSource r = RandomSource.create(seed ^ (cp.x() * 341873128712L) ^ (cp.z() * 132897987541L) ^ 0xF15L);
        int lx = r.nextInt(16), lz = r.nextInt(16);
        Col col = cols[lx * 16 + lz];
        if (!col.in()) return;
        int x = cp.getMinBlockX() + lx, z = cp.getMinBlockZ() + lz;
        float f = r.nextFloat();
        if (col.floorY < WATER_Y - 3) {
            int y = col.floorY + 1 + r.nextInt(Math.max(1, WATER_Y - col.floorY - 2));
            if (!level.getBlockState(new BlockPos(x, y, z)).is(Blocks.WATER)) return;
            int water = WATER_Y - col.floorY;
            if (f < 0.30f) spawn(level, ModEntities.RIBBONFIN.get(), x, y, z, 4 + r.nextInt(6), r);
            else if (f < 0.42f) spawn(level, ModEntities.STARGLIDER.get(), x, Math.max(y, WATER_Y - 3), z, 3 + r.nextInt(3), r);
            else if (f < 0.48f) spawn(level, ModEntities.SPINEHORN.get(), x, y, z, 1 + r.nextInt(2), r);
            else if (f < 0.52f && water > 10) spawn(level, ModEntities.SHADOWRAY.get(), x, y, z, 1, r);
            else if (f < 0.545f && water > 8) spawn(level, ModEntities.LANTERNMAW.get(), x, col.floorY + 2, z, 1, r);
            else if (f < 0.575f && water > 10) spawn(level, ModEntities.FEATHERFIN_EEL.get(), x, y, z, 1, r);
            else if (f < 0.62f) spawn(level, EntityType.GLOW_SQUID, x, y, z, 1, r);
        } else if (col.floorY > WATER_Y && f < 0.10f) {
            int y = col.floorY + 1;
            if (level.getBlockState(new BlockPos(x, y, z)).isAir()) spawn(level, EntityType.TURTLE, x, y, z, 1 + r.nextInt(2), r);
        } else if (col.floorY > WATER_Y && f < 0.115f && col.ceilY - col.floorY > 10 && roomForReefback(level, x, col.floorY, z)) {
            // a sleeping Reefback, passing for a reef-covered boulder
            spawn(level, ModEntities.REEFBACK.get(), x, col.floorY + 1, z, 1, r);
        }
    }

    /** Packs of Emberquills on the dry ground of the bay, at least a couple of chunks apart. They live nowhere else. */
    private void settleEmberquills(WorldGenLevel level, ChunkPos cp, Col[] cols) {
        RandomSource cell = RandomSource.create(seed ^ Math.floorDiv(cp.x(), 3) * 341873128712L ^ Math.floorDiv(cp.z(), 3) * 132897987541L ^ 0xE3BE2L);
        if (Math.floorMod(cp.x(), 3) != cell.nextInt(3) || Math.floorMod(cp.z(), 3) != cell.nextInt(3) || cell.nextInt(100) >= 28) return;
        for (int i = 0; i < 40; i++) {
            int lx = 2 + cell.nextInt(12), lz = 2 + cell.nextInt(12);
            Col col = cols[lx * 16 + lz];
            if (!col.in() || col.floorY < WATER_Y + 1 || col.ceilY - col.floorY < 8) continue;
            for (int up = 3; up >= 0; up--) {
                BlockPos p = new BlockPos(cp.getMinBlockX() + lx, col.floorY + up, cp.getMinBlockZ() + lz);
                if (!level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP) || !level.getFluidState(p).isEmpty() || !level.getBlockState(p).getCollisionShape(level, p).isEmpty()
                        || !level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty() || !level.getBlockState(p.above(2)).isAir()) continue;
                if (level.getBlockState(p.above()).getBlock() instanceof net.minecraft.world.level.block.DoublePlantBlock) level.setBlock(p.above(), Blocks.AIR.defaultBlockState(), 2);
                com.huwng.alterna.entity.raptor.EmberquillEntity.settle(level, p, cell, cp);
                return;
            }
        }
    }

    /** Fairly flat dry ground about 7x7 with headroom, for a Reefback to lie on. */
    private static boolean roomForReefback(WorldGenLevel level, int x, int floorY, int z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dx = -3; dx <= 3; dx += 3) {
            for (int dz = -3; dz <= 3; dz += 3) {
                int top = floorY + 2;
                while (top > floorY - 3 && level.getBlockState(p.set(x + dx, top, z + dz)).isAir()) top--;
                if (Math.abs(top - floorY) > 1) return false;
                if (!level.getFluidState(p.set(x + dx, top + 1, z + dz)).isEmpty()) return false;
                for (int h = 2; h <= 7; h++) {
                    if (!level.getBlockState(p.set(x + dx, floorY + h, z + dz)).isAir()) return false;
                }
            }
        }
        return true;
    }

    private static void spawn(WorldGenLevel level, EntityType<? extends Mob> type, int x, int y, int z, int count, RandomSource r) {
        for (int i = 0; i < count; i++) {
            Mob e = type.create(level.getLevel(), EntitySpawnReason.CHUNK_GENERATION);
            if (e == null) continue;
            BlockPos p = new BlockPos(x, y, z);
            e.snapTo(x + 0.5 + r.nextFloat() - 0.5, y + 0.2, z + 0.5 + r.nextFloat() - 0.5, r.nextFloat() * 360.0F, 0.0F);
            e.setPersistenceRequired();
            e.finalizeSpawn(level, level.getCurrentDifficultyAt(p), EntitySpawnReason.CHUNK_GENERATION, null);
            level.addFreshEntityWithPassengers(e);
        }
    }

    // ------------------------------------------------------------------ biome
    private void paintBiome(WorldGenLevel level, ChunkPos cp, CrackMask mask) {
        Holder<Biome> biome = level.registryAccess().lookupOrThrow(Registries.BIOME).get(BIOME).orElse(null);
        if (biome == null) return;
        ChunkAccess chunk = level.getChunk(cp.x(), cp.z());
        int yMin = WATER_Y - depth - 4, yMax = WATER_Y + (int) ceilH + 4;
        boolean[] colsIn = new boolean[16];
        boolean any = false;
        for (int qx = 0; qx < 4; qx++) for (int qz = 0; qz < 4; qz++) {
            Col col = new Col(cp.getMinBlockX() + qx * 4 + 2, cp.getMinBlockZ() + qz * 4 + 2);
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
            if (by >= yMin && by <= yMax && colsIn[(qx - qMinX) * 4 + (qz - qMinZ)]) return biome;
            return current;
        }, null);
    }

    // ------------------------------------------------------------------ math
    private static double sq(double v) { return v * v; }

    private static double clamp(double v, double lo, double hi) { return v < lo ? lo : v > hi ? hi : v; }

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
        return ((h >>> 40) & 0xFFFFFFL) / (float) 0xFFFFFF;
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
