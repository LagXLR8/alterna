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
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;

public class PipeBlock extends Piping {
    public static final MapCodec<PipeBlock> CODEC = simpleCodec(PipeBlock::new);
    /** By the number of the direction. */
    public static final BooleanProperty[] ARMS = {BlockStateProperties.DOWN, BlockStateProperties.UP, BlockStateProperties.NORTH, BlockStateProperties.SOUTH, BlockStateProperties.WEST, BlockStateProperties.EAST};
    private static final VoxelShape[] SHAPES = new VoxelShape[64];

    static {
        for (int i = 0; i < 64; i++) {
            VoxelShape shape = Block.box(3.0, 3.0, 3.0, 13.0, 13.0, 13.0);
            for (Direction side : Direction.values()) if ((i >> side.ordinal() & 1) != 0) shape = Shapes.or(shape, com.huwng.alterna.site.Turns.box(side, side.getAxis().isVertical() ? Direction.NORTH : Direction.UP, 3.0, 3.0, 0.0, 13.0, 13.0, 3.0));
            SHAPES[i] = shape.optimize();
        }
    }

    public PipeBlock(Properties properties) {
        super(properties);
        BlockState state = this.stateDefinition.any().setValue(WATERLOGGED, false).setValue(HUNG, false);
        for (BooleanProperty arm : ARMS) state = state.setValue(arm, false);
        this.registerDefaultState(state);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ARMS).add(WATERLOGGED, HUNG);
    }

    @Override
    protected boolean joins(BlockState state, Direction side) {
        return true;
    }

    private BlockState joinedUp(BlockState state, BlockGetter level, BlockPos pos) {
        for (Direction side : Direction.values()) state = state.setValue(ARMS[side.ordinal()], joined(level, pos, side));
        return state;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.joinedUp(this.defaultBlockState(), context.getLevel(), context.getClickedPos()).setValue(WATERLOGGED, wet(context.getLevel(), context.getClickedPos())).setValue(HUNG, ceiling(context.getLevel(), context.getClickedPos()));
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        return super.updateShape(state, level, ticks, pos, direction, neighbourPos, neighbour, random).setValue(ARMS[direction.ordinal()], joined(level, pos, direction)).setValue(HUNG, ceiling(level, pos));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int arms = 0;
        for (int i = 0; i < 6; i++) if (state.getValue(ARMS[i])) arms |= 1 << i;
        // the open end
        if (Integer.bitCount(arms) == 1) arms |= 1 << Direction.values()[Integer.numberOfTrailingZeros(arms)].getOpposite().ordinal();
        if (arms == 0) arms = 1 << Direction.NORTH.ordinal() | 1 << Direction.SOUTH.ordinal();
        return SHAPES[arms];
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        BlockState turned = state;
        for (Direction side : Direction.Plane.HORIZONTAL) turned = turned.setValue(ARMS[rotation.rotate(side).ordinal()], state.getValue(ARMS[side.ordinal()]));
        return turned;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        BlockState turned = state;
        for (Direction side : Direction.Plane.HORIZONTAL) turned = turned.setValue(ARMS[mirror.mirror(side).ordinal()], state.getValue(ARMS[side.ordinal()]));
        return turned;
    }
}
