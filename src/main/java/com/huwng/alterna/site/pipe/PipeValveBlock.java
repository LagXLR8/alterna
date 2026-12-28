package com.huwng.alterna.site.pipe;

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
import com.huwng.alterna.site.Site;
import com.huwng.alterna.site.SiteSounds;
import com.huwng.alterna.site.Turns;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.redstone.Orientation;

/** A piece of pipe with a wheel that shuts it. Turned by hand, or by redstone. */
public class PipeValveBlock extends Piping implements EntityBlock {
    public static final MapCodec<PipeValveBlock> CODEC = simpleCodec(PipeValveBlock::new);
    /** Where the wheel is. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    /** Along which the pipe runs. Never the axis of the wheel. */
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN, POWERED = BlockStateProperties.POWERED;

    public PipeValveBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.UP).setValue(AXIS, Direction.Axis.Z).setValue(OPEN, false).setValue(POWERED, false).setValue(WATERLOGGED, false).setValue(HUNG, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, AXIS, OPEN, POWERED, WATERLOGGED, HUNG);
    }

    @Override
    protected boolean joins(BlockState state, Direction side) {
        return side.getAxis() == state.getValue(AXIS);
    }

    @Override
    protected boolean passes(BlockState state) {
        return state.getValue(OPEN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        // in line with the pipes that are there already, the wheel towards whoever puts it in
        Direction.Axis axis = context.getClickedFace().getAxis();
        for (Direction.Axis way : Direction.Axis.VALUES) {
            Direction one = Direction.fromAxisAndDirection(way, Direction.AxisDirection.POSITIVE);
            boolean here = level.getBlockState(pos.relative(one)).getBlock() instanceof Piping, there = level.getBlockState(pos.relative(one.getOpposite())).getBlock() instanceof Piping;
            if (here && there) axis = way;
        }
        Direction facing = Direction.UP;
        for (Direction look : context.getNearestLookingDirections()) {
            if (look.getAxis() == axis) continue;
            facing = look.getOpposite();
            break;
        }
        boolean powered = level.hasNeighborSignal(pos);
        return this.defaultBlockState().setValue(AXIS, axis).setValue(FACING, facing).setValue(POWERED, powered).setValue(OPEN, powered).setValue(WATERLOGGED, wet(level, pos)).setValue(HUNG, hangs(level, pos, axis, facing));
    }

    private static boolean hangs(LevelReader level, BlockPos pos, Direction.Axis axis, Direction wheel) {
        return axis.isHorizontal() && wheel != Direction.UP && ceiling(level, pos);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        return super.updateShape(state, level, ticks, pos, direction, neighbourPos, neighbour, random).setValue(HUNG, hangs(level, pos, state.getValue(AXIS), state.getValue(FACING)));
    }

    private void turn(ServerLevel level, BlockPos pos, BlockState state, boolean open) {
        level.setBlock(pos, state.setValue(OPEN, open), Block.UPDATE_ALL);
        level.playSound(null, pos, SiteSounds.VALVE.get(), SoundSource.BLOCKS, 0.8F, open ? 1.0F : 0.9F);
        // whichever way it went, both sides have to be looked at again
        refresh(level, pos);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) this.turn(server, pos, state, !state.getValue(OPEN));
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
        if (!(level instanceof ServerLevel server)) return;
        boolean powered = level.hasNeighborSignal(pos);
        if (powered == state.getValue(POWERED)) return;
        state = state.setValue(POWERED, powered);
        if (state.getValue(OPEN) == powered) level.setBlock(pos, state, Block.UPDATE_CLIENTS);
        else this.turn(server, pos, state, powered);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction top = state.getValue(FACING), front = Direction.fromAxisAndDirection(state.getValue(AXIS), Direction.AxisDirection.NEGATIVE);
        return Shapes.or(Turns.box(front, top, 3, 3, 0, 13, 13, 16), Turns.box(front, top, 2, 2, 4, 14, 15.5, 12));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PipeValveBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() && type == Site.PIPE_VALVE_ENTITY.get() ? (BlockEntityTicker<T>) (BlockEntityTicker<PipeValveBlockEntity>) PipeValveBlockEntity::tick : null;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        Direction.Axis axis = state.getValue(AXIS);
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING))).setValue(AXIS, axis.isVertical() ? axis : rotation.rotate(Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE)).getAxis());
    }
}
