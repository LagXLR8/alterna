package com.huwng.alterna.client.fauna;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Written out from stiltcrab_baby.bbmodel - edit the model there, not here. */
public final class StiltcrabBabyGeometry {
    /** Every bone and the bone it hangs on. */
    static final String[][] BONES = {
            {"body", ""}, {"tuft", "body"}, {"head", "body"}, {"right_eye", "body"},
            {"left_eye", "body"}, {"leg0_r", "body"}, {"leg0_r_a", "leg0_r"}, {"leg0_r_b", "leg0_r_a"},
            {"leg0_r_tip", "leg0_r_b"}, {"leg0_l", "body"}, {"leg0_l_a", "leg0_l"}, {"leg0_l_b", "leg0_l_a"},
            {"leg0_l_tip", "leg0_l_b"}, {"leg1_r", "body"}, {"leg1_r_a", "leg1_r"}, {"leg1_r_b", "leg1_r_a"},
            {"leg1_r_tip", "leg1_r_b"}, {"leg1_l", "body"}, {"leg1_l_a", "leg1_l"}, {"leg1_l_b", "leg1_l_a"},
            {"leg1_l_tip", "leg1_l_b"}, {"leg2_r", "body"}, {"leg2_r_a", "leg2_r"}, {"leg2_r_b", "leg2_r_a"},
            {"leg2_r_tip", "leg2_r_b"}, {"leg2_l", "body"}, {"leg2_l_a", "leg2_l"}, {"leg2_l_b", "leg2_l_a"},
            {"leg2_l_tip", "leg2_l_b"}, {"leg3_r", "body"}, {"leg3_r_a", "leg3_r"}, {"leg3_r_b", "leg3_r_a"},
            {"leg3_r_tip", "leg3_r_b"}, {"leg3_l", "body"}, {"leg3_l_a", "leg3_l"}, {"leg3_l_b", "leg3_l_a"},
            {"leg3_l_tip", "leg3_l_b"}, {"right_arm", "body"}, {"right_claw", "right_arm"}, {"right_finger", "right_claw"},
            {"right_thumb", "right_claw"}, {"left_arm", "body"}, {"left_claw", "left_arm"}, {"left_finger", "left_claw"},
            {"left_thumb", "left_claw"}};

    private StiltcrabBabyGeometry() {}

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5F, -4F, -5F, 10F, 7F, 10F),
                PartPose.offsetAndRotation(0F, 10F, 0F, -0F, -0F, 0F));
        PartDefinition p_tuft = p_body.addOrReplaceChild("tuft", CubeListBuilder.create()
                .texOffs(40, 0).addBox(0F, -3F, -4F, 0F, 3F, 7F),
                PartPose.offsetAndRotation(0F, -4F, 0F, -0F, -0F, 0F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -1F, -5F, -0F, -0F, 0F));
        PartDefinition p_right_eye = p_body.addOrReplaceChild("right_eye", CubeListBuilder.create()
                .texOffs(54, 0).addBox(-2F, -3F, -2F, 4F, 4F, 3F),
                PartPose.offsetAndRotation(-2.9F, -2F, -4.6F, -0F, 0.1F, 0F));
        PartDefinition p_left_eye = p_body.addOrReplaceChild("left_eye", CubeListBuilder.create()
                .texOffs(54, 0).mirror().addBox(-2F, -3F, -2F, 4F, 4F, 3F).mirror(false),
                PartPose.offsetAndRotation(2.9F, -2F, -4.6F, -0F, -0.1F, 0F));
        PartDefinition p_leg0_r = p_body.addOrReplaceChild("leg0_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-4.4F, 0.4F, -3F, -0F, -0.72F, 0F));
        PartDefinition p_leg0_r_a = p_leg0_r.addOrReplaceChild("leg0_r_a", CubeListBuilder.create()
                .texOffs(68, 0).addBox(-11F, -1.5F, 0F, 12F, 3F, 0F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, 0.66F));
        PartDefinition p_leg0_r_b = p_leg0_r_a.addOrReplaceChild("leg0_r_b", CubeListBuilder.create()
                .texOffs(40, 10).addBox(-22F, -1.5F, 0.08F, 23F, 3F, 0F),
                PartPose.offsetAndRotation(-11F, 0F, 0F, -0F, -0F, -1.84F));
        PartDefinition p_leg0_r_tip = p_leg0_r_b.addOrReplaceChild("leg0_r_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-22F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg0_l = p_body.addOrReplaceChild("leg0_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(4.4F, 0.4F, -3F, -0F, 0.72F, 0F));
        PartDefinition p_leg0_l_a = p_leg0_l.addOrReplaceChild("leg0_l_a", CubeListBuilder.create()
                .texOffs(68, 0).mirror().addBox(-1F, -1.5F, 0F, 12F, 3F, 0F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, -0.66F));
        PartDefinition p_leg0_l_b = p_leg0_l_a.addOrReplaceChild("leg0_l_b", CubeListBuilder.create()
                .texOffs(40, 10).mirror().addBox(-1F, -1.5F, 0.08F, 23F, 3F, 0F).mirror(false),
                PartPose.offsetAndRotation(11F, 0F, 0F, -0F, -0F, 1.84F));
        PartDefinition p_leg0_l_tip = p_leg0_l_b.addOrReplaceChild("leg0_l_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(22F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg1_r = p_body.addOrReplaceChild("leg1_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-4.4F, 0.4F, -1F, -0F, -0.26F, 0F));
        PartDefinition p_leg1_r_a = p_leg1_r.addOrReplaceChild("leg1_r_a", CubeListBuilder.create()
                .texOffs(68, 0).addBox(-11F, -1.5F, 0F, 12F, 3F, 0F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, 0.66F));
        PartDefinition p_leg1_r_b = p_leg1_r_a.addOrReplaceChild("leg1_r_b", CubeListBuilder.create()
                .texOffs(40, 10).addBox(-22F, -1.5F, 0.08F, 23F, 3F, 0F),
                PartPose.offsetAndRotation(-11F, 0F, 0F, -0F, -0F, -1.84F));
        PartDefinition p_leg1_r_tip = p_leg1_r_b.addOrReplaceChild("leg1_r_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-22F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg1_l = p_body.addOrReplaceChild("leg1_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(4.4F, 0.4F, -1F, -0F, 0.26F, 0F));
        PartDefinition p_leg1_l_a = p_leg1_l.addOrReplaceChild("leg1_l_a", CubeListBuilder.create()
                .texOffs(68, 0).mirror().addBox(-1F, -1.5F, 0F, 12F, 3F, 0F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, -0.66F));
        PartDefinition p_leg1_l_b = p_leg1_l_a.addOrReplaceChild("leg1_l_b", CubeListBuilder.create()
                .texOffs(40, 10).mirror().addBox(-1F, -1.5F, 0.08F, 23F, 3F, 0F).mirror(false),
                PartPose.offsetAndRotation(11F, 0F, 0F, -0F, -0F, 1.84F));
        PartDefinition p_leg1_l_tip = p_leg1_l_b.addOrReplaceChild("leg1_l_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(22F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg2_r = p_body.addOrReplaceChild("leg2_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-4.4F, 0.4F, 1.2F, -0F, 0.22F, 0F));
        PartDefinition p_leg2_r_a = p_leg2_r.addOrReplaceChild("leg2_r_a", CubeListBuilder.create()
                .texOffs(68, 0).addBox(-11F, -1.5F, 0F, 12F, 3F, 0F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, 0.66F));
        PartDefinition p_leg2_r_b = p_leg2_r_a.addOrReplaceChild("leg2_r_b", CubeListBuilder.create()
                .texOffs(40, 10).addBox(-22F, -1.5F, 0.08F, 23F, 3F, 0F),
                PartPose.offsetAndRotation(-11F, 0F, 0F, -0F, -0F, -1.84F));
        PartDefinition p_leg2_r_tip = p_leg2_r_b.addOrReplaceChild("leg2_r_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-22F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg2_l = p_body.addOrReplaceChild("leg2_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(4.4F, 0.4F, 1.2F, -0F, -0.22F, 0F));
        PartDefinition p_leg2_l_a = p_leg2_l.addOrReplaceChild("leg2_l_a", CubeListBuilder.create()
                .texOffs(68, 0).mirror().addBox(-1F, -1.5F, 0F, 12F, 3F, 0F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, -0.66F));
        PartDefinition p_leg2_l_b = p_leg2_l_a.addOrReplaceChild("leg2_l_b", CubeListBuilder.create()
                .texOffs(40, 10).mirror().addBox(-1F, -1.5F, 0.08F, 23F, 3F, 0F).mirror(false),
                PartPose.offsetAndRotation(11F, 0F, 0F, -0F, -0F, 1.84F));
        PartDefinition p_leg2_l_tip = p_leg2_l_b.addOrReplaceChild("leg2_l_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(22F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg3_r = p_body.addOrReplaceChild("leg3_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-4.4F, 0.4F, 3.4F, -0F, 0.7F, 0F));
        PartDefinition p_leg3_r_a = p_leg3_r.addOrReplaceChild("leg3_r_a", CubeListBuilder.create()
                .texOffs(68, 0).addBox(-11F, -1.5F, 0F, 12F, 3F, 0F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, 0.66F));
        PartDefinition p_leg3_r_b = p_leg3_r_a.addOrReplaceChild("leg3_r_b", CubeListBuilder.create()
                .texOffs(40, 10).addBox(-22F, -1.5F, 0.08F, 23F, 3F, 0F),
                PartPose.offsetAndRotation(-11F, 0F, 0F, -0F, -0F, -1.84F));
        PartDefinition p_leg3_r_tip = p_leg3_r_b.addOrReplaceChild("leg3_r_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-22F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg3_l = p_body.addOrReplaceChild("leg3_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(4.4F, 0.4F, 3.4F, -0F, -0.7F, 0F));
        PartDefinition p_leg3_l_a = p_leg3_l.addOrReplaceChild("leg3_l_a", CubeListBuilder.create()
                .texOffs(68, 0).mirror().addBox(-1F, -1.5F, 0F, 12F, 3F, 0F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, -0.66F));
        PartDefinition p_leg3_l_b = p_leg3_l_a.addOrReplaceChild("leg3_l_b", CubeListBuilder.create()
                .texOffs(40, 10).mirror().addBox(-1F, -1.5F, 0.08F, 23F, 3F, 0F).mirror(false),
                PartPose.offsetAndRotation(11F, 0F, 0F, -0F, -0F, 1.84F));
        PartDefinition p_leg3_l_tip = p_leg3_l_b.addOrReplaceChild("leg3_l_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(22F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_right_arm = p_body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(40, 13).addBox(-1F, -1F, -6F, 2F, 2F, 7F),
                PartPose.offsetAndRotation(-3.4F, 1.4F, -4.4F, 0.35F, 0.55F, 0F));
        PartDefinition p_right_claw = p_right_arm.addOrReplaceChild("right_claw", CubeListBuilder.create()
                .texOffs(58, 13).addBox(-1.5F, -1.5F, -4F, 3F, 3F, 5F),
                PartPose.offsetAndRotation(0F, 0F, -5.6F, 0.35F, -0.55F, 0F));
        PartDefinition p_right_finger = p_right_claw.addOrReplaceChild("right_finger", CubeListBuilder.create()
                .texOffs(86, 3).addBox(0F, -1F, -4F, 0F, 2F, 4F),
                PartPose.offsetAndRotation(0F, -0.6F, -3.8F, -0.15F, -0F, 0F));
        PartDefinition p_right_thumb = p_right_claw.addOrReplaceChild("right_thumb", CubeListBuilder.create()
                .texOffs(86, 9).addBox(0F, -1F, -3F, 0F, 2F, 3F),
                PartPose.offsetAndRotation(0F, 0.9F, -3.8F, 0.2F, -0F, 0F));
        PartDefinition p_left_arm = p_body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(40, 13).mirror().addBox(-1F, -1F, -6F, 2F, 2F, 7F).mirror(false),
                PartPose.offsetAndRotation(3.4F, 1.4F, -4.4F, 0.35F, -0.55F, 0F));
        PartDefinition p_left_claw = p_left_arm.addOrReplaceChild("left_claw", CubeListBuilder.create()
                .texOffs(58, 13).mirror().addBox(-1.5F, -1.5F, -4F, 3F, 3F, 5F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, -5.6F, 0.35F, 0.55F, 0F));
        PartDefinition p_left_finger = p_left_claw.addOrReplaceChild("left_finger", CubeListBuilder.create()
                .texOffs(86, 3).mirror().addBox(0F, -1F, -4F, 0F, 2F, 4F).mirror(false),
                PartPose.offsetAndRotation(0F, -0.6F, -3.8F, -0.15F, -0F, 0F));
        PartDefinition p_left_thumb = p_left_claw.addOrReplaceChild("left_thumb", CubeListBuilder.create()
                .texOffs(86, 9).mirror().addBox(0F, -1F, -3F, 0F, 2F, 3F).mirror(false),
                PartPose.offsetAndRotation(0F, 0.9F, -3.8F, 0.2F, -0F, 0F));
        return LayerDefinition.create(mesh, 96, 64);
    }
}
