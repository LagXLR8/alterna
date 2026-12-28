package com.huwng.alterna.client.fauna;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;

/** Both dragonflies: four wings beating out of step, a tail that lags behind, legs tucked away in flight. */
public class DragonflyModel extends FaunaModel<DragonflyRenderState> {
    private final ModelPart body, head, sac;
    private final ModelPart[] wings, tail, legs, shins, eggs;
    private final boolean mother;

    private DragonflyModel(ModelPart root, boolean mother, boolean clearOnly) {
        super(root, mother ? AtomicDragonflyGeometry.BONES : RiftDarterGeometry.BONES, mother ? AtomicDragonflyGeometry.CLEAR : RiftDarterGeometry.CLEAR, clearOnly);
        this.mother = mother;
        this.body = this.bone("body");
        this.head = this.bone("head");
        this.sac = this.bone("sac");
        this.wings = this.bones("right_fore_wing", "left_fore_wing", "right_hind_wing", "left_hind_wing");
        this.tail = this.bones("tail1", "tail2", "tail3", "tail4", "tail5", "tail6");
        this.legs = this.bones("leg0_r", "leg0_l", "leg1_r", "leg1_l", "leg2_r", "leg2_l");
        this.shins = this.bones("leg0_r_shin", "leg0_l_shin", "leg1_r_shin", "leg1_l_shin", "leg2_r_shin", "leg2_l_shin");
        this.eggs = this.bones("egg0", "egg1", "egg2", "egg3", "egg4", "egg5", "egg6", "egg7", "egg8", "egg9");
    }

    static DragonflyModel darter(ModelPart root, boolean clearOnly) {
        return new DragonflyModel(root, false, clearOnly);
    }

    static DragonflyModel mother(ModelPart root, boolean clearOnly) {
        return new DragonflyModel(root, true, clearOnly);
    }

    public static LayerDefinition createDarter() {
        return RiftDarterGeometry.create();
    }

    public static LayerDefinition createMother() {
        return AtomicDragonflyGeometry.create();
    }

    @Override
    public void setupAnim(DragonflyRenderState s) {
        super.setupAnim(s);
        float fly = 1.0F - s.perch, age = s.ageInTicks;
        this.body.xRot += s.pitch * fly;
        this.body.zRot += s.roll * fly;
        this.body.y += Mth.sin(age * 0.35F) * 0.5F * fly;
        this.head.xRot += s.xRot * Mth.DEG_TO_RAD * 0.6F - s.pitch * 0.7F * fly;
        this.head.yRot += Mth.clamp(s.yRot, -50.0F, 50.0F) * Mth.DEG_TO_RAD * 0.7F;
        this.head.zRot -= s.roll * 0.6F * fly;
        for (int i = 0; i < 4; i++) {
            float side = i % 2 == 0 ? 1.0F : -1.0F;                      // + lifts the right wing
            float beat = Mth.sin(s.buzz + (i < 2 ? 0.0F : 2.0F)) * (this.mother ? 0.55F : 0.75F);
            float rest = (i < 2 ? -0.30F : -0.12F) + Mth.sin(age * 0.06F + i) * 0.03F;
            this.wings[i].zRot += side * Mth.lerp(s.perch, beat - (this.mother ? 0.1F : 0.2F), rest);
        }
        for (int i = 0; i < 6; i++) {
            this.tail[i].xRot += Mth.sin(age * 0.12F - i * 0.7F) * 0.035F - s.pitch * (this.mother ? 0.25F : 0.10F) * fly;
            this.tail[i].yRot += Mth.sin(age * 0.09F - i * 0.8F) * 0.03F - s.roll * 0.06F * fly;
        }
        for (int i = 0; i < 6; i++) {
            float side = i % 2 == 0 ? 1.0F : -1.0F;
            this.legs[i].xRot += fly * (this.mother ? 0.35F + s.pitch : 0.8F) + Mth.sin(age * 0.11F + i * 1.3F) * 0.05F;
            this.legs[i].zRot += side * s.perch * 0.35F;
            this.shins[i].xRot += fly * 0.35F;
        }
        if (this.mother) {
            float full = s.eggs;
            this.sac.xScale = this.sac.zScale = Mth.lerp(full, 0.62F, 1.0F) + Mth.sin(age * 0.1F) * 0.012F;
            this.sac.yScale = Mth.lerp(full, 0.45F, 1.0F) - Mth.sin(age * 0.1F) * 0.012F;
            for (int i = 0; i < this.eggs.length; i++) {
                float k = Mth.clamp(full * this.eggs.length - i, 0.0F, 1.0F);
                this.eggs[i].visible = k > 0.02F;
                scale(this.eggs[i], k * (1.0F + Mth.sin(age * 0.13F + i * 1.7F) * 0.03F));
            }
        }
    }
}
