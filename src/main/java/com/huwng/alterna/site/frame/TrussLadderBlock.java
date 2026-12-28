package com.huwng.alterna.site.frame;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import com.huwng.alterna.site.Turns;
import com.huwng.alterna.site.block.WetBlock;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.Rotation;

/** A length of truss with rungs. Upright it is a ladder, laid flat something to walk on. Needs nothing to hold on to. */
public class TrussLadderBlock extends WetBlock implements ExtendingItem.Extending {
    public static final MapCodec<TrussLadderBlock> CODEC = simpleCodec(TrussLadderBlock::new);
    /** Away from what it lies against. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    /** Along which it runs. Never the axis it faces along. */
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;

    public TrussLadderBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(AXIS, Direction.Axis.Y).setValue(WATERLOGGED, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, AXIS, WATERLOGGED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        LevelReader level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction face = context.getClickedFace();
        BlockState state = this.defaultBlockState().setValue(WATERLOGGED, wet(level, pos));
        BlockState against = level.getBlockState(pos.relative(face.getOpposite()));
        // on the end of another one: the same way on
        if (against.is(this) && against.getValue(AXIS) == face.getAxis()) return state.setValue(FACING, against.getValue(FACING)).setValue(AXIS, against.getValue(AXIS));
        if (face.getAxis().isVertical()) {
            // stands up from the floor when sneaking, lies on it otherwise
            if (context.isSecondaryUseActive()) return state.setValue(FACING, context.getHorizontalDirection().getOpposite()).setValue(AXIS, Direction.Axis.Y);
            return state.setValue(FACING, face).setValue(AXIS, context.getHorizontalDirection().getAxis());
        }
        // straight out from the wall when sneaking, up along it otherwise
        if (context.isSecondaryUseActive()) return state.setValue(FACING, Direction.DOWN).setValue(AXIS, face.getAxis());
        return state.setValue(FACING, face).setValue(AXIS, Direction.Axis.Y);
    }

    @Override
    public BlockPos next(BlockState state, BlockPos pos, BlockPlaceContext context) {
        Direction.Axis axis = state.getValue(AXIS);
        if (axis == Direction.Axis.Y) {
            Player player = context.getPlayer();
            return player != null && player.getXRot() > 0.0F && context.getLevel().getBlockState(pos.below()).canBeReplaced() ? pos.below() : pos.above();
        }
        Direction look = context.getHorizontalDirection();
        if (look.getAxis() != axis) look = Direction.fromAxisAndDirection(axis, context.getClickLocation().subtract(Vec3.atCenterOf(pos)).get(axis) >= 0.0 ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE);
        return pos.relative(look);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Turns.box(state.getValue(FACING), Direction.fromAxisAndDirection(state.getValue(AXIS), Direction.AxisDirection.POSITIVE), 1.0, 0.0, 13.0, 15.0, 16.0, 16.0);
    }

    @Override
    public boolean isLadder(BlockState state, LevelReader level, BlockPos pos, LivingEntity entity) {
        return state.getValue(AXIS) == Direction.Axis.Y;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        Direction.Axis axis = state.getValue(AXIS);
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING))).setValue(AXIS, axis.isVertical() ? axis : rotation.rotate(Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE)).getAxis());
    }
}
