package com.huwng.alterna.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Coral Sand (Fungite Bay). Falls like sand. PINKNESS 0..3: 0 = pale sand far from the water,
 * 3 = deep coral pink at the waterline / under water. Set by worldgen.
 */
public class CoralSandBlock extends FallingBlock {
    public static final MapCodec<CoralSandBlock> CODEC = simpleCodec(CoralSandBlock::new);
    public static final IntegerProperty PINKNESS = IntegerProperty.create("pinkness", 0, 3);
    private static final int[] DUST = {0xE6D7AE, 0xE8C2A6, 0xE6ADAA, 0xE594AE};

    public CoralSandBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(PINKNESS, 0));
    }

    @Override
    protected MapCodec<? extends FallingBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PINKNESS);
    }

    @Override
    public int getDustColor(BlockState state, BlockGetter level, BlockPos pos) {
        return DUST[state.getValue(PINKNESS)];
    }
}
