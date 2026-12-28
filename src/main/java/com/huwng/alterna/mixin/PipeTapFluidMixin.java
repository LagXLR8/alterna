package com.huwng.alterna.mixin;

import com.huwng.alterna.site.pipe.PipeTapBlock;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** What comes out of a tap keeps coming, although there is no source in the block in front of it. */
@Mixin(FlowingFluid.class)
public class PipeTapFluidMixin {
    @ModifyReturnValue(method = "getNewLiquid", at = @At("RETURN"))
    private FluidState alterna$pour(FluidState original, ServerLevel level, BlockPos pos, BlockState state) {
        FlowingFluid self = (FlowingFluid) (Object) this;
        return original.getAmount() < 8 && PipeTapBlock.pours(level, pos, self) ? self.getFlowing(8, true) : original;
    }
}
