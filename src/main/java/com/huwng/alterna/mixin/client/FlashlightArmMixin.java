package com.huwng.alterna.mixin.client;

import com.huwng.alterna.client.flashlight.FlashlightAim;
import com.huwng.alterna.item.FlashlightItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A lit flashlight is held out to where its holder looks, so the beam comes from where the hand is seen. */
@Mixin(HumanoidModel.class)
public class FlashlightArmMixin<T extends HumanoidRenderState> {
    @Shadow
    @Final
    public ModelPart head;
    @Shadow
    @Final
    public ModelPart leftArm;
    @Shadow
    @Final
    public ModelPart rightArm;

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
    private void alterna$pointFlashlight(T state, CallbackInfo ci) {
        // one beam per holder, and the main hand comes first
        HumanoidArm side = state.mainArm;
        if (!FlashlightItem.isLit(state.getUseItemStackForArm(side))) side = side.getOpposite();
        if (!FlashlightItem.isLit(state.getUseItemStackForArm(side)) || state.attackTime > 0.0F && state.attackArm == side) return;
        ModelPart arm = side == HumanoidArm.RIGHT ? this.rightArm : this.leftArm;
        arm.xRot = -Mth.HALF_PI + this.head.xRot;
        arm.yRot = this.head.yRot;
        arm.zRot = 0.0F;
        Vec2 aim = state.getRenderData(FlashlightAim.AIM);
        if (aim != null) {
            arm.xRot += aim.y * Mth.DEG_TO_RAD;
            arm.yRot += aim.x * Mth.DEG_TO_RAD;
        }
    }
}
