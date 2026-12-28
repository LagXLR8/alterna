package com.huwng.alterna.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The springy shelf fungus of the Rimstone Grove. A plain jump onto it already throws you higher than you came from,
 * bounces build on each other up to a limit, and it takes all fall damage. Walking on it does nothing; sneaking lands softly.
 */
public class SpringcapBlock extends Block {
    public static final MapCodec<SpringcapBlock> CODEC = simpleCodec(SpringcapBlock::new);
    private static final VoxelShape SHAPE = Block.box(0, 6, 0, 16, 16, 16);
    /** Slower than this is somebody stepping onto it, not a landing. */
    private static final double MIN_LANDING = 0.25;
    private static final double LIFT = 0.42, MIN_BOUNCE = 0.8, MAX_BOUNCE = 1.55;

    public SpringcapBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends SpringcapBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double fallDistance) {
        entity.causeFallDamage(fallDistance, 0.0F, level.damageSources().fall());
        if (fallDistance < 0.4 || entity.isSuppressingBounce() || !(level instanceof ServerLevel server)) return;
        float strength = (float) Math.min(1.0, fallDistance / 8.0);
        level.playSound(null, pos, SoundEvents.SLIME_BLOCK_FALL, SoundSource.BLOCKS, 0.6F + 0.4F * strength, 1.25F - 0.4F * strength);
        server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), entity.getX(), pos.getY() + 1.05, entity.getZ(),
                6 + (int) (10 * strength), 0.35, 0.05, 0.35, 0.08);
    }

    @Override
    public void updateEntityMovementAfterFallOn(BlockGetter level, Entity entity) {
        Vec3 v = entity.getDeltaMovement();
        if (entity.isSuppressingBounce() || -v.y < MIN_LANDING) {
            super.updateEntityMovementAfterFallOn(level, entity);
            return;
        }
        entity.setDeltaMovement(v.x, Mth.clamp(-v.y * 0.85 + LIFT, MIN_BOUNCE, MAX_BOUNCE), v.z);
    }
}
