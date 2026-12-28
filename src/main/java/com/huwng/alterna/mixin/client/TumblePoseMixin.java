package com.huwng.alterna.mixin.client;

import com.huwng.alterna.client.frost.TumbleClient;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Limp arms, legs and head of someone who is thrown about by the blizzard. */
@Mixin(value = HumanoidModel.class, priority = 1100)
public class TumblePoseMixin<T extends HumanoidRenderState> {
    @Shadow
    @Final
    public ModelPart head;
    @Shadow
    @Final
    public ModelPart leftArm;
    @Shadow
    @Final
    public ModelPart rightArm;
    @Shadow
    @Final
    public ModelPart leftLeg;
    @Shadow
    @Final
    public ModelPart rightLeg;

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
    private void alterna$limp(T state, CallbackInfo ci) {
        TumbleClient.Pose pose = state.getRenderData(TumbleClient.POSE);
        if (pose == null) return;
        ModelPart[] parts = {this.head, this.rightArm, this.leftArm, this.rightLeg, this.leftLeg};
        for (int i = 0; i < parts.length; i++) alterna$hang(parts[i], pose.limbs()[i * 2], pose.limbs()[i * 2 + 1], pose.share());
    }

    @Unique
    private static void alterna$hang(ModelPart part, float forward, float out, float share) {
        part.xRot = Mth.lerp(share, part.xRot, forward);
        part.yRot = Mth.lerp(share, part.yRot, 0.0F);
        part.zRot = Mth.lerp(share, part.zRot, out);
    }
}
