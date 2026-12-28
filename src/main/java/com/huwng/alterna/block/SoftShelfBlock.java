package com.huwng.alterna.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** The flesh of a big Creamshelf: soft enough to break a fall. */
public class SoftShelfBlock extends Block {
    static final double CUSHION = 0.35;

    public SoftShelfBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double distance) {
        super.fallOn(level, state, pos, entity, distance * CUSHION);
    }

    public static class Slab extends SlabBlock {
        public Slab(BlockBehaviour.Properties properties) {
            super(properties);
        }

        @Override
        public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double distance) {
            super.fallOn(level, state, pos, entity, distance * CUSHION);
        }
    }
}
