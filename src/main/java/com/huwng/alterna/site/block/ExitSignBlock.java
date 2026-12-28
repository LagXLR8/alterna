package com.huwng.alterna.site.block;

import com.huwng.alterna.site.SiteSounds;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** A sign with a light in it, switched by hand or by redstone like the strip lights. */
public class ExitSignBlock extends SignPlateBlock implements EntityBlock {
    public static final MapCodec<ExitSignBlock> CODEC = simpleCodec(ExitSignBlock::new);
    public static final BooleanProperty LIT = BlockStateProperties.LIT, POWERED = BlockStateProperties.POWERED;

    public ExitSignBlock(Properties properties) {
        super(16, 10, 2, properties);
        this.registerDefaultState(this.defaultBlockState().setValue(LIT, true).setValue(POWERED, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LIT, POWERED);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ExitSignBlockEntity(pos, state);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return super.getStateForPlacement(context).setValue(POWERED, context.getLevel().hasNeighborSignal(context.getClickedPos()));
    }

    /** Where the light goes. */
    public static Direction front(BlockState state) {
        return state.getValue(FACE) == AttachFace.FLOOR ? Direction.UP : state.getValue(FACE) == AttachFace.CEILING ? Direction.DOWN : state.getValue(FACING);
    }

    private void light(Level level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, Block.UPDATE_ALL);
        level.playSound(null, pos, SiteSounds.LIGHT_SWITCH.get(), SoundSource.BLOCKS, 0.4F, state.getValue(LIT) ? 1.15F : 1.0F);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return stack.isEmpty() ? InteractionResult.TRY_WITH_EMPTY_HAND : InteractionResult.PASS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) this.light(level, pos, state.cycle(LIT));
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
        if (level.isClientSide()) return;
        boolean powered = level.hasNeighborSignal(pos);
        if (powered != state.getValue(POWERED)) this.light(level, pos, state.setValue(POWERED, powered).setValue(LIT, powered));
    }
}
