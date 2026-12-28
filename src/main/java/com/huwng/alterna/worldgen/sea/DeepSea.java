package com.huwng.alterna.worldgen.sea;

import com.huwng.alterna.block.ModBlocks;
import com.huwng.alterna.entity.ModEntities;
import com.huwng.alterna.entity.lily.AbyssLilyEntity;
import java.util.random.RandomGenerator;
import java.util.random.RandomGeneratorFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * Everything under the surface of the sea at the bottom of one crack: the open floor around Y -600
 * ({@link SeaFloor}), the flooded caves that branch off below it down to Y -1118 ({@link SeaCaves}) and
 * what grows there ({@link SeaDecor}). GiantCrackParams carves the crack itself and asks this class for
 * the height of the floor; each chunk writes only its own blocks.
 */
public final class DeepSea {
    public static final int WATER_Y = com.huwng.alterna.worldgen.FungiteBay.WATER_Y;
    /** GiantCrackParams carves its layers down to this height; the caves fill in everything below. */
    public static final int ROCK_TOP = SeaCaves.ROCK_TOP;
    /** Rock between the water and the bedrock around the crack, and that bedrock. */
    private static final double WALL_ROCK = 20, WALL_BEDROCK = 24;

    /** The crack this sea lies in. */
    public interface Crack {
        /** How many blocks outside of the crack's wall a place is; negative inside. */
        double outside(int x, int y, int z);
    }

    private final Crack crack;
    final SeaFloor floor;
    final SeaCaves caves;
    final long seed;

    public DeepSea(double centerX, double centerZ, double cos, double sin, long seed, Crack crack) {
        this.crack = crack;
        this.seed = SeaNoise.mix(seed ^ 0xDEE95EAL);
        RandomGenerator random = RandomGeneratorFactory.of("L64X128MixRandom").create(this.seed);
        this.floor = new SeaFloor(new SeaFrame(centerX, centerZ, cos, sin), this.seed, (x, y, z) -> crack.outside(x, y, z) <= 0, random);
        this.caves = new SeaCaves(this.floor, random);
    }

    /** Distance to the wall of the crack at the height where the caves begin. */
    private double outside(int x, int z) {
        return this.crack.outside(x, ROCK_TOP, z);
    }

    double outside(int x, int y, int z) {
        return this.crack.outside(x, y, z);
    }

    // ------------------------------------------------------------------ open floor

    /** Floor heights of one chunk, worked out as they are asked for. */
    public final class FloorChunk {
        private final SeaFloor.Column[] columns = new SeaFloor.Column[256];

        SeaFloor.Column column(int x, int z) {
            int i = (x & 15) << 4 | z & 15;
            SeaFloor.Column c = this.columns[i];
            if (c == null) {
                c = DeepSea.this.floor.column(x, z);
                this.columns[i] = c;
            }
            return c;
        }

        /** What the crack puts into its open part below the water line. */
        public BlockState blockAt(int x, int y, int z) {
            SeaFloor.Column c = this.column(x, z);
            return y <= c.floorY || y <= c.archTop && y > c.archBottom ? ModBlocks.TRENCH_STONE.get().defaultBlockState() : Blocks.WATER.defaultBlockState();
        }
    }

    public FloorChunk floorChunk() {
        return new FloorChunk();
    }

    // ------------------------------------------------------------------ caves

    /** Digs the caves of a chunk. Runs right after the crack itself was carved there. */
    public void carve(WorldGenLevel level, ChunkPos pos) {
        int minX = pos.getMinBlockX(), minZ = pos.getMinBlockZ();
        double corner = Math.min(Math.min(this.outside(minX, minZ), this.outside(minX + 15, minZ)), Math.min(this.outside(minX, minZ + 15), this.outside(minX + 15, minZ + 15)));
        SeaCaves.Box box = this.caves.fill(minX, minZ);
        boolean hollow = box.low <= box.high;
        if (!hollow && corner > WALL_BEDROCK + 24) {
            boolean near = false;
            for (double d : box.outside) near |= d <= SeaCaves.SHELL;
            if (!near) return;
        }
        ChunkAccess chunk = level.getChunk(pos.x(), pos.z());
        SeaRock rock = new SeaRock(this, box);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        BlockState water = Blocks.WATER.defaultBlockState(), bedrock = Blocks.BEDROCK.defaultBlockState(), stone = ModBlocks.TRENCH_STONE.get().defaultBlockState();
        BlockState obsidian = Blocks.OBSIDIAN.defaultBlockState(), lava = Blocks.LAVA.defaultBlockState(), magma = Blocks.MAGMA_BLOCK.defaultBlockState();

        for (int x = minX; x < minX + 16; x++) {
            for (int z = minZ; z < minZ + 16; z++) {
                double wall = this.outside(x, z), cave = box.outside[(z - box.minZ) * SeaCaves.Box.SIZE + x - box.minX];
                if (wall > WALL_BEDROCK && cave > SeaCaves.SHELL) continue;
                boolean rim = wall > WALL_ROCK && cave > SeaCaves.SHELL - 3, lid = wall > WALL_BEDROCK;
                LevelChunkSection section = null;
                for (int y = SeaCaves.BOTTOM; y < ROCK_TOP; y++) {
                    if (section == null || (y & 15) == 0) section = chunk.getSection(chunk.getSectionIndex(y));
                    BlockState state;
                    if (rim || y <= -1148 || lid && y >= ROCK_TOP - 3) {
                        state = bedrock;
                    } else {
                        byte code = box.code[box.index(x, y, z)];
                        if (SeaCaves.isOpen(code)) {
                            state = water;
                        } else {
                            boolean exposed = hollow && y >= box.low - 4 && y <= box.high + 4;
                            state = exposed ? rock.pick(x, y, z, code) : null;
                            if (state == null) state = y > SeaCaves.GROUND ? stone : y <= -1146 ? obsidian : y <= -1141 ? lava : y <= -1139 ? magma : obsidian;
                        }
                    }
                    if (state.hasBlockEntity()) level.setBlock(p.set(x, y, z), state, Block.UPDATE_CLIENTS);
                    else section.setBlockState(x & 15, y & 15, z & 15, state, false);
                }
                if (!hollow || wall > WALL_ROCK - 6) continue;
                // the ways down cut through the floor the crack has laid
                for (int y = Math.max(ROCK_TOP, box.low - 4); y <= Math.min(SeaCaves.TOP, box.high + 4); y++) {
                    byte code = box.code[box.index(x, y, z)];
                    p.set(x, y, z);
                    if (SeaCaves.isOpen(code)) {
                        if (!level.getBlockState(p).is(Blocks.WATER)) level.setBlock(p, water, Block.UPDATE_CLIENTS);
                    } else if (level.getBlockState(p).is(stone.getBlock())) {
                        BlockState state = rock.pick(x, y, z, code);
                        if (state != null) level.setBlock(p, state, Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
        if (hollow) rock.plants(chunk, pos);
        this.paintBiomes(level, chunk, pos, box);
    }

    /** What the open floor looks like and what stands on it. Runs after everything around has been carved. */
    public void decorate(WorldGenLevel level, ChunkPos pos) {
        int minX = pos.getMinBlockX(), minZ = pos.getMinBlockZ();
        this.placeLilies(level, minX, minZ);
        double near = this.outside(minX + 8, minZ + 8);
        if (near <= 40) {
            new SeaDecor(this, level, pos).run();
            SeaCritters.scatter(this, level, pos, this.floorChunk());
        }
        // last, so that nothing that looks for trench stone to stand on misses it
        SeaOres.place(level, pos, this.seed);
    }

    private void placeLilies(WorldGenLevel level, int minX, int minZ) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (double[] at : this.caves.lilies) {
            int x = (int) Math.floor(at[0]), z = (int) Math.floor(at[2]);
            if (x < minX || x > minX + 15 || z < minZ || z > minZ + 15) continue;
            int y = (int) at[1] + 5, low = y - 12;
            while (y > low && !level.getBlockState(p.set(x, y, z)).isFaceSturdy(level, p, Direction.UP)) y--;
            boolean room = y > low && !level.getBlockState(p).is(Blocks.BONE_BLOCK);
            for (int k = 2; k < 13 && room; k++) room = level.getBlockState(p.set(x, y + k, z)).is(Blocks.WATER);
            if (!room) continue;
            AbyssLilyEntity lily = ModEntities.ABYSS_LILY.get().create(level.getLevel(), EntitySpawnReason.CHUNK_GENERATION);
            if (lily == null) continue;
            level.setBlock(p.set(x, y + 1, z), Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
            lily.settle(x + 0.5, y + 1, z + 0.5, 0.75F + 0.55F * SeaNoise.at(x, y, z, this.seed));
            level.addFreshEntityWithPassengers(lily);
        }
    }

    // ------------------------------------------------------------------ biomes

    private void paintBiomes(WorldGenLevel level, ChunkAccess chunk, ChunkPos pos, SeaCaves.Box box) {
        var registry = level.registryAccess().lookupOrThrow(Registries.BIOME);
        SeaZone[] zones = SeaZone.values();
        @SuppressWarnings("unchecked")
        Holder<Biome>[] biomes = new Holder[zones.length];
        for (SeaZone zone : zones) biomes[zone.ordinal()] = registry.get(zone.biome).orElse(null);
        SeaFloor.Column[] open = new SeaFloor.Column[16];
        boolean[] deep = new boolean[16];
        for (int i = 0; i < 16; i++) {
            int x = pos.getMinBlockX() + (i >> 2) * 4 + 2, z = pos.getMinBlockZ() + (i & 3) * 4 + 2;
            double wall = this.outside(x, z);
            if (wall < 2) open[i] = this.floor.column(x, z);
            deep[i] = wall <= WALL_ROCK || box.outside[(z - box.minZ) * SeaCaves.Box.SIZE + x - box.minX] <= SeaCaves.SHELL;
        }
        int qx0 = QuartPos.fromBlock(pos.getMinBlockX()), qz0 = QuartPos.fromBlock(pos.getMinBlockZ());
        chunk.fillBiomesFromNoise((qx, qy, qz, sampler) -> {
            Holder<Biome> now = chunk.getNoiseBiome(qx, qy, qz), then = null;
            int y = QuartPos.toBlock(qy) + 2, i = (qx - qx0) * 4 + qz - qz0;
            int x = QuartPos.toBlock(qx) + 2, z = QuartPos.toBlock(qz) + 2;
            byte code = box.get(x, y, z);
            if (code > 0 && code <= zones.length) then = biomes[code - 1];
            else if (code == SeaCaves.SHAFT && y < ROCK_TOP) then = biomes[SeaZone.FLOODED_TUNNELS.ordinal()];
            else if (y < ROCK_TOP && deep[i]) then = biomes[this.caves.zoneNear(x, y, z).ordinal()];
            else if (y >= ROCK_TOP && y < WATER_Y && open[i] != null) then = biomes[open[i].zone.ordinal()];
            return then == null ? now : then;
        }, null);
    }


    // ------------------------------------------------------------------ for commands

    /** A good place to look at a zone from, or null if this sea has none. */
    public BlockPos find(SeaZone zone) {
        if (zone == SeaZone.LEVIATHAN_GRAVE) {
            double[] at = this.caves.leviathan.middle();
            return BlockPos.containing(at[0], at[1] + 6, at[2]);
        }
        if (zone == SeaZone.EMBER_RIFT) return this.caves.riftPlace();
        if (zone.isCave()) {
            for (SeaCaves.Hall h : this.caves.halls) {
                if (h.main() && h.zone() == zone) {
                    return BlockPos.containing(this.floor.frame.x(h.a(), h.b()), h.floorY() + 30, this.floor.frame.z(h.a(), h.b()));
                }
            }
            return null;
        }
        BlockPos best = null;
        int most = 0;
        for (int a = -420; a <= 420; a += 12) {
            for (int b = (int) this.floor.wall(a, -1) + 14; b <= this.floor.wall(a, 1) - 14; b += 12) {
                int x = (int) this.floor.frame.x(a, b), z = (int) this.floor.frame.z(a, b);
                SeaFloor.Column c = this.floor.column(x, z);
                if (c.zone != zone || c.rocky) continue;
                int same = 0;
                for (int i = 0; i < 12; i++) {
                    double turn = i * Math.PI / 6, far = i % 2 == 0 ? 14 : 28;
                    if (this.floor.column((int) (x + Math.cos(turn) * far), (int) (z + Math.sin(turn) * far)).zone == zone) same++;
                }
                if (same > most) {
                    most = same;
                    best = new BlockPos(x, c.floorY + 5, z);
                }
            }
        }
        return best;
    }
}
