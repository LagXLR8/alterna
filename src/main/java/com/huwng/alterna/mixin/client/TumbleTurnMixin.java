package com.huwng.alterna.mixin.client;

import com.huwng.alterna.client.frost.TumbleClient;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Turns the whole body of someone who is thrown about by the blizzard. */
@Mixin(LivingEntityRenderer.class)
public class TumbleTurnMixin<S extends LivingEntityRenderState> {
    private static final float MIDDLE = 0.95F;

    @Inject(method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V", at = @At("HEAD"))
    private void alterna$tumble(S state, PoseStack pose, float bodyRot, float scale, CallbackInfo ci) {
        TumbleClient.Pose tumble = state.getRenderData(TumbleClient.POSE);
        if (tumble == null) return;
        pose.translate(0.0F, MIDDLE - tumble.drop(), 0.0F);
        pose.mulPose(tumble.turn());
        pose.translate(0.0F, -MIDDLE, 0.0F);
    }
}
