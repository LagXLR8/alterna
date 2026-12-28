package com.huwng.alterna.site.block;

import com.huwng.alterna.site.SiteSounds;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** A flat strip light, on a ceiling, a wall or the floor; strips in a row make one long light. */
public class TubeLightBlock extends BaseEntityBlock implements SimpleWaterloggedBlock {
    public static final MapCodec<TubeLightBlock> CODEC = simpleCodec(TubeLightBlock::new);
    /** Away from what it hangs on. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    /** Along which it runs. Never the axis it faces along. */
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;
    public static final BooleanProperty LIT = BlockStateProperties.LIT, POWERED = BlockStateProperties.POWERED, WATERLOGGED = BlockStateProperties.WATERLOGGED;

    public TubeLightBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.DOWN).setValue(AXIS, Direction.Axis.X).setValue(LIT, true).setValue(POWERED, false).setValue(WATERLOGGED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, AXIS, LIT, POWERED, WATERLOGGED);
    }

    /** Only there so that the glow round it can be drawn. */
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TubeLightBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getClickedFace();
        BlockPos pos = context.getClickedPos();
        LevelReader level = context.getLevel();
        BlockState against = level.getBlockState(pos.relative(facing.getOpposite()));
        // on the end or the side of another one: goes on beside it
        if (against.is(this) && against.getValue(FACING).getAxis() != facing.getAxis()) facing = against.getValue(FACING);
        Direction.Axis axis = facing.getAxis().isVertical() ? context.getHorizontalDirection().getAxis() : facing.getClockWise().getAxis();
        Direction.Axis beside = this.besideIt(level, pos, facing);
        if (beside != null) axis = beside;
        // sneaking turns it across
        if (context.isSecondaryUseActive()) for (Direction.Axis other : Direction.Axis.VALUES) {
            if (other == axis || other == facing.getAxis()) continue;
            axis = other;
            break;
        }
        boolean powered = context.getLevel().hasNeighborSignal(pos);
        return this.defaultBlockState().setValue(FACING, facing).setValue(AXIS, axis).setValue(POWERED, powered).setValue(WATERLOGGED, level.getFluidState(pos).is(Fluids.WATER));
    }

    /** The way the strips round about run: one that points at this place counts most, then one alongside. */
    private Direction.@Nullable Axis besideIt(LevelReader level, BlockPos pos, Direction facing) {
        Direction.Axis alongside = null;
        for (Direction side : Direction.values()) {
            if (side.getAxis() == facing.getAxis()) continue;
            BlockState there = level.getBlockState(pos.relative(side));
            if (!there.is(this) || there.getValue(FACING) != facing) continue;
            if (there.getValue(AXIS) == side.getAxis()) return side.getAxis();
            alongside = there.getValue(AXIS);
        }
        return alongside;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        // with something in hand it is for building, not for the switch
        return stack.isEmpty() ? InteractionResult.TRY_WITH_EMPTY_HAND : InteractionResult.PASS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            boolean lit = !state.getValue(LIT);
            // the whole row hangs on one switch
            for (int way = -1; way <= 1; way += 2) {
                for (int i = way; Math.abs(i) <= 32; i += way) {
                    BlockPos next = pos.relative(state.getValue(AXIS), i);
                    BlockState there = level.getBlockState(next);
                    if (!there.is(this) || there.getValue(AXIS) != state.getValue(AXIS) || there.getValue(FACING) != state.getValue(FACING)) break;
                    level.setBlock(next, there.setValue(LIT, lit), Block.UPDATE_ALL);
                }
            }
            level.setBlock(pos, state.setValue(LIT, lit), Block.UPDATE_ALL);
            level.playSound(null, pos, SiteSounds.LIGHT_SWITCH.get(), SoundSource.BLOCKS, 0.5F, lit ? 1.05F : 0.9F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
        if (level.isClientSide()) return;
        boolean powered = level.hasNeighborSignal(pos);
        if (powered == state.getValue(POWERED)) return;
        level.setBlock(pos, state.setValue(POWERED, powered).setValue(LIT, powered), Block.UPDATE_ALL);
        level.playSound(null, pos, SiteSounds.LIGHT_SWITCH.get(), SoundSource.BLOCKS, 0.4F, powered ? 1.05F : 0.9F);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        if (state.getValue(WATERLOGGED)) ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return super.updateShape(state, level, ticks, pos, direction, neighbourPos, neighbour, random);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction facing = state.getValue(FACING);
        double[] from = new double[3], to = new double[3];
        for (Direction.Axis axis : Direction.Axis.VALUES) {
            int i = axis.ordinal();
            boolean out = axis == facing.getAxis(), positive = facing.getAxisDirection() == Direction.AxisDirection.POSITIVE;
            from[i] = out ? positive ? 0.0 : 14.0 : axis == state.getValue(AXIS) ? 0.0 : 5.0;
            to[i] = out ? positive ? 2.0 : 16.0 : axis == state.getValue(AXIS) ? 16.0 : 11.0;
        }
        return Block.box(from[0], from[1], from[2], to[0], to[1], to[2]);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }
}
