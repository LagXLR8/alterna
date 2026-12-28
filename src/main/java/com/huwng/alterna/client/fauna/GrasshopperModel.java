package com.huwng.alterna.client.fauna;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;

/** Hind legs folded while it sits; in the air they stretch out behind it and the wings open. */
public class GrasshopperModel extends FaunaModel<CritterRenderState> {
    private final ModelPart body = this.bone("body"), head = this.bone("head");
    private final ModelPart[] wings = this.bones("right_wing", "left_wing"), feelers = this.bones("right_feeler", "left_feeler"), thighs = this.bones("right_thigh", "left_thigh"), shins = this.bones("right_shin", "left_shin"),
            legs = this.bones("right_front_leg", "left_front_leg", "right_mid_leg", "left_mid_leg");

    GrasshopperModel(ModelPart root) {
        super(root, GrasshopperGeometry.BONES, GrasshopperGeometry.CLEAR, false);
    }

    public static LayerDefinition createBodyLayer() {
        return GrasshopperGeometry.create();
    }

    @Override
    public void setupAnim(CritterRenderState s) {
        super.setupAnim(s);
        float age = s.ageInTicks, sit = 1.0F - s.air, push = Math.max(s.air, s.kick);
        this.body.y += Mth.sin(age * 0.12F) * 0.12F * sit;
        this.body.xRot += -s.pitch + s.kick * 0.35F;
        this.head.yRot += Mth.clamp(s.yRot, -25.0F, 25.0F) * Mth.DEG_TO_RAD * 0.4F;
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? -1.0F : 1.0F;
            this.wings[i].yRot += side * s.air * 0.55F;
            this.wings[i].xRot += s.air * (0.35F + Mth.sin(age * 2.4F) * 0.25F);
            this.wings[i].zRot -= side * s.air * 0.25F;
            this.feelers[i].xRot += Mth.sin(age * 0.11F + i * 1.7F) * 0.10F - s.air * 0.4F;
            this.feelers[i].yRot += Mth.sin(age * 0.07F + i * 2.3F) * 0.12F;
            // the thigh swings down and back, the shin opens
            this.thighs[i].xRot -= push * 0.75F;
            this.shins[i].xRot += push * 2.1F;
        }
        for (int i = 0; i < 4; i++) this.legs[i].xRot += s.air * (i < 2 ? -0.7F : 0.6F);
    }
}
