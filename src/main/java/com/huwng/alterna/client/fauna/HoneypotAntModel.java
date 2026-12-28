package com.huwng.alterna.client.fauna;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;

/** A small ant dragging a lantern of honey, which swells with what it holds and drags behind in the turns. */
public class HoneypotAntModel extends FaunaModel<HoneypotAntRenderState> {
    private final ModelPart body, head, honey, waist;
    private final ModelPart[] legs, shins, jaws, feelers, tips;

    HoneypotAntModel(ModelPart root, boolean clearOnly) {
        super(root, HoneypotAntGeometry.BONES, HoneypotAntGeometry.CLEAR, clearOnly);
        this.body = this.bone("body");
        this.head = this.bone("head");
        this.waist = this.bone("waist");
        this.honey = this.bone("honey");
        this.legs = this.bones("leg0_r", "leg0_l", "leg1_r", "leg1_l", "leg2_r", "leg2_l");
        this.shins = this.bones("leg0_r_shin", "leg0_l_shin", "leg1_r_shin", "leg1_l_shin", "leg2_r_shin", "leg2_l_shin");
        this.jaws = this.bones("right_jaw", "left_jaw");
        this.feelers = this.bones("right_antenna", "left_antenna");
        this.tips = this.bones("right_antenna_tip", "left_antenna_tip");
    }

    public static LayerDefinition createBodyLayer() {
        return HoneypotAntGeometry.create();
    }

    @Override
    public void setupAnim(HoneypotAntRenderState s) {
        super.setupAnim(s);
        float age = s.ageInTicks, walk = Math.min(1.0F, s.walkAnimationSpeed * 1.4F), phase = s.walkAnimationPos * 1.5F;
        float k = Mth.lerp(s.honey, 0.42F, 1.0F), slosh = Mth.sin(age * 0.09F) * 0.015F + Mth.sin(phase) * 0.03F * walk;
        this.honey.xScale = k * (1.0F + slosh);
        this.honey.zScale = k;
        this.honey.yScale = k * (1.0F - slosh);
        this.honey.xRot += (1.0F - s.honey) * 0.25F + Mth.cos(phase) * 0.04F * walk;
        this.honey.yRot -= Mth.sin(phase * 0.5F) * 0.06F * walk;
        this.body.y += Mth.cos(phase * 2.0F) * 0.25F * walk;
        this.head.xRot += s.xRot * Mth.DEG_TO_RAD * 0.5F + s.sip * 0.5F - s.bite * 0.35F;
        this.head.yRot += s.yRot * Mth.DEG_TO_RAD * 0.6F;
        for (int i = 0; i < 6; i++) {
            float side = i % 2 == 0 ? 1.0F : -1.0F, at = phase + (i % 4 == 0 || i % 4 == 3 ? 0.0F : Mth.PI);       // three legs down at any time
            float up = Math.max(0.0F, Mth.cos(at)) * walk;
            this.legs[i].xRot += Mth.sin(at) * 0.38F * walk;
            this.legs[i].zRot += side * up * 0.30F;
            this.shins[i].zRot -= side * up * 0.25F;
        }
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? 1.0F : -1.0F;
            this.jaws[i].yRot += side * (Mth.sin(age * 0.2F + s.sip * age) * 0.06F - s.bite * 0.5F);
            this.feelers[i].xRot += Mth.sin(age * 0.17F + i * 2.1F) * 0.12F;
            this.feelers[i].yRot += Mth.sin(age * 0.11F + i * 1.4F) * 0.15F;
            this.tips[i].xRot += Mth.sin(age * 0.21F + i * 1.9F) * 0.14F;
        }
    }
}
