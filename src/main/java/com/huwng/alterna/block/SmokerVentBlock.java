package com.huwng.alterna.block;

import com.huwng.alterna.block.entity.ModBlockEntities;
import com.huwng.alterna.block.entity.SmokerVentBlockEntity;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** The hot mouth of a deep-sea chimney: smokes as long as the block above is open. */
public class SmokerVentBlock extends BaseEntityBlock {
    public static final MapCodec<SmokerVentBlock> CODEC = simpleCodec(SmokerVentBlock::new);

    public SmokerVentBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SmokerVentBlockEntity(pos, state);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? createTickerHelper(type, ModBlockEntities.SMOKER_VENT.get(), SmokerVentBlockEntity::smoke) : null;
    }
}
