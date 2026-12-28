package com.huwng.alterna.block;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.ParticleUtils;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Maple leaves carry their colour in the texture, so they look the same in every biome; the falling leaves match. */
public class MapleLeavesBlock extends LeavesBlock {
    public static final MapCodec<MapleLeavesBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.INT.fieldOf("leaf_color").forGetter(b -> b.color), propertiesCodec()).apply(i, MapleLeavesBlock::new));

    private final int color;

    public MapleLeavesBlock(int color, BlockBehaviour.Properties properties) {
        super(0.012F, properties);
        this.color = color;
    }

    @Override
    public MapCodec<MapleLeavesBlock> codec() {
        return CODEC;
    }

    @Override
    protected void spawnFallingLeavesParticle(Level level, BlockPos pos, RandomSource random) {
        ParticleUtils.spawnParticleBelow(level, pos, random, ColorParticleOption.create(ParticleTypes.TINTED_LEAVES, 0xFF000000 | color));
    }
}
