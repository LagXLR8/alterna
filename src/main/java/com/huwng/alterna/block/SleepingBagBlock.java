package com.huwng.alterna.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.attribute.BedRule;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerSetSpawnEvent;
import org.jspecify.annotations.Nullable;

/** A bed to take along: it skips the night but never moves the respawn point. Sneak and use it to roll it up. */
@EventBusSubscriber(modid = com.huwng.alterna.Alterna.MODID)
public class SleepingBagBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<SleepingBagBlock> CODEC = simpleCodec(SleepingBagBlock::new);
    public static final EnumProperty<BedPart> PART = BedBlock.PART;
    public static final BooleanProperty OCCUPIED = BedBlock.OCCUPIED;
    private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 3.0, 16.0);

    public SleepingBagBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, BedPart.FOOT).setValue(OCCUPIED, false));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART, OCCUPIED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public boolean isBed(BlockState state, BlockGetter level, BlockPos pos, LivingEntity sleeper) {
        return true;
    }

    private static Direction toOther(BlockState state) {
        return state.getValue(PART) == BedPart.FOOT ? state.getValue(FACING) : state.getValue(FACING).getOpposite();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS_SERVER;
        BlockPos head = state.getValue(PART) == BedPart.HEAD ? pos : pos.relative(toOther(state));
        BlockState at = level.getBlockState(head);
        if (!at.is(this)) return InteractionResult.CONSUME;
        if (at.getValue(OCCUPIED)) {
            player.sendOverlayMessage(Component.translatable("block.minecraft.bed.occupied"));
            return InteractionResult.SUCCESS_SERVER;
        }
        if (player.isSecondaryUseActive()) {
            level.removeBlock(head, false);
            level.playSound(null, pos, SoundEvents.WOOL_BREAK, SoundSource.BLOCKS, 1.0F, 1.1F);
            ItemStack rolled = new ItemStack(this);
            if (!player.hasInfiniteMaterials() && !player.getInventory().add(rolled)) player.drop(rolled, false);
            return InteractionResult.SUCCESS_SERVER;
        }
        BedRule rule = level.environmentAttributes().getValue(EnvironmentAttributes.BED_RULE, head);
        if (rule.explodes()) {
            // no blast, but no sleep either
            player.sendOverlayMessage(Component.translatable("block.alterna.sleeping_bag.not_here"));
            return InteractionResult.SUCCESS_SERVER;
        }
        player.startSleepInBed(head).ifLeft(problem -> {
            if (problem.message() != null) player.sendOverlayMessage(problem.message());
        });
        return InteractionResult.SUCCESS_SERVER;
    }

    @SubscribeEvent
    public static void keepRespawn(PlayerSetSpawnEvent event) {
        BlockPos at = event.getNewSpawn();
        if (at == null || event.isForced() || !event.getSpawnLevel().equals(event.getEntity().level().dimension())) return;
        if (event.getEntity().level().getBlockState(at).getBlock() instanceof SleepingBagBlock) event.setCanceled(true);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos beside, BlockState other, RandomSource random) {
        if (side != toOther(state)) return super.updateShape(state, level, ticks, pos, side, beside, other, random);
        return other.is(this) && other.getValue(PART) != state.getValue(PART) ? state.setValue(OCCUPIED, other.getValue(OCCUPIED)) : Blocks.AIR.defaultBlockState();
    }

    /** In creative the foot would otherwise drop the head's item. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && player.preventsBlockDrops() && state.getValue(PART) == BedPart.FOOT) {
            BlockPos head = pos.relative(toOther(state));
            BlockState at = level.getBlockState(head);
            if (at.is(this) && at.getValue(PART) == BedPart.HEAD) level.setBlock(head, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection();
        BlockPos head = context.getClickedPos().relative(facing);
        Level level = context.getLevel();
        return level.getBlockState(head).canBeReplaced(context) && level.getWorldBorder().isWithinBounds(head) ? this.defaultBlockState().setValue(FACING, facing) : null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        super.setPlacedBy(level, pos, state, by, stack);
        if (level.isClientSide()) return;
        level.setBlock(pos.relative(state.getValue(FACING)), state.setValue(PART, BedPart.HEAD), Block.UPDATE_ALL);
        level.updateNeighborsAt(pos, Blocks.AIR);
        state.updateNeighbourShapes(level, pos, Block.UPDATE_ALL);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }
}
