package com.huwng.alterna.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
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
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Kelp many times the size. It grows in pieces three blocks tall; the middle block of a piece draws the
 * whole of it, the two others only take up the room. HEAD marks the topmost piece. The lowest piece is
 * turned at random and all others follow it; the further up a piece is, the wider it spreads (SIZE).
 * Some pieces carry glowing bulbs, which stay on the plant until it is cut.
 */
public class ColossalKelpBlock extends Block implements LiquidBlockContainer, BonemealableBlock {
    public static final MapCodec<ColossalKelpBlock> CODEC = simpleCodec(ColossalKelpBlock::new);
    public static final IntegerProperty SEGMENT = IntegerProperty.create("segment", 0, 2);
    public static final BooleanProperty HEAD = BooleanProperty.create("head");
    /** Eighths of a quarter circle would look alike, so four steps of 22.5 degrees are all there is. */
    public static final IntegerProperty TURN = IntegerProperty.create("turn", 0, 3);
    public static final IntegerProperty SIZE = IntegerProperty.create("size", 0, 3);
    public static final BooleanProperty FRUIT = BooleanProperty.create("fruit");
    /** Blocks in one piece. */
    public static final int PIECE = 3;
    private static final int MIN_PIECES = 13, MAX_PIECES = 33;
    private static final VoxelShape SHAPE = Block.column(12.0, 0.0, 16.0);

    public ColossalKelpBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(SEGMENT, 0).setValue(HEAD, true).setValue(TURN, 0).setValue(SIZE, 0).setValue(FRUIT, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SEGMENT, HEAD, TURN, SIZE, FRUIT);
    }

    /** How wide piece number {@code piece} (0 is the lowest) of a plant of {@code pieces} spreads. */
    public static int sizeOf(int piece, int pieces) {
        return Mth.clamp((int) (5.0 * piece / Math.max(pieces - 1, 1)), 0, pieces < 5 ? 2 : 3);
    }

    /** Whether the piece whose middle block is here can carry bulbs. */
    public static boolean bears(BlockPos middle, int size) {
        return size > 0 && (Mth.getSeed(middle.getX(), middle.getY() * 7 + 3, middle.getZ()) >>> 24 & 0xFF) < 50 + size * 20;
    }

    /** One block of a grown plant, for the world generator. */
    public BlockState grown(BlockPos root, int up, int pieces) {
        int piece = up / PIECE, segment = up % PIECE, size = sizeOf(piece, pieces);
        boolean head = piece == pieces - 1;
        return this.defaultBlockState().setValue(SEGMENT, segment).setValue(HEAD, head).setValue(SIZE, size)
                .setValue(TURN, (int) (Mth.getSeed(root.getX(), 11, root.getZ()) >>> 22 & 3))
                .setValue(FRUIT, segment == 1 && !head && bears(root.above(piece * PIECE + 1), size));
    }

    /** How many pieces a plant rooted here ends up with: 39 to 99 blocks, tall ones next to each other. */
    public static int fullHeight(int x, int z) {
        double lush = 0.5 + 0.28 * Math.sin(x * 0.071 + 1.7 * Math.sin(z * 0.043)) + 0.22 * Math.sin(z * 0.089 + 1.3 * Math.sin(x * 0.037));
        double own = (Mth.getSeed(x, 0, z) >>> 20 & 0xFF) / 255.0;
        return MIN_PIECES + (int) Math.round((MAX_PIECES - MIN_PIECES) * Mth.clamp(lush * 0.65 + own * 0.35, 0.0, 1.0));
    }

    private static boolean isFreeWater(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(Blocks.WATER) && state.getFluidState().isSource();
    }

    private static boolean hasRoom(BlockGetter level, BlockPos bottom) {
        for (int i = 0; i < PIECE; i++) if (!isFreeWater(level, bottom.above(i))) return false;
        return true;
    }

    // ------------------------------------------------------------------ placing and breaking

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState below = level.getBlockState(pos.below());
        BlockState state = below.is(this) ? this.above(level, pos.below()) : this.defaultBlockState().setValue(TURN, level.getRandom().nextInt(4));
        return hasRoom(context.getLevel(), context.getClickedPos()) && state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        for (int i = 1; i < PIECE; i++) level.setBlock(pos.above(i), state.setValue(SEGMENT, i), Block.UPDATE_ALL);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        BlockState ground = level.getBlockState(below);
        int segment = state.getValue(SEGMENT);
        if (ground.is(this)) return ground.getValue(SEGMENT) == (segment + PIECE - 1) % PIECE;
        return segment == 0 && ground.isFaceSturdy(level, below, Direction.UP);
    }

    /** A piece that lost a block falls apart. */
    private boolean isWhole(BlockState state, LevelReader level, BlockPos pos) {
        if (!state.canSurvive(level, pos)) return false;
        int segment = state.getValue(SEGMENT);
        if (segment == PIECE - 1) return true;
        BlockState above = level.getBlockState(pos.above());
        return above.is(this) && above.getValue(SEGMENT) == segment + 1;
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighbourPos,
            BlockState neighbour, RandomSource random) {
        ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        if (direction == Direction.UP) {
            if (state.getValue(SEGMENT) == PIECE - 1) state = state.setValue(HEAD, !neighbour.is(this));
            else if (neighbour.is(this)) state = state.setValue(HEAD, neighbour.getValue(HEAD));
        }
        if (direction.getAxis() == Direction.Axis.Y && !this.isWhole(state, level, pos)) ticks.scheduleTick(pos, this, 1);
        return super.updateShape(state, level, ticks, pos, direction, neighbourPos, neighbour, random);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!this.isWhole(state, level, pos)) level.destroyBlock(pos, true);
    }

    // ------------------------------------------------------------------ growing

    /** The lowest block of a new piece on top of a plant. */
    private BlockState above(LevelReader level, BlockPos top) {
        int blocks = 1;
        while (blocks <= (MAX_PIECES + 1) * PIECE && level.getBlockState(top.below(blocks)).is(this)) blocks++;
        int piece = blocks / PIECE;
        return this.defaultBlockState().setValue(TURN, level.getBlockState(top).getValue(TURN))
                .setValue(SIZE, sizeOf(piece, Math.max(piece + 1, fullHeight(top.getX(), top.getZ()))));
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(HEAD) ? state.getValue(SEGMENT) == PIECE - 1 : state.getValue(SEGMENT) == 1 && state.getValue(SIZE) > 0 && !state.getValue(FRUIT);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(HEAD)) {
            if (random.nextInt(8) == 0 && bears(pos, state.getValue(SIZE))) level.setBlock(pos, state.setValue(FRUIT, true), Block.UPDATE_CLIENTS);
            return;
        }
        if (random.nextFloat() >= 0.14F || !hasRoom(level, pos.above())) return;
        int blocks = 1;
        while (blocks <= MAX_PIECES * PIECE && level.getBlockState(pos.below(blocks)).is(this)) blocks++;
        if (blocks / PIECE < fullHeight(pos.getX(), pos.getZ())) this.grow(level, pos);
    }

    private void grow(ServerLevel level, BlockPos top) {
        BlockState next = this.above(level, top);
        for (int i = 0; i < PIECE; i++) level.setBlock(top.above(i + 1), next.setValue(SEGMENT, i), Block.UPDATE_CLIENTS);
        for (int i = 0; i < PIECE; i++) {
            BlockState old = level.getBlockState(top.below(i));
            if (old.is(this)) level.setBlock(top.below(i), old.setValue(HEAD, false), Block.UPDATE_CLIENTS);
        }
    }

    private @Nullable BlockPos top(LevelReader level, BlockPos pos) {
        BlockPos.MutableBlockPos p = pos.mutable();
        while (level.getBlockState(p).is(this)) p.move(Direction.UP);
        BlockPos top = p.move(Direction.DOWN).immutable();
        BlockState state = level.getBlockState(top);
        return state.is(this) && state.getValue(SEGMENT) == PIECE - 1 && hasRoom(level, top.above()) ? top : null;
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return this.top(level, pos) != null;
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        BlockPos top = this.top(level, pos);
        if (top != null) this.grow(level, top);
    }

    // ------------------------------------------------------------------ always under water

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
