package com.huwng.alterna.block;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.item.ModItems;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Function;

import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.PushReaction;

public class ModBlocks {
        public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Alterna.MODID);


        public static final DeferredBlock<RotatedPillarBlock> GOBLET_LOG = registerBlock("goblet_log",
                        RotatedPillarBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LOG).mapColor(MapColor.COLOR_PURPLE));

        public static final DeferredBlock<RotatedPillarBlock> GOBLET_STRIPPED_LOG = registerBlock("goblet_stripped_log",
                        RotatedPillarBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.STRIPPED_OAK_LOG).mapColor(MapColor.COLOR_PURPLE));

        public static final DeferredBlock<RotatedPillarBlock> GOBLET_WOOD = registerBlock("goblet_wood",
                        RotatedPillarBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_WOOD).mapColor(MapColor.COLOR_PURPLE));

        public static final DeferredBlock<RotatedPillarBlock> GOBLET_STRIPPED_WOOD = registerBlock(
                        "goblet_stripped_wood",
                        RotatedPillarBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.STRIPPED_OAK_WOOD).mapColor(MapColor.COLOR_PURPLE));

        public static final DeferredBlock<Block> GOBLET_PLANKS = registerBlock("goblet_planks",
                        Block::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS).mapColor(MapColor.COLOR_PURPLE));

        public static final DeferredBlock<StairBlock> GOBLET_STAIRS = registerBlock("goblet_stairs",
                        p -> new StairBlock(GOBLET_PLANKS.get().defaultBlockState(), p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_STAIRS).mapColor(MapColor.COLOR_PURPLE));

        public static final DeferredBlock<SlabBlock> GOBLET_SLAB = registerBlock("goblet_slab",
                        SlabBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SLAB).mapColor(MapColor.COLOR_PURPLE));

        public static final DeferredBlock<FenceBlock> GOBLET_FENCE = registerBlock("goblet_fence",
                        FenceBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_FENCE).mapColor(MapColor.COLOR_PURPLE));

        public static final DeferredBlock<FenceGateBlock> GOBLET_FENCE_GATE = registerBlock("goblet_fence_gate",
                        p -> new FenceGateBlock(WoodType.OAK, p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_FENCE_GATE).mapColor(MapColor.COLOR_PURPLE));

        public static final DeferredBlock<DoorBlock> GOBLET_DOOR = registerBlock("goblet_door",
                        p -> new DoorBlock(BlockSetType.OAK, p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_DOOR).mapColor(MapColor.COLOR_PURPLE));

        public static final DeferredBlock<TrapDoorBlock> GOBLET_TRAPDOOR = registerBlock("goblet_trapdoor",
                        p -> new TrapDoorBlock(BlockSetType.OAK, p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_TRAPDOOR).mapColor(MapColor.COLOR_PURPLE));

        public static final DeferredBlock<ButtonBlock> GOBLET_BUTTON = registerBlock("goblet_button",
                        p -> new ButtonBlock(BlockSetType.OAK, 30, p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_BUTTON).mapColor(MapColor.COLOR_PURPLE));

        public static final DeferredBlock<PressurePlateBlock> GOBLET_PRESSURE_PLATE = registerBlock(
                        "goblet_pressure_plate",
                        p -> new PressurePlateBlock(BlockSetType.OAK, p), BlockBehaviour.Properties
                                        .ofFullCopy(Blocks.OAK_PRESSURE_PLATE).mapColor(MapColor.COLOR_PURPLE));

        public static final DeferredBlock<LadderBlock> GOBLET_LADDER = registerBlock("goblet_ladder",
                        LadderBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.LADDER).mapColor(MapColor.COLOR_PURPLE));

        public static final DeferredBlock<GobletMembraneBlock> GOBLET_MEMBRANE = registerBlock("goblet_membrane",
                        GobletMembraneBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.HONEY_BLOCK).mapColor(MapColor.COLOR_PURPLE));

        // ---- MARBLE SET (Tuff sound, Hardness 2.0, Blast Resistance 4.0) ----
        public static final DeferredBlock<Block> MARBLE = registerBlock("marble",
                        Block::new, BlockBehaviour.Properties.ofFullCopy(Blocks.TUFF).mapColor(MapColor.QUARTZ)
                                        .strength(2.0f, 4.0f));
        public static final DeferredBlock<StairBlock> MARBLE_STAIRS = registerBlock("marble_stairs",
                        p -> new StairBlock(MARBLE.get().defaultBlockState(), p), BlockBehaviour.Properties
                                        .ofFullCopy(Blocks.TUFF_STAIRS).mapColor(MapColor.QUARTZ).strength(2.0f, 4.0f));
        public static final DeferredBlock<SlabBlock> MARBLE_SLAB = registerBlock("marble_slab",
                        SlabBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.TUFF_SLAB).mapColor(MapColor.QUARTZ)
                                        .strength(2.0f, 4.0f));
        public static final DeferredBlock<WallBlock> MARBLE_WALL = registerBlock("marble_wall",
                        WallBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.TUFF_WALL).mapColor(MapColor.QUARTZ)
                                        .strength(2.0f, 4.0f));

        public static final DeferredBlock<Block> POLISHED_MARBLE = registerBlock("polished_marble",
                        Block::new, BlockBehaviour.Properties.ofFullCopy(Blocks.TUFF).mapColor(MapColor.QUARTZ)
                                        .strength(2.0f, 4.0f));
        public static final DeferredBlock<StairBlock> POLISHED_MARBLE_STAIRS = registerBlock("polished_marble_stairs",
                        p -> new StairBlock(POLISHED_MARBLE.get().defaultBlockState(), p), BlockBehaviour.Properties
                                        .ofFullCopy(Blocks.TUFF_STAIRS).mapColor(MapColor.QUARTZ).strength(2.0f, 4.0f));
        public static final DeferredBlock<SlabBlock> POLISHED_MARBLE_SLAB = registerBlock("polished_marble_slab",
                        SlabBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.TUFF_SLAB).mapColor(MapColor.QUARTZ)
                                        .strength(2.0f, 4.0f));
        public static final DeferredBlock<WallBlock> POLISHED_MARBLE_WALL = registerBlock("polished_marble_wall",
                        WallBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.TUFF_WALL).mapColor(MapColor.QUARTZ)
                                        .strength(2.0f, 4.0f));

        public static final DeferredBlock<Block> MARBLE_BRICKS = registerBlock("marble_bricks",
                        Block::new, BlockBehaviour.Properties.ofFullCopy(Blocks.TUFF).mapColor(MapColor.QUARTZ)
                                        .strength(2.0f, 4.0f));
        public static final DeferredBlock<StairBlock> MARBLE_BRICK_STAIRS = registerBlock("marble_brick_stairs",
                        p -> new StairBlock(MARBLE_BRICKS.get().defaultBlockState(), p), BlockBehaviour.Properties
                                        .ofFullCopy(Blocks.TUFF_STAIRS).mapColor(MapColor.QUARTZ).strength(2.0f, 4.0f));
        public static final DeferredBlock<SlabBlock> MARBLE_BRICK_SLAB = registerBlock("marble_brick_slab",
                        SlabBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.TUFF_SLAB).mapColor(MapColor.QUARTZ)
                                        .strength(2.0f, 4.0f));
        public static final DeferredBlock<WallBlock> MARBLE_BRICK_WALL = registerBlock("marble_brick_wall",
                        WallBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.TUFF_WALL).mapColor(MapColor.QUARTZ)
                                        .strength(2.0f, 4.0f));

        // ---- GNEISS SET (Hardness 5.0, Blast Resistance 9.0) ----
        public static final DeferredBlock<Block> GNEISS = registerBlock("gneiss",
                        Block::new, BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.COLOR_GRAY)
                                        .strength(5.0f, 9.0f));
        public static final DeferredBlock<StairBlock> GNEISS_STAIRS = registerBlock("gneiss_stairs",
                        p -> new StairBlock(GNEISS.get().defaultBlockState(), p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_STAIRS).mapColor(MapColor.COLOR_GRAY)
                                        .strength(5.0f, 9.0f));
        public static final DeferredBlock<SlabBlock> GNEISS_SLAB = registerBlock("gneiss_slab",
                        SlabBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_SLAB)
                                        .mapColor(MapColor.COLOR_GRAY).strength(5.0f, 9.0f));
        public static final DeferredBlock<WallBlock> GNEISS_WALL = registerBlock("gneiss_wall",
                        WallBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BRICK_WALL)
                                        .mapColor(MapColor.COLOR_GRAY).strength(5.0f, 9.0f));

        public static final DeferredBlock<Block> POLISHED_GNEISS = registerBlock("polished_gneiss",
                        Block::new, BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.COLOR_GRAY)
                                        .strength(5.0f, 9.0f));
        public static final DeferredBlock<StairBlock> POLISHED_GNEISS_STAIRS = registerBlock("polished_gneiss_stairs",
                        p -> new StairBlock(POLISHED_GNEISS.get().defaultBlockState(), p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_STAIRS).mapColor(MapColor.COLOR_GRAY)
                                        .strength(5.0f, 9.0f));
        public static final DeferredBlock<SlabBlock> POLISHED_GNEISS_SLAB = registerBlock("polished_gneiss_slab",
                        SlabBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_SLAB)
                                        .mapColor(MapColor.COLOR_GRAY).strength(5.0f, 9.0f));
        public static final DeferredBlock<WallBlock> POLISHED_GNEISS_WALL = registerBlock("polished_gneiss_wall",
                        WallBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BRICK_WALL)
                                        .mapColor(MapColor.COLOR_GRAY).strength(5.0f, 9.0f));

        public static final DeferredBlock<Block> GNEISS_BRICKS = registerBlock("gneiss_bricks",
                        Block::new, BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.COLOR_GRAY)
                                        .strength(5.0f, 9.0f));
        public static final DeferredBlock<StairBlock> GNEISS_BRICK_STAIRS = registerBlock("gneiss_brick_stairs",
                        p -> new StairBlock(GNEISS_BRICKS.get().defaultBlockState(), p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_STAIRS).mapColor(MapColor.COLOR_GRAY)
                                        .strength(5.0f, 9.0f));
        public static final DeferredBlock<SlabBlock> GNEISS_BRICK_SLAB = registerBlock("gneiss_brick_slab",
                        SlabBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_SLAB)
                                        .mapColor(MapColor.COLOR_GRAY).strength(5.0f, 9.0f));
        public static final DeferredBlock<WallBlock> GNEISS_BRICK_WALL = registerBlock("gneiss_brick_wall",
                        WallBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BRICK_WALL)
                                        .mapColor(MapColor.COLOR_GRAY).strength(5.0f, 9.0f));

        // ---- SERPENTINITE SET (Deepslate sound, Hardness 4.0, Blast Resistance 6.0)
        // ----
        public static final DeferredBlock<Block> SERPENTINITE = registerBlock("serpentinite",
                        Block::new, BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE)
                                        .mapColor(MapColor.COLOR_LIGHT_GREEN).strength(4.0f, 6.0f));
        public static final DeferredBlock<StairBlock> SERPENTINITE_STAIRS = registerBlock("serpentinite_stairs",
                        p -> new StairBlock(SERPENTINITE.get().defaultBlockState(), p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE).mapColor(MapColor.COLOR_LIGHT_GREEN)
                                        .strength(4.0f, 6.0f));
        public static final DeferredBlock<SlabBlock> SERPENTINITE_SLAB = registerBlock("serpentinite_slab",
                        SlabBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE)
                                        .mapColor(MapColor.COLOR_LIGHT_GREEN).strength(4.0f, 6.0f));
        public static final DeferredBlock<WallBlock> SERPENTINITE_WALL = registerBlock("serpentinite_wall",
                        WallBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE)
                                        .mapColor(MapColor.COLOR_LIGHT_GREEN).strength(4.0f, 6.0f));

        public static final DeferredBlock<Block> POLISHED_SERPENTINITE = registerBlock("polished_serpentinite",
                        Block::new, BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE)
                                        .mapColor(MapColor.COLOR_LIGHT_GREEN).strength(4.0f, 6.0f));
        public static final DeferredBlock<StairBlock> POLISHED_SERPENTINITE_STAIRS = registerBlock(
                        "polished_serpentinite_stairs",
                        p -> new StairBlock(POLISHED_SERPENTINITE.get().defaultBlockState(), p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE).mapColor(MapColor.COLOR_LIGHT_GREEN)
                                        .strength(4.0f, 6.0f));
        public static final DeferredBlock<SlabBlock> POLISHED_SERPENTINITE_SLAB = registerBlock(
                        "polished_serpentinite_slab",
                        SlabBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE)
                                        .mapColor(MapColor.COLOR_LIGHT_GREEN).strength(4.0f, 6.0f));
        public static final DeferredBlock<WallBlock> POLISHED_SERPENTINITE_WALL = registerBlock(
                        "polished_serpentinite_wall",
                        WallBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE)
                                        .mapColor(MapColor.COLOR_LIGHT_GREEN).strength(4.0f, 6.0f));

        public static final DeferredBlock<Block> SERPENTINITE_BRICKS = registerBlock("serpentinite_bricks",
                        Block::new, BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE)
                                        .mapColor(MapColor.COLOR_LIGHT_GREEN).strength(4.0f, 6.0f));
        public static final DeferredBlock<StairBlock> SERPENTINITE_BRICK_STAIRS = registerBlock(
                        "serpentinite_brick_stairs",
                        p -> new StairBlock(SERPENTINITE_BRICKS.get().defaultBlockState(), p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE).mapColor(MapColor.COLOR_LIGHT_GREEN)
                                        .strength(4.0f, 6.0f));
        public static final DeferredBlock<SlabBlock> SERPENTINITE_BRICK_SLAB = registerBlock("serpentinite_brick_slab",
                        SlabBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE)
                                        .mapColor(MapColor.COLOR_LIGHT_GREEN).strength(4.0f, 6.0f));
        public static final DeferredBlock<WallBlock> SERPENTINITE_BRICK_WALL = registerBlock("serpentinite_brick_wall",
                        WallBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE)
                                        .mapColor(MapColor.COLOR_LIGHT_GREEN).strength(4.0f, 6.0f));

        // ---- TRENCH STONE SET (Deepslate sound, Hardness 4.0, Blast Resistance 6.0) ----
        public static final DeferredBlock<Block> TRENCH_STONE = registerBlock("trench_stone",
                        Block::new, BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE)
                                        .mapColor(MapColor.DEEPSLATE).strength(4.0f, 6.0f));
        public static final DeferredBlock<StairBlock> TRENCH_STONE_STAIRS = registerBlock("trench_stone_stairs",
                        p -> new StairBlock(TRENCH_STONE.get().defaultBlockState(), p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE).mapColor(MapColor.DEEPSLATE)
                                        .strength(4.0f, 6.0f));
        public static final DeferredBlock<SlabBlock> TRENCH_STONE_SLAB = registerBlock("trench_stone_slab",
                        SlabBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE)
                                        .mapColor(MapColor.DEEPSLATE).strength(4.0f, 6.0f));
        public static final DeferredBlock<WallBlock> TRENCH_STONE_WALL = registerBlock("trench_stone_wall",
                        WallBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE)
                                        .mapColor(MapColor.DEEPSLATE).strength(4.0f, 6.0f));

        public static final DeferredBlock<Block> POLISHED_TRENCH_STONE = registerBlock("polished_trench_stone",
                        Block::new, BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE)
                                        .mapColor(MapColor.DEEPSLATE).strength(4.0f, 6.0f));
        public static final DeferredBlock<StairBlock> POLISHED_TRENCH_STONE_STAIRS = registerBlock(
                        "polished_trench_stone_stairs",
                        p -> new StairBlock(POLISHED_TRENCH_STONE.get().defaultBlockState(), p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE).mapColor(MapColor.DEEPSLATE)
                                        .strength(4.0f, 6.0f));
        public static final DeferredBlock<SlabBlock> POLISHED_TRENCH_STONE_SLAB = registerBlock(
                        "polished_trench_stone_slab",
                        SlabBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE)
                                        .mapColor(MapColor.DEEPSLATE).strength(4.0f, 6.0f));
        public static final DeferredBlock<WallBlock> POLISHED_TRENCH_STONE_WALL = registerBlock(
                        "polished_trench_stone_wall",
                        WallBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE)
                                        .mapColor(MapColor.DEEPSLATE).strength(4.0f, 6.0f));

        public static final DeferredBlock<Block> TRENCH_STONE_BRICKS = registerBlock("trench_stone_bricks",
                        Block::new, BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE)
                                        .mapColor(MapColor.DEEPSLATE).strength(4.0f, 6.0f));
        public static final DeferredBlock<StairBlock> TRENCH_STONE_BRICK_STAIRS = registerBlock(
                        "trench_stone_brick_stairs",
                        p -> new StairBlock(TRENCH_STONE_BRICKS.get().defaultBlockState(), p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE).mapColor(MapColor.DEEPSLATE)
                                        .strength(4.0f, 6.0f));
        public static final DeferredBlock<SlabBlock> TRENCH_STONE_BRICK_SLAB = registerBlock("trench_stone_brick_slab",
                        SlabBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE)
                                        .mapColor(MapColor.DEEPSLATE).strength(4.0f, 6.0f));
        public static final DeferredBlock<WallBlock> TRENCH_STONE_BRICK_WALL = registerBlock("trench_stone_brick_wall",
                        WallBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE)
                                        .mapColor(MapColor.DEEPSLATE).strength(4.0f, 6.0f));

        public static final DeferredBlock<Block> TRENCH_SAND = registerBlock("trench_sand",
                        TrenchSandBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.SAND).mapColor(MapColor.DEEPSLATE));

        // ---- FUNGITE BAY ----
        public static final DeferredBlock<CoralSandBlock> CORAL_SAND = registerBlock("coral_sand",
                        CoralSandBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.SAND).mapColor(MapColor.COLOR_PINK));

        // ---- DEEP SEA ----
        public static final DeferredBlock<ColossalKelpBlock> COLOSSAL_KELP = registerBlock("colossal_kelp",
                        ColossalKelpBlock::new, colossalKelp(MapColor.WATER));

        /** The same with amber leaves; grows in stands of its own. */
        public static final DeferredBlock<ColossalKelpBlock> GOLDEN_COLOSSAL_KELP = registerBlock("golden_colossal_kelp",
                        ColossalKelpBlock::new, colossalKelp(MapColor.TERRACOTTA_YELLOW));

        private static BlockBehaviour.Properties colossalKelp(MapColor color) {
                return BlockBehaviour.Properties.of().mapColor(color).noCollision().randomTicks().instabreak()
                                .lightLevel(s -> s.getValue(ColossalKelpBlock.FRUIT) ? 9 : 0)
                                .sound(SoundType.WET_GRASS).pushReaction(PushReaction.DESTROY);
        }

        public static final DeferredBlock<KelpFruitBlock> KELP_FRUIT = registerBlock("kelp_fruit",
                        KelpFruitBlock::new,
                        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(0.3F).noOcclusion()
                                        .lightLevel(s -> 14).sound(SoundType.FROGLIGHT).pushReaction(PushReaction.DESTROY));

        public static final DeferredBlock<GiantSeagrassBlock> GIANT_SEAGRASS = registerBlock("giant_seagrass",
                        GiantSeagrassBlock::new,
                        BlockBehaviour.Properties.of().mapColor(MapColor.WATER).noCollision().instabreak()
                                        .sound(SoundType.WET_GRASS).pushReaction(PushReaction.DESTROY));

        /** Broad leaves and glowing pods, hanging from the ceilings of flooded caves. */
        public static final DeferredBlock<SunkenVinesBlock> SUNKEN_VINES = registerBlock("sunken_vines",
                        SunkenVinesBlock::new,
                        BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollision().instabreak()
                                        .lightLevel(CaveVines.emission(14)).sound(SoundType.CAVE_VINES).pushReaction(PushReaction.DESTROY));

        /** The same in leaf green. */
        public static final DeferredBlock<SunkenVinesBlock> GREEN_SUNKEN_VINES = registerBlock("green_sunken_vines",
                        SunkenVinesBlock::new,
                        BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollision().instabreak()
                                        .lightLevel(CaveVines.emission(14)).sound(SoundType.CAVE_VINES).pushReaction(PushReaction.DESTROY));

        public static final DeferredBlock<BaseCoralPlantBlock> GLIMMER_CORAL = registerBlock("glimmer_coral",
                        BaseCoralPlantBlock::new,
                        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).noCollision().instabreak()
                                        .lightLevel(s -> 11).emissiveRendering((state, level, pos) -> true)
                                        .sound(SoundType.WET_GRASS).pushReaction(PushReaction.DESTROY));

        // shells
        public static final DeferredBlock<GiantClamBlock> GIANT_CLAM = registerBlock("giant_clam",
                        GiantClamBlock::new,
                        BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).strength(1.2F, 4.0F).noOcclusion().randomTicks()
                                        .lightLevel(GiantClamBlock::light).sound(SoundType.BONE_BLOCK).pushReaction(PushReaction.DESTROY));

        public static final DeferredBlock<ShellClusterBlock> SCALLOPS = registerBlock("scallops",
                        ShellClusterBlock::new, shells(MapColor.COLOR_ORANGE));

        public static final DeferredBlock<MusselsBlock> MUSSELS = registerBlock("mussels",
                        MusselsBlock::new, shells(MapColor.COLOR_BLUE));

        /** Starfish and sea urchins; each comes in many colorings. */
        public static final DeferredBlock<SeaCritterBlock.Starfish> STARFISH = registerBlock("starfish",
                        SeaCritterBlock.Starfish::new, critter(MapColor.COLOR_ORANGE));

        public static final DeferredBlock<SeaCritterBlock.Urchin> SEA_URCHIN = registerBlock("sea_urchin",
                        SeaCritterBlock.Urchin::new, critter(MapColor.COLOR_PURPLE));

        private static BlockBehaviour.Properties critter(MapColor color) {
                return BlockBehaviour.Properties.of().mapColor(color).strength(0.1F).noCollision().noOcclusion()
                                .lightLevel(s -> SeaCritterBlock.glows(s) ? 6 : 0).sound(SoundType.SLIME_BLOCK).pushReaction(PushReaction.DESTROY);
        }

        /** White clams that live on the warm water around the chimneys. */
        public static final DeferredBlock<ShellClusterBlock> VENT_CLAMS = registerBlock("vent_clams",
                        ShellClusterBlock::new, shells(MapColor.QUARTZ));

        private static BlockBehaviour.Properties shells(MapColor color) {
                return BlockBehaviour.Properties.of().mapColor(color).strength(0.2F).noCollision().noOcclusion()
                                .sound(SoundType.BONE_BLOCK).pushReaction(PushReaction.DESTROY);
        }

        // the volcano
        /** Trench stone with veins of lava. Unlike magma it neither burns nor stirs up the water above it. */
        public static final DeferredBlock<Block> EMBER_ROCK = registerBlock("ember_rock",
                        Block::new,
                        BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).requiresCorrectToolForDrops().strength(1.5F, 6.0F)
                                        .lightLevel(s -> 7).sound(SoundType.BASALT));

        /** Lava that stays lava under water. */
        public static final DeferredBlock<AbyssLavaBlock> ABYSS_LAVA = registerBlockOnly("abyss_lava",
                        AbyssLavaBlock::new,
                        BlockBehaviour.Properties.of().mapColor(MapColor.FIRE).strength(3.0F, 100.0F)
                                        .lightLevel(s -> 15).emissiveRendering((state, level, pos) -> true).sound(SoundType.HONEY_BLOCK)
                                        .noCollision().noOcclusion().pushReaction(PushReaction.BLOCK)
                                        .isValidSpawn((state, level, pos, type) -> false));

        public static final DeferredBlock<SmokerVentBlock> SMOKER_VENT = registerBlock("smoker_vent",
                        SmokerVentBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE).mapColor(MapColor.TERRACOTTA_ORANGE)
                                        .strength(2.0F, 6.0F).lightLevel(s -> 9));

        // ---- WILD MOSS SET ----
        public static final DeferredBlock<WildMossBlock> WILD_MOSS_BLOCK = registerBlock("wild_moss_block",
                        WildMossBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.PALE_MOSS_BLOCK));

        public static final DeferredBlock<WildMossCarpetBlock> WILD_MOSS_CARPET = registerBlock("wild_moss_carpet",
                        WildMossCarpetBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.PALE_MOSS_CARPET));

        public static final DeferredBlock<HangingMossBlock> WILD_HANGING_MOSS = registerBlock("wild_hanging_moss",
                        HangingMossBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.PALE_HANGING_MOSS));

        // ---- CLOUDBERRY VINES SET ----
        public static final DeferredBlock<CloudberryVinesBlock> CLOUDBERRY_VINES = registerBlockOnly("cloudberry_vines",
                        CloudberryVinesBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.CAVE_VINES));

        public static final DeferredBlock<CloudberryVinesPlantBlock> CLOUDBERRY_VINES_PLANT = registerBlockOnly(
                        "cloudberry_vines_plant",
                        CloudberryVinesPlantBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.CAVE_VINES_PLANT));

        // ---- WHITE CURRANT BERRIES SET ----
        public static final DeferredBlock<WhiteCurrantBushBlock> WHITE_CURRANT_BERRY_BUSH = registerBlockOnly(
                        "white_currant_berry_bush",
                        WhiteCurrantBushBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.SWEET_BERRY_BUSH));

        // ---- STAR LILY SET ----
        public static final DeferredBlock<StarLilyBlock> STAR_LILY = registerBlock("star_lily",
                        StarLilyBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.PINK_PETALS));

        public static final DeferredBlock<StarLilyVineBlock> STAR_LILY_VINE = registerBlock("star_lily_vine",
                        StarLilyVineBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.VINE));

        public static final DeferredBlock<HangingStarLilyBlock> HANGING_STAR_LILY = registerBlockOnly("hanging_star_lily",
                        HangingStarLilyBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.PALE_HANGING_MOSS));

        public static final DeferredBlock<HangingStarLilyPlantBlock> HANGING_STAR_LILY_PLANT = registerBlockOnly("hanging_star_lily_plant",
                        HangingStarLilyPlantBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.PALE_HANGING_MOSS));

        // ---- DAZE FLOWERS ----
        public static final DeferredBlock<ShortDazeBlock> SHORT_DAZE = registerBlock("short_daze",
                        ShortDazeBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.SHORT_GRASS));

        public static final DeferredBlock<TallDazeBlock> TALL_DAZE = registerBlock("tall_daze",
                        TallDazeBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.ROSE_BUSH));

        public static final DeferredBlock<PurpleSugarCaneBlock> PURPLE_SUGAR_CANE = registerBlockOnly("purple_sugar_cane",
                        PurpleSugarCaneBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.SUGAR_CANE));

        // ---- GRAVITY PLATING ----
        public static final DeferredBlock<GravityPlatingBlock> GRAVITY_PLATING = registerBlockOnly("gravity_plating",
                        GravityPlatingBlock::new, BlockBehaviour.Properties.of()
                                        .mapColor(MapColor.COLOR_PURPLE)
                                        .strength(1.5f)
                                        .noOcclusion());

        // ---- ROOTSHROOM SET ----
        public static final DeferredBlock<RootshroomStemBlock> ROOTSHROOM_STEM = registerBlock("rootshroom_stem",
                        RootshroomStemBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.MUSHROOM_STEM).strength(2.0f));

        public static final DeferredBlock<RootshroomLeavesBlock> ROOTSHROOM_LEAVES = registerBlock("rootshroom_leaves",
                        RootshroomLeavesBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES).noOcclusion());

        public static final DeferredBlock<Block> ROOTSHROOM_LIGHT = registerBlock("rootshroom_light",
                        Block::new, BlockBehaviour.Properties.ofFullCopy(Blocks.SHROOMLIGHT).lightLevel(state -> 10));

        public static final DeferredBlock<EnokiMushroomBlock> ENOKI_MUSHROOM = registerBlockOnly("enoki_mushroom",
                        EnokiMushroomBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.NETHER).noCollision().instabreak().sound(SoundType.ROOTS).pushReaction(PushReaction.DESTROY));

        public static final DeferredBlock<EnokiMushroomWallBlock> ENOKI_MUSHROOM_WALL = registerBlockOnly("enoki_mushroom_wall",
                        EnokiMushroomWallBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.NETHER).noCollision().instabreak().sound(SoundType.ROOTS).pushReaction(PushReaction.DESTROY));

        public static final DeferredBlock<RootshroomFungusBlock> ROOTSHROOM_FUNGUS = registerBlock("rootshroom_fungus",
                        RootshroomFungusBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.CRIMSON_FUNGUS));

        public static final DeferredBlock<VitalrootBlock> VITALROOT = registerBlockOnly("vitalroot",
                        VitalrootBlock::new, BlockBehaviour.Properties.of()
                                        .mapColor(MapColor.PLANT)
                                        .sound(SoundType.ROOTS)
                                        .strength(0.4F, 0.4F)
                                        .noOcclusion()
                                        .offsetType(BlockBehaviour.OffsetType.XYZ)
                                        .dynamicShape());

        public static final DeferredBlock<VitalrootFullBlock> VITALROOT_BLOCK = registerBlock("vitalroot_block",
                        VitalrootFullBlock::new, BlockBehaviour.Properties.of()
                                        .mapColor(MapColor.PLANT)
                                        .sound(SoundType.ROOTS)
                                        .strength(4.0F, 2.0F));

        public static final DeferredBlock<EnchantStoneBlock> ENCHANT_STONE = registerBlock("enchant_stone",
                        EnchantStoneBlock::new, BlockBehaviour.Properties.of());

        // ---- CANOPRA WOOD SET (Tone #405F4D, Leaves #518763) ----
        public static final DeferredBlock<RotatedPillarBlock> CANOPRA_LOG = registerBlock("canopra_log",
                        RotatedPillarBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LOG).mapColor(MapColor.COLOR_GREEN));

        public static final DeferredBlock<RotatedPillarBlock> STRIPPED_CANOPRA_LOG = registerBlock("stripped_canopra_log",
                        RotatedPillarBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.STRIPPED_OAK_LOG).mapColor(MapColor.COLOR_GREEN));

        public static final DeferredBlock<RotatedPillarBlock> CANOPRA_WOOD = registerBlock("canopra_wood",
                        RotatedPillarBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_WOOD).mapColor(MapColor.COLOR_GREEN));

        public static final DeferredBlock<RotatedPillarBlock> STRIPPED_CANOPRA_WOOD = registerBlock(
                        "stripped_canopra_wood",
                        RotatedPillarBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.STRIPPED_OAK_WOOD).mapColor(MapColor.COLOR_GREEN));

        public static final DeferredBlock<Block> CANOPRA_PLANKS = registerBlock("canopra_planks",
                        Block::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS).mapColor(MapColor.COLOR_GREEN));

        public static final DeferredBlock<StairBlock> CANOPRA_STAIRS = registerBlock("canopra_stairs",
                        p -> new StairBlock(CANOPRA_PLANKS.get().defaultBlockState(), p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_STAIRS).mapColor(MapColor.COLOR_GREEN));

        public static final DeferredBlock<SlabBlock> CANOPRA_SLAB = registerBlock("canopra_slab",
                        SlabBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SLAB).mapColor(MapColor.COLOR_GREEN));

        public static final DeferredBlock<FenceBlock> CANOPRA_FENCE = registerBlock("canopra_fence",
                        FenceBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_FENCE).mapColor(MapColor.COLOR_GREEN));

        public static final DeferredBlock<FenceGateBlock> CANOPRA_FENCE_GATE = registerBlock("canopra_fence_gate",
                        p -> new FenceGateBlock(WoodType.OAK, p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_FENCE_GATE).mapColor(MapColor.COLOR_GREEN));

        public static final DeferredBlock<DoorBlock> CANOPRA_DOOR = registerBlock("canopra_door",
                        p -> new DoorBlock(BlockSetType.OAK, p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_DOOR).mapColor(MapColor.COLOR_GREEN));

        public static final DeferredBlock<TrapDoorBlock> CANOPRA_TRAPDOOR = registerBlock("canopra_trapdoor",
                        p -> new TrapDoorBlock(BlockSetType.OAK, p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_TRAPDOOR).mapColor(MapColor.COLOR_GREEN));

        public static final DeferredBlock<ButtonBlock> CANOPRA_BUTTON = registerBlock("canopra_button",
                        p -> new ButtonBlock(BlockSetType.OAK, 30, p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_BUTTON).mapColor(MapColor.COLOR_GREEN));

        public static final DeferredBlock<PressurePlateBlock> CANOPRA_PRESSURE_PLATE = registerBlock(
                        "canopra_pressure_plate",
                        p -> new PressurePlateBlock(BlockSetType.OAK, p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PRESSURE_PLATE).mapColor(MapColor.COLOR_GREEN));

        public static final DeferredBlock<CanopraLeavesBlock> CANOPRA_LEAVES = registerBlock("canopra_leaves",
                        CanopraLeavesBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES).mapColor(MapColor.PLANT).noOcclusion());

        public static final DeferredBlock<CanopraSaplingBlock> CANOPRA_SAPLING = registerBlock("canopra_sapling",
                        CanopraSaplingBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING).mapColor(MapColor.PLANT));





        // =====================================================================
        // ---- LICHEN SAVANNA ----
        // =====================================================================
        public static final DeferredBlock<LichenTurfBlock> LICHEN_TURF = registerBlock("lichen_turf",
                        LichenTurfBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.GRASS_BLOCK).mapColor(MapColor.COLOR_PURPLE).randomTicks());

        public static final DeferredBlock<LichenGrassBlock> LICHEN_GRASS = registerBlock("lichen_grass",
                        LichenGrassBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.SHORT_GRASS).mapColor(MapColor.COLOR_PURPLE));

        public static final DeferredBlock<DoublePlantBlock> TALL_LICHEN_GRASS = registerBlock("tall_lichen_grass",
                        DoublePlantBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.TALL_GRASS).mapColor(MapColor.COLOR_PURPLE));

        public static final DeferredBlock<EmberCapBlock> EMBER_CAP = registerBlockOnly("ember_cap",
                        EmberCapBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.SHORT_GRASS).mapColor(MapColor.COLOR_ORANGE)
                                        .lightLevel(s -> 5).sound(SoundType.FUNGUS));

        public static final DeferredBlock<BushBlock> VIOLET_BUSH = registerBlock("violet_bush",
                        BushBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.BUSH).mapColor(MapColor.COLOR_PURPLE));

        public static final DeferredBlock<UntintedParticleLeavesBlock> VIOLET_LEAVES = registerBlock("violet_leaves",
                        p -> new UntintedParticleLeavesBlock(0.02F, net.minecraft.core.particles.ParticleTypes.CHERRY_LEAVES, p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.AZALEA_LEAVES).mapColor(MapColor.COLOR_PURPLE));

        public static final DeferredBlock<Block> LICHEN_STONE = registerBlock("lichen_stone",
                        Block::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.COLOR_PURPLE));

        public static final DeferredBlock<TetraNestBlock> TETRA_NEST = registerBlock("tetra_nest",
                        TetraNestBlock::new,
                        BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(0.6F).sound(SoundType.GRASS)
                                        .noOcclusion().randomTicks().pushReaction(PushReaction.DESTROY));

        // ---- WEAVECAP WOOD SET (woody mushroom trees of the Lichen Savanna) ----
        public static final DeferredBlock<RotatedPillarBlock> WEAVECAP_LOG = registerBlock("weavecap_log",
                        RotatedPillarBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LOG).mapColor(MapColor.TERRACOTTA_WHITE));

        public static final DeferredBlock<RotatedPillarBlock> STRIPPED_WEAVECAP_LOG = registerBlock("stripped_weavecap_log",
                        RotatedPillarBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.STRIPPED_OAK_LOG).mapColor(MapColor.SAND));

        public static final DeferredBlock<RotatedPillarBlock> WEAVECAP_WOOD = registerBlock("weavecap_wood",
                        RotatedPillarBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_WOOD).mapColor(MapColor.TERRACOTTA_WHITE));

        public static final DeferredBlock<RotatedPillarBlock> STRIPPED_WEAVECAP_WOOD = registerBlock("stripped_weavecap_wood",
                        RotatedPillarBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.STRIPPED_OAK_WOOD).mapColor(MapColor.SAND));

        public static final DeferredBlock<Block> WEAVECAP_PLANKS = registerBlock("weavecap_planks",
                        Block::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS).mapColor(MapColor.SAND));

        public static final DeferredBlock<StairBlock> WEAVECAP_STAIRS = registerBlock("weavecap_stairs",
                        p -> new StairBlock(WEAVECAP_PLANKS.get().defaultBlockState(), p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_STAIRS).mapColor(MapColor.SAND));

        public static final DeferredBlock<SlabBlock> WEAVECAP_SLAB = registerBlock("weavecap_slab",
                        SlabBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SLAB).mapColor(MapColor.SAND));

        public static final DeferredBlock<FenceBlock> WEAVECAP_FENCE = registerBlock("weavecap_fence",
                        FenceBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_FENCE).mapColor(MapColor.SAND));

        public static final DeferredBlock<FenceGateBlock> WEAVECAP_FENCE_GATE = registerBlock("weavecap_fence_gate",
                        p -> new FenceGateBlock(WoodType.OAK, p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_FENCE_GATE).mapColor(MapColor.SAND));

        public static final DeferredBlock<DoorBlock> WEAVECAP_DOOR = registerBlock("weavecap_door",
                        p -> new DoorBlock(BlockSetType.OAK, p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_DOOR).mapColor(MapColor.SAND));

        public static final DeferredBlock<TrapDoorBlock> WEAVECAP_TRAPDOOR = registerBlock("weavecap_trapdoor",
                        p -> new TrapDoorBlock(BlockSetType.OAK, p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_TRAPDOOR).mapColor(MapColor.SAND));

        public static final DeferredBlock<ButtonBlock> WEAVECAP_BUTTON = registerBlock("weavecap_button",
                        p -> new ButtonBlock(BlockSetType.OAK, 30, p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_BUTTON).mapColor(MapColor.SAND));

        public static final DeferredBlock<PressurePlateBlock> WEAVECAP_PRESSURE_PLATE = registerBlock("weavecap_pressure_plate",
                        p -> new PressurePlateBlock(BlockSetType.OAK, p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PRESSURE_PLATE).mapColor(MapColor.SAND));

        public static final DeferredBlock<Block> WEAVECAP_CAP = registerBlock("weavecap_cap",
                        Block::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.BROWN_MUSHROOM_BLOCK).mapColor(MapColor.COLOR_GREEN)
                                        .sound(SoundType.MOSS));

        public static final DeferredBlock<Block> WEAVECAP_GILLS = registerBlock("weavecap_gills",
                        Block::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.BROWN_MUSHROOM_BLOCK).mapColor(MapColor.COLOR_MAGENTA)
                                        .lightLevel(s -> 3));

        public static final DeferredBlock<WeavecapSproutBlock> WEAVECAP_SPROUT = registerBlock("weavecap_sprout",
                        WeavecapSproutBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING).mapColor(MapColor.COLOR_GREEN).sound(SoundType.FUNGUS));

        // Rimstone Grove
        public static final DeferredBlock<SpringcapBlock> SPRINGCAP = registerBlock("springcap",
                        SpringcapBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.BROWN_MUSHROOM_BLOCK).mapColor(MapColor.COLOR_CYAN)
                                        .noOcclusion().sound(SoundType.FUNGUS));

        public static final DeferredBlock<HydrothermalVentBlock> HYDROTHERMAL_VENT = registerBlock("hydrothermal_vent",
                        HydrothermalVentBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.SMOOTH_BASALT).mapColor(MapColor.COLOR_BLACK)
                                        .noOcclusion().lightLevel(s -> 6));

        public static final DeferredBlock<MapleLeavesBlock> RED_MAPLE_LEAVES = registerBlock("red_maple_leaves",
                        p -> new MapleLeavesBlock(0xC4341C, p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES).mapColor(MapColor.COLOR_RED));

        public static final DeferredBlock<MapleLeavesBlock> ORANGE_MAPLE_LEAVES = registerBlock("orange_maple_leaves",
                        p -> new MapleLeavesBlock(0xE07A1E, p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES).mapColor(MapColor.COLOR_ORANGE));

        public static final DeferredBlock<MapleLeavesBlock> GOLDEN_MAPLE_LEAVES = registerBlock("golden_maple_leaves",
                        p -> new MapleLeavesBlock(0xE8B22C, p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES).mapColor(MapColor.COLOR_YELLOW));

        // ---- insects and raptors of the Rimstone Grove
        public static final DeferredBlock<EmberquillNestBlock> EMBERQUILL_NEST = registerBlock("emberquill_nest",
                        EmberquillNestBlock::new,
                        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(0.6F).sound(SoundType.GRASS)
                                        .noOcclusion().randomTicks().pushReaction(PushReaction.DESTROY));
        public static final DeferredBlock<HoneypotNestBlock> HONEYPOT_NEST = registerBlock("honeypot_nest",
                        HoneypotNestBlock::new,
                        BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE).strength(0.8F).sound(SoundType.PACKED_MUD)
                                        .lightLevel(s -> s.getValue(HoneypotNestBlock.HONEY) * 3).noOcclusion().randomTicks().pushReaction(PushReaction.DESTROY));
        public static final DeferredBlock<DarterJarBlock> DARTER_JAR = registerBlock("darter_jar",
                        DarterJarBlock::new,
                        BlockBehaviour.Properties.of().strength(0.3F).sound(SoundType.GLASS).lightLevel(s -> 3)
                                        .noOcclusion().pushReaction(PushReaction.DESTROY));
        public static final DeferredBlock<AtomicEggBlock> ATOMIC_EGG = registerBlock("atomic_egg",
                        AtomicEggBlock::new,
                        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PINK).strength(0.2F).sound(SoundType.FROGSPAWN)
                                        .lightLevel(s -> 14).noOcclusion().noCollision().pushReaction(PushReaction.DESTROY));
        // ---- spider dens
        public static final DeferredBlock<SpiderCocoonBlock> SPIDER_COCOON = registerBlock("spider_cocoon",
                        SpiderCocoonBlock::new,
                        BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(0.6F).sound(SoundType.WOOL)
                                        .noOcclusion().randomTicks().ignitedByLava().pushReaction(PushReaction.DESTROY));
        public static final DeferredBlock<SilkVeilBlock> SILK_VEIL = registerBlock("silk_veil",
                        SilkVeilBlock::new,
                        BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).strength(0.2F).sound(SoundType.COBWEB)
                                        .noOcclusion().noCollision().replaceable().ignitedByLava().pushReaction(PushReaction.DESTROY));
        public static final DeferredBlock<Block> SILK_BLOCK = registerBlock("silk_block",
                        Block::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.WHITE_WOOL));

        // ---- snails, as blocks: they cost nothing however many there are
        public static final DeferredBlock<SnailBlock> SNAIL = registerBlock("snail",
                        SnailBlock::new,
                        BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(0.1F).sound(SoundType.SLIME_BLOCK)
                                        .noOcclusion().noCollision().randomTicks().pushReaction(PushReaction.DESTROY));

        // ---- giant lily pads, two to five blocks across
        public static final DeferredBlock<GiantLilyPadBlock.Two> GIANT_LILY_PAD_2 = registerPad("giant_lily_pad_2x2", GiantLilyPadBlock.Two::new);
        public static final DeferredBlock<GiantLilyPadBlock.Three> GIANT_LILY_PAD_3 = registerPad("giant_lily_pad_3x3", GiantLilyPadBlock.Three::new);
        public static final DeferredBlock<GiantLilyPadBlock.Four> GIANT_LILY_PAD_4 = registerPad("giant_lily_pad_4x4", GiantLilyPadBlock.Four::new);
        public static final DeferredBlock<GiantLilyPadBlock.Five> GIANT_LILY_PAD_5 = registerPad("giant_lily_pad_5x5", GiantLilyPadBlock.Five::new);

        private static <B extends Block> DeferredBlock<B> registerPad(String name, Function<BlockBehaviour.Properties, B> factory) {
                return registerBlockOnly(name, factory, BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).instabreak().sound(SoundType.LILY_PAD).noOcclusion().pushReaction(PushReaction.DESTROY));
        }

        // ---- camping
        public static final DeferredBlock<SleepingBagBlock> SLEEPING_BAG = registerBlockOnly("sleeping_bag",
                        SleepingBagBlock::new,
                        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(0.2F).sound(SoundType.WOOL)
                                        .noOcclusion().ignitedByLava().pushReaction(PushReaction.DESTROY));

        // ---- Creamshelf, the bracket fungus of the crack's walls
        public static final DeferredBlock<SoftShelfBlock> CREAMSHELF_BLOCK = registerBlock("creamshelf_block",
                        SoftShelfBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.BROWN_MUSHROOM_BLOCK).mapColor(MapColor.SAND).sound(SoundType.FUNGUS));
        public static final DeferredBlock<SoftShelfBlock.Slab> CREAMSHELF_SLAB = registerBlock("creamshelf_slab",
                        SoftShelfBlock.Slab::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.BROWN_MUSHROOM_BLOCK).mapColor(MapColor.SAND).sound(SoundType.FUNGUS));
        public static final DeferredBlock<CreamshelfBlock> CREAMSHELF = registerBlock("creamshelf",
                        CreamshelfBlock::new,
                        BlockBehaviour.Properties.of().mapColor(MapColor.SAND).instabreak().sound(SoundType.FUNGUS)
                                        .noOcclusion().noCollision().pushReaction(PushReaction.DESTROY));
        public static final DeferredBlock<CreamcapBlock> CREAMCAP = registerBlock("creamcap",
                        CreamcapBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.BROWN_MUSHROOM).mapColor(MapColor.COLOR_ORANGE).sound(SoundType.FUNGUS).lightLevel(s -> 2));

        private static <B extends Block> DeferredBlock<B> registerBlockOnly(String name,
                        Function<BlockBehaviour.Properties, B> factory, BlockBehaviour.Properties properties) {
                return BLOCKS.registerBlock(name, factory, () -> properties);
        }

        private static <B extends Block> DeferredBlock<B> registerBlock(String name,
                        Function<BlockBehaviour.Properties, B> factory, BlockBehaviour.Properties properties) {
                DeferredBlock<B> block = BLOCKS.registerBlock(name, factory, () -> properties);
                ModItems.ITEMS.registerSimpleBlockItem(block);
                return block;
        }

        public static void register(IEventBus eventBus) {
                // The old giant kelp is gone. What stood in the sea of older worlds turns into water instead of leaving holes in it.
                BLOCKS.addAlias(Alterna.id("giant_kelp_stem"), Identifier.withDefaultNamespace("water"));
                BLOCKS.addAlias(Alterna.id("giant_kelp_frond"), Identifier.withDefaultNamespace("water"));
                BLOCKS.addAlias(Alterna.id("giant_kelp_bulb"), Identifier.withDefaultNamespace("air"));
                BLOCKS.addAlias(Alterna.id("amber_light"), Identifier.withDefaultNamespace("air"));
                BLOCKS.addAlias(Alterna.id("lanternmaw_lure"), Identifier.withDefaultNamespace("air"));
                BLOCKS.register(eventBus);
        }
}
