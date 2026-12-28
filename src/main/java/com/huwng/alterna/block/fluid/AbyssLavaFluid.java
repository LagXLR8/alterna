package com.huwng.alterna.block.fluid;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.LavaFluid;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.fluids.FluidType;

/** What fills an Abyssal Lava block. For everyone in it it is lava; but it never flows, and the sea does not turn it to stone. */
public class AbyssLavaFluid extends LavaFluid.Source {
    @Override
    public FluidType getFluidType() {
        return NeoForgeMod.LAVA_TYPE.value();
    }

    @Override
    public Fluid getFlowing() {
        return this;
    }

    @Override
    public Fluid getSource() {
        return this;
    }

    @Override
    public boolean isSame(Fluid other) {
        return other == this;
    }

    @Override
    public Item getBucket() {
        return Items.AIR;
    }

    @Override
    public Optional<SoundEvent> getPickupSound() {
        return Optional.empty();
    }

    /** What is left when the block is broken: it lies at the bottom of the sea. */
    @Override
    public BlockState createLegacyBlock(FluidState state) {
        return Blocks.WATER.defaultBlockState();
    }

    @Override
    public boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, Fluid other, Direction direction) {
        return false;
    }

    @Override
    public Vec3 getFlow(BlockGetter level, BlockPos pos, FluidState state) {
        return Vec3.ZERO;
    }

    @Override
    public void tick(ServerLevel level, BlockPos pos, BlockState block, FluidState state) {}

    @Override
    protected boolean isRandomlyTicking() {
        return false;
    }

    @Override
    public void animateTick(Level level, BlockPos pos, FluidState state, RandomSource random) {}
}
