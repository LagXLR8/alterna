package com.huwng.alterna.block;

import com.huwng.alterna.AlternaParticles;
import com.huwng.alterna.block.fluid.ModFluids;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import org.jspecify.annotations.Nullable;

/**
 * Lava at the bottom of the sea. One can sink into it and swim in it like in any lava, but it neither flows nor
 * turns to stone in the water, and no bucket picks it up; broken it leaves only stone. How it looks is up to
 * client/water/AbyssLavaRenderer. FALLING marks the lava falls.
 */
public class AbyssLavaBlock extends Block implements LiquidBlockContainer {
    public static final MapCodec<AbyssLavaBlock> CODEC = simpleCodec(AbyssLavaBlock::new);
    public static final BooleanProperty FALLING = BlockStateProperties.FALLING;

    public AbyssLavaBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FALLING, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FALLING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState above = context.getLevel().getBlockState(context.getClickedPos().above());
        return this.defaultBlockState().setValue(FALLING, above.is(this) || above.isFaceSturdy(context.getLevel(), context.getClickedPos().above(), net.minecraft.core.Direction.DOWN));
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return ModFluids.ABYSS_LAVA.get().defaultFluidState();
    }

    /** The sea all around never washes it away. */
    @Override
    public boolean canPlaceLiquid(@Nullable LivingEntity user, BlockGetter level, BlockPos pos, BlockState state, Fluid type) {
        return false;
    }

    @Override
    public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluid) {
        return false;
    }

    /** Or the water next to it would be drawn over it. */
    @Override
    public boolean shouldHideAdjacentFluidFace(BlockState state, net.minecraft.core.Direction side, FluidState fluid) {
        return true;
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState neighbour, net.minecraft.core.Direction side) {
        return neighbour.is(this) || super.skipRendering(state, neighbour, side);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!level.getFluidState(pos.above()).is(FluidTags.WATER)) return;
        double x = pos.getX() + random.nextDouble(), y = pos.getY() + 0.95, z = pos.getZ() + random.nextDouble();
        int kind = random.nextInt(60);
        if (random.nextInt(34) == 0) { // a bubble bursts: a few glowing drops hop out
            for (int i = 0; i < 3; i++) level.addParticle(ParticleTypes.LAVA, x, y + 0.05, z, 0.0, 0.0, 0.0);
            if (random.nextInt(4) == 0) level.playLocalSound(x, y, z, SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.4F, 0.6F + random.nextFloat() * 0.2F, false);
        }
        if (kind < 8) level.addParticle(AlternaParticles.EMBER.get(), x, y, z, 0.0, 0.05 + random.nextDouble() * 0.05, 0.0);
        else if (kind < 14) level.addParticle(ParticleTypes.BUBBLE_COLUMN_UP, x, y, z, 0.0, 0.1, 0.0);
        else if (kind == 14) {
            for (int i = 0; i < 4; i++) level.addParticle(AlternaParticles.STEAM.get(), x, y + i * 0.4, z, 0.0, 0.05 + 0.02 * i, 0.0);
            if (random.nextInt(3) == 0) level.playLocalSound(x, y, z, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.12F, 0.5F + random.nextFloat() * 0.2F, false);
        } else if (kind == 15 && random.nextInt(4) == 0) {
            level.playLocalSound(x, y, z, SoundEvents.LAVA_AMBIENT, SoundSource.BLOCKS, 0.35F, 0.6F + random.nextFloat() * 0.2F, false);
        }
    }
}
