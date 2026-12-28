package com.huwng.alterna.mixin.client;

import com.huwng.alterna.item.ScannerItem;
import com.huwng.alterna.site.laser.LaserPointerItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import com.huwng.alterna.client.flashlight.FlashlightAim;
import com.huwng.alterna.client.site.HoldingPose;
import com.huwng.alterna.site.door.CrowbarItem;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A laser pointer that is on, or a scanner in use, is held out to where its holder looks; a box and a crowbar take both arms. */
@Mixin(HumanoidModel.class)
public class LaserArmMixin<T extends HumanoidRenderState> {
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
    private void alterna$pointLaser(T state, CallbackInfo ci) {
        Float box = state.getRenderData(HoldingPose.BOX);
        if (box != null) {
            // both arms out in front, one at each side of it
            float in = (float) Math.atan2(box - 0.31F, 0.75F);
            this.rightArm.xRot = this.leftArm.xRot = -Mth.HALF_PI + 0.22F + this.head.xRot * 0.9F;
            this.rightArm.yRot = this.head.yRot + in;
            this.leftArm.yRot = this.head.yRot - in;
            this.rightArm.zRot = this.leftArm.zRot = 0.0F;
            return;
        }
        HumanoidArm side = state.mainArm;
        if (state.isUsingItem && state.getUseItemStackForArm(state.useItemHand == InteractionHand.MAIN_HAND ? side : side.getOpposite()).getItem() instanceof CrowbarItem) {
            float pull = HoldingPose.pull(state.ticksUsingItem), lean = this.head.yRot;
            this.rightArm.xRot = this.leftArm.xRot = -1.25F + this.head.xRot * 0.7F + 0.45F * pull;
            this.rightArm.yRot = lean - 0.42F + 0.25F * pull;
            this.leftArm.yRot = lean + 0.62F + 0.25F * pull;
            this.rightArm.zRot = this.leftArm.zRot = 0.0F;
            return;
        }
        HumanoidArm using = state.useItemHand == InteractionHand.MAIN_HAND ? side : side.getOpposite();
        boolean scanning = state.isUsingItem && state.getUseItemStackForArm(using).getItem() instanceof ScannerItem;
        if (scanning) side = using;
        else if (!LaserPointerItem.isOn(state.getUseItemStackForArm(side))) side = side.getOpposite();
        if (!scanning && !LaserPointerItem.isOn(state.getUseItemStackForArm(side)) || state.attackTime > 0.0F && state.attackArm == side) return;
        ModelPart arm = side == HumanoidArm.RIGHT ? this.rightArm : this.leftArm;
        arm.xRot = -Mth.HALF_PI + this.head.xRot;
        arm.yRot = this.head.yRot;
        arm.zRot = 0.0F;
        Vec2 aim = state.getRenderData(FlashlightAim.AIM);
        if (aim == null || scanning) return;
        arm.xRot += aim.y * Mth.DEG_TO_RAD;
        arm.yRot += aim.x * Mth.DEG_TO_RAD;
    }
}
