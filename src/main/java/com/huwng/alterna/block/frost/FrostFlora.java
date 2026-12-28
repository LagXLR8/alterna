package com.huwng.alterna.block.frost;

import com.huwng.alterna.AlternaParticles;
import com.huwng.alterna.block.ModBlocks;
import com.huwng.alterna.item.ModItems;
import com.huwng.alterna.worldgen.FrostTrees;
import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ParticleUtils;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SeagrassBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TallSeagrassBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;

/** The two forests in the side hall of the ice cave, the ice that turns red under them, and what grows on the sea floor below. */
public final class FrostFlora {
    private FrostFlora() {}

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> HOARWOOD_LEAF = AlternaParticles.PARTICLE_TYPES.register("hoarwood_leaf", () -> new SimpleParticleType(false));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SANGFIR_LEAF = AlternaParticles.PARTICLE_TYPES.register("sangfir_leaf", () -> new SimpleParticleType(false));

    // ---- the white trees
    public static final DeferredBlock<RotatedPillarBlock> HOARWOOD_LOG = block("hoarwood_log", RotatedPillarBlock::new, log(MapColor.QUARTZ));
    public static final DeferredBlock<FrostLeaves> HOARWOOD_LEAVES = leaves("hoarwood_leaves", MapColor.SNOW, 0.11F, HOARWOOD_LEAF);
    public static final DeferredBlock<Sapling> HOARWOOD_SAPLING = block("hoarwood_sapling", p -> new Sapling(false, p), sapling(MapColor.SNOW));
    public static final DeferredBlock<FrostBlocks.Plant> HOAR_TWIGS = block("hoar_twigs", p -> new FrostBlocks.Plant(13, 13, p), sapling(MapColor.SNOW).offsetType(BlockBehaviour.OffsetType.XZ));
    // ---- the red ones
    public static final DeferredBlock<RotatedPillarBlock> SANGFIR_LOG = block("sangfir_log", RotatedPillarBlock::new, log(MapColor.TERRACOTTA_BROWN));
    public static final DeferredBlock<FrostLeaves> SANGFIR_NEEDLES = leaves("sangfir_needles", MapColor.COLOR_RED, 0.10F, SANGFIR_LEAF);
    public static final DeferredBlock<FrostLeaves> SNOWY_SANGFIR_NEEDLES = leaves("snowy_sangfir_needles", MapColor.COLOR_RED, 0.10F, SANGFIR_LEAF);
    public static final DeferredBlock<Sapling> SANGFIR_SAPLING = block("sangfir_sapling", p -> new Sapling(true, p), sapling(MapColor.COLOR_RED));
    public static final DeferredBlock<FrostBlocks.Plant> SANGFIR_SHRUB = block("sangfir_shrub", p -> new FrostBlocks.Plant(14, 13, p), sapling(MapColor.COLOR_RED).offsetType(BlockBehaviour.OffsetType.XZ));
    // ---- what is made of them
    public static final FrostWood HOARWOOD = new FrostWood("hoarwood", WoodType.CHERRY, BlockSetType.CHERRY, MapColor.QUARTZ);
    public static final FrostWood SANGFIR = new FrostWood("sangfir", WoodType.SPRUCE, BlockSetType.SPRUCE, MapColor.TERRACOTTA_RED);
    // ---- red ice
    public static final DeferredBlock<Block> BLUSH_ICE = block("blush_ice", Block::new, ice(MapColor.COLOR_PINK));
    public static final DeferredBlock<Block> CRIMSON_ICE = block("crimson_ice", Block::new, ice(MapColor.COLOR_RED));
    public static final DeferredBlock<Block> DEEP_CRIMSON_ICE = block("deep_crimson_ice", Block::new, ice(MapColor.CRIMSON_NYLIUM));
    /** What the frozen falls and the icicles are made of over there. */
    public static final DeferredBlock<RotatedPillarBlock> CRIMSON_GLACIER_ICE = block("crimson_glacier_ice", RotatedPillarBlock::new, ice(MapColor.COLOR_RED));
    public static final DeferredBlock<FrostBlocks.Icicle> CRIMSON_ICICLE = block("crimson_icicle", FrostBlocks.Icicle::new,
            ice(MapColor.COLOR_RED).strength(0.2F).noOcclusion().dynamicShape().pushReaction(PushReaction.DESTROY));
    // ---- on the sea floor
    public static final DeferredBlock<Block> REEFCAP = block("reefcap", Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(1.2F).sound(SoundType.CORAL_BLOCK));
    public static final DeferredBlock<RotatedPillarBlock> STILTWOOD = block("stiltwood", RotatedPillarBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.WARPED_STEM).strength(1.6F).sound(SoundType.MANGROVE_ROOTS));
    public static final DeferredBlock<StiltRoot> STILT_ROOT = block("stilt_root", StiltRoot::new, root(MapColor.WARPED_STEM));
    public static final DeferredBlock<StiltRoot> GOLDEN_STILT_ROOT = block("golden_stilt_root", StiltRoot::new, root(MapColor.GOLD));
    public static final DeferredBlock<PaleSeagrass> PALE_SEAGRASS = block("pale_seagrass", PaleSeagrass::new, seaweed());
    public static final DeferredBlock<PaddleKelp> PADDLE_KELP = ModBlocks.BLOCKS.registerBlock("paddle_kelp", PaddleKelp::new, () -> seaweed().offsetType(BlockBehaviour.OffsetType.XZ));

    public static final DeferredBlock<PaddleKelp> TALL_PALE_SEAGRASS = ModBlocks.BLOCKS.registerBlock("tall_pale_seagrass", PaddleKelp::new, () -> seaweed().offsetType(BlockBehaviour.OffsetType.XZ));
    public static final DeferredBlock<GiantWeed> GIANT_PALE_SEAGRASS = block("giant_pale_seagrass", p -> new GiantWeed(16, false, p), seaweed().offsetType(BlockBehaviour.OffsetType.XZ));
    /** Also grows out of walls. */
    public static final DeferredBlock<GiantWeed> GIANT_PADDLE_KELP = block("giant_paddle_kelp", p -> new GiantWeed(12, true, p), seaweed());

    static {
        ModItems.ITEMS.registerItem("tall_pale_seagrass", p -> new DoubleHighBlockItem(TALL_PALE_SEAGRASS.get(), p.useBlockDescriptionPrefix()));
        ModItems.ITEMS.registerItem("paddle_kelp", p -> new DoubleHighBlockItem(PADDLE_KELP.get(), p.useBlockDescriptionPrefix()));
    }

    public static void init() {}

    private static BlockBehaviour.Properties log(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(2.0F).sound(SoundType.WOOD).ignitedByLava();
    }

    private static BlockBehaviour.Properties sapling(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).noCollision().randomTicks().instabreak().sound(SoundType.GRASS).pushReaction(PushReaction.DESTROY);
    }

    private static BlockBehaviour.Properties ice(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(0.5F).friction(0.98F).sound(SoundType.GLASS);
    }

    private static BlockBehaviour.Properties root(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(0.8F).sound(SoundType.MANGROVE_ROOTS).noOcclusion();
    }

    private static BlockBehaviour.Properties seaweed() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.WATER).noCollision().instabreak().sound(SoundType.WET_GRASS).pushReaction(PushReaction.DESTROY);
    }

    private static DeferredBlock<FrostLeaves> leaves(String name, MapColor color, float falling, Supplier<SimpleParticleType> leaf) {
        return block(name, p -> new FrostLeaves(falling, leaf, p), BlockBehaviour.Properties.of().mapColor(color).strength(0.2F).randomTicks().sound(SoundType.AZALEA_LEAVES).noOcclusion()
                .isValidSpawn((s, l, p, t) -> false).isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false).isRedstoneConductor((s, l, p) -> false).ignitedByLava().pushReaction(PushReaction.DESTROY));
    }

    static <B extends Block> DeferredBlock<B> block(String name, Function<BlockBehaviour.Properties, B> factory, BlockBehaviour.Properties properties) {
        DeferredBlock<B> block = ModBlocks.BLOCKS.registerBlock(name, factory, () -> properties);
        ModItems.ITEMS.registerSimpleBlockItem(block);
        return block;
    }

    /** Lets leaves of its own fall. */
    public static class FrostLeaves extends LeavesBlock {
        public static final MapCodec<FrostLeaves> CODEC = simpleCodec(p -> new FrostLeaves(0, HOARWOOD_LEAF, p));
        private final Supplier<SimpleParticleType> leaf;

        public FrostLeaves(float falling, Supplier<SimpleParticleType> leaf, BlockBehaviour.Properties properties) {
            super(falling, properties);
            this.leaf = leaf;
        }

        @Override
        public MapCodec<? extends LeavesBlock> codec() {
            return CODEC;
        }

        @Override
        protected void spawnFallingLeavesParticle(Level level, BlockPos pos, RandomSource random) {
            ParticleUtils.spawnParticleBelow(level, pos, random, leaf.get());
        }
    }

    /** Grows on snow and ice as well as on soil. */
    public static class Sapling extends SaplingBlock {
        private final boolean red;

        public Sapling(boolean red, BlockBehaviour.Properties properties) {
            super(TreeGrower.SPRUCE, properties);
            this.red = red;
        }

        @Override
        protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
            return state.isFaceSturdy(level, pos, Direction.UP);
        }

        @Override
        public void advanceTree(ServerLevel level, BlockPos pos, BlockState state, RandomSource random) {
            if (state.getValue(STAGE) == 0) {
                level.setBlock(pos, state.cycle(STAGE), 260);
                return;
            }
            for (int up = 1; up < 9; up++) if (!level.getBlockState(pos.above(up)).canBeReplaced()) return;
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 260);
            FrostTrees.grow(red, pos, random.nextLong(), (at, block, wood) -> {
                BlockState there = level.getBlockState(at);
                if (there.isAir() || there.canBeReplaced() || wood && there.is(net.minecraft.tags.BlockTags.LEAVES)) level.setBlock(at, block, 3);
            });
        }
    }

    /** A root one can swim between: joins every neighbour that holds it up. */
    public static class StiltRoot extends PipeBlock implements SimpleWaterloggedBlock {
        public static final MapCodec<StiltRoot> CODEC = simpleCodec(StiltRoot::new);
        public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

        public StiltRoot(BlockBehaviour.Properties properties) {
            super(8.0F, properties);
            BlockState s = stateDefinition.any().setValue(WATERLOGGED, false);
            for (BooleanProperty side : PROPERTY_BY_DIRECTION.values()) s = s.setValue(side, false);
            registerDefaultState(s);
        }

        @Override
        protected MapCodec<? extends PipeBlock> codec() {
            return CODEC;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN, WATERLOGGED);
        }

        private static boolean joins(LevelReader level, BlockPos beside, Direction side) {
            BlockState s = level.getBlockState(beside);
            return s.getBlock() instanceof StiltRoot || s.is(STILTWOOD.get()) || s.is(REEFCAP.get()) || side == Direction.DOWN && s.isFaceSturdy(level, beside, Direction.UP);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            BlockState s = defaultBlockState().setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).is(Fluids.WATER));
            for (Direction d : Direction.values()) s = s.setValue(PROPERTY_BY_DIRECTION.get(d), joins(context.getLevel(), context.getClickedPos().relative(d), d));
            return s;
        }

        @Override
        protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos beside, BlockState other, RandomSource random) {
            if (state.getValue(WATERLOGGED)) ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
            return state.setValue(PROPERTY_BY_DIRECTION.get(side), joins(level, beside, side));
        }

        @Override
        protected FluidState getFluidState(BlockState state) {
            return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
        }
    }

    public static class PaleSeagrass extends SeagrassBlock {
        public PaleSeagrass(BlockBehaviour.Properties properties) {
            super(properties);
        }

        /** Spreads to the ground around it. */
        @Override
        public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
            for (int i = 0; i < 10; i++) {
                BlockPos at = pos.offset(random.nextInt(5) - 2, random.nextInt(3) - 1, random.nextInt(5) - 2);
                if (level.getBlockState(at).is(Blocks.WATER) && state.canSurvive(level, at)) level.setBlock(at, state, 3);
            }
        }
    }

    /** Two blocks tall, with big round leaves. */
    public static class PaddleKelp extends TallSeagrassBlock {
        public PaddleKelp(BlockBehaviour.Properties properties) {
            super(properties);
        }

        @Override
        protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean data) {
            return new ItemStack(this);
        }

        public BlockState half(boolean upper) {
            return defaultBlockState().setValue(HALF, upper ? DoubleBlockHalf.UPPER : DoubleBlockHalf.LOWER);
        }
    }
}
