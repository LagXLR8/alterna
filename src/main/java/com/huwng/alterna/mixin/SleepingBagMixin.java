package com.huwng.alterna.mixin;

import com.huwng.alterna.block.SleepingBagBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A sleeping bag lies flat on the ground, much lower than a bed. */
@Mixin(LivingEntity.class)
abstract class SleepingBagMixin {
    @Inject(method = "setPosToBed", at = @At("TAIL"))
    private void alterna$lieFlat(BlockPos bed, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (self.level().getBlockState(bed).getBlock() instanceof SleepingBagBlock) self.setPos(bed.getX() + 0.5, bed.getY() + 0.3125, bed.getZ() + 0.5);
    }
}
