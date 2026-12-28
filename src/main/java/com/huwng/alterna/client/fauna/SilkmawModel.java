package com.huwng.alterna.client.fauna;

import com.huwng.alterna.entity.wild.SilkmawEntity;
import java.util.Set;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Head and rings are put wherever the worm's body runs; only jaws, feelers and bristles move by themselves. */
public class SilkmawModel extends FaunaModel<SilkmawRenderState> {
    private final ModelPart[] rings = new ModelPart[SilkmawEntity.RINGS + 1], jaws = this.bones("jaw0", "jaw1", "jaw2", "jaw3"),
            mids = this.bones("jaw0_b", "jaw1_b", "jaw2_b", "jaw3_b"), tips = this.bones("jaw0_c", "jaw1_c", "jaw2_c", "jaw3_c"), feelers = this.bones("right_feeler", "left_feeler"), manes = this.bones("right_mane", "left_mane");
    private final ModelPart[] hairs = new ModelPart[SilkmawEntity.RINGS * 2];

    SilkmawModel(ModelPart root, boolean clear) {
        super(root, SilkmawGeometry.BONES, Set.of(), clear);
        this.rings[0] = this.bone("head");
        for (int i = 0; i < SilkmawEntity.RINGS; i++) {
            this.rings[i + 1] = this.bone("seg" + i);
            this.hairs[i * 2] = this.bone("seg" + i + "_hair_r");
            this.hairs[i * 2 + 1] = this.bone("seg" + i + "_hair_l");
        }
    }

    @Override
    public void setupAnim(SilkmawRenderState s) {
        super.setupAnim(s);
        float age = s.ageInTicks;
        for (int i = 0; i < this.rings.length; i++) {
            ModelPart p = this.rings[i];
            p.x = s.at[i * 5];
            p.y = s.at[i * 5 + 1];
            p.z = s.at[i * 5 + 2];
            p.xRot = s.at[i * 5 + 3];
            p.yRot = s.at[i * 5 + 4];
            p.zRot = 0.0F;
            // a wave runs down the body when it is hit, and a faint one all the time
            float swell = 1.0F + 0.03F * Mth.sin(age * 0.12F - i * 0.9F) + s.flinch * 0.10F * Mth.sin(age * 0.9F - i * 1.2F);
            p.xScale = p.yScale = swell;
        }
        // every jaw is turned about the mouth in the model, so one angle opens all four like a flower: 0 shut .. 1.15 flat
        for (int i = 0; i < 4; i++) {
            float angle = s.jaws * 1.45F + Mth.sin(age * 0.1F + i * 1.6F) * 0.04F;
            this.jaws[i].xRot = -angle;
            this.mids[i].xRot -= s.jaws * 0.14F;
            this.tips[i].xRot -= s.jaws * 0.14F;
        }
        for (int i = 0; i < 2; i++) {
            this.feelers[i].yRot += Mth.sin(age * 0.09F + i * 2.2F) * 0.3F;
            this.feelers[i].xRot += Mth.sin(age * 0.07F + i * 1.3F) * 0.25F;
            this.manes[i].xRot += Mth.sin(age * 0.06F + i) * 0.12F;
        }
        for (int i = 0; i < this.hairs.length; i++) this.hairs[i].yRot += Mth.sin(age * 0.08F + i * 0.7F) * 0.2F;
    }
}
