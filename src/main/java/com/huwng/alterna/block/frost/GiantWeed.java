package com.huwng.alterna.block.frost;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** A water plant many blocks tall that sways as one: the wave in its textures is two blocks long, so ODD tells which half of it is drawn here. */
public class GiantWeed extends Block implements LiquidBlockContainer, BonemealableBlock {
    /** 0 at the foot, 1 between, 2 the tip. */
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 2);
    public static final BooleanProperty ODD = BooleanProperty.create("odd");
    /** Away from what its foot holds on to: up on the ground, sideways on a wall. The same all the way up. */
    public static final EnumProperty<Direction> FACING = EnumProperty.create("facing", Direction.class, d -> d != Direction.DOWN);
    private static final VoxelShape SHAPE = Block.column(12, 0, 16);

    private final int tallest;
    private final boolean onWalls;

    public GiantWeed(int tallest, boolean onWalls, BlockBehaviour.Properties properties) {
        super(properties);
        this.tallest = tallest;
        this.onWalls = onWalls;
        registerDefaultState(stateDefinition.any().setValue(PART, 2).setValue(ODD, false).setValue(FACING, Direction.UP));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return simpleCodec(p -> new GiantWeed(this.tallest, this.onWalls, p));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART, ODD, FACING);
    }

    /** Puts one there while the world is being made, as tall as asked for or as the water allows. */
    public void plant(LevelAccessor level, BlockPos foot, Direction facing, int tall) {
        int n = 0;
        while (n < tall && level.getBlockState(foot.above(n)).is(Blocks.WATER)) n++;
        if (n < tall) n -= 2;
        if (n < 2) return;
        for (int i = 0; i < n; i++) level.setBlock(foot.above(i), state(foot.above(i), i == 0 ? 0 : i == n - 1 ? 2 : 1, facing), 2);
    }

    private BlockState state(BlockPos pos, int part, Direction facing) {
        return defaultBlockState().setValue(PART, part).setValue(ODD, (pos.getY() & 1) != 0).setValue(FACING, facing);
    }

    private static boolean free(BlockGetter level, BlockPos pos) {
        return level.getBlockState(pos).is(Blocks.WATER) && level.getFluidState(pos).isSource();
    }

    private static boolean held(LevelReader level, BlockPos pos, Direction facing) {
        BlockPos on = pos.relative(facing.getOpposite());
        return level.getBlockState(on).isFaceSturdy(level, on, facing);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (!free(level, pos)) return null;
        BlockState below = level.getBlockState(pos.below());
        if (below.is(this)) return state(pos, 2, below.getValue(FACING));
        Direction side = context.getClickedFace();
        if (this.onWalls && side.getAxis().isHorizontal() && held(level, pos, side)) return state(pos, 2, side);
        return held(level, pos, Direction.UP) ? state(pos, 2, Direction.UP) : null;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).is(this) || held(level, pos, state.getValue(FACING));
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos beside, BlockState other, RandomSource random) {
        ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        if (!canSurvive(state, level, pos)) ticks.scheduleTick(pos, this, 1);
        if (side.getAxis().isHorizontal()) return state;
        return state.setValue(PART, !level.getBlockState(pos.above()).is(this) ? 2 : level.getBlockState(pos.below()).is(this) ? 1 : 0);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!canSurvive(state, level, pos)) level.destroyBlock(pos, true);
    }

    /** Where it would go on growing, or null. */
    private @Nullable BlockPos next(LevelReader level, BlockPos pos) {
        BlockPos.MutableBlockPos p = pos.mutable();
        while (level.getBlockState(p).is(this)) p.move(Direction.UP);
        BlockPos next = p.immutable();
        int tall = 0;
        while (level.getBlockState(p.move(Direction.DOWN)).is(this)) tall++;
        return tall < this.tallest && free(level, next) ? next : null;
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return next(level, pos) != null;
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        for (int i = 1 + random.nextInt(3); i > 0; i--) {
            BlockPos next = next(level, pos);
            if (next != null) level.setBlock(next, state(next, 2, state.getValue(FACING)), 3);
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
