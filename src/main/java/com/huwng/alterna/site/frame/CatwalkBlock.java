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
import com.huwng.alterna.site.block.WetBlock;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** A grating to walk on. It puts up a railing wherever one could fall off; sneak and use takes one away or puts it back. */
public class CatwalkBlock extends WetBlock implements ExtendingItem.Extending {
    public static final MapCodec<CatwalkBlock> CODEC = simpleCodec(CatwalkBlock::new);
    /** By the number of the direction, 2 to 5. */
    public static final BooleanProperty[] RAILS = {null, null, BlockStateProperties.NORTH, BlockStateProperties.SOUTH, BlockStateProperties.WEST, BlockStateProperties.EAST};
    private static final VoxelShape FLOOR = Block.box(0.0, 0.0, 0.0, 16.0, 2.0, 16.0);
    private static final VoxelShape[] SHAPES = new VoxelShape[16];

    static {
        for (int i = 0; i < 16; i++) {
            VoxelShape shape = FLOOR;
            if ((i & 1) != 0) shape = Shapes.or(shape, Block.box(0.0, 2.0, 0.0, 16.0, 16.0, 1.0));
            if ((i & 2) != 0) shape = Shapes.or(shape, Block.box(0.0, 2.0, 15.0, 16.0, 16.0, 16.0));
            if ((i & 4) != 0) shape = Shapes.or(shape, Block.box(0.0, 2.0, 0.0, 1.0, 16.0, 16.0));
            if ((i & 8) != 0) shape = Shapes.or(shape, Block.box(15.0, 2.0, 0.0, 16.0, 16.0, 16.0));
            SHAPES[i] = shape.optimize();
        }
    }

    public CatwalkBlock(Properties properties) {
        super(properties);
        BlockState state = this.stateDefinition.any().setValue(WATERLOGGED, false);
        for (Direction side : Direction.Plane.HORIZONTAL) state = state.setValue(RAILS[side.ordinal()], false);
        this.registerDefaultState(state);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.NORTH, BlockStateProperties.SOUTH, BlockStateProperties.WEST, BlockStateProperties.EAST, WATERLOGGED);
    }

    /** Whether one could fall off on that side. */
    private static boolean needsRail(LevelReader level, BlockPos pos, Direction side) {
        BlockPos beside = pos.relative(side), under = beside.below();
        BlockState there = level.getBlockState(beside), below = level.getBlockState(under);
        if (there.getBlock() instanceof CatwalkBlock || there.getBlock() instanceof ScaffoldBlock || there.getBlock() instanceof TrussLadderBlock
                || there.getBlock() instanceof com.huwng.alterna.site.door.BigDoorBlock || there.getBlock() instanceof net.minecraft.world.level.block.DoorBlock) return false;
        if (there.getBlock() instanceof CatwalkStairsBlock) return there.getValue(CatwalkStairsBlock.FACING) != side;
        if (below.getBlock() instanceof CatwalkStairsBlock) return below.getValue(CatwalkStairsBlock.FACING) != side.getOpposite();
        if (below.getBlock() instanceof ScaffoldBlock || below.getBlock() instanceof TrussLadderBlock) return false;
        return !there.isFaceSturdy(level, beside, side.getOpposite()) && !there.isFaceSturdy(level, beside, Direction.DOWN) && !below.isFaceSturdy(level, under, Direction.UP);
    }

    static void refresh(Level level, BlockPos pos, Direction side) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof CatwalkBlock) level.setBlock(pos, state.setValue(RAILS[side.ordinal()], needsRail(level, pos, side)), Block.UPDATE_ALL);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = this.defaultBlockState().setValue(WATERLOGGED, wet(context.getLevel(), context.getClickedPos()));
        for (Direction side : Direction.Plane.HORIZONTAL) state = state.setValue(RAILS[side.ordinal()], needsRail(context.getLevel(), context.getClickedPos(), side));
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        state = super.updateShape(state, level, ticks, pos, direction, neighbourPos, neighbour, random);
        return direction.getAxis().isHorizontal() ? state.setValue(RAILS[direction.ordinal()], needsRail(level, pos, direction)) : state;
    }

    @Override
    public @Nullable BlockPos next(BlockState state, BlockPos pos, BlockPlaceContext context) {
        // sideways if it was pointed at from the side, otherwise straight on
        Direction face = context.getClickedFace(), look = context.getHorizontalDirection();
        return pos.relative(face.getAxis().isHorizontal() && face.getAxis() != look.getAxis() ? face : look);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.isSecondaryUseActive()) return InteractionResult.PASS;
        Vec3 at = hit.getLocation().subtract(Vec3.atCenterOf(pos));
        BooleanProperty rail = RAILS[Direction.getApproximateNearest(at.x, 0.0, at.z).ordinal()];
        if (!level.isClientSide()) {
            level.setBlock(pos, state.cycle(rail), Block.UPDATE_CLIENTS);
            level.playSound(null, pos, state.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 0.8F, state.getValue(rail) ? 0.9F : 1.1F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int i = 0;
        for (int side = 2; side < 6; side++) if (state.getValue(RAILS[side])) i |= 1 << side - 2;
        return SHAPES[i];
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        BlockState turned = state;
        for (Direction side : Direction.Plane.HORIZONTAL) turned = turned.setValue(RAILS[rotation.rotate(side).ordinal()], state.getValue(RAILS[side.ordinal()]));
        return turned;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        BlockState turned = state;
        for (Direction side : Direction.Plane.HORIZONTAL) turned = turned.setValue(RAILS[mirror.mirror(side).ordinal()], state.getValue(RAILS[side.ordinal()]));
        return turned;
    }
}
