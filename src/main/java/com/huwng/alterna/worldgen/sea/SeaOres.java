package com.huwng.alterna.worldgen.sea;

import com.huwng.alterna.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Deepslate ores in the trench stone under the sea. They replace nothing but trench stone. A vein may cross into the next chunk:
 * every chunk works out the veins of its neighbours too, and writes only its own blocks.
 */
final class SeaOres {
    /** Veins per chunk in 100 blocks of height, at the water line and at the very bottom; blocks per vein. */
    private record Ore(Block block, double top, double bottom, int least, int most) {}

    private static final Ore[] ORES = {
            new Ore(Blocks.DEEPSLATE_COAL_ORE, 4.0, 0.0, 4, 9),
            new Ore(Blocks.DEEPSLATE_COPPER_ORE, 6.0, 2.4, 4, 9),
            new Ore(Blocks.DEEPSLATE_IRON_ORE, 7.2, 6.0, 3, 8),
            new Ore(Blocks.DEEPSLATE_GOLD_ORE, 2.4, 4.0, 3, 6),
            new Ore(Blocks.DEEPSLATE_REDSTONE_ORE, 2.0, 5.6, 3, 7),
            new Ore(Blocks.DEEPSLATE_LAPIS_ORE, 0.7, 1.0, 3, 6),
            new Ore(Blocks.DEEPSLATE_DIAMOND_ORE, 0.5, 1.6, 2, 5),
            new Ore(Blocks.DEEPSLATE_EMERALD_ORE, 0.15, 0.4, 1, 2)};
    private static final int TOP = DeepSea.WATER_Y, BOTTOM = -1136, SLAB = 32, REACH = 8;

    private SeaOres() {}

    static void place(WorldGenLevel level, ChunkPos pos, long seed) {
        int minX = pos.getMinBlockX(), minZ = pos.getMinBlockZ();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int[] vein = new int[27];
        for (int cx = pos.x() - 1; cx <= pos.x() + 1; cx++) for (int cz = pos.z() - 1; cz <= pos.z() + 1; cz++) {
            RandomSource r = RandomSource.create(SeaNoise.hash(cx, 0, cz, seed ^ 0x02E5L));
            for (int y1 = TOP; y1 > BOTTOM; y1 -= SLAB) {
                double deep = (TOP - y1) / (double) (TOP - BOTTOM);
                for (Ore ore : ORES) {
                    double want = (ore.top + (ore.bottom - ore.top) * deep) * SLAB / 100.0;
                    for (int n = (int) (want + r.nextDouble()); n > 0; n--) {
                        int x = (cx << 4) + r.nextInt(16), y = y1 - r.nextInt(SLAB), z = (cz << 4) + r.nextInt(16);
                        long own = r.nextLong();
                        if (x < minX - REACH || x > minX + 15 + REACH || z < minZ - REACH || z > minZ + 15 + REACH || y <= BOTTOM) continue;
                        grow(level, p, vein, ore, x, y, z, minX, minZ, RandomSource.create(own));
                    }
                }
            }
        }
    }

    /** A lump that grows block by block, each one next to one that is already there. */
    private static void grow(WorldGenLevel level, BlockPos.MutableBlockPos p, int[] vein, Ore ore, int x, int y, int z, int minX, int minZ, RandomSource r) {
        int size = ore.least + r.nextInt(ore.most - ore.least + 1);
        for (int i = 0; i < size; i++) {
            if (i > 0) {
                int from = r.nextInt(i) * 3;
                Direction d = Direction.values()[r.nextInt(6)];
                x = vein[from] + d.getStepX();
                y = vein[from + 1] + d.getStepY();
                z = vein[from + 2] + d.getStepZ();
            }
            vein[i * 3] = x;
            vein[i * 3 + 1] = y;
            vein[i * 3 + 2] = z;
            if (x < minX || x > minX + 15 || z < minZ || z > minZ + 15) continue;
            if (level.getBlockState(p.set(x, y, z)).is(ModBlocks.TRENCH_STONE.get())) level.setBlock(p, ore.block.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }
}
