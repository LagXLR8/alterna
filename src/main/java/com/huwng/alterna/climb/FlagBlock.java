package com.huwng.alterna.climb;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** A flag for the top of a mountain. The pole is three blocks tall; the cloth goes with the wind and is drawn apart. */
public class FlagBlock extends BaseEntityBlock {
    public static final MapCodec<FlagBlock> CODEC = simpleCodec(FlagBlock::new);
    public static final EnumProperty<DyeColor> COLOR = EnumProperty.create("color", DyeColor.class);
    /** From the ground up. The lowest one knows who planted the flag. */
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 2);
    private static final VoxelShape SHAPE = Block.box(6.0, 0.0, 6.0, 10.0, 16.0, 10.0);

    public FlagBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.defaultBlockState().setValue(COLOR, DyeColor.RED).setValue(PART, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(COLOR, PART);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    private static BlockPos foot(BlockState state, BlockPos pos) {
        return pos.below(state.getValue(PART));
    }

    private boolean isPart(BlockState state, int part) {
        return state.is(this) && state.getValue(PART) == part;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        int part = state.getValue(PART);
        return part == 0 ? canSupportCenter(level, pos.below(), Direction.UP) : this.isPart(level.getBlockState(pos.below()), part - 1);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos other, BlockState neighbor, RandomSource random) {
        int part = state.getValue(PART);
        boolean gone = side == Direction.UP && part < 2 && !this.isPart(neighbor, part + 1) || side == Direction.DOWN && !this.canSurvive(state, level, pos);
        return gone ? Blocks.AIR.defaultBlockState() : super.updateShape(state, level, ticks, pos, side, other, neighbor, random);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        for (int i = 1; i <= 2; i++) if (context.getLevel().isOutsideBuildHeight(pos.above(i)) || !context.getLevel().getBlockState(pos.above(i)).canBeReplaced(context)) return null;
        return this.defaultBlockState();
    }

    /** In creative nothing falls down, whichever part is hit. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        BlockPos foot = foot(state, pos);
        if (!level.isClientSide() && player.preventsBlockDrops() && !foot.equals(pos) && this.isPart(level.getBlockState(foot), 0)) level.setBlock(foot, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == 0 ? new FlagBlockEntity(pos, state) : null;
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? createTickerHelper(type, Climb.FLAG_ENTITY.get(), FlagBlockEntity::blow) : null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        if (level.isClientSide()) return;
        BlockState placed = level.getBlockState(pos);
        for (int i = 1; i <= 2; i++) level.setBlock(pos.above(i), placed.setValue(PART, i), Block.UPDATE_ALL);
        if (level.getBlockEntity(pos) instanceof FlagBlockEntity flag) flag.planted(by == null ? "" : by.getPlainTextName(), stack.has(DataComponents.CUSTOM_NAME) ? stack.getHoverName().getString() : "");
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        DyeColor color = stack.get(DataComponents.DYE);
        if (color == null || color == state.getValue(COLOR) || !player.mayBuild()) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!level.isClientSide()) {
            BlockPos foot = foot(state, pos);
            for (int i = 0; i <= 2; i++) if (this.isPart(level.getBlockState(foot.above(i)), i)) level.setBlockAndUpdate(foot.above(i), state.setValue(COLOR, color).setValue(PART, i));
            level.playSound(null, pos, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
            stack.consume(1, player);
        }
        return InteractionResult.SUCCESS;
    }

    /** Tells who has been up here. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.getBlockEntity(foot(state, pos)) instanceof FlagBlockEntity flag && !level.isClientSide()) player.sendOverlayMessage(flag.story());
        return InteractionResult.SUCCESS;
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean data) {
        return of(state.getValue(COLOR));
    }

    public static ItemStack of(DyeColor color) {
        ItemStack stack = new ItemStack(Climb.FLAG.get());
        if (color != DyeColor.RED) stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(COLOR, color));
        return stack;
    }
}
