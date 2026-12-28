package com.huwng.alterna.worldgen.sea;

import static com.huwng.alterna.worldgen.sea.SeaNoise.at;
import static com.huwng.alterna.worldgen.sea.SeaNoise.clamp;
import static com.huwng.alterna.worldgen.sea.SeaNoise.noise;

import com.huwng.alterna.block.AbyssLavaBlock;
import com.huwng.alterna.block.GiantClamBlock;
import com.huwng.alterna.block.GiantSeagrassBlock;
import com.huwng.alterna.block.ModBlocks;
import com.huwng.alterna.block.MusselsBlock;
import com.huwng.alterna.block.ShellClusterBlock;
import com.huwng.alterna.block.SunkenVinesBlock;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;

/** What the rock around the caves is made of, and what grows on it. Works on one chunk of {@link SeaCaves}. */
final class SeaRock {
    /** How deep under the surface the rock of a cave still differs from plain trench stone. */
    private static final int SKIN = 4;
    private static final int UP = 0, DOWN = 1;
    private static final int S = SeaCaves.Box.SIZE;
    /** Steps through the box: up, down, +x, -x, +z, -z. */
    private static final int[] STEP = {S * S, -S * S, 1, -1, S, -S};
    private static final BlockState SEAGRASS = Blocks.SEAGRASS.defaultBlockState();

    private final SeaCaves caves;
    private final SeaCaves.Box box;
    private final long seed;

    SeaRock(DeepSea sea, SeaCaves.Box box) {
        this.caves = sea.caves;
        this.box = box;
        this.seed = sea.seed ^ 0x50C;
    }

    private static BlockState of(Block block) {
        return block.defaultBlockState();
    }

    static BlockState tallSeagrass(boolean upper) {
        return Blocks.TALL_SEAGRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, upper ? DoubleBlockHalf.UPPER : DoubleBlockHalf.LOWER);
    }

    static BlockState pickles(int count) {
        return Blocks.SEA_PICKLE.defaultBlockState().setValue(SeaPickleBlock.PICKLES, count).setValue(BlockStateProperties.WATERLOGGED, true);
    }

    /** A giant clam facing any way, one in four with a pearl. */
    static BlockState giantClam(int x, int y, int z, long seed) {
        return ModBlocks.GIANT_CLAM.get().defaultBlockState().setValue(GiantClamBlock.FACING, Direction.from2DDataValue((int) (at(x, y, z, seed ^ 0xC1) * 4)))
                .setValue(GiantClamBlock.PEARL, at(x, y, z, seed ^ 0xC2) < 0.25);
    }

    static BlockState shells(Block block, float amount) {
        return block.defaultBlockState().setValue(ShellClusterBlock.SHELLS, 1 + (int) (amount * 3.99F));
    }

    static BlockState lichen(Direction side) {
        return Blocks.GLOW_LICHEN.defaultBlockState().setValue(MultifaceBlock.getFaceProperty(side), true).setValue(BlockStateProperties.WATERLOGGED, true);
    }

    /** The block for solid rock at a place, or null where plain trench stone will do. */
    BlockState pick(int x, int y, int z, byte code) {
        switch (code) {
            case SeaCaves.BONE_X: return Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
            case SeaCaves.BONE_Y: return Blocks.BONE_BLOCK.defaultBlockState();
            case SeaCaves.BONE_Z: return Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
            case SeaCaves.VENT: return of(ModBlocks.SMOKER_VENT.get());
            case SeaCaves.CRUST_PALE: return of(at(x, y, z, this.seed) < 0.55 ? Blocks.CALCITE : Blocks.WHITE_TERRACOTTA);
            case SeaCaves.CRUST_WARM: {
                float h = at(x, y, z, this.seed);
                return of(h < 0.42 ? Blocks.ORANGE_TERRACOTTA : h < 0.7 ? Blocks.DRIPSTONE_BLOCK : h < 0.95 ? Blocks.GRANITE : ModBlocks.EMBER_ROCK.get());
            }
            case SeaCaves.CRUST_DARK: return of(at(x, y, z, this.seed) < 0.6 ? Blocks.TUFF : Blocks.DEEPSLATE);
            case SeaCaves.LAVA: return of(ModBlocks.ABYSS_LAVA.get());
            case SeaCaves.FALL: return ModBlocks.ABYSS_LAVA.get().defaultBlockState().setValue(AbyssLavaBlock.FALLING, true);
            case SeaCaves.GLOW: return of(ModBlocks.EMBER_ROCK.get());
            case SeaCaves.SLAG: {
                float h = at(x, y, z, this.seed);
                return of(h < 0.6 ? Blocks.BLACKSTONE : h < 0.93 ? Blocks.SMOOTH_BASALT : ModBlocks.EMBER_ROCK.get());
            }
            default: break;
        }
        // the closest open water, looking along the axes
        int start = this.box.index(x, y, z), near = 99, side = -1;
        byte water = 0;
        byte[] codes = this.box.code;
        for (int d = 0; d < 6 && near > 1; d++) {
            int i = start;
            for (int s = 1; s <= SKIN && s < near; s++) {
                i += STEP[d];
                if (i < 0 || i >= codes.length) break;
                if (SeaCaves.isOpen(codes[i])) {
                    near = s;
                    side = d;
                    water = codes[i];
                    break;
                }
            }
        }
        if (side < 0) return null;
        if (side != UP) { // a floor stays a floor even right beside a wall
            for (int s = 1, i = start; s <= 2; s++) {
                i += STEP[UP];
                if (i >= codes.length) break;
                if (SeaCaves.isOpen(codes[i])) {
                    near = s;
                    side = UP;
                    break;
                }
            }
        }
        boolean held = start + STEP[DOWN] < 0 || !SeaCaves.isOpen(codes[start + STEP[DOWN]]);
        float h = at(x, y, z, this.seed + 1);
        double n = noise(x, y, z, this.seed + 2, 12);
        if (water == SeaCaves.SHAFT) return this.mouth(x, y, z, side, near, h, n);
        return switch (SeaZone.values()[water - 1]) {
            case JADE_GROTTO -> this.grotto(x, y, z, side, near, held, h, n);
            case SMOKER_FIELDS -> this.fields(x, y, z, side, near, held, h, n);
            case LEVIATHAN_GRAVE -> this.grave(x, y, z, side, near, h, n);
            case EMBER_RIFT -> this.rift(x, y, z, side, near);
            case FLOODED_TUNNELS -> this.tunnel(x, y, z, side, near, held, h, n);
            default -> null;
        };
    }

    /** The ways down: dark rock with green lights in the cliffs. */
    private BlockState mouth(int x, int y, int z, int side, int near, float h, double n) {
        if (near == 1 && side != UP && y > -648 && h < 0.035 + 0.09 * clamp(n, 0, 1)) return of(Blocks.VERDANT_FROGLIGHT);
        if (n > 0.18) return of(near == 1 && n > 0.3 ? Blocks.MOSS_BLOCK : Blocks.MOSSY_COBBLESTONE);
        return n < -0.25 ? of(Blocks.TUFF) : null;
    }

    private BlockState grotto(int x, int y, int z, int side, int near, boolean held, float h, double n) {
        BlockState rock = of(n > 0.24 ? Blocks.ANDESITE : n < -0.28 ? Blocks.CALCITE : h < 0.07 ? Blocks.MOSSY_COBBLESTONE : Blocks.STONE);
        if (side == UP) {
            if (near > 2 || !held) return near > 2 ? rock : of(Blocks.MOSS_BLOCK);
            double garden = noise(x, z, this.seed + 4, 34) + 0.5 * noise(x, z, this.seed + 5, 12);
            return of(garden > 0.24 ? Blocks.MOSS_BLOCK : Blocks.SAND);
        }
        double green = n + 0.35 * noise(x, y, z, this.seed + 3, 5);
        if (near > 1) return rock;
        if (side == DOWN) return green > -0.24 ? of(Blocks.MOSS_BLOCK) : rock;
        return green > 0.16 ? of(Blocks.MOSS_BLOCK) : green > 0.04 ? of(Blocks.MOSSY_COBBLESTONE) : rock;
    }

    private BlockState fields(int x, int y, int z, int side, int near, boolean held, float h, double n) {
        if (side == UP && near <= 2) {
            if (n > 0.26) return of(h < 0.5 ? Blocks.TUFF : Blocks.DEEPSLATE);
            if (n > 0.18) return of(h < 0.5 ? Blocks.ORANGE_TERRACOTTA : Blocks.GRANITE);
            if (h < 0.03) return of(Blocks.CALCITE);
            return of(held && noise(x, z, this.seed + 6, 9) > 0.12 ? Blocks.GRAVEL : Blocks.CLAY);
        }
        return of(n > 0.2 ? Blocks.TUFF : n < -0.3 ? Blocks.SMOOTH_BASALT : Blocks.DEEPSLATE);
    }

    private BlockState grave(int x, int y, int z, int side, int near, float h, double n) {
        if (side == UP && near <= 2) {
            double silt = noise(x, z, this.seed + 7, 21);
            if (n > 0.32) return null;
            return of(silt > 0.24 ? Blocks.MOSS_BLOCK : silt < -0.25 || h < 0.08 ? Blocks.CLAY : Blocks.MUD);
        }
        if (n > 0.26) return of(near == 1 && h < 0.4 ? Blocks.DARK_PRISMARINE : Blocks.PRISMARINE);
        return n < -0.2 ? of(Blocks.TUFF) : null;
    }

    /** Trench stone and basalt, with veins of lava that grow wider towards the lakes. */
    private BlockState rift(int x, int y, int z, int side, int near) {
        double crack = Math.abs(noise(x, y * 0.6, z, this.seed + 8, 13)), hot = clamp((-1030.0 - y) / 80.0, 0, 1);
        if (near == 1 && crack < (side == UP ? 0.05 : 0.03) + 0.05 * hot) return of(ModBlocks.EMBER_ROCK.get());
        double n = noise(x, y, z, this.seed + 9, 11);
        if (y < -1090 && side == UP && n > -0.05) return of(n > 0.22 ? Blocks.SMOOTH_BASALT : Blocks.BLACKSTONE);
        return n > 0.22 ? of(Blocks.SMOOTH_BASALT) : n < -0.26 ? of(Blocks.BLACKSTONE) : null;
    }

    private BlockState tunnel(int x, int y, int z, int side, int near, boolean held, float h, double n) {
        if (side == UP && near == 1 && held && noise(x, z, this.seed + 10, 9) > 0.1) return of(h < 0.7 ? Blocks.GRAVEL : Blocks.CLAY);
        return n > 0.22 ? of(Blocks.TUFF) : n < -0.3 ? of(Blocks.DEEPSLATE) : null;
    }

    // ------------------------------------------------------------------ plants

    /** Grows things on the floors, walls and ceilings of the caves in this chunk. */
    void plants(ChunkAccess chunk, ChunkPos pos) {
        int from = Math.max(SeaCaves.BOTTOM + 2, this.box.low), to = Math.min(DeepSea.ROCK_TOP - 1, this.box.high);
        Column column = new Column(chunk);
        for (int x = pos.getMinBlockX(); x < pos.getMinBlockX() + 16; x++) {
            for (int z = pos.getMinBlockZ(); z < pos.getMinBlockZ() + 16; z++) {
                column.x = x;
                column.z = z;
                int i = this.box.index(x, from, z);
                for (int y = from; y <= to; y++, i += STEP[UP]) {
                    byte code = this.box.code[i];
                    if (!SeaCaves.isOpen(code) || code == SeaCaves.SHAFT) continue;
                    SeaZone zone = SeaZone.values()[code - 1];
                    if (!SeaCaves.isOpen(this.box.code[i + STEP[DOWN]])) this.onFloor(column, y, zone);
                    else if (!SeaCaves.isOpen(this.box.code[i + STEP[UP]])) this.underCeiling(column, y, zone);
                    else this.onWall(column, y, zone, i);
                }
            }
        }
    }

    /** One column of the chunk, written straight into its sections: plants hold no block entities. */
    private static final class Column {
        private final ChunkAccess chunk;
        int x, z;

        Column(ChunkAccess chunk) {
            this.chunk = chunk;
        }

        private LevelChunkSection section(int y) {
            return this.chunk.getSection(this.chunk.getSectionIndex(y));
        }

        BlockState get(int y) {
            return this.section(y).getBlockState(this.x & 15, y & 15, this.z & 15);
        }

        void set(int y, BlockState state) {
            this.section(y).setBlockState(this.x & 15, y & 15, this.z & 15, state, false);
        }

        boolean isWater(int y) {
            return y < DeepSea.ROCK_TOP && this.get(y).is(Blocks.WATER);
        }
    }

    private void onFloor(Column c, int y, SeaZone zone) {
        if (!c.isWater(y)) return;
        BlockState ground = c.get(y - 1);
        int x = c.x, z = c.z;
        float h = at(x, y, z, this.seed + 20);
        double n = noise(x, y, z, this.seed + 21, 13);
        switch (zone) {
            case JADE_GROTTO -> {
                boolean moss = ground.is(Blocks.MOSS_BLOCK);
                if (!moss && !ground.is(Blocks.SAND)) return;
                double tall = noise(x, z, this.seed + 24, 19);
                if (tall > 0.16 && h < 0.11) {
                    this.giantSeagrass(c, y, 3 + (int) (6 * clamp(tall * 1.6, 0, 1) * at(x, 1, z, this.seed + 25) + 1));
                    return;
                }
                if (h > 0.9945 && h < (moss ? 0.9955 : 0.9975)) {
                    c.set(y, giantClam(x, y, z, this.seed));
                    return;
                }
                double thick = moss ? 0.55 : clamp((n - 0.08) * 1.6, 0, 0.45);
                if (h < thick * 0.3 && c.isWater(y + 1)) {
                    c.set(y, tallSeagrass(false));
                    c.set(y + 1, tallSeagrass(true));
                } else if (h < thick) c.set(y, SEAGRASS);
                else if (h > 0.998) c.set(y, pickles(1 + (int) (at(x, y, z, this.seed + 22) * 4)));
                else if (!moss && h > 0.975 && h < 0.99) c.set(y, shells(ModBlocks.SCALLOPS.get(), at(x, y, z, this.seed + 22)));
            }
            case SMOKER_FIELDS -> {
                // tube worms: red fire coral crowding around the warm places
                if (ground.is(Blocks.CALCITE) || ground.is(Blocks.WHITE_TERRACOTTA) || ground.is(Blocks.ORANGE_TERRACOTTA) || ground.is(Blocks.GRANITE) || ground.is(Blocks.DRIPSTONE_BLOCK)) {
                    if (h > 0.80) c.set(y, shells(ModBlocks.VENT_CLAMS.get(), at(x, y, z, this.seed + 22)));
                    else if (h < 0.42) c.set(y, of(h < 0.32 ? Blocks.FIRE_CORAL : Blocks.FIRE_CORAL_FAN));
                } else if (n > 0.2 && h < 0.3) c.set(y, of(Blocks.FIRE_CORAL));
                else if (n > 0.14 && h > 0.86) c.set(y, shells(ModBlocks.VENT_CLAMS.get(), at(x, y, z, this.seed + 22)));
                else if (h > 0.996) c.set(y, of(ModBlocks.GLIMMER_CORAL.get()));
            }
            case LEVIATHAN_GRAVE -> {
                if (ground.is(Blocks.BONE_BLOCK)) {
                    if (h < 0.05) c.set(y, lichen(Direction.DOWN));
                } else if (ground.is(Blocks.MOSS_BLOCK)) {
                    if (h < 0.4) c.set(y, SEAGRASS);
                    else if (h > 0.97) c.set(y, of(ModBlocks.GLIMMER_CORAL.get()));
                } else if (n > 0.2 && h < 0.16) {
                    // little stumps of dead coral with a glimmering crown
                    int tall = (int) (at(x, y, z, this.seed + 23) * 3.4);
                    for (int k = 0; k < tall; k++) {
                        if (!c.isWater(y + k) || !c.isWater(y + k + 1)) {
                            tall = k;
                            break;
                        }
                        c.set(y + k, of(Blocks.DEAD_TUBE_CORAL_BLOCK));
                    }
                    if (c.isWater(y + tall)) c.set(y + tall, of(ModBlocks.GLIMMER_CORAL.get()));
                } else if (h < 0.006) c.set(y, of(Blocks.DEAD_BRAIN_CORAL_FAN));
                else if (h > 0.9992) c.set(y, pickles(1 + (int) (at(x, y, z, this.seed + 22) * 3)));
            }
            default -> {}
        }
    }

    private void giantSeagrass(Column c, int y, int tall) {
        int room = 0;
        while (room < tall && c.isWater(y + room)) room++;
        BlockState grass = ModBlocks.GIANT_SEAGRASS.get().defaultBlockState().setValue(GiantSeagrassBlock.TURN, (int) (at(c.x, 2, c.z, this.seed) * 4));
        for (int k = 0; k < room; k++) c.set(y + k, grass.setValue(GiantSeagrassBlock.TIP, k == room - 1).setValue(GiantSeagrassBlock.BASE, k == 0));
    }

    private void underCeiling(Column c, int y, SeaZone zone) {
        if (!c.isWater(y)) return;
        int x = c.x, z = c.z;
        float h = at(x, y, z, this.seed + 30);
        if (zone == SeaZone.JADE_GROTTO && c.get(y + 1).is(Blocks.MOSS_BLOCK)) {
            double curtain = noise(x, z, this.seed + 31, 11) + 0.4 * noise(x, z, this.seed + 32, 4);
            if (curtain < -0.02 || h > 0.24) {
                if (h > 0.97) c.set(y, lichen(Direction.UP));
                return;
            }
            int length = 3 + (int) (22 * clamp(curtain + 0.2, 0, 1) * (0.35 + 0.65 * at(x, 1, z, this.seed + 33)));
            int room = 0;
            while (room <= length + 3 && c.isWater(y - room)) room++;
            length = Math.min(length, room - 3); // never down to the floor
            // green ones hang in patches of their own
            boolean green = noise(x, z, this.seed + 35, 34) + 0.3 * (at(x, 2, z, this.seed + 36) - 0.5) > 0.04;
            BlockState vine = (green ? ModBlocks.GREEN_SUNKEN_VINES : ModBlocks.SUNKEN_VINES).get().defaultBlockState();
            for (int k = 0; k < length; k++) {
                boolean tip = k == length - 1, berries = at(x, y - k, z, this.seed + 34) < (tip ? 0.5 : 0.07);
                c.set(y - k, vine.setValue(SunkenVinesBlock.TIP, tip).setValue(CaveVines.BERRIES, berries));
            }
        } else if (h < (zone == SeaZone.EMBER_RIFT || zone == SeaZone.FLOODED_TUNNELS ? 0 : zone == SeaZone.JADE_GROTTO ? 0.012 : 0.003)) c.set(y, lichen(Direction.UP));
    }

    private void onWall(Column c, int y, SeaZone zone, int index) {
        float h = at(c.x, y, c.z, this.seed + 40);
        // mussels crowd on the chimneys, and grow here and there elsewhere
        boolean warm = zone == SeaZone.SMOKER_FIELDS;
        if (h > (warm ? 0.16 : 0.035) || zone == SeaZone.EMBER_RIFT) return;
        double n = noise(c.x, y, c.z, this.seed + 41, 10);
        if (n < (warm ? -0.1 : 0.1)) return;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int i = index + side.getStepX() + side.getStepZ() * S;
            byte code = this.box.code[i];
            if (SeaCaves.isOpen(code) || code >= SeaCaves.VENT && code < SeaCaves.BONE_X) continue;
            boolean chimney = code >= SeaCaves.CRUST_PALE && code <= SeaCaves.CRUST_DARK, dark = !zone.isLit();
            if (!c.isWater(y)) return;
            if (chimney || h < 0.012 && zone != SeaZone.LEVIATHAN_GRAVE) c.set(y, ModBlocks.MUSSELS.get().defaultBlockState().setValue(MusselsBlock.FACING, side.getOpposite()));
            else if (h < (dark ? 0.004 : 0.035) && zone != SeaZone.FLOODED_TUNNELS) c.set(y, lichen(side));
            return;
        }
    }
}
