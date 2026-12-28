package com.huwng.alterna.block;

import com.huwng.alterna.entity.ModEntities;
import com.huwng.alterna.entity.raptor.EmberquillEntity;
import com.huwng.alterna.item.ModItems;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A scrape lined with red feathers. Taking an egg, or breaking the nest, calls the pack. Eggs a player puts into a nest hatch
 * into chicks that belong to whoever is near.
 */
public class EmberquillNestBlock extends Block {
    public static final MapCodec<EmberquillNestBlock> CODEC = simpleCodec(EmberquillNestBlock::new);
    public static final IntegerProperty EGGS = IntegerProperty.create("eggs", 0, 3);
    public static final IntegerProperty HATCH = IntegerProperty.create("hatch", 0, 2);
    /** The eggs were put there by a player. */
    public static final BooleanProperty TENDED = BooleanProperty.create("tended");
    private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 4.0, 16.0);

    public EmberquillNestBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(EGGS, 0).setValue(HATCH, 0).setValue(TENDED, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(EGGS, HATCH, TENDED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        return direction == Direction.DOWN && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() : super.updateShape(state, level, ticks, pos, direction, neighborPos, neighborState, random);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(ModItems.RAPTOR_EGG.get()) || state.getValue(EGGS) == 3) return super.useItemOn(stack, state, level, pos, player, hand, hit);
        if (!level.isClientSide()) {
            level.setBlock(pos, state.setValue(EGGS, state.getValue(EGGS) + 1).setValue(TENDED, true), 3);
            level.playSound(null, pos, SoundEvents.FROGSPAWN_PLACE, SoundSource.BLOCKS, 1.0F, 0.8F);
            stack.consume(1, player);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        int eggs = state.getValue(EGGS);
        if (eggs == 0) return InteractionResult.PASS;
        if (level instanceof ServerLevel server) {
            level.setBlock(pos, state.setValue(EGGS, eggs - 1).setValue(HATCH, 0), 3);
            ItemStack egg = new ItemStack(ModItems.RAPTOR_EGG.get());
            if (!player.getInventory().add(egg)) player.drop(egg, false);
            level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.6F, 0.8F);
            if (!state.getValue(TENDED)) EmberquillEntity.defend(server, pos, player);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level instanceof ServerLevel server && !player.isCreative() && !state.getValue(TENDED) && state.getValue(EGGS) > 0) EmberquillEntity.defend(server, pos, player);
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        // eggs of the wild ones wait to be found
        return state.getValue(EGGS) > 0 && state.getValue(TENDED);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(2) != 0) return;
        if (state.getValue(HATCH) < 2) {
            level.playSound(null, pos, SoundEvents.TURTLE_EGG_CRACK, SoundSource.BLOCKS, 0.8F, 0.8F + random.nextFloat() * 0.2F);
            level.setBlock(pos, state.setValue(HATCH, state.getValue(HATCH) + 1), 2);
            return;
        }
        int left = state.getValue(EGGS) - 1;
        level.playSound(null, pos, SoundEvents.TURTLE_EGG_HATCH, SoundSource.BLOCKS, 1.0F, 0.8F + random.nextFloat() * 0.2F);
        level.setBlock(pos, state.setValue(EGGS, left).setValue(HATCH, 0).setValue(TENDED, left > 0), 3);
        EmberquillEntity chick = ModEntities.EMBERQUILL.get().create(level, EntitySpawnReason.BREEDING);
        if (chick == null) return;
        chick.setAge(-24000);
        chick.snapTo(pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
        Player near = level.getNearestPlayer(chick, 24.0);
        if (near != null) chick.tame(near);
        level.addFreshEntity(chick);
    }
}
