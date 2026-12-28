package com.huwng.alterna.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** A square lily pad several blocks across, with a raised rim and roots hanging into the water. Every block of it knows its place in the whole; when one goes, all go, and one pad drops. */
public abstract class GiantLilyPadBlock extends HorizontalDirectionalBlock {
    /** Thickness and height of the raised rim, in pixels. The leaf itself lies a pixel lower than its block, down on the water, where no collision may reach. */
    private static final double RIM = 2.0, HIGH = 1.8;

    private final VoxelShape[] shapes;

    protected GiantLilyPadBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(this.column(), 0).setValue(this.row(), 0));
        int n = this.across();
        this.shapes = new VoxelShape[n * n];
        for (int x = 0; x < n; x++) for (int z = 0; z < n; z++) {
            VoxelShape s = Block.box(0.0, 0.0, 0.0, 16.0, 0.2, 16.0);
            // the rim stands on the outer sides only
            if (x == 0) s = Shapes.or(s, Block.box(0.0, 0.0, 0.0, RIM, HIGH, 16.0));
            if (x == n - 1) s = Shapes.or(s, Block.box(16.0 - RIM, 0.0, 0.0, 16.0, HIGH, 16.0));
            if (z == 0) s = Shapes.or(s, Block.box(0.0, 0.0, 0.0, 16.0, HIGH, RIM));
            if (z == n - 1) s = Shapes.or(s, Block.box(0.0, 0.0, 16.0 - RIM, 16.0, HIGH, 16.0));
            this.shapes[x * n + z] = s;
        }
    }

    /** How many blocks across. Asked while the block is still being built, so it must not depend on any field. */
    public abstract int across();

    protected abstract IntegerProperty column();

    protected abstract IntegerProperty row();

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, this.column(), this.row());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return this.shapes[state.getValue(this.column()) * this.across() + state.getValue(this.row())];
    }

    private static boolean floats(BlockGetter level, BlockPos pos) {
        return level.getFluidState(pos.below()).is(FluidTags.SUPPORTS_LILY_PAD) || level.getBlockState(pos.below()).is(net.minecraft.tags.BlockTags.SUPPORTS_LILY_PAD);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return floats(level, pos) && level.getFluidState(pos).isEmpty();
    }

    private BlockPos corner(BlockState state, BlockPos pos) {
        return pos.offset(-state.getValue(this.column()), 0, -state.getValue(this.row()));
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        int middle = (this.across() - 1) / 2;
        BlockPos corner = context.getClickedPos().offset(-middle, 0, -middle);
        for (BlockPos p : BlockPos.betweenClosed(corner, corner.offset(this.across() - 1, 0, this.across() - 1))) {
            if (!context.getLevel().getWorldBorder().isWithinBounds(p) || !context.getLevel().getBlockState(p).canBeReplaced() || !floats(context.getLevel(), p) || !context.getLevel().getFluidState(p).isEmpty()) return null;
        }
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection()).setValue(this.column(), middle).setValue(this.row(), middle);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        if (!level.isClientSide()) this.spread(level, this.corner(state, pos), state.getValue(FACING), Block.UPDATE_ALL);
    }

    /** Lays the whole leaf down. */
    public void spread(LevelAccessor level, BlockPos corner, Direction facing, int flags) {
        for (int x = 0; x < this.across(); x++) for (int z = 0; z < this.across(); z++) {
            // neighbours only look at each other once all of them are there
            level.setBlock(corner.offset(x, 0, z), this.defaultBlockState().setValue(FACING, facing).setValue(this.column(), x).setValue(this.row(), z), flags | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos beside, BlockState other, RandomSource random) {
        return state.canSurvive(level, pos) ? super.updateShape(state, level, ticks, pos, side, beside, other, random) : Blocks.AIR.defaultBlockState();
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        BlockPos corner = this.corner(state, pos);
        for (int x = 0; x < this.across(); x++) for (int z = 0; z < this.across(); z++) {
            BlockPos p = corner.offset(x, 0, z);
            BlockState s = level.getBlockState(p);
            if (s.is(this) && s.getValue(this.column()) == x && s.getValue(this.row()) == z) level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
        }
    }

    public static class Two extends GiantLilyPadBlock {
        public static final MapCodec<Two> CODEC = simpleCodec(Two::new);
        private static final IntegerProperty X = IntegerProperty.create("x", 0, 1), Z = IntegerProperty.create("z", 0, 1);

        public Two(BlockBehaviour.Properties p) { super(p); }
        @Override public int across() { return 2; }
        @Override protected IntegerProperty column() { return X; }
        @Override protected IntegerProperty row() { return Z; }
        @Override protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return CODEC; }
    }

    public static class Three extends GiantLilyPadBlock {
        public static final MapCodec<Three> CODEC = simpleCodec(Three::new);
        private static final IntegerProperty X = IntegerProperty.create("x", 0, 2), Z = IntegerProperty.create("z", 0, 2);

        public Three(BlockBehaviour.Properties p) { super(p); }
        @Override public int across() { return 3; }
        @Override protected IntegerProperty column() { return X; }
        @Override protected IntegerProperty row() { return Z; }
        @Override protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return CODEC; }
    }

    public static class Four extends GiantLilyPadBlock {
        public static final MapCodec<Four> CODEC = simpleCodec(Four::new);
        private static final IntegerProperty X = IntegerProperty.create("x", 0, 3), Z = IntegerProperty.create("z", 0, 3);

        public Four(BlockBehaviour.Properties p) { super(p); }
        @Override public int across() { return 4; }
        @Override protected IntegerProperty column() { return X; }
        @Override protected IntegerProperty row() { return Z; }
        @Override protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return CODEC; }
    }

    public static class Five extends GiantLilyPadBlock {
        public static final MapCodec<Five> CODEC = simpleCodec(Five::new);
        private static final IntegerProperty X = IntegerProperty.create("x", 0, 4), Z = IntegerProperty.create("z", 0, 4);

        public Five(BlockBehaviour.Properties p) { super(p); }
        @Override public int across() { return 5; }
        @Override protected IntegerProperty column() { return X; }
        @Override protected IntegerProperty row() { return Z; }
        @Override protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return CODEC; }
    }
}
