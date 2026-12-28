package com.huwng.alterna.mixin.client;

import com.huwng.alterna.client.climb.ClimberHands;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Climbers: arms to where their axes are, one foot above the other. */
@Mixin(HumanoidModel.class)
public class ClimbPoseMixin<T extends HumanoidRenderState> {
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
    private void alterna$climb(T state, CallbackInfo ci) {
        ClimberHands.Pose pose = state.getRenderData(ClimberHands.POSE);
        if (pose == null) return;
        alterna$reach(this.leftArm, pose.left(), 1.0F);
        alterna$reach(this.rightArm, pose.right(), -1.0F);
        this.leftLeg.xRot = -0.45F - 0.4F * pose.step();
        this.rightLeg.xRot = -0.45F + 0.4F * pose.step();
        this.leftLeg.yRot = -0.12F;
        this.rightLeg.yRot = 0.12F;
        this.leftLeg.zRot = -0.06F;
        this.rightLeg.zRot = 0.06F;
    }

    @Unique
    private static void alterna$reach(ModelPart arm, Vector3f to, float side) {
        if (to == null) {
            // held back, ready for the next blow
            arm.xRot = -2.2F;
            arm.yRot = 0.0F;
            arm.zRot = side * -0.25F;
            return;
        }
        arm.xRot = -(float) Mth.atan2(Mth.sqrt(to.x * to.x + to.z * to.z), to.y);
        arm.yRot = (float) Mth.atan2(-to.x, -to.z);
        arm.zRot = 0.0F;
    }
}
