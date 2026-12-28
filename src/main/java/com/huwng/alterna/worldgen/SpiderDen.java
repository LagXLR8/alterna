package com.huwng.alterna.worldgen;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.block.ModBlocks;
import com.huwng.alterna.block.SilkVeilBlock;
import com.huwng.alterna.block.SpiderCocoonBlock;
import com.huwng.alterna.entity.ModEntities;
import com.huwng.alterna.entity.spider.SilkbackEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * A Silkback's den: a crawlway in the wall of the crack that opens into a chamber hung with silk, with two brood hollows full
 * of cocoons. Its shape is a pure function of the place, so every chunk builds its own share without asking its neighbours.
 * Local axes: "la" along the crack, "dv" depth behind the face of the wall.
 */
public final class SpiderDen {
    private static final ResourceKey<LootTable> LOOT = ResourceKey.create(Registries.LOOT_TABLE, Alterna.id("chests/spider_den"));
    private static final double SHELL = 6.0, SKIN = 4.5;
    private static final int LOW = -8, HIGH = 26;

    interface Mask {
        boolean inside(int x, int y, int z);
    }

    interface Rock {
        BlockState at(int x, int y, int z);
    }

    /** An egg-shaped hollow: middle, then half its size. */
    private record Hollow(double la, double dv, double y, double rla, double rdv, double ry) {
        double depth(double a, double d, double h) {
            double p = (a - this.la) / this.rla, q = (d - this.dv) / this.rdv, r = (h - this.y) / this.ry;
            return (Math.sqrt(p * p + q * q + r * r) - 1.0) * Math.min(this.ry, Math.min(this.rla, this.rdv));
        }
    }

    private record Egg(int x, int z, int up, int age, Direction facing) {}

    private final double ox, oz, ta, tc, na, nc;
    private final int y0;
    private final long seed;
    private final Mask mask;
    private final Rock rock;
    private final double bend;
    private final Hollow[] hollows;
    private final List<Egg> eggs = new ArrayList<>();
    private final List<BlockPos> chests = new ArrayList<>();
    private final int minX, maxX, minZ, maxZ;

    /** @param x,z the face of the wall  @param cos,sin along the crack  @param side which wall */
    SpiderDen(double x, int y, double z, double cos, double sin, int side, long seed, Mask mask, Rock rock) {
        this.ox = x;
        this.oz = z;
        this.y0 = y;
        this.ta = cos;
        this.tc = sin;
        this.na = -sin * side;
        this.nc = cos * side;
        this.seed = seed;
        this.mask = mask;
        this.rock = rock;
        RandomSource r = RandomSource.create(seed);
        this.bend = (r.nextBoolean() ? 1 : -1) * (5.0 + r.nextDouble() * 4.0);
        double turn = r.nextBoolean() ? 1 : -1;
        this.hollows = new Hollow[]{new Hollow(0.0, 25.0, 6.0, 16.0 + r.nextDouble() * 2.0, 13.0, 11.0),
                new Hollow(turn * (18.0 + r.nextDouble() * 2.0), 30.0, 3.5, 9.5, 8.5, 7.0),
                new Hollow(-turn * (16.0 + r.nextDouble() * 2.0), 24.0, 3.0, 7.5, 7.0, 6.0),
                new Hollow(turn * 5.0, 27.0, 14.0, 7.0, 6.0, 7.0)};
        this.lay(r, this.hollows[1], 11);
        this.lay(r, this.hollows[2], 6);
        this.lay(r, this.hollows[0], 5);
        double a = turn * 23.5, b = -turn * 20.0;
        this.chests.add(this.world(a, 31.0));
        if (r.nextInt(2) == 0) this.chests.add(this.world(b, 25.0));
        int x0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, z0 = Integer.MAX_VALUE, z1 = Integer.MIN_VALUE;
        for (double la : new double[]{-38.0, 38.0}) for (double dv : new double[]{-18.0, 48.0}) {
            BlockPos p = this.world(la, dv);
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

    private void lay(RandomSource r, Hollow in, int count) {
        for (int i = 0; i < count; i++) {
            double turn = r.nextDouble() * Math.PI * 2.0, off = 0.35 + 0.42 * Math.sqrt(r.nextDouble());
            BlockPos p = this.world(in.la + Math.cos(turn) * in.rla * off, in.dv + Math.sin(turn) * in.rdv * off);
            // the way in stays free
            if (Math.abs((p.getX() - this.ox) * this.ta + (p.getZ() - this.oz) * this.tc) < 5.0 && in == this.hollows[0]) continue;
            int up = 0;
            for (Egg e : this.eggs) if (e.x == p.getX() && e.z == p.getZ()) up++;
            int age = r.nextInt(10) < 5 ? r.nextInt(4) : r.nextInt(5) < 3 ? 4 + r.nextInt(3) : 7;
            this.eggs.add(new Egg(p.getX(), p.getZ(), up, up > 0 && age == 7 ? 0 : age, Direction.Plane.HORIZONTAL.getRandomDirection(r)));
        }
    }

    private BlockPos world(double la, double dv) {
        return BlockPos.containing(this.ox + this.ta * la + this.na * dv, this.y0, this.oz + this.tc * la + this.nc * dv);
    }

    boolean mightAffect(ChunkPos cp) {
        return cp.getMaxBlockX() >= this.minX && cp.getMinBlockX() <= this.maxX && cp.getMaxBlockZ() >= this.minZ && cp.getMinBlockZ() <= this.maxZ;
    }

    /** Whether this place belongs to the den or the rock around it. */
    boolean occupies(int x, int y, int z) {
        return this.depth(x, y, z) < SHELL + 1.0;
    }

    /** A free spot just inside the mouth. */
    BlockPos entrance() {
        BlockPos p = this.world(this.crawl(4.0), 4.0);
        return new BlockPos(p.getX(), this.floor(p.getX(), p.getZ()) + 1, p.getZ());
    }

    BlockPos middle() {
        BlockPos p = this.world(0.0, 22.0);
        return new BlockPos(p.getX(), this.floor(p.getX(), p.getZ()) + 1, p.getZ());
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

    private int floor(int x, int z) {
        return this.y0 + (int) Math.round(LichenSavanna.valueNoise(x, z, this.seed ^ 0xF100L, 9.0) * 1.7);
    }

    /** How far to the side the crawlway runs at this depth. */
    private double crawl(double dv) {
        double t = Mth.clamp((dv + 6.0) / 20.0, 0.0, 1.0);
        return this.bend * (1.0 - t) * (1.0 - t) + Math.sin(t * Math.PI) * -this.bend * 0.35;
    }

    /** Below 0 is hollow; otherwise about how many blocks of rock lie between here and the hollow. */
    private double depth(int x, int y, int z) {
        double dx = x + 0.5 - this.ox, dz = z + 0.5 - this.oz;
        double la = dx * this.ta + dz * this.tc, dv = dx * this.na + dz * this.nc, h = y - this.y0;
        if (Math.abs(la) > 38.0 || dv < -8.0 || dv > 50.0 || h < LOW - 1 || h > HIGH + 1) return 99.0;
        double d = 99.0;
        for (Hollow c : this.hollows) {
            double e = c.depth(la, dv, h);
            double k = Mth.clamp(0.5 + 0.5 * (d - e) / 3.0, 0.0, 1.0); // blends one hollow into the next
            d = Mth.lerp(k, d, e) - 3.0 * k * (1.0 - k);
        }
        if (dv < 16.0) {
            double a = la - this.crawl(dv), v = (h - 3.0) * 1.05, r = 3.9 + (dv < 3.0 ? (3.0 - dv) * 0.22 : 0.0);
            double e = Math.sqrt(a * a + v * v) - r + (dv < -7.0 ? 9.0 : 0.0);
            double k = Mth.clamp(0.5 + 0.5 * (d - e) / 2.0, 0.0, 1.0);
            d = Mth.lerp(k, d, e) - 2.0 * k * (1.0 - k);
        }
        return d + this.noise(x, y, z, 0xD0, 6.0) * 2.2 + this.noise(x, y, z, 0xD1, 2.6) * 0.9;
    }

    private boolean hollow(int x, int y, int z) {
        return y > this.floor(x, z) && this.depth(x, y, z) < 0.0;
    }

    void generate(WorldGenLevel level, ChunkPos cp) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = cp.getMinBlockX(); x <= cp.getMaxBlockX(); x++) for (int z = cp.getMinBlockZ(); z <= cp.getMaxBlockZ(); z++) {
            double dv = (x + 0.5 - this.ox) * this.na + (z + 0.5 - this.oz) * this.nc;
            int floor = this.floor(x, z);
            for (int y = this.y0 + LOW; y <= this.y0 + HIGH; y++) {
                double d = this.depth(x, y, z);
                if (d >= SHELL) continue;
                p.set(x, y, z);
                BlockState now = level.getBlockState(p);
                if (d < 0.0 && y > floor) {
                    if (!now.isAir()) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                } else if (dv > -1.0 && !this.mask.inside(x, y, z)) {
                    // rock all around it, bedrock where it faces the void behind the wall
                    boolean skin = d >= SKIN && dv > 20.0;
                    if (y == floor && d < 0.0) level.setBlock(p, this.ground(x, y, z), 2);
                    else if (now.isAir() || !now.getFluidState().isEmpty()) level.setBlock(p, skin ? Blocks.BEDROCK.defaultBlockState() : this.rock.at(x, y, z), 2);
                    else if (now.is(Blocks.BEDROCK) && !skin) level.setBlock(p, this.rock.at(x, y, z), 2);
                }
            }
        }
        this.furnish(level, cp);
        this.outside(level, cp);
    }

    /**
     * What gives the den away from across the crack: a funnel of web with a silk floor stands out of the mouth, and the rock around it is
     * spun over.
     */
    private void outside(WorldGenLevel level, ChunkPos cp) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        BlockState silk = ModBlocks.SILK_BLOCK.get().defaultBlockState();
        double mid = this.crawl(-2.0);
        for (int x = cp.getMinBlockX(); x <= cp.getMaxBlockX(); x++) for (int z = cp.getMinBlockZ(); z <= cp.getMaxBlockZ(); z++) {
            double dx = x + 0.5 - this.ox, dz = z + 0.5 - this.oz, la = dx * this.ta + dz * this.tc, dv = dx * this.na + dz * this.nc, a = la - mid;
            if (Math.abs(a) > 20.0 || dv < -16.0 || dv > 12.0) continue;
            for (int y = this.y0 - 15; y <= this.y0 + 22; y++) {
                if (!this.mask.inside(x, y, z)) continue;
                double h = y - this.y0 - 3.0, r = Math.sqrt(a * a + h * h), turn = Math.atan2(h, a), n = this.noise(x, y, z, 0x0F, 5.0);
                if (r > 19.0) continue;
                boolean free = level.getBlockState(p.set(x, y, z)).isAir();
                // the funnel, wider and more torn the further out
                double out = -dv, wide = 4.6 + Math.max(0.0, out) * 0.55, torn = hash(x, y, z, this.seed ^ 0xF0);
                if (free && out > -3.0 && out < 9.0 + n * 2.0 && Math.abs(r - wide) < 0.62) {
                    if (h < -1.5 ? torn < 1.05 - Math.max(0.0, out) * 0.05 : torn < 0.80 - Math.max(0.0, out) * 0.055) {
                        level.setBlock(p, h < -1.5 || Math.abs(Math.sin(turn * 3.0)) < 0.16 && out < 6.0 ? silk : Blocks.COBWEB.defaultBlockState(), 2);
                        continue;
                    }
                }
                // spun-over rock, in rays from the mouth
                int walls = 0;
                BlockState veil = ModBlocks.SILK_VEIL.get().defaultBlockState();
                double cover = 1.12 - r / 15.0 + n * 0.45 + (Math.abs(Math.sin(turn * 4.5 + n)) < 0.2 ? 0.35 : 0.0);
                for (Direction d : Direction.values()) {
                    int bx = x + d.getStepX(), by = y + d.getStepY(), bz = z + d.getStepZ();
                    if (this.mask.inside(bx, by, bz) || this.hollow(bx, by, bz)) continue;
                    veil = veil.setValue(MultifaceBlock.getFaceProperty(d), true);
                    walls++;
                    if (cover > 0.72 && bx >> 4 == cp.x() && bz >> 4 == cp.z() && level.getBlockState(p.set(bx, by, bz)).isSolidRender() && !level.getBlockState(p).is(Blocks.BEDROCK)) level.setBlock(p, silk, 2);
                }
                p.set(x, y, z);
                if (!free || walls == 0 || cover < 0.12) continue;
                if (walls >= 2 && torn < 0.22) level.setBlock(p, Blocks.COBWEB.defaultBlockState(), 2);
                else level.setBlock(p, veil.setValue(SilkVeilBlock.THICKNESS, cover > 0.6 ? 3 : cover > 0.35 ? 2 : 1), Block.UPDATE_CLIENTS);
            }
        }
        // and a few cocoons where the floor begins
        RandomSource r = RandomSource.create(this.seed ^ 0xC0C0L);
        for (int i = 0; i < 6; i++) {
            BlockPos q = this.world(mid + (r.nextBoolean() ? 1 : -1) * (2.4 + r.nextDouble() * 1.4), -4.5 + r.nextDouble() * 6.0);
            int age = r.nextInt(7);
            Direction facing = Direction.Plane.HORIZONTAL.getRandomDirection(r);
            if (!in(cp, q.getX(), q.getZ())) continue;
            for (int y = this.y0 + 2; y > this.y0 - 4; y--) {
                BlockPos on = new BlockPos(q.getX(), y, q.getZ());
                if (!level.getBlockState(on).canBeReplaced() || !level.getBlockState(on.below()).isFaceSturdy(level, on.below(), Direction.UP)) continue;
                level.setBlock(on, ModBlocks.SPIDER_COCOON.get().defaultBlockState().setValue(SpiderCocoonBlock.FACING, facing).setValue(SpiderCocoonBlock.AGE, age), 2);
                break;
            }
        }
    }

    private BlockState ground(int x, int y, int z) {
        double n = this.noise(x, y, z, 0x61, 4.5);
        if (n > 0.40) return ModBlocks.SILK_BLOCK.get().defaultBlockState();
        double r = hash(x, y, z, this.seed);
        return r < 0.14 ? Blocks.ROOTED_DIRT.defaultBlockState() : r < 0.26 ? Blocks.COARSE_DIRT.defaultBlockState() : r < 0.29 ? Blocks.BONE_BLOCK.defaultBlockState() : this.rock.at(x, y, z);
    }

    /** The silk is thickest where the cocoons lie. */
    private double brood(int x, int y, int z) {
        double dx = x + 0.5 - this.ox, dz = z + 0.5 - this.oz, la = dx * this.ta + dz * this.tc, dv = dx * this.na + dz * this.nc;
        double d = Math.min(this.hollows[1].depth(la, dv, y - this.y0), this.hollows[2].depth(la, dv, y - this.y0));
        return Mth.clamp(0.24 - d * 0.06, 0.0, 0.24);
    }

    private void furnish(WorldGenLevel level, ChunkPos cp) {
        RandomSource r = RandomSource.create(this.seed ^ cp.pack());
        for (Egg e : this.eggs) {
            if (!in(cp, e.x, e.z)) continue;
            int y = this.floor(e.x, e.z) + 1 + e.up;
            if (this.hollow(e.x, y, e.z)) level.setBlock(new BlockPos(e.x, y, e.z), ModBlocks.SPIDER_COCOON.get().defaultBlockState().setValue(SpiderCocoonBlock.FACING, e.facing).setValue(SpiderCocoonBlock.AGE, e.age), 2);
        }
        for (BlockPos c : this.chests) {
            if (!in(cp, c.getX(), c.getZ())) continue;
            BlockPos at = new BlockPos(c.getX(), this.floor(c.getX(), c.getZ()) + 1, c.getZ());
            if (!this.hollow(at.getX(), at.getY(), at.getZ()) || !level.getBlockState(at).isAir()) continue;
            level.setBlock(at, Blocks.CHEST.defaultBlockState(), 2);
            RandomizableContainer.setBlockEntityLootTable(level, r, at, LOOT);
        }
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = cp.getMinBlockX(); x <= cp.getMaxBlockX(); x++) for (int z = cp.getMinBlockZ(); z <= cp.getMaxBlockZ(); z++) {
            double dv = (x + 0.5 - this.ox) * this.na + (z + 0.5 - this.oz) * this.nc;
            int thread = 0;
            for (int y = this.y0 + HIGH; y > this.y0 - 3; y--) {
                if (!this.hollow(x, y, z) || this.mask.inside(x, y, z)) {
                    // a strand may hang from here
                    thread = dv > 6.0 && hash(x, 7, z, this.seed) < 0.035 ? 2 + (int) (hash(x, 9, z, this.seed) * 6.0) : 0;
                    continue;
                }
                p.set(x, y, z);
                if (!level.getBlockState(p).isAir()) continue;
                int walls = 0;
                BlockState veil = ModBlocks.SILK_VEIL.get().defaultBlockState();
                for (Direction d : Direction.values()) {
                    int bx = x + d.getStepX(), by = y + d.getStepY(), bz = z + d.getStepZ();
                    if (this.hollow(bx, by, bz) || this.mask.inside(bx, by, bz)) continue;
                    veil = veil.setValue(MultifaceBlock.getFaceProperty(d), true);
                    walls++;
                }
                boolean top = y == this.floor(x, z) + 1;
                if (thread > 0 && !top) {
                    thread--;
                    level.setBlock(p, Blocks.COBWEB.defaultBlockState(), 2);
                    continue;
                }
                if (walls == 0) continue;
                double h = hash(x, y, z, this.seed ^ 0x3EB), silk = this.noise(x, y, z, 0x51, 5.0) + Mth.clamp((dv - 12.0) / 40.0, -0.3, 0.12) + this.brood(x, y, z) - (top ? 0.1 : 0.0);
                if (walls >= 2 && !top && h < (dv < 5.0 ? 0.20 : 0.07)) level.setBlock(p, Blocks.COBWEB.defaultBlockState(), 2);
                else if (h > 0.985 && !top) level.setBlock(p, Blocks.GLOW_LICHEN.withPropertiesOf(veil), 2);
                else if (silk > 0.05) level.setBlock(p, veil.setValue(SilkVeilBlock.THICKNESS, silk > 0.44 ? 3 : silk > 0.24 ? 2 : 1), Block.UPDATE_CLIENTS);
            }
        }
        BlockPos m = this.middle();
        if (in(cp, m.getX(), m.getZ())) {
            SilkbackEntity mother = spawn(level, ModEntities.SILKBACK.get(), m, r);
            if (mother != null) mother.setHomeTo(m, 26);
        }
        for (int i = 1; i <= 3; i++) {
            Hollow c = this.hollows[i == 3 ? 0 : i];
            BlockPos q = this.world(c.la + (i == 3 ? 7.0 : 0.0), c.dv - (i == 3 ? 4.0 : 0.0));
            if (in(cp, q.getX(), q.getZ())) spawn(level, ModEntities.SPIDERLING.get(), new BlockPos(q.getX(), this.floor(q.getX(), q.getZ()) + 1, q.getZ()), r);
        }
    }

    private static boolean in(ChunkPos cp, int x, int z) {
        return x >> 4 == cp.x() && z >> 4 == cp.z();
    }

    private static <T extends Mob> T spawn(WorldGenLevel level, EntityType<T> type, BlockPos at, RandomSource r) {
        T e = type.create(level.getLevel(), EntitySpawnReason.CHUNK_GENERATION);
        if (e == null) return null;
        e.snapTo(at.getX() + 0.5, at.getY() + 0.05, at.getZ() + 0.5, r.nextFloat() * 360.0F, 0.0F);
        e.setPersistenceRequired();
        level.addFreshEntityWithPassengers(e);
        return e;
    }
}
