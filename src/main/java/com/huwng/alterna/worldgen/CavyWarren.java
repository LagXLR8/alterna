package com.huwng.alterna.worldgen;

import com.huwng.alterna.entity.ModEntities;
import com.huwng.alterna.entity.burrow.CavyEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.LeafLitterBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The burrow of a herd of cavies in the wall of a sinkhole: a grassy ledge, a trodden passage, a meadow under glow berries and
 * a few small nests off to the sides. Like the spider dens it is a pure function of the place, so every chunk builds its own share.
 * Local axes: "la" along the wall, "dv" depth behind it.
 */
final class CavyWarren {
    private static final double SHELL = 4.0, LIP = 6.0;
    private static final int LOW = -6, HIGH = 14;

    /** Whether a place is part of the open shaft. */
    interface Shaft {
        boolean open(int x, int y, int z);
    }

    private record Hollow(double la, double dv, double y, double rla, double rdv, double ry) {
        double depth(double a, double d, double h) {
            double p = (a - this.la) / this.rla, q = (d - this.dv) / this.rdv, r = (h - this.y) / this.ry;
            return (Math.sqrt(p * p + q * q + r * r) - 1.0) * Math.min(this.ry, Math.min(this.rla, this.rdv));
        }
    }

    private final double ox, oz, ta, tc, na, nc, bend;
    private final int y0;
    private final long seed;
    private final Shaft shaft;
    private final SpiderDen.Rock rock;
    private final Hollow[] hollows;
    private final List<BlockPos> herd = new ArrayList<>();
    final int minX, maxX, minZ, maxZ;

    /** @param x,z a point on the wall of the shaft  @param dirX,dirZ from the shaft into the rock */
    CavyWarren(double x, int y, double z, double dirX, double dirZ, long seed, Shaft shaft, SpiderDen.Rock rock) {
        this.ox = x;
        this.oz = z;
        this.y0 = y;
        this.na = dirX;
        this.nc = dirZ;
        this.ta = -dirZ;
        this.tc = dirX;
        this.seed = seed;
        this.shaft = shaft;
        this.rock = rock;
        RandomSource r = RandomSource.create(seed);
        double turn = r.nextBoolean() ? 1.0 : -1.0;
        this.bend = turn * (3.0 + r.nextDouble() * 2.0);
        this.hollows = new Hollow[]{new Hollow(0.0, 22.0, 2.5, 12.5 + r.nextDouble() * 1.5, 9.5, 6.8),
                new Hollow(turn * 15.5, 25.0, 1.4, 5.0, 4.5, 3.4),
                new Hollow(-turn * 14.5, 21.0, 1.4, 4.6, 4.4, 3.3),
                new Hollow(turn * 3.5, 34.0, 1.4, 5.0, 4.2, 3.3)};
        for (int i = 6 + r.nextInt(5); i > 0; i--) {
            Hollow c = this.hollows[r.nextInt(3) > 0 ? 0 : 1 + r.nextInt(3)];
            double a = r.nextDouble() * Math.PI * 2.0, k = 0.6 * Math.sqrt(r.nextDouble());
            this.herd.add(this.ground(c.la + Math.cos(a) * c.rla * k, c.dv + Math.sin(a) * c.rdv * k));
        }
        int x0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, z0 = Integer.MAX_VALUE, z1 = Integer.MIN_VALUE;
        for (double la : new double[]{-27.0, 27.0}) for (double dv : new double[]{-8.0, 45.0}) {
            BlockPos p = this.ground(la, dv);
            x0 = Math.min(x0, p.getX());
            x1 = Math.max(x1, p.getX());
            z0 = Math.min(z0, p.getZ());
            z1 = Math.max(z1, p.getZ());
        }
        this.minX = x0;
        this.maxX = x1;
        this.minZ = z0;
        this.maxZ = z1;
    }

    /** The free block over the floor there. */
    private BlockPos ground(double la, double dv) {
        int x = Mth.floor(this.ox + this.ta * la + this.na * dv), z = Mth.floor(this.oz + this.tc * la + this.nc * dv);
        return new BlockPos(x, this.floor(x, z) + 1, z);
    }

    /** On the ledge in front of the mouth. */
    BlockPos entrance() {
        return this.ground(this.passage(-1.0), -1.0);
    }

    BlockPos middle() {
        return this.ground(0.0, 22.0);
    }

    boolean mightAffect(ChunkPos cp) {
        return cp.getMaxBlockX() >= this.minX && cp.getMinBlockX() <= this.maxX && cp.getMaxBlockZ() >= this.minZ && cp.getMinBlockZ() <= this.maxZ;
    }

    private double noise(double x, double y, double z, int salt, double scale) {
        return 0.5 * (LichenSavanna.valueNoise(x + y * 0.83, z - y * 0.61, this.seed ^ salt, scale) + LichenSavanna.valueNoise(y * 1.07 + z * 0.35, x - z * 0.35, this.seed ^ salt ^ 0x5B1DL, scale));
    }

    private static double hash(int x, int y, int z, long salt) {
        long h = salt ^ x * 0x9E3779B97F4A7C15L ^ y * 0xC2B2AE3D27D4EB4FL ^ z * 0x165667B19E3779F9L;
        h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
        h = (h ^ h >>> 27) * 0x94D049BB133111EBL;
        return ((h ^ h >>> 31) >>> 40) / (double) 0x1000000;
    }

    private double la(int x, int z) {
        return (x + 0.5 - this.ox) * this.ta + (z + 0.5 - this.oz) * this.tc;
    }

    private double dv(int x, int z) {
        return (x + 0.5 - this.ox) * this.na + (z + 0.5 - this.oz) * this.nc;
    }

    /** Gently rolling in the meadow, level in the passage. */
    private int floor(int x, int z) {
        double in = Mth.clamp((this.dv(x, z) - 8.0) / 8.0, 0.0, 1.0);
        return this.y0 + (int) Math.round(LichenSavanna.valueNoise(x, z, this.seed ^ 0xF100L, 8.0) * 1.5 * in);
    }

    private double passage(double dv) {
        double t = Mth.clamp((dv + 2.0) / 16.0, 0.0, 1.0);
        return this.bend * Math.sin(t * Math.PI);
    }

    /** Below 0 is hollow; otherwise about how many blocks of ground lie between here and the hollow. */
    private double depth(int x, int y, int z) {
        double la = this.la(x, z), dv = this.dv(x, z), h = y - this.y0;
        if (Math.abs(la) > 27.0 || dv < -8.0 || dv > 45.0 || h < LOW - 1 || h > HIGH + 1) return 99.0;
        double d = 99.0;
        for (Hollow c : this.hollows) {
            double e = c.depth(la, dv, h), k = Mth.clamp(0.5 + 0.5 * (d - e) / 2.4, 0.0, 1.0);
            d = Mth.lerp(k, d, e) - 2.4 * k * (1.0 - k);
        }
        if (dv < 15.0) {
            double a = la - this.passage(dv), v = (h - 1.9) * 1.1, r = 2.9 + Mth.clamp((3.0 - dv) * 0.3, 0.0, 1.6);
            double e = Math.sqrt(a * a + v * v) - r, k = Mth.clamp(0.5 + 0.5 * (d - e) / 2.0, 0.0, 1.0);
            d = Mth.lerp(k, d, e) - 2.0 * k * (1.0 - k);
        }
        return d + this.noise(x, y, z, 0xD0, 5.0) * 1.3 + this.noise(x, y, z, 0xD1, 2.4) * 0.5;
    }

    private boolean hollow(int x, int y, int z) {
        return y > this.floor(x, z) && (this.depth(x, y, z) < 0.0 || this.shaft.open(x, y, z));
    }

    void generate(WorldGenLevel level, ChunkPos cp, FungiteBay.CrackMask rift) {
        if (!this.mightAffect(cp)) return;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = cp.getMinBlockX(); x <= cp.getMaxBlockX(); x++) for (int z = cp.getMinBlockZ(); z <= cp.getMaxBlockZ(); z++) {
            double la = this.la(x, z), dv = this.dv(x, z), lip = Math.sqrt(Mth.square(la - this.passage(0.0)) + Mth.square(dv - 1.0)) + this.noise(x, 0, z, 0x11, 3.0) * 1.2;
            int floor = this.floor(x, z);
            for (int y = this.y0 + LOW; y <= this.y0 + HIGH; y++) {
                if (rift.inside(x, y, z)) continue;
                p.set(x, y, z);
                if (this.shaft.open(x, y, z)) {
                    // the ledge: widest on top, tapering away below
                    int down = floor - y;
                    if (down >= 0 && dv < 5.0 && lip < LIP - down * 1.7) level.setBlock(p, down == 0 ? Blocks.GRASS_BLOCK.defaultBlockState() : down == 1 ? Blocks.ROOTED_DIRT.defaultBlockState() : this.rock.at(x, y, z), 2);
                    continue;
                }
                double d = this.depth(x, y, z);
                if (d >= SHELL) continue;
                BlockState now = level.getBlockState(p);
                if (d < 0.0 && y > floor) {
                    if (!now.isAir()) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                } else if (y == floor && d < 0.6) level.setBlock(p, this.turf(x, y, z, la, dv), 2);
                else if (d < (y < floor ? 1.0 : 1.5) + this.noise(x, y, z, 0x33, 4.0)) level.setBlock(p, this.earth(x, y, z), 2);
                else if (now.isAir() || !now.getFluidState().isEmpty() || now.canBeReplaced()) level.setBlock(p, this.rock.at(x, y, z), 2);
            }
        }
        this.furnish(level, cp, rift);
    }

    private BlockState earth(int x, int y, int z) {
        double h = hash(x, y, z, this.seed ^ 0xEA2), n = this.noise(x, y, z, 0x77, 4.0);
        return (n > 0.25 ? h < 0.6 ? Blocks.PACKED_MUD : Blocks.DIRT : h < 0.5 ? Blocks.DIRT : h < 0.75 ? Blocks.ROOTED_DIRT : h < 0.93 ? Blocks.COARSE_DIRT : Blocks.MOSS_BLOCK).defaultBlockState();
    }

    /** How deep inside one of the little nests: above 0 is in it. */
    private double nest(double la, double dv) {
        double in = -9.0;
        for (int i = 1; i < 4; i++) in = Math.max(in, 1.0 - Math.hypot((la - this.hollows[i].la) / this.hollows[i].rla, (dv - this.hollows[i].dv) / this.hollows[i].rdv));
        return in;
    }

    private BlockState turf(int x, int y, int z, double la, double dv) {
        double h = hash(x, y, z, this.seed ^ 0x7F), nest = this.nest(la, dv);
        if (nest > 0.15) return h < 0.62 ? Blocks.HAY_BLOCK.defaultBlockState() : Blocks.ROOTED_DIRT.defaultBlockState();
        if (nest > -0.1) return (h < 0.5 ? Blocks.COARSE_DIRT : Blocks.ROOTED_DIRT).defaultBlockState();
        // the way everybody runs is trodden bare
        double trail = dv < 14.0 ? Math.abs(la - this.passage(dv)) : Math.abs(la - Math.sin(dv * 0.5) * 1.5);
        if (dv > -1.0 && dv < 20.0 && trail < 1.3 && h < 0.82) return Blocks.DIRT_PATH.defaultBlockState();
        double n = this.noise(x, 0, z, 0x91, 5.0);
        return (n > 0.42 ? Blocks.MOSS_BLOCK : n < -0.55 ? Blocks.PODZOL : Blocks.GRASS_BLOCK).defaultBlockState();
    }

    private void furnish(WorldGenLevel level, ChunkPos cp, FungiteBay.CrackMask rift) {
        RandomSource r = RandomSource.create(this.seed ^ cp.pack());
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = cp.getMinBlockX(); x <= cp.getMaxBlockX(); x++) for (int z = cp.getMinBlockZ(); z <= cp.getMaxBlockZ(); z++) {
            double la = this.la(x, z), dv = this.dv(x, z);
            int floor = this.floor(x, z);
            BlockState under = level.getBlockState(p.set(x, floor, z));
            if (dv > -7.0 && level.getBlockState(p.set(x, floor + 1, z)).isAir() && this.hollow(x, floor + 1, z) && !rift.inside(x, floor + 1, z) && under.isSolidRender()) {
                double h = hash(x, 3, z, this.seed ^ 0x9A);
                BlockState plant = null;
                boolean green = under.is(Blocks.GRASS_BLOCK) || under.is(Blocks.MOSS_BLOCK) || under.is(Blocks.PODZOL);
                if (under.is(Blocks.HAY_BLOCK)) plant = h < 0.35 ? litter(r) : null;
                else if (under.is(Blocks.PODZOL)) plant = h < 0.12 ? Blocks.BROWN_MUSHROOM.defaultBlockState() : h < 0.4 ? litter(r) : h < 0.6 ? Blocks.FERN.defaultBlockState() : null;
                else if (green) plant = h < 0.30 ? Blocks.SHORT_GRASS.defaultBlockState() : h < 0.35 ? Blocks.FERN.defaultBlockState() : h < 0.40 ? Blocks.DANDELION.defaultBlockState() : h < 0.42 ? Blocks.OXEYE_DAISY.defaultBlockState()
                        : h < 0.48 ? Blocks.WILDFLOWERS.defaultBlockState().setValue(net.minecraft.world.level.block.FlowerBedBlock.AMOUNT, 1 + r.nextInt(4)).setValue(net.minecraft.world.level.block.FlowerBedBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(r)) : null;
                if (plant != null) level.setBlock(p, plant, 2);
            }
            // roots and glow berries under the roof
            for (int y = floor + HIGH; y > floor + 2; y--) {
                if (!this.hollow(x, y, z) || this.hollow(x, y + 1, z) || dv < -1.5) continue;
                if (!level.getBlockState(p.set(x, y, z)).isAir() || !level.getBlockState(p.set(x, y + 1, z)).isFaceSturdy(level, p, Direction.DOWN)) break;
                double h = hash(x, 5, z, this.seed ^ 0xBE), often = this.nest(la, dv) > 0.0 ? 0.09 : dv < 12.0 ? 0.07 : 0.085;
                if (h < often) {
                    int room = 0;
                    while (y - room > floor && level.getBlockState(p.set(x, y - room, z)).isAir()) room++;
                    int long_ = Math.min(1 + r.nextInt(4), room - 2);
                    for (int i = 0; i < long_; i++) level.setBlock(p.set(x, y - i, z), (i == long_ - 1 ? Blocks.CAVE_VINES : Blocks.CAVE_VINES_PLANT).defaultBlockState().setValue(CaveVines.BERRIES, i == long_ - 1 || r.nextInt(3) == 0), 2);
                } else if (h < often + 0.16) level.setBlock(p.set(x, y, z), Blocks.HANGING_ROOTS.defaultBlockState(), 2);
                break;
            }
        }
        BlockPos home = this.middle();
        for (BlockPos at : this.herd) {
            if (at.getX() >> 4 != cp.x() || at.getZ() >> 4 != cp.z() || !level.getBlockState(at).getCollisionShape(level, at).isEmpty() || rift.inside(at.getX(), at.getY(), at.getZ())) continue;
            CavyEntity cavy = ModEntities.CAVY.get().create(level.getLevel(), EntitySpawnReason.CHUNK_GENERATION);
            if (cavy == null) return;
            cavy.snapTo(at.getX() + 0.5, at.getY() + 0.05, at.getZ() + 0.5, r.nextFloat() * 360.0F, 0.0F);
            cavy.setVariant(r.nextInt(CavyEntity.VARIANTS));
            if (r.nextInt(6) == 0) cavy.setBaby(true);
            cavy.setHomeTo(home, 20);
            cavy.setPersistenceRequired();
            level.addFreshEntityWithPassengers(cavy);
        }
    }

    private static BlockState litter(RandomSource r) {
        return Blocks.LEAF_LITTER.defaultBlockState().setValue(LeafLitterBlock.AMOUNT, 1 + r.nextInt(4)).setValue(LeafLitterBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(r));
    }
}
