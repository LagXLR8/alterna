package com.huwng.alterna.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.Fluid;

/** Ribbons of seagrass up to nine blocks tall. All blocks of a plant are turned the way its lowest one is. */
public class GiantSeagrassBlock extends Block implements LiquidBlockContainer, BonemealableBlock {
    public static final MapCodec<GiantSeagrassBlock> CODEC = simpleCodec(GiantSeagrassBlock::new);
    /** The topmost block. */
    public static final BooleanProperty TIP = BooleanProperty.create("tip");
    /** The lowest block, with the tuft it grows out of. */
    public static final BooleanProperty BASE = BooleanProperty.create("base");
    public static final IntegerProperty TURN = ColossalKelpBlock.TURN;
    public static final int MAX_HEIGHT = 9;
    private static final VoxelShape SHAPE = Block.column(12.0, 0.0, 16.0);

    public GiantSeagrassBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(TIP, true).setValue(BASE, false).setValue(TURN, 0));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(TIP, BASE, TURN);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (!isFreeWater(level, pos)) return null;
        BlockState below = level.getBlockState(pos.below());
        BlockState state = this.defaultBlockState().setValue(TURN, below.is(this) ? below.getValue(TURN) : level.getRandom().nextInt(4)).setValue(BASE, !below.is(this));
        return state.canSurvive(level, pos) ? state : null;
    }

    private static boolean isFreeWater(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(Blocks.WATER) && state.getFluidState().isSource();
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        BlockState ground = level.getBlockState(below);
        return ground.is(this) || ground.isFaceSturdy(level, below, Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighbourPos,
            BlockState neighbour, RandomSource random) {
        ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        if (direction == Direction.UP) state = state.setValue(TIP, !neighbour.is(this));
        if (direction == Direction.DOWN) state = state.setValue(BASE, !neighbour.is(this));
        if (direction == Direction.DOWN && !state.canSurvive(level, pos)) ticks.scheduleTick(pos, this, 1);
        return super.updateShape(state, level, ticks, pos, direction, neighbourPos, neighbour, random);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.canSurvive(level, pos)) level.destroyBlock(pos, true);
    }

    /** Seagrass that grew before {@link #BASE} existed gets its tuft with time. */
    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return !state.getValue(BASE);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.getBlockState(pos.below()).is(this)) level.setBlock(pos, state.setValue(BASE, true), Block.UPDATE_CLIENTS);
    }

    /** Where the next block of this plant would go, or null if it is fully grown or has no room. */
    private @Nullable BlockPos next(LevelReader level, BlockPos pos) {
        BlockPos.MutableBlockPos p = pos.mutable();
        while (level.getBlockState(p).is(this)) p.move(Direction.UP);
        BlockPos next = p.immutable();
        int tall = 0;
        while (level.getBlockState(p.move(Direction.DOWN)).is(this)) tall++;
        return tall < MAX_HEIGHT && isFreeWater(level, next) ? next : null;
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return this.next(level, pos) != null;
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        for (int i = Mth.nextInt(random, 1, 2); i > 0; i--) {
            BlockPos next = this.next(level, pos);
            if (next != null) level.setBlock(next, this.defaultBlockState().setValue(TURN, state.getValue(TURN)), Block.UPDATE_ALL);
        }
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return Fluids.WATER.getSource(false);
    }

    @Override
    public boolean canPlaceLiquid(@Nullable LivingEntity user, BlockGetter level, BlockPos pos, BlockState state, Fluid type) {
        return false;
    }

    @Override
    public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluid) {
        return false;
    }
}
