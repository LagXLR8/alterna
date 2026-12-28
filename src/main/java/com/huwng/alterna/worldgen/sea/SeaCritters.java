package com.huwng.alterna.worldgen.sea;

import com.huwng.alterna.block.ModBlocks;
import com.huwng.alterna.block.SeaBlock;
import com.huwng.alterna.block.SeaCritterBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Scatters starfish and sea urchins over floors, walls and ceilings of the deep sea. */
public final class SeaCritters {
    private SeaCritters() {}

    static void scatter(DeepSea sea, WorldGenLevel level, ChunkPos chunk, DeepSea.FloorChunk columns) {
        RandomSource r = RandomSource.create(sea.seed ^ 0x57A2F15L ^ chunk.x() * 341873128712L ^ chunk.z() * 132897987541L);
        int minX = chunk.getMinBlockX(), minZ = chunk.getMinBlockZ();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 9; i++) {
            int x = minX + r.nextInt(16), z = minZ + r.nextInt(16);
            SeaFloor.Column c = columns.column(x, z);
            if (c.floorY <= DeepSea.ROCK_TOP) continue;
            float want = c.rocky ? 1.0F : switch (c.zone) {
                case PLATE_REEF -> 0.95F;
                case TUBE_FLATS -> 0.75F;
                case SEAGRASS_MEADOW, KELP_FOREST -> 0.6F;
                default -> 0.4F;
            };
            if (r.nextFloat() > want) continue;
            // mostly straight down onto the floor, and sometimes sideways onto whatever stands there
            p.set(x, c.floorY + 1 + r.nextInt(12), z);
            if (!level.getBlockState(p).is(Blocks.WATER)) continue;
            land(level, p, r.nextInt(3) == 0 ? Direction.from2DDataValue(r.nextInt(4)) : Direction.DOWN, 13, r, c.zone);
        }
        for (int i = 0; i < 26; i++) {
            p.set(minX + r.nextInt(16), SeaCaves.GROUND + r.nextInt(SeaCaves.ROCK_TOP - SeaCaves.GROUND), minZ + r.nextInt(16));
            if (!level.getBlockState(p).is(Blocks.WATER)) continue;
            SeaZone zone = SeaZone.of(level.getBiome(p));
            if (zone == null || zone == SeaZone.EMBER_RIFT || zone == SeaZone.SMOKER_FIELDS && r.nextBoolean()) continue;
            int way = r.nextInt(8);
            land(level, p, way < 4 ? Direction.from2DDataValue(way) : way == 4 ? Direction.UP : Direction.DOWN, 20, r, zone);
        }
    }

    /** Goes that way through the water to the first solid thing and puts one there, and now and then a few more around it. */
    private static void land(WorldGenLevel level, BlockPos.MutableBlockPos p, Direction way, int far, RandomSource r, SeaZone zone) {
        int fromX = p.getX() >> 4, fromZ = p.getZ() >> 4;
        for (int k = 0; k < far; k++) {
            p.move(way);
            if (Math.abs((p.getX() >> 4) - fromX) > 1 || Math.abs((p.getZ() >> 4) - fromZ) > 1) return;
            BlockState s = level.getBlockState(p);
            if (s.is(Blocks.WATER)) continue;
            if (!s.isFaceSturdy(level, p, way.getOpposite())) return;
            p.move(way.getOpposite());
            break;
        }
        BlockPos at = p.immutable();
        boolean urchin = r.nextFloat() < (zone == SeaZone.KELP_FOREST || zone == SeaZone.LEVIATHAN_GRAVE ? 0.55F : 0.35F), dark = zone.isCave() && !zone.isLit();
        put(level, at, way, urchin, dark, r);
        if (r.nextInt(3) != 0) return;
        for (int k = 1 + r.nextInt(3); k > 0; k--) {
            Direction.Axis axis = way.getAxis();
            int a = r.nextInt(5) - 2, b = r.nextInt(5) - 2;
            put(level, axis == Direction.Axis.Y ? at.offset(a, 0, b) : axis == Direction.Axis.X ? at.offset(0, a, b) : at.offset(a, b, 0), way, urchin, dark, r);
        }
    }

    /** One of a random coloring. The glowing ones live in the dark. */
    public static void put(WorldGenLevel level, BlockPos pos, Direction way, boolean urchin, boolean dark, RandomSource r) {
        if (!level.getBlockState(pos).is(Blocks.WATER)) return;
        SeaCritterBlock block = urchin ? ModBlocks.SEA_URCHIN.get() : ModBlocks.STARFISH.get();
        int plain = block.kinds() - block.glowing(), kind = r.nextFloat() < (dark ? 0.35F : 0.02F) ? plain + r.nextInt(block.glowing()) : r.nextInt(plain);
        BlockState state = block.defaultBlockState().setValue(SeaCritterBlock.FACING, way.getOpposite()).setValue(block.kind(), kind).setValue(SeaBlock.WATERLOGGED, true);
        if (state.canSurvive(level, pos)) level.setBlock(pos, state, Block.UPDATE_CLIENTS);
    }
}
