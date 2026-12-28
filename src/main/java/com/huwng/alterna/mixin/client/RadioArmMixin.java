package com.huwng.alterna.mixin.client;

import com.huwng.alterna.item.RadioItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Whoever talks into a radio holds it to the mouth, wherever the head turns. */
@Mixin(HumanoidModel.class)
public class RadioArmMixin<T extends HumanoidRenderState> {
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
    private void alterna$raiseRadio(T state, CallbackInfo ci) {
        if (!state.isUsingItem) return;
        HumanoidArm side = state.useItemHand == InteractionHand.MAIN_HAND ? state.mainArm : state.mainArm.getOpposite();
        if (!RadioItem.is(state.getUseItemStackForArm(side))) return;
        boolean right = side == HumanoidArm.RIGHT;
        ModelPart arm = right ? this.rightArm : this.leftArm;
        arm.xRot = -1.5F + this.head.xRot * 0.9F;
        arm.yRot = this.head.yRot + (right ? -0.52F : 0.52F);
        arm.zRot = 0.0F;
    }
}
