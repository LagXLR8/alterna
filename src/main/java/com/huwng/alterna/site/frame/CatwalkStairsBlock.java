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
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;

/** Two treads of grating that lead from one catwalk to the next one up. */
public class CatwalkStairsBlock extends WetBlock implements ExtendingItem.Extending {
    public static final MapCodec<CatwalkStairsBlock> CODEC = simpleCodec(CatwalkStairsBlock::new);
    /** The way up. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** The hand rails, as seen by someone who goes up. */
    public static final BooleanProperty LEFT = BooleanProperty.create("left"), RIGHT = BooleanProperty.create("right");
    private static final java.util.Map<BlockState, VoxelShape> SHAPES = new java.util.concurrent.ConcurrentHashMap<>();

    public CatwalkStairsBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LEFT, true).setValue(RIGHT, true).setValue(WATERLOGGED, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LEFT, RIGHT, WATERLOGGED);
    }

    private static boolean needsRail(LevelReader level, BlockPos pos, Direction facing, Direction side) {
        BlockPos beside = pos.relative(side);
        BlockState there = level.getBlockState(beside);
        if (there.getBlock() instanceof CatwalkStairsBlock) return there.getValue(FACING) != facing;
        return !there.isFaceSturdy(level, beside, side.getOpposite());
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        LevelReader level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction facing = context.getHorizontalDirection();
        // goes on the way the flight it is put on does
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockState below = level.getBlockState(pos.relative(side.getOpposite()).below());
            if (below.is(this) && below.getValue(FACING) == side) facing = side;
        }
        return this.defaultBlockState().setValue(FACING, facing).setValue(LEFT, needsRail(level, pos, facing, facing.getCounterClockWise())).setValue(RIGHT, needsRail(level, pos, facing, facing.getClockWise()))
                .setValue(WATERLOGGED, wet(level, pos));
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        state = super.updateShape(state, level, ticks, pos, direction, neighbourPos, neighbour, random);
        Direction facing = state.getValue(FACING);
        if (direction == facing.getCounterClockWise()) return state.setValue(LEFT, needsRail(level, pos, facing, direction));
        if (direction == facing.getClockWise()) return state.setValue(RIGHT, needsRail(level, pos, facing, direction));
        return state;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!level.isClientSide() && !oldState.is(this)) CatwalkBlock.refresh(level, pos.relative(state.getValue(FACING)).above(), state.getValue(FACING).getOpposite());
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        CatwalkBlock.refresh(level, pos.relative(state.getValue(FACING)).above(), state.getValue(FACING).getOpposite());
    }

    @Override
    public BlockPos next(BlockState state, BlockPos pos, BlockPlaceContext context) {
        // beside it for a wider flight, otherwise on at the top
        Direction face = context.getClickedFace(), facing = state.getValue(FACING);
        if (face.getAxis() == facing.getClockWise().getAxis()) return pos.relative(face);
        return pos.relative(facing).above();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.isSecondaryUseActive()) return InteractionResult.PASS;
        boolean right = hit.getLocation().subtract(Vec3.atCenterOf(pos)).dot(state.getValue(FACING).getClockWise().getUnitVec3()) > 0.0;
        BooleanProperty rail = right ? RIGHT : LEFT;
        if (!level.isClientSide()) {
            level.setBlock(pos, state.cycle(rail), Block.UPDATE_CLIENTS);
            level.playSound(null, pos, state.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 0.8F, state.getValue(rail) ? 0.9F : 1.1F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        // easier to hit for whoever builds with it
        if (ExtendingItem.building(context)) return Shapes.block();
        return shape(state);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape(state);
    }

    private static VoxelShape shape(BlockState state) {
        return SHAPES.computeIfAbsent(state, s -> {
            Direction f = s.getValue(FACING);
            VoxelShape shape = Shapes.or(Turns.box(f, Direction.UP, 0, 7, 8, 16, 9, 16), Turns.box(f, Direction.UP, 0, 15, 0, 16, 17, 8));
            if (s.getValue(LEFT)) shape = Shapes.or(shape, Turns.box(f, Direction.UP, 0, 9, 8, 1, 21, 16), Turns.box(f, Direction.UP, 0, 17, 0, 1, 29, 8));
            if (s.getValue(RIGHT)) shape = Shapes.or(shape, Turns.box(f, Direction.UP, 15, 9, 8, 16, 21, 16), Turns.box(f, Direction.UP, 15, 17, 0, 16, 29, 8));
            return shape.optimize();
        });
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        Direction facing = state.getValue(FACING);
        return state.setValue(FACING, mirror.mirror(facing)).setValue(LEFT, state.getValue(RIGHT)).setValue(RIGHT, state.getValue(LEFT));
    }
}
