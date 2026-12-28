package com.huwng.alterna.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Holds no data; only there so that starfish and sea urchins can move. */
public class SeaCritterBlockEntity extends BlockEntity {
    public SeaCritterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SEA_CRITTER.get(), pos, state);
    }
}
