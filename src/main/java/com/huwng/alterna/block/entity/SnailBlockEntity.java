package com.huwng.alterna.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Holds nothing and never ticks: it is only there so that the client can move the snail while somebody is near enough to see it. */
public class SnailBlockEntity extends BlockEntity {
    /** Client only: how far it is in its shell, and when that was last looked at. */
    public float tucked = -1.0F;
    public double seen;

    public SnailBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SNAIL.get(), pos, state);
    }
}
