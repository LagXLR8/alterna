package com.huwng.alterna.mixin;

import com.huwng.alterna.climb.ClimbHooks;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public class ClimbTravelMixin {
    @Inject(method = "travel", at = @At("HEAD"), cancellable = true)
    private void alterna$climb(Vec3 input, CallbackInfo ci) {
        Player self = (Player) (Object) this;
        if (self.level().isClientSide() && ClimbHooks.instead != null && ClimbHooks.instead.test(self)) ci.cancel();
    }

    @Inject(method = "travel", at = @At("RETURN"))
    private void alterna$rope(Vec3 input, CallbackInfo ci) {
        Player self = (Player) (Object) this;
        if (self.level().isClientSide() && ClimbHooks.after != null) ClimbHooks.after.accept(self);
    }
}
