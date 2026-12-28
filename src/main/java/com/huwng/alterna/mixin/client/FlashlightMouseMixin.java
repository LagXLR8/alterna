package com.huwng.alterna.mixin.client;

import com.huwng.alterna.client.flashlight.FlashlightAim;
import com.huwng.alterna.client.site.SiteClient;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** With the aiming key held, the mouse moves the flashlight, or the box that is carried, and leaves the head alone. */
@Mixin(MouseHandler.class)
public class FlashlightMouseMixin {
    @WrapWithCondition(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
    private boolean alterna$turnFlashlight(LocalPlayer player, double x, double y) {
        return !SiteClient.turnBox(x, y) && !FlashlightAim.turn(x, y);
    }
}
