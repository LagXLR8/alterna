package com.huwng.alterna.client.fauna;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Written out from marbleback.bbmodel - edit the model there, not here. */
public final class MarblebackGeometry {
    /** Every bone and the bone it hangs on. */
    static final String[][] BONES = {
            {"body", ""}, {"right_plate", "body"}, {"left_plate", "body"}, {"spines_back", "body"},
            {"spines_r", "body"}, {"spines_l", "body"}, {"head", "body"}, {"right_mandible", "head"},
            {"left_mandible", "head"}, {"right_eye_feeler", "head"}, {"left_eye_feeler", "head"}, {"right_eye", "body"},
            {"left_eye", "body"}, {"leg0_r", "body"}, {"leg0_r_a", "leg0_r"}, {"leg0_r_b", "leg0_r_a"},
            {"leg0_r_tip", "leg0_r_b"}, {"leg0_l", "body"}, {"leg0_l_a", "leg0_l"}, {"leg0_l_b", "leg0_l_a"},
            {"leg0_l_tip", "leg0_l_b"}, {"leg1_r", "body"}, {"leg1_r_a", "leg1_r"}, {"leg1_r_b", "leg1_r_a"},
            {"leg1_r_tip", "leg1_r_b"}, {"leg1_l", "body"}, {"leg1_l_a", "leg1_l"}, {"leg1_l_b", "leg1_l_a"},
            {"leg1_l_tip", "leg1_l_b"}, {"leg2_r", "body"}, {"leg2_r_a", "leg2_r"}, {"leg2_r_b", "leg2_r_a"},
            {"leg2_r_tip", "leg2_r_b"}, {"leg2_l", "body"}, {"leg2_l_a", "leg2_l"}, {"leg2_l_b", "leg2_l_a"},
            {"leg2_l_tip", "leg2_l_b"}, {"right_arm", "body"}, {"right_claw", "right_arm"}, {"right_claw_spines", "right_claw"},
            {"right_finger", "right_claw"}, {"right_finger_teeth", "right_finger"}, {"right_thumb", "right_claw"}, {"right_thumb_teeth", "right_thumb"},
            {"left_arm", "body"}, {"left_claw", "left_arm"}, {"left_claw_spines", "left_claw"}, {"left_finger", "left_claw"},
            {"left_thumb", "left_claw"}};

    private MarblebackGeometry() {}

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-16F, -7F, -10F, 32F, 10F, 24F)
                .texOffs(112, 0).addBox(-11F, -9F, -5F, 22F, 3F, 16F)
                .texOffs(0, 34).addBox(-12F, 2F, -7F, 24F, 4F, 19F),
                PartPose.offsetAndRotation(-0F, 5F, 0F, -0F, -0F, 0F));
        PartDefinition p_right_plate = p_body.addOrReplaceChild("right_plate", CubeListBuilder.create()
                .texOffs(112, 19).addBox(-5F, -3.5F, -9F, 8F, 8F, 16F),
                PartPose.offsetAndRotation(-14F, -3F, -3F, -0F, -0F, -0.1F));
        PartDefinition p_left_plate = p_body.addOrReplaceChild("left_plate", CubeListBuilder.create()
                .texOffs(112, 19).mirror().addBox(-3F, -3.5F, -9F, 8F, 8F, 16F).mirror(false),
                PartPose.offsetAndRotation(14F, -3F, -3F, -0F, -0F, 0.1F));
        PartDefinition p_spines_back = p_body.addOrReplaceChild("spines_back", CubeListBuilder.create()
                .texOffs(86, 43).addBox(-15F, -5F, 0F, 30F, 5F, 0F),
                PartPose.offsetAndRotation(0F, -7F, 13F, -0.35F, -0F, 0F));
        PartDefinition p_spines_r = p_body.addOrReplaceChild("spines_r", CubeListBuilder.create()
                .texOffs(160, 19).addBox(0F, -5F, -9F, 0F, 5F, 16F),
                PartPose.offsetAndRotation(-17.5F, -6F, -3F, -0F, -0F, -0.3F));
        PartDefinition p_spines_l = p_body.addOrReplaceChild("spines_l", CubeListBuilder.create()
                .texOffs(160, 19).mirror().addBox(0F, -5F, -9F, 0F, 5F, 16F).mirror(false),
                PartPose.offsetAndRotation(17.5F, -6F, -3F, -0F, -0F, 0.3F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(146, 43).addBox(-7F, -3F, -3F, 14F, 9F, 5F),
                PartPose.offsetAndRotation(0F, -1F, -9F, -0F, -0F, 0F));
        PartDefinition p_right_mandible = p_head.addOrReplaceChild("right_mandible", CubeListBuilder.create()
                .texOffs(86, 48).addBox(-1.5F, 0F, -2F, 3F, 6F, 2F),
                PartPose.offsetAndRotation(-2.8F, -1F, -3.2F, -0.08F, -0F, 0.28F));
        PartDefinition p_left_mandible = p_head.addOrReplaceChild("left_mandible", CubeListBuilder.create()
                .texOffs(86, 48).mirror().addBox(-1.5F, 0F, -2F, 3F, 6F, 2F).mirror(false),
                PartPose.offsetAndRotation(2.8F, -1F, -3.2F, -0.08F, -0F, -0.28F));
        PartDefinition p_right_eye_feeler = p_head.addOrReplaceChild("right_eye_feeler", CubeListBuilder.create()
                .texOffs(128, 48).addBox(0F, -6F, -7F, 0F, 7F, 7F),
                PartPose.offsetAndRotation(-1.6F, -3F, -3F, -0.2F, 0.3F, 0F));
        PartDefinition p_left_eye_feeler = p_head.addOrReplaceChild("left_eye_feeler", CubeListBuilder.create()
                .texOffs(128, 48).mirror().addBox(0F, -6F, -7F, 0F, 7F, 7F).mirror(false),
                PartPose.offsetAndRotation(1.6F, -3F, -3F, -0.2F, -0.3F, 0F));
        PartDefinition p_right_eye = p_body.addOrReplaceChild("right_eye", CubeListBuilder.create()
                .texOffs(96, 48).addBox(-1.5F, -1F, -2F, 3F, 3F, 3F)
                .texOffs(108, 48).addBox(-2.5F, -5F, -4F, 5F, 5F, 5F),
                PartPose.offsetAndRotation(-6.5F, -5F, -10F, -0F, 0.1F, 0F));
        PartDefinition p_left_eye = p_body.addOrReplaceChild("left_eye", CubeListBuilder.create()
                .texOffs(96, 48).mirror().addBox(-1.5F, -1F, -2F, 3F, 3F, 3F).mirror(false)
                .texOffs(108, 48).mirror().addBox(-2.5F, -5F, -4F, 5F, 5F, 5F).mirror(false),
                PartPose.offsetAndRotation(6.5F, -5F, -10F, -0F, -0.1F, 0F));
        PartDefinition p_leg0_r = p_body.addOrReplaceChild("leg0_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-12F, 2F, -3F, -0F, -0.4F, 0F));
        PartDefinition p_leg0_r_a = p_leg0_r.addOrReplaceChild("leg0_r_a", CubeListBuilder.create()
                .texOffs(0, 57).addBox(-14F, -3F, -3.5F, 16F, 6F, 7F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, 0.42F));
        PartDefinition p_leg0_r_b = p_leg0_r_a.addOrReplaceChild("leg0_r_b", CubeListBuilder.create()
                .texOffs(46, 57).addBox(-7F, -3F, -3.6F, 10F, 6F, 7F)
                .texOffs(142, 57).addBox(-19F, -3.5F, -4F, 12F, 7F, 8F)
                .texOffs(80, 57).addBox(-26F, -2.5F, -2.5F, 7F, 5F, 5F),
                PartPose.offsetAndRotation(-14F, 0F, 0F, -0F, -0F, -1.482F));
        PartDefinition p_leg0_r_tip = p_leg0_r_b.addOrReplaceChild("leg0_r_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-26F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg0_l = p_body.addOrReplaceChild("leg0_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(12F, 2F, -3F, -0F, 0.4F, 0F));
        PartDefinition p_leg0_l_a = p_leg0_l.addOrReplaceChild("leg0_l_a", CubeListBuilder.create()
                .texOffs(0, 57).mirror().addBox(-2F, -3F, -3.5F, 16F, 6F, 7F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, -0.42F));
        PartDefinition p_leg0_l_b = p_leg0_l_a.addOrReplaceChild("leg0_l_b", CubeListBuilder.create()
                .texOffs(46, 57).mirror().addBox(-3F, -3F, -3.4F, 10F, 6F, 7F).mirror(false)
                .texOffs(142, 57).mirror().addBox(7F, -3.5F, -4F, 12F, 7F, 8F).mirror(false)
                .texOffs(80, 57).mirror().addBox(19F, -2.5F, -2.5F, 7F, 5F, 5F).mirror(false),
                PartPose.offsetAndRotation(14F, 0F, 0F, -0F, -0F, 1.482F));
        PartDefinition p_leg0_l_tip = p_leg0_l_b.addOrReplaceChild("leg0_l_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(26F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg1_r = p_body.addOrReplaceChild("leg1_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-12F, 2F, 4F, -0F, 0.05F, 0F));
        PartDefinition p_leg1_r_a = p_leg1_r.addOrReplaceChild("leg1_r_a", CubeListBuilder.create()
                .texOffs(0, 57).addBox(-14F, -3F, -3.5F, 16F, 6F, 7F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, 0.42F));
        PartDefinition p_leg1_r_b = p_leg1_r_a.addOrReplaceChild("leg1_r_b", CubeListBuilder.create()
                .texOffs(46, 57).addBox(-7F, -3F, -3.6F, 10F, 6F, 7F)
                .texOffs(142, 57).addBox(-19F, -3.5F, -4F, 12F, 7F, 8F)
                .texOffs(80, 57).addBox(-26F, -2.5F, -2.5F, 7F, 5F, 5F),
                PartPose.offsetAndRotation(-14F, 0F, 0F, -0F, -0F, -1.482F));
        PartDefinition p_leg1_r_tip = p_leg1_r_b.addOrReplaceChild("leg1_r_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-26F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg1_l = p_body.addOrReplaceChild("leg1_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(12F, 2F, 4F, -0F, -0.05F, 0F));
        PartDefinition p_leg1_l_a = p_leg1_l.addOrReplaceChild("leg1_l_a", CubeListBuilder.create()
                .texOffs(0, 57).mirror().addBox(-2F, -3F, -3.5F, 16F, 6F, 7F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, -0.42F));
        PartDefinition p_leg1_l_b = p_leg1_l_a.addOrReplaceChild("leg1_l_b", CubeListBuilder.create()
                .texOffs(46, 57).mirror().addBox(-3F, -3F, -3.4F, 10F, 6F, 7F).mirror(false)
                .texOffs(142, 57).mirror().addBox(7F, -3.5F, -4F, 12F, 7F, 8F).mirror(false)
                .texOffs(80, 57).mirror().addBox(19F, -2.5F, -2.5F, 7F, 5F, 5F).mirror(false),
                PartPose.offsetAndRotation(14F, 0F, 0F, -0F, -0F, 1.482F));
        PartDefinition p_leg1_l_tip = p_leg1_l_b.addOrReplaceChild("leg1_l_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(26F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg2_r = p_body.addOrReplaceChild("leg2_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-12F, 2F, 10F, -0F, 0.55F, 0F));
        PartDefinition p_leg2_r_a = p_leg2_r.addOrReplaceChild("leg2_r_a", CubeListBuilder.create()
                .texOffs(0, 57).addBox(-14F, -3F, -3.5F, 16F, 6F, 7F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, 0.42F));
        PartDefinition p_leg2_r_b = p_leg2_r_a.addOrReplaceChild("leg2_r_b", CubeListBuilder.create()
                .texOffs(46, 57).addBox(-7F, -3F, -3.4F, 10F, 6F, 7F)
                .texOffs(142, 57).addBox(-19F, -3.5F, -4F, 12F, 7F, 8F)
                .texOffs(80, 57).addBox(-26F, -2.5F, -2.5F, 7F, 5F, 5F),
                PartPose.offsetAndRotation(-14F, 0F, 0F, -0F, -0F, -1.482F));
        PartDefinition p_leg2_r_tip = p_leg2_r_b.addOrReplaceChild("leg2_r_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-26F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg2_l = p_body.addOrReplaceChild("leg2_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(12F, 2F, 10F, -0F, -0.55F, 0F));
        PartDefinition p_leg2_l_a = p_leg2_l.addOrReplaceChild("leg2_l_a", CubeListBuilder.create()
                .texOffs(0, 57).mirror().addBox(-2F, -3F, -3.5F, 16F, 6F, 7F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, -0.42F));
        PartDefinition p_leg2_l_b = p_leg2_l_a.addOrReplaceChild("leg2_l_b", CubeListBuilder.create()
                .texOffs(46, 57).mirror().addBox(-3F, -3F, -3.4F, 10F, 6F, 7F).mirror(false)
                .texOffs(142, 57).mirror().addBox(7F, -3.5F, -4F, 12F, 7F, 8F).mirror(false)
                .texOffs(80, 57).mirror().addBox(19F, -2.5F, -2.5F, 7F, 5F, 5F).mirror(false),
                PartPose.offsetAndRotation(14F, 0F, 0F, -0F, -0F, 1.482F));
        PartDefinition p_leg2_l_tip = p_leg2_l_b.addOrReplaceChild("leg2_l_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(26F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_right_arm = p_body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(104, 62).addBox(-3.5F, -3.5F, -10F, 7F, 7F, 11F),
                PartPose.offsetAndRotation(-12F, 1F, -8F, 0.1F, 0.62F, 0F));
        PartDefinition p_right_claw = p_right_arm.addOrReplaceChild("right_claw", CubeListBuilder.create()
                .texOffs(0, 70).addBox(-6F, -6F, -15F, 12F, 13F, 16F),
                PartPose.offsetAndRotation(0F, 0F, -9F, 0.05F, -1.25F, 0F));
        PartDefinition p_right_claw_spines = p_right_claw.addOrReplaceChild("right_claw_spines", CubeListBuilder.create()
                .texOffs(56, 70).addBox(0F, -4F, -14F, 0F, 4F, 14F),
                PartPose.offsetAndRotation(0F, -6F, 0F, -0F, -0F, 0F));
        PartDefinition p_right_finger = p_right_claw.addOrReplaceChild("right_finger", CubeListBuilder.create()
                .texOffs(140, 72).addBox(-4F, -3F, -14F, 8F, 6F, 15F),
                PartPose.offsetAndRotation(0F, -2F, -14.5F, -0.12F, -0F, 0F));
        PartDefinition p_right_finger_teeth = p_right_finger.addOrReplaceChild("right_finger_teeth", CubeListBuilder.create()
                .texOffs(84, 80).addBox(-3.4F, 0F, -13F, 0F, 2F, 12F)
                .texOffs(108, 80).addBox(3.4F, 0F, -13F, 0F, 2F, 12F),
                PartPose.offsetAndRotation(0F, 2.8F, 0F, -0F, -0F, 0F));
        PartDefinition p_right_thumb = p_right_claw.addOrReplaceChild("right_thumb", CubeListBuilder.create()
                .texOffs(132, 93).addBox(-3.5F, -1.5F, -12F, 7F, 4F, 13F),
                PartPose.offsetAndRotation(0F, 4F, -14.5F, 0.14F, -0F, 0F));
        PartDefinition p_right_thumb_teeth = p_right_thumb.addOrReplaceChild("right_thumb_teeth", CubeListBuilder.create()
                .texOffs(56, 88).addBox(-3F, -2F, -11F, 0F, 2F, 10F)
                .texOffs(172, 93).addBox(3F, -2F, -11F, 0F, 2F, 10F),
                PartPose.offsetAndRotation(0F, -1.4F, 0F, -0F, -0F, 0F));
        PartDefinition p_left_arm = p_body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(76, 94).addBox(-3.5F, -3.5F, -10F, 7F, 7F, 11F),
                PartPose.offsetAndRotation(12F, 1F, -8F, 0.1F, -0.55F, 0F));
        PartDefinition p_left_claw = p_left_arm.addOrReplaceChild("left_claw", CubeListBuilder.create()
                .texOffs(0, 99).addBox(-7F, -7F, -13F, 14F, 12F, 14F),
                PartPose.offsetAndRotation(0F, 0F, -9F, 0.75F, 0.35F, 0F));
        PartDefinition p_left_claw_spines = p_left_claw.addOrReplaceChild("left_claw_spines", CubeListBuilder.create()
                .texOffs(112, 110).addBox(0F, -4F, -12F, 0F, 4F, 12F),
                PartPose.offsetAndRotation(0F, -7F, 0F, -0F, -0F, 0F));
        PartDefinition p_left_finger = p_left_claw.addOrReplaceChild("left_finger", CubeListBuilder.create()
                .texOffs(136, 110).addBox(-3F, -4F, -9F, 5F, 7F, 10F),
                PartPose.offsetAndRotation(-2.5F, 0F, -12F, -0F, -0.1F, 0F));
        PartDefinition p_left_thumb = p_left_claw.addOrReplaceChild("left_thumb", CubeListBuilder.create()
                .texOffs(166, 110).addBox(-2F, -3F, -8F, 4F, 6F, 9F),
                PartPose.offsetAndRotation(3.5F, 1F, -12F, -0F, 0.14F, 0F));
        return LayerDefinition.create(mesh, 192, 192);
    }
}
