package com.huwng.alterna.worldgen.sea;

import static com.huwng.alterna.worldgen.sea.SeaNoise.at;
import static com.huwng.alterna.worldgen.sea.SeaNoise.clamp;
import static com.huwng.alterna.worldgen.sea.SeaNoise.noise;
import static com.huwng.alterna.worldgen.sea.SeaNoise.sq;

import com.huwng.alterna.block.ColossalKelpBlock;
import com.huwng.alterna.block.GiantSeagrassBlock;
import com.huwng.alterna.block.ModBlocks;
import com.huwng.alterna.worldgen.CanopraTreeFeature;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Covers the open sea floor and plants it, one chunk at a time. Things wider than a block (boulders, corals,
 * trees) stand on a jittered grid worked out from the seed, and every chunk builds only its own part of them.
 */
final class SeaDecor {
    private static final int UPDATE = Block.UPDATE_CLIENTS;
    private static final Block[] CORALS = {Blocks.TUBE_CORAL, Blocks.BRAIN_CORAL, Blocks.BUBBLE_CORAL, Blocks.FIRE_CORAL, Blocks.HORN_CORAL};
    private static final Block[] CORAL_FANS = {Blocks.TUBE_CORAL_FAN, Blocks.BRAIN_CORAL_FAN, Blocks.BUBBLE_CORAL_FAN, Blocks.FIRE_CORAL_FAN, Blocks.HORN_CORAL_FAN};
    private static final Block[] CORAL_BLOCKS = {Blocks.TUBE_CORAL_BLOCK, Blocks.BRAIN_CORAL_BLOCK, Blocks.BUBBLE_CORAL_BLOCK, Blocks.FIRE_CORAL_BLOCK, Blocks.HORN_CORAL_BLOCK};

    /** Heights of the four Canopra templates. */
    private static final int[] CANOPRA_HEIGHT = {62, 54, 74, 78};

    private final DeepSea sea;
    private final WorldGenLevel level;
    private final int minX, minZ;
    private final long seed;
    private final DeepSea.FloorChunk columns;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    /** Top solid block per column, or MIN_VALUE where there is no floor (walls, shafts). */
    private final int[] ground = new int[256];

    SeaDecor(DeepSea sea, WorldGenLevel level, ChunkPos chunk) {
        this.sea = sea;
        this.level = level;
        this.minX = chunk.getMinBlockX();
        this.minZ = chunk.getMinBlockZ();
        this.seed = sea.seed ^ 0xDEC0;
        this.columns = sea.floorChunk();
    }

    private BlockState get(int x, int y, int z) {
        return this.level.getBlockState(this.pos.set(x, y, z));
    }

    private void set(int x, int y, int z, BlockState state) {
        this.level.setBlock(this.pos.set(x, y, z), state, UPDATE);
    }

    private void set(int x, int y, int z, Block block) {
        this.set(x, y, z, block.defaultBlockState());
    }

    private boolean isWater(int x, int y, int z) {
        return this.get(x, y, z).is(Blocks.WATER);
    }

    private boolean isRock(int x, int y, int z) {
        BlockState state = this.get(x, y, z);
        return state.is(ModBlocks.TRENCH_STONE.get());
    }

    void run() {
        boolean any = false;
        for (int x = this.minX; x < this.minX + 16; x++) {
            for (int z = this.minZ; z < this.minZ + 16; z++) {
                int i = (x & 15) << 4 | z & 15;
                this.ground[i] = Integer.MIN_VALUE;
                SeaFloor.Column c = this.columns.column(x, z);
                if (c.floorY <= DeepSea.ROCK_TOP || !this.isRock(x, c.floorY, z) || !this.isWater(x, c.floorY + 1, z)) continue;
                this.ground[i] = c.floorY;
                any = true;
                this.cover(x, z, c);
                if (c.archTop > c.archBottom) this.coverArch(x, z, c);
            }
        }
        if (!any) return;
        this.boulders();
        this.plateCorals();
        this.tubeCorals();
        this.canopraTrees();
        this.colossalKelp();
        for (int x = this.minX; x < this.minX + 16; x++) {
            for (int z = this.minZ; z < this.minZ + 16; z++) {
                int y = this.ground[(x & 15) << 4 | z & 15];
                if (y != Integer.MIN_VALUE) this.plant(x, y, z, this.columns.column(x, z));
            }
        }
    }

    // ------------------------------------------------------------------ ground

    private void cover(int x, int z, SeaFloor.Column c) {
        int y = c.floorY;
        double n = noise(x, z, this.seed + 1, 17), fine = noise(x, z, this.seed + 2, 6);
        float h = at(x, y, z, this.seed + 3);
        if (c.rocky) {
            if (n + 0.5 * fine > 0.25) this.set(x, y, z, Blocks.MOSS_BLOCK);
            return;
        }
        Block top, under;
        switch (c.zone) {
            case KELP_FOREST -> {
                top = n + 0.4 * fine > 0.34 ? Blocks.MOSS_BLOCK : n < -0.34 ? Blocks.GRAVEL : ModBlocks.TRENCH_SAND.get();
                under = ModBlocks.TRENCH_SAND.get();
            }
            case SEAGRASS_MEADOW -> {
                top = n + 0.5 * fine > -0.05 ? Blocks.MOSS_BLOCK : h < 0.06 ? Blocks.GRAVEL : Blocks.SAND;
                under = Blocks.SAND;
            }
            case PLATE_REEF -> {
                top = n > 0.28 ? Blocks.DEAD_BRAIN_CORAL_BLOCK : n < -0.3 ? Blocks.GRAVEL : h < 0.05 ? Blocks.DEAD_FIRE_CORAL_BLOCK : Blocks.SAND;
                under = Blocks.SAND;
            }
            case TUBE_FLATS -> {
                top = n + 0.4 * fine > 0.42 ? Blocks.GRANITE : Blocks.SAND;
                under = Blocks.SAND;
            }
            default -> {
                top = n + 0.4 * fine > 0.0 ? Blocks.MOSS_BLOCK : ModBlocks.TRENCH_SAND.get();
                under = ModBlocks.TRENCH_SAND.get();
            }
        }
        // loose sand only where solid rock carries it: the roofs of the caves are thin in places
        boolean firm = this.isRock(x, y - 1, z) && this.isRock(x, y - 2, z) && this.isRock(x, y - 3, z);
        if (!firm) {
            if (this.isRock(x, y - 1, z)) this.set(x, y, z, Blocks.MOSS_BLOCK);
            return;
        }
        this.set(x, y, z, top);
        this.set(x, y - 1, z, under);
        if (h > 0.5) this.set(x, y - 2, z, under);
    }

    private void coverArch(int x, int z, SeaFloor.Column c) {
        if (c.archTop <= c.floorY || !this.isRock(x, c.archTop, z)) return;
        double n = noise(x, z, this.seed + 4, 11);
        float h = at(x, c.archTop, z, this.seed + 5);
        if (n > -0.1) this.set(x, c.archTop, z, h < 0.75 ? Blocks.MOSS_BLOCK : Blocks.MOSSY_COBBLESTONE);
        if (h < 0.35 && this.isWater(x, c.archTop + 1, z)) this.set(x, c.archTop + 1, z, n > -0.1 ? Blocks.SEAGRASS.defaultBlockState() : SeaRock.lichen(Direction.DOWN));
        if (h > 0.95 && this.isWater(x, c.archBottom, z) && this.isRock(x, c.archBottom + 1, z)) this.set(x, c.archBottom, z, SeaRock.lichen(Direction.UP));
    }

    private void plant(int x, int y, int z, SeaFloor.Column c) {
        if (!this.isWater(x, y + 1, z)) return;
        BlockState soil = this.get(x, y, z);
        float h = at(x, 1, z, this.seed + 6), pick = at(x, 2, z, this.seed + 7);
        double n = noise(x, z, this.seed + 8, 14);
        if (c.rocky) {
            if (soil.is(Blocks.MOSS_BLOCK) && h < 0.3) this.seagrass(x, y + 1, z, pick < 0.2);
            else if (h > 0.985) this.set(x, y + 1, z, SeaRock.lichen(Direction.DOWN));
            else if (h > 0.955) this.set(x, y + 1, z, ModBlocks.MUSSELS.get());
            return;
        }
        boolean moss = soil.is(Blocks.MOSS_BLOCK);
        switch (c.zone) {
            case KELP_FOREST -> {
                if (h < (moss ? 0.5 : 0.10 + 0.25 * clamp(n, 0, 1))) this.seagrass(x, y + 1, z, pick < 0.3);
                else if (h > 0.985) this.vanillaKelp(x, y + 1, z, 3 + (int) (pick * 9));
                else if (h > 0.9835) this.set(x, y + 1, z, SeaRock.pickles(1 + (int) (pick * 4)));
                else if (n > 0.12 && h > 0.90) this.giantSeagrass(x, y + 1, z, 3 + (int) (pick * 5));
                else if (!moss && h > 0.895) this.set(x, y + 1, z, SeaRock.shells(ModBlocks.SCALLOPS.get(), pick));
            }
            case SEAGRASS_MEADOW -> {
                double tall = noise(x, z, this.seed + 16, 23);
                if (tall > 0.10 && at(x, 4, z, this.seed + 17) < 0.34 * clamp(tall * 4, 0, 1)) this.giantSeagrass(x, y + 1, z, 3 + (int) (6.9 * clamp(0.35 + tall, 0, 1) * (0.4 + 0.6 * pick)));
                else if (h > 0.9885 && h < 0.9905) this.set(x, y + 1, z, SeaRock.giantClam(x, y, z, this.seed));
                else if (!moss && h > 0.95 && h < 0.975) this.set(x, y + 1, z, SeaRock.shells(ModBlocks.SCALLOPS.get(), pick));
                else if (h < (moss ? 0.86 : 0.45)) this.seagrass(x, y + 1, z, pick < 0.35 + 0.4 * n);
                else if (h > 0.9975) this.set(x, y + 1, z, SeaRock.pickles(1 + (int) (pick * 4)));
            }
            case PLATE_REEF -> {
                if (soil.is(Blocks.GRAVEL)) return;
                if (h < 0.10 + 0.22 * clamp(n + 0.2, 0, 1)) this.set(x, y + 1, z, (at(x, 3, z, this.seed + 9) < 0.7 ? CORALS : CORAL_FANS)[this.coralKind(x, z, pick)]);
                else if (h > 0.9965) this.set(x, y + 1, z, SeaRock.pickles(2 + (int) (pick * 3)));
                else if (h > 0.9915) this.set(x, y + 1, z, SeaRock.giantClam(x, y, z, this.seed));
                else if (h > 0.98) this.set(x, y + 1, z, SeaRock.shells(ModBlocks.SCALLOPS.get(), pick));
                else if (h > 0.955) this.set(x, y + 1, z, CORAL_BLOCKS[this.coralKind(x, z, pick)]);
                else if (h > 0.92) this.seagrass(x, y + 1, z, false);
            }
            case TUBE_FLATS -> {
                if (h < 0.035 + 0.05 * clamp(n, 0, 1)) this.set(x, y + 1, z, pick < 0.45 ? Blocks.BUBBLE_CORAL : pick < 0.75 ? Blocks.BUBBLE_CORAL_FAN : Blocks.HORN_CORAL_FAN);
                else if (h > 0.998) this.set(x, y + 1, z, SeaRock.pickles(1 + (int) (pick * 4)));
                else if (h > 0.996) this.set(x, y + 1, z, SeaRock.giantClam(x, y, z, this.seed));
                else if (h > 0.972) this.set(x, y + 1, z, SeaRock.shells(ModBlocks.SCALLOPS.get(), pick));
                else if (h > 0.95 && n > 0.2) this.seagrass(x, y + 1, z, false);
            }
            default -> {
                if (h < (moss ? 0.45 : 0.12)) this.seagrass(x, y + 1, z, pick < 0.2);
                else if (h > 0.9975) this.set(x, y + 1, z, SeaRock.pickles(1 + (int) (pick * 4)));
            }
        }
    }

    /** Corals grow in patches of a kind, with a stray one in between. */
    private int coralKind(int x, int z, float pick) {
        if (pick < 0.25) return (int) (pick * 20);
        double n = noise(x, z, this.seed + 10, 9) + 0.8 * noise(x, z, this.seed + 11, 24);
        return (int) clamp((n + 0.9) / 1.8 * 5, 0, 4);
    }

    private void seagrass(int x, int y, int z, boolean tall) {
        if (tall && this.isWater(x, y + 1, z)) {
            this.set(x, y, z, SeaRock.tallSeagrass(false));
            this.set(x, y + 1, z, SeaRock.tallSeagrass(true));
        } else {
            this.set(x, y, z, Blocks.SEAGRASS);
        }
    }

    private void giantSeagrass(int x, int y, int z, int tall) {
        int room = 0;
        while (room < tall && this.isWater(x, y + room, z)) room++;
        BlockState grass = ModBlocks.GIANT_SEAGRASS.get().defaultBlockState().setValue(GiantSeagrassBlock.TURN, (int) (at(x, 5, z, this.seed) * 4));
        for (int k = 0; k < room; k++) this.set(x, y + k, z, grass.setValue(GiantSeagrassBlock.TIP, k == room - 1).setValue(GiantSeagrassBlock.BASE, k == 0));
    }

    private void vanillaKelp(int x, int y, int z, int height) {
        int room = 0;
        while (room < height && this.isWater(x, y + room, z)) room++;
        for (int k = 0; k < room; k++) this.set(x, y + k, z, k == room - 1 ? Blocks.KELP : Blocks.KELP_PLANT);
    }

    // ------------------------------------------------------------------ things on a grid

    private interface Builder {
        void build(int x, int z, long seed, SeaFloor.Column at);
    }

    /** Calls the builder for every grid place whose reach touches this chunk. */
    private void grid(int spacing, int reach, int salt, Builder builder) {
        long s = SeaNoise.mix(this.seed + salt);
        for (int gx = Math.floorDiv(this.minX - reach, spacing); gx <= Math.floorDiv(this.minX + 15 + reach, spacing); gx++) {
            for (int gz = Math.floorDiv(this.minZ - reach, spacing); gz <= Math.floorDiv(this.minZ + 15 + reach, spacing); gz++) {
                int x = gx * spacing + (int) (at(gx, 1, gz, s) * spacing), z = gz * spacing + (int) (at(gx, 2, gz, s) * spacing);
                if (x + reach < this.minX || x - reach > this.minX + 15 || z + reach < this.minZ || z - reach > this.minZ + 15) continue;
                SeaFloor.Column c = this.here(x, z) ? this.columns.column(x, z) : this.sea.floor.column(x, z);
                builder.build(x, z, SeaNoise.hash(gx, 3, gz, s), c);
            }
        }
    }

    private boolean here(int x, int z) {
        return x >= this.minX && x <= this.minX + 15 && z >= this.minZ && z <= this.minZ + 15;
    }

    /** Puts a block into open water of this chunk. */
    private void fill(int x, int y, int z, Block block) {
        if (this.here(x, z) && this.get(x, y, z).getFluidState().isSource()) this.set(x, y, z, block);
    }

    private static float part(long seed, int shift) {
        return (seed >>> shift & 0xFFFF) / 65536F;
    }

    private void boulders() {
        this.grid(17, 7, 100, (x, z, s, c) -> {
            if (c.rocky || c.basin) return;
            float chance = switch (c.zone) {
                case SEAGRASS_MEADOW -> 0.55F;
                case TUBE_FLATS -> 0.5F;
                case KELP_FOREST -> 0.4F;
                default -> 0.3F;
            };
            if (part(s, 16) > chance) return;
            double radius = 1.6 + 3.2 * Math.pow(part(s, 32), 1.6), flat = 0.65 + 0.3 * part(s, 8);
            boolean dark = c.zone == SeaZone.KELP_FOREST || c.zone == SeaZone.CANOPRA_FOREST;
            int r = (int) Math.ceil(radius * 1.35);
            for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
                if (!this.here(x + dx, z + dz)) continue;
                for (int dy = -r; dy <= r; dy++) {
                    double d = Math.sqrt(sq(dx) + sq(dz) + sq((dy - 0.3 * radius) / flat));
                    if (d > radius * (1 + 0.4 * noise(x + dx, dy, z + dz, s, 3.7))) continue;
                    float h = at(x + dx, dy, z + dz, s);
                    boolean mossy = dy > radius * 0.35 && h < 0.75 || h < 0.18;
                    this.fill(x + dx, c.floorY + dy, z + dz, mossy ? h < 0.4 ? Blocks.MOSS_BLOCK : Blocks.MOSSY_COBBLESTONE
                            : dark ? h < 0.3 ? Blocks.TUFF : ModBlocks.TRENCH_STONE.get() : h < 0.4 ? Blocks.ANDESITE : Blocks.STONE);
                }
            }
        });
    }

    /** Trees of coral: a dead trunk carrying wide discs, dark on top and burning red below. */
    private void plateCorals() {
        this.grid(12, 13, 200, (x, z, s, c) -> {
            if (c.zone != SeaZone.PLATE_REEF || c.rocky || c.basin || part(s, 0) > 0.78) return;
            double tall = 5 + 15 * Math.pow(part(s, 16), 1.5), leanX = (part(s, 24) - 0.5) * 5, leanZ = (part(s, 40) - 0.5) * 5;
            int bottom = c.floorY - 1, plates = tall > 14 ? 3 : tall > 8 ? 2 : 1;
            double thick = 0.8 + tall * 0.045;
            for (int dy = 0; dy <= tall; dy++) {
                double t = dy / tall, r = thick * (1.25 - 0.5 * t) + (dy < 2 ? 0.5 : 0);
                int cx = (int) Math.round(x + leanX * t * t), cz = (int) Math.round(z + leanZ * t * t), m = (int) Math.ceil(r);
                for (int dx = -m; dx <= m; dx++) for (int dz = -m; dz <= m; dz++) {
                    if (dx * dx + dz * dz > r * r + 0.2) continue;
                    float h = at(cx + dx, dy, cz + dz, s);
                    this.fill(cx + dx, bottom + dy, cz + dz, h < 0.16 ? Blocks.BUBBLE_CORAL_BLOCK : h < 0.6 ? Blocks.DEAD_BRAIN_CORAL_BLOCK : Blocks.DEAD_BUBBLE_CORAL_BLOCK);
                }
            }
            for (int k = 0; k < plates; k++) {
                double t = 1 - k * 0.33, turn = part(s, 8) * 6.283 + k * 2.4, out = k == 0 ? 0 : 2.2 + part(s, 20);
                double radius = Math.min(8.4, (3.4 + tall * 0.22) * (k == 0 ? 1 : 0.72) + part(s, 28 + k) * 1.4);
                int y = bottom + (int) Math.round(tall * t) + 1;
                double cx = x + leanX * t * t + Math.cos(turn) * out, cz = z + leanZ * t * t + Math.sin(turn) * out;
                this.disc(cx, y, cz, radius, s + k);
            }
        });
    }

    private void disc(double cx, int y, double cz, double radius, long s) {
        int m = (int) Math.ceil(radius) + 1, bx = (int) Math.floor(cx), bz = (int) Math.floor(cz);
        for (int dx = -m; dx <= m; dx++) for (int dz = -m; dz <= m; dz++) {
            int x = bx + dx, z = bz + dz;
            if (!this.here(x, z)) continue;
            double d = Math.hypot(x + 0.5 - cx, z + 0.5 - cz), edge = radius * (1 + 0.16 * noise(x, z, s, 4.5));
            if (d > edge) continue;
            float h = at(x, y, z, s);
            boolean rim = d > edge - 1.25;
            int top = y + (d > radius * 0.62 ? 1 : 0); // a shallow dish
            Block under = h < 0.55 ? Blocks.FIRE_CORAL_BLOCK : h < 0.8 ? Blocks.ORANGE_TERRACOTTA : Blocks.RED_TERRACOTTA;
            this.fill(x, top - 1, z, under);
            this.fill(x, top, z, rim ? h < 0.7 ? Blocks.BRAIN_CORAL_BLOCK : Blocks.BUBBLE_CORAL_BLOCK : h < 0.8 ? Blocks.DARK_PRISMARINE : Blocks.DEAD_TUBE_CORAL_BLOCK);
            float g = at(x, y + 1, z, s);
            if (this.isWater(x, top + 1, z)) {
                if (rim && g < 0.2) this.set(x, top + 1, z, g < 0.1 ? Blocks.BRAIN_CORAL_FAN : Blocks.FIRE_CORAL);
                else if (!rim && g < 0.09) this.set(x, top + 1, z, g < 0.008 ? SeaRock.pickles(2 + (int) (g * 60)) : Blocks.BUBBLE_CORAL.defaultBlockState());
            }
        }
    }

    /** Clumps of hollow tube corals, purple with a pink mouth or orange with a yellow one. */
    private void tubeCorals() {
        this.grid(9, 6, 300, (x, z, s, c) -> {
            if (c.zone != SeaZone.TUBE_FLATS || c.rocky || c.basin || part(s, 0) > 0.62) return;
            boolean orange = part(s, 16) < 0.32;
            Block wall = orange ? Blocks.ORANGE_TERRACOTTA : Blocks.BUBBLE_CORAL_BLOCK, mouth = orange ? Blocks.HORN_CORAL_BLOCK : Blocks.BRAIN_CORAL_BLOCK;
            int tubes = 3 + (int) (part(s, 24) * 5);
            for (int k = 0; k < tubes; k++) {
                long own = SeaNoise.mix(s + k);
                double turn = k * 2.4 + part(own, 0), far = k == 0 ? 0 : 1.2 + 0.62 * k * (0.7 + 0.5 * part(own, 8));
                int tx = x + (int) Math.round(Math.cos(turn) * far), tz = z + (int) Math.round(Math.sin(turn) * far);
                int tall = 1 + (int) ((k == 0 ? 7 : 5) * part(own, 16));
                boolean wide = k < 2 && part(own, 24) < 0.6;
                for (int dy = -1; dy <= tall; dy++) {
                    boolean top = dy == tall;
                    if (!wide) {
                        this.fill(tx, c.floorY + dy, tz, top ? mouth : wall);
                        continue;
                    }
                    for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dz == 0 ? dy < tall - 1 : top || dx == 0 || dz == 0) this.fill(tx + dx, c.floorY + dy, tz + dz, top ? mouth : wall);
                    }
                }
            }
        });
    }

    /** The Canopra trees keep their own shapes (four templates). */
    private void canopraTrees() {
        BoundingBox clip = new BoundingBox(this.minX, this.level.getMinY(), this.minZ, this.minX + 15, this.level.getMaxY(), this.minZ + 15);
        this.grid(18, 27, 400, (gx, gz, s, there) -> {
            // step aside when the first spot is no good
            int x = gx, z = gz;
            SeaFloor.Column c = there;
            for (int tries = 0; !this.isTreeSpot(x, z, c); tries++) {
                if (tries == 4 || there.zone != SeaZone.CANOPRA_FOREST) return;
                x = gx + (tries == 0 ? 5 : tries == 1 ? -5 : 0);
                z = gz + (tries == 2 ? 5 : tries == 3 ? -5 : 0);
                c = this.sea.floor.column(x, z);
            }
            // the template is the first thing the tree draws from its random: look for a seed whose tree fits under the roof
            for (int k = 0; k < 6; k++) {
                int tall = CANOPRA_HEIGHT[RandomSource.create(s + k).nextInt(CANOPRA_HEIGHT.length)];
                if (this.sea.outside(x, c.floorY + tall + 3, z) > -14) continue;
                CanopraTreeFeature.placeDirect(this.level, RandomSource.create(s + k), new BlockPos(x, c.floorY + 1, z), true, clip);
                return;
            }
        });
    }

    /** Level enough for the wide foot of a tree. */
    private boolean isTreeSpot(int x, int z, SeaFloor.Column c) {
        if (c.zone != SeaZone.CANOPRA_FOREST || c.rocky || c.basin) return false;
        for (int k = 0; k < 4; k++) {
            SeaFloor.Column near = this.sea.floor.column(x + (k == 0 ? 4 : k == 1 ? -4 : 0), z + (k == 2 ? 4 : k == 3 ? -4 : 0));
            if (Math.abs(near.floorY - c.floorY) > 5) return false;
        }
        return true;
    }

    private void colossalKelp() {
        this.grid(7, 0, 500, (x, z, s, c) -> {
            int y = this.ground[(x & 15) << 4 | z & 15];
            if (c.zone != SeaZone.KELP_FOREST || c.basin || y == Integer.MIN_VALUE) return;
            // clearings, and paths to swim along
            double thick = noise(x, z, this.seed + 13, 46), path = Math.abs(noise(x, z, this.seed + 14, 70));
            if (part(s, 0) > 0.88 + 0.6 * thick || path < 0.035 || c.rocky && part(s, 16) > 0.35) return;
            if (!this.get(x, y, z).isFaceSturdy(this.level, this.pos, Direction.UP)) return;
            int pieces = 0, most = ColossalKelpBlock.fullHeight(x, z);
            // the amber kind grows in stands of its own, with a few strays along their edges
            boolean golden = noise(x, z, this.seed + 15, 88) + 0.12 * (part(s, 40) - 0.5) > 0.06;
            ColossalKelpBlock kelp = (golden ? ModBlocks.GOLDEN_COLOSSAL_KELP : ModBlocks.COLOSSAL_KELP).get();
            BlockPos root = new BlockPos(x, y + 1, z);
            grow:
            while (pieces < most) {
                int from = y + 1 + pieces * ColossalKelpBlock.PIECE;
                for (int k = 0; k < ColossalKelpBlock.PIECE; k++) {
                    if (from + k > DeepSea.WATER_Y - 6 || !this.isWater(x, from + k, z)) break grow;
                }
                pieces++;
            }
            if (pieces < 3) return;
            for (int k = 0; k < pieces * ColossalKelpBlock.PIECE; k++) {
                this.set(x, y + 1 + k, z, kelp.grown(root, k, pieces));
            }
        });
    }
}
