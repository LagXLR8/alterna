package com.huwng.alterna.client.fauna;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;

/** One block of fur on four flat feet. */
public class CavyModel extends FaunaModel<CritterRenderState> {
    private final ModelPart body = this.bone("body");
    private final ModelPart[] ears = this.bones("right_ear", "left_ear"), feet = this.bones("right_front_foot", "left_front_foot", "right_hind_foot", "left_hind_foot");

    CavyModel(ModelPart root) {
        super(root, CavyGeometry.BONES, CavyGeometry.CLEAR, false);
    }

    public static LayerDefinition createBodyLayer() {
        return CavyGeometry.create();
    }

    @Override
    public void setupAnim(CritterRenderState s) {
        super.setupAnim(s);
        float age = s.ageInTicks, walk = Math.min(1.0F, s.walkAnimationSpeed * 1.6F), at = s.walkAnimationPos * 1.9F, breath = Mth.sin(age * (s.rest > 0.5F ? 0.07F : 0.16F));
        this.body.y -= Math.abs(Mth.sin(at)) * 0.7F * walk;
        this.body.zRot += Mth.sin(at) * 0.07F * walk;
        this.body.xRot += Mth.cos(at * 2.0F) * 0.05F * walk - s.air * 0.6F + s.nibble * (0.16F + Mth.sin(age * 1.1F) * 0.03F);
        this.body.yRot += Mth.clamp(s.yRot, -30.0F, 30.0F) * Mth.DEG_TO_RAD * 0.35F * (1.0F - s.rest);
        this.body.xScale = 1.0F + s.rest * 0.08F + breath * 0.012F;
        this.body.yScale = 1.0F - s.rest * 0.14F + breath * 0.012F;
        for (int i = 0; i < 4; i++) {
            float step = at + (i == 0 || i == 3 ? 0.0F : Mth.PI);
            this.feet[i].z += Mth.sin(step) * 1.1F * walk;
            this.feet[i].y -= Math.max(0.0F, Mth.cos(step)) * 0.6F * walk;
            // flat out under it when it lies down
            this.feet[i].visible = s.rest < 0.6F;
        }
        float twitch = Math.max(0.0F, Mth.sin(age * 0.09F) - 0.93F) * 6.0F;
        for (int i = 0; i < 2; i++) this.ears[i].zRot += (i == 0 ? -1.0F : 1.0F) * (s.rest * 0.35F - Math.abs(s.air) * 0.5F + twitch * Mth.sin(age * 1.5F) * 0.5F);
    }
}
