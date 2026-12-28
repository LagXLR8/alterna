package com.huwng.alterna.block;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.sound.ModSounds;
import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A snail that is a block and no animal, so hundreds of them cost nothing: nothing ticks, it only moves for those who see it. It sits on any face, pulls into its shell when
 * touched, and wild ones crawl a block further now and then, round corners too. One that was set down by hand stays.
 */
public class SnailBlock extends Block implements EntityBlock {
    public static final MapCodec<SnailBlock> CODEC = simpleCodec(SnailBlock::new);
    /** What wild snails sit on and crawl over. */
    public static final TagKey<Block> LIVES_ON = TagKey.create(Registries.BLOCK, Alterna.id("snail_lives_on"));
    public static final EnumProperty<Color> COLOR = EnumProperty.create("color", Color.class);
    /** The side its foot sticks to. */
    public static final EnumProperty<Direction> ON = EnumProperty.create("on", Direction.class);
    /** Which way it looks: a place in {@link #headings}. */
    public static final IntegerProperty TURN = IntegerProperty.create("turn", 0, 3);
    public static final BooleanProperty HIDDEN = BooleanProperty.create("hidden"), KEPT = BooleanProperty.create("kept");

    private static final Direction[][] HEADINGS = new Direction[6][];
    private static final VoxelShape[] SHAPES = new VoxelShape[6 * 4];

    static {
        for (Direction on : Direction.values()) {
            List<Direction> all = new ArrayList<>();
            for (Direction d : Direction.values()) if (d.getAxis() != on.getAxis()) all.add(d);
            HEADINGS[on.ordinal()] = all.toArray(new Direction[0]);
            for (int t = 0; t < 4; t++) SHAPES[on.ordinal() * 4 + t] = shape(on, all.get(t));
        }
    }

    public enum Color implements StringRepresentable {
        BROWN, ICE, TEAL, OCHRE, GRAY, BLUSH, MAUVE, COPPER;

        @Override
        public String getSerializedName() {
            return this.name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public SnailBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(COLOR, Color.BROWN).setValue(ON, Direction.DOWN).setValue(TURN, 0).setValue(HIDDEN, false).setValue(KEPT, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(COLOR, ON, TURN, HIDDEN, KEPT);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new com.huwng.alterna.block.entity.SnailBlockEntity(pos, state);
    }

    /** Drawn by the client, moving. */
    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    private static double[] span(Direction low, Direction ahead, Direction.Axis axis) {
        if (axis == low.getAxis()) return low.getAxisDirection() == Direction.AxisDirection.NEGATIVE ? new double[]{0.0, 9.0} : new double[]{7.0, 16.0};
        return axis == ahead.getAxis() ? new double[]{1.5, 14.5} : new double[]{5.0, 11.0};
    }

    private static VoxelShape shape(Direction on, Direction heading) {
        double[] x = span(on, heading, Direction.Axis.X), y = span(on, heading, Direction.Axis.Y), z = span(on, heading, Direction.Axis.Z);
        return Shapes.box(x[0] / 16.0, y[0] / 16.0, z[0] / 16.0, x[1] / 16.0, y[1] / 16.0, z[1] / 16.0);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(ON).ordinal() * 4 + state.getValue(TURN)];
    }

    public static Direction heading(BlockState state) {
        return HEADINGS[state.getValue(ON).ordinal()][state.getValue(TURN)];
    }

    public static BlockState facing(BlockState state, Direction on, Direction heading) {
        for (int t = 0; t < 4; t++) if (HEADINGS[on.ordinal()][t] == heading) return state.setValue(ON, on).setValue(TURN, t);
        return state.setValue(ON, on);
    }

    /** A wild one of any colour, sitting on the given side. */
    public static BlockState wild(RandomSource r, Direction on) {
        return ModBlocks.SNAIL.get().defaultBlockState().setValue(COLOR, Color.values()[r.nextInt(8)]).setValue(ON, on).setValue(TURN, r.nextInt(4)).setValue(HIDDEN, r.nextInt(6) == 0);
    }

    private static boolean holds(BlockGetter level, BlockPos pos, Direction on) {
        BlockPos beside = pos.relative(on);
        return level.getBlockState(beside).isFaceSturdy(level, beside, on.getOpposite());
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return holds(level, pos, state.getValue(ON));
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos beside, BlockState other, RandomSource random) {
        return side == state.getValue(ON) && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() : super.updateShape(state, level, ticks, pos, side, beside, other, random);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = this.defaultBlockState().setValue(KEPT, true).setValue(COLOR, Color.values()[context.getLevel().getRandom().nextInt(8)]);
        Direction clicked = context.getClickedFace().getOpposite();
        for (Direction on : context.getNearestLookingDirections()) {
            Direction side = holds(context.getLevel(), context.getClickedPos(), clicked) ? clicked : on;
            if (!holds(context.getLevel(), context.getClickedPos(), side)) continue;
            for (Direction ahead : context.getNearestLookingDirections()) if (ahead.getAxis() != side.getAxis()) return facing(state, side, ahead);
        }
        return null;
    }

    private void hide(BlockState state, Level level, BlockPos pos) {
        if (level.isClientSide()) return;
        if (!state.getValue(HIDDEN)) {
            level.setBlock(pos, state.setValue(HIDDEN, true), Block.UPDATE_CLIENTS);
            level.playSound(null, pos, ModSounds.SNAIL_TUCK.get(), SoundSource.BLOCKS, 0.5F, 0.9F + level.getRandom().nextFloat() * 0.3F);
        }
        if (!level.getBlockTicks().hasScheduledTick(pos, this)) level.scheduleTick(pos, this, 80 + level.getRandom().nextInt(80));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        this.hide(state, level, pos);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean precise) {
        if (entity instanceof LivingEntity) this.hide(state, level, pos);
    }

    /** Looks out again once nobody is standing on it. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(HIDDEN)) return;
        if (!level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(pos)).isEmpty()) level.scheduleTick(pos, this, 60);
        else level.setBlock(pos, state.setValue(HIDDEN, false), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(HIDDEN)) {
            if (!level.getBlockTicks().hasScheduledTick(pos, this)) this.tick(state, level, pos, random);
        } else if (!state.getValue(KEPT) && random.nextInt(4) == 0) crawl(state, level, pos, random);
    }

    /** One block on: straight ahead, up the wall in front, or round the edge. Mostly the way it looks already. */
    static boolean crawl(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        Direction on = state.getValue(ON), ahead = random.nextInt(3) > 0 ? heading(state) : HEADINGS[on.ordinal()][random.nextInt(4)];
        BlockPos next = pos.relative(ahead), edge = next.relative(on);
        if (!level.isLoaded(next) || !level.isLoaded(edge)) return false;
        if (level.getBlockState(next).is(LIVES_ON) && holds(level, pos, ahead)) return level.setBlock(pos, facing(state, ahead, on.getOpposite()), Block.UPDATE_ALL);
        if (!level.getBlockState(next).isAir()) return turn(state, level, pos, random);
        if (level.getBlockState(edge).is(LIVES_ON) && holds(level, next, on)) return move(level, pos, next, facing(state, on, ahead));
        if (level.getBlockState(edge).isAir() && holds(level, edge, ahead.getOpposite())) return move(level, pos, edge, facing(state, ahead.getOpposite(), on));
        return turn(state, level, pos, random);
    }

    private static boolean turn(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        return level.setBlock(pos, state.setValue(TURN, random.nextInt(4)), Block.UPDATE_CLIENTS);
    }

    private static boolean move(ServerLevel level, BlockPos from, BlockPos to, BlockState state) {
        level.setBlock(from, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        return level.setBlock(to, state, Block.UPDATE_ALL);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return facing(state, rotation.rotate(state.getValue(ON)), rotation.rotate(heading(state)));
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        ItemStack stack = super.getCloneItemStack(level, pos, state, includeData);
        stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(COLOR, state));
        return stack;
    }
}
