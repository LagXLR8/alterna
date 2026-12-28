package com.huwng.alterna.site.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * One board of a storage rack. Boards side by side become one, in rows, round corners or two deep; there is a
 * leg wherever the outline has a corner, and it goes down through every board below it.
 */
public class ShelfBlock extends Block implements SimpleWaterloggedBlock {
    public static final MapCodec<ShelfBlock> CODEC = simpleCodec(ShelfBlock::new);
    /** The ends across this axis are braced, the other two sides stay open. */
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    /** The corners with a leg: north west, north east, south west, south east. */
    public static final BooleanProperty[] LEGS = {BooleanProperty.create("leg_nw"), BooleanProperty.create("leg_ne"), BooleanProperty.create("leg_sw"), BooleanProperty.create("leg_se")};
    /** Whether the rack goes on above, and whether there is anything below for the legs to stand on. */
    public static final BooleanProperty ABOVE = BooleanProperty.create("above"), STANDS = BooleanProperty.create("stands");
    /** The braced ends: towards the west or north, towards the east or south. */
    public static final BooleanProperty BEFORE = BooleanProperty.create("brace_before"), AFTER = BooleanProperty.create("brace_after");
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    private static final VoxelShape BOARD = Block.box(0.0, 2.0, 0.0, 16.0, 4.0, 16.0);
    private static final VoxelShape[] SHAPES = new VoxelShape[64];

    static {
        for (int i = 0; i < 64; i++) {
            VoxelShape shape = BOARD;
            double bottom = (i & 32) != 0 ? 0.0 : 2.0, top = (i & 16) != 0 ? 16.0 : 8.0;
            for (int leg = 0; leg < 4; leg++) {
                if ((i >> leg & 1) == 0) continue;
                double x = (leg & 1) * 14.0, z = (leg >> 1) * 14.0;
                shape = Shapes.or(shape, Block.box(x, bottom, z, x + 2.0, top, z + 2.0));
            }
            SHAPES[i] = shape.optimize();
        }
    }

    public ShelfBlock(Properties properties) {
        super(properties);
        BlockState state = this.stateDefinition.any().setValue(AXIS, Direction.Axis.X).setValue(BEFORE, false).setValue(AFTER, false).setValue(ABOVE, false).setValue(STANDS, true).setValue(WATERLOGGED, false);
        for (BooleanProperty leg : LEGS) state = state.setValue(leg, true);
        this.registerDefaultState(state);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, BEFORE, AFTER, ABOVE, STANDS, WATERLOGGED).add(LEGS);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        LevelReader level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction.Axis axis = context.getHorizontalDirection().getClockWise().getAxis();
        // goes along with the rack it is put against, or onto
        for (Direction side : new Direction[] {Direction.DOWN, Direction.UP}) {
            BlockState there = level.getBlockState(pos.relative(side));
            if (there.is(this)) axis = there.getValue(AXIS);
        }
        BlockState against = level.getBlockState(pos.relative(context.getClickedFace().getOpposite()));
        if (against.is(this) && context.getClickedFace().getAxis() == against.getValue(AXIS)) axis = against.getValue(AXIS);
        return this.joined(this.defaultBlockState().setValue(AXIS, axis).setValue(WATERLOGGED, level.getFluidState(pos).is(Fluids.WATER)), level, pos);
    }

    private boolean goesOn(LevelReader level, BlockPos pos) {
        return level.getBlockState(pos).is(this);
    }

    private BlockState joined(BlockState state, LevelReader level, BlockPos pos) {
        BlockState above = level.getBlockState(pos.above()), below = level.getBlockState(pos.below());
        for (int leg = 0; leg < 4; leg++) {
            Direction x = (leg & 1) == 0 ? Direction.WEST : Direction.EAST, z = (leg >> 1) == 0 ? Direction.NORTH : Direction.SOUTH;
            boolean alongX = this.goesOn(level, pos.relative(x)), alongZ = this.goesOn(level, pos.relative(z));
            // an outer corner, or an inner one
            boolean corner = alongX == alongZ && !(alongX && this.goesOn(level, pos.relative(x).relative(z)));
            state = state.setValue(LEGS[leg], corner || above.is(this) && above.getValue(LEGS[leg]));
        }
        Direction.Axis axis = state.getValue(AXIS);
        for (int end = 0; end < 2; end++) {
            BlockPos beyond = pos.relative(axis, end == 0 ? -1 : 1);
            boolean both = axis == Direction.Axis.X ? state.getValue(LEGS[end]) && state.getValue(LEGS[end + 2]) : state.getValue(LEGS[end * 2]) && state.getValue(LEGS[end * 2 + 1]);
            state = state.setValue(end == 0 ? BEFORE : AFTER, both && above.is(this) && !this.goesOn(level, beyond));
        }
        return state.setValue(ABOVE, above.is(this)).setValue(STANDS, !below.getCollisionShape(level, pos.below()).isEmpty());
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        if (state.getValue(WATERLOGGED)) ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return this.joined(state, level, pos);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!oldState.is(this)) this.corners(level, pos);
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        this.corners(level, pos);
    }

    /** Those across a corner are not told by the game. */
    private void corners(Level level, BlockPos pos) {
        if (level.isClientSide()) return;
        for (int i = 0; i < 4; i++) {
            BlockPos across = pos.offset((i & 1) * 2 - 1, 0, (i >> 1) * 2 - 1);
            BlockState there = level.getBlockState(across);
            if (there.is(this)) level.setBlock(across, this.joined(there, level, across), Block.UPDATE_ALL);
        }
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int i = (state.getValue(ABOVE) ? 16 : 0) | (state.getValue(STANDS) ? 32 : 0);
        for (int leg = 0; leg < 4; leg++) if (state.getValue(LEGS[leg])) i |= 1 << leg;
        return SHAPES[i];
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rotation) {
        BlockState turned = state;
        for (int quarter = 0; quarter < rotation.ordinal(); quarter++) {
            BlockState before = turned;
            turned = turned.setValue(LEGS[1], before.getValue(LEGS[0])).setValue(LEGS[3], before.getValue(LEGS[1])).setValue(LEGS[2], before.getValue(LEGS[3])).setValue(LEGS[0], before.getValue(LEGS[2]));
            // west goes to north and east to south; north goes to east, the other end
            boolean x = before.getValue(AXIS) == Direction.Axis.X;
            turned = turned.setValue(AXIS, x ? Direction.Axis.Z : Direction.Axis.X).setValue(BEFORE, before.getValue(x ? BEFORE : AFTER)).setValue(AFTER, before.getValue(x ? AFTER : BEFORE));
        }
        return turned;
    }
}
