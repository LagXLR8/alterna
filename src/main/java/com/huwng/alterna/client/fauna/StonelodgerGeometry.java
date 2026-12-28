package com.huwng.alterna.client.fauna;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Written out from stonelodger.bbmodel - edit the model there, not here. */
public final class StonelodgerGeometry {
    /** Every bone and the bone it hangs on. */
    static final String[][] BONES = {
            {"body", ""}, {"head", "body"}, {"left_feeler", "head"}, {"right_feeler", "head"},
            {"shell", "body"}, {"shell_lip", "shell"}, {"leg0_r", "body"}, {"leg0_r_a", "leg0_r"},
            {"leg0_r_b", "leg0_r_a"}, {"leg0_r_saw2", "leg0_r_b"}, {"leg0_r_tip", "leg0_r_b"}, {"leg0_r_saw", "leg0_r_a"},
            {"leg0_l", "body"}, {"leg0_l_a", "leg0_l"}, {"leg0_l_b", "leg0_l_a"}, {"leg0_l_saw2", "leg0_l_b"},
            {"leg0_l_tip", "leg0_l_b"}, {"leg0_l_saw", "leg0_l_a"}, {"leg1_r", "body"}, {"leg1_r_a", "leg1_r"},
            {"leg1_r_b", "leg1_r_a"}, {"leg1_r_saw2", "leg1_r_b"}, {"leg1_r_tip", "leg1_r_b"}, {"leg1_r_saw", "leg1_r_a"},
            {"leg1_l", "body"}, {"leg1_l_a", "leg1_l"}, {"leg1_l_b", "leg1_l_a"}, {"leg1_l_saw2", "leg1_l_b"},
            {"leg1_l_tip", "leg1_l_b"}, {"leg1_l_saw", "leg1_l_a"}, {"leg2_r", "body"}, {"leg2_r_a", "leg2_r"},
            {"leg2_r_b", "leg2_r_a"}, {"leg2_r_saw2", "leg2_r_b"}, {"leg2_r_tip", "leg2_r_b"}, {"leg2_r_saw", "leg2_r_a"},
            {"leg2_l", "body"}, {"leg2_l_a", "leg2_l"}, {"leg2_l_b", "leg2_l_a"}, {"leg2_l_saw2", "leg2_l_b"},
            {"leg2_l_tip", "leg2_l_b"}, {"leg2_l_saw", "leg2_l_a"}, {"right_arm", "body"}, {"right_arm_saw", "right_arm"},
            {"right_claw", "right_arm"}, {"right_finger", "right_claw"}, {"right_finger_saw", "right_finger"}, {"right_thumb", "right_claw"},
            {"right_thumb_saw", "right_thumb"}, {"left_arm", "body"}, {"left_arm_saw", "left_arm"}, {"left_claw", "left_arm"},
            {"left_finger", "left_claw"}, {"left_thumb", "left_claw"}};

    private StonelodgerGeometry() {}

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-7F, -4F, -8F, 14F, 8F, 17F)
                .texOffs(62, 0).addBox(-5F, 3F, -5F, 10F, 3F, 12F),
                PartPose.offsetAndRotation(-0F, -1F, 0F, -0F, -0F, 0F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(106, 0).addBox(-6F, -3F, -4F, 12F, 7F, 5F)
                .texOffs(140, 0).addBox(-6.9F, -5F, -6F, 14F, 3F, 7F),
                PartPose.offsetAndRotation(0F, -1F, -7F, -0F, -0F, 0F));
        PartDefinition p_left_feeler = p_head.addOrReplaceChild("left_feeler", CubeListBuilder.create()
                .texOffs(140, 10).addBox(0F, -11F, -10F, 0F, 12F, 10F),
                PartPose.offsetAndRotation(4F, -4F, -5F, -0F, -0.35F, 0F));
        PartDefinition p_right_feeler = p_head.addOrReplaceChild("right_feeler", CubeListBuilder.create()
                .texOffs(160, 10).addBox(0F, -6F, -8F, 0F, 7F, 8F),
                PartPose.offsetAndRotation(-4F, -4F, -5F, -0.2F, 0.45F, 0F));
        PartDefinition p_shell = p_body.addOrReplaceChild("shell", CubeListBuilder.create()
                .texOffs(0, 25).addBox(-11F, -20F, -5F, 22F, 22F, 22F),
                PartPose.offsetAndRotation(0F, -3F, 6F, -0.2F, 0.1F, 0.07F));
        PartDefinition p_shell_lip = p_shell.addOrReplaceChild("shell_lip", CubeListBuilder.create()
                .texOffs(88, 15).addBox(-9F, -9F, -2F, 18F, 10F, 3F, new CubeDeformation(0.08F)),
                PartPose.offsetAndRotation(0F, 1F, -5F, -0F, -0F, 0F));
        PartDefinition p_leg0_r = p_body.addOrReplaceChild("leg0_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-6F, 1F, -4F, -0F, -0.55F, 0F));
        PartDefinition p_leg0_r_a = p_leg0_r.addOrReplaceChild("leg0_r_a", CubeListBuilder.create()
                .texOffs(88, 28).addBox(-19F, -2.5F, -3F, 20F, 5F, 6F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, 0.5F));
        PartDefinition p_leg0_r_b = p_leg0_r_a.addOrReplaceChild("leg0_r_b", CubeListBuilder.create()
                .texOffs(88, 39).addBox(-19F, -2.5F, -3.1F, 21F, 5F, 6F)
                .texOffs(142, 32).addBox(-37F, -2F, -2F, 20F, 4F, 4F),
                PartPose.offsetAndRotation(-19F, 0F, 0F, -0F, -0F, -1.608F));
        PartDefinition p_leg0_r_saw2 = p_leg0_r_b.addOrReplaceChild("leg0_r_saw2", CubeListBuilder.create()
                .texOffs(142, 44).addBox(-17F, -3F, 0F, 16F, 4F, 0F),
                PartPose.offsetAndRotation(0F, -2.5F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg0_r_tip = p_leg0_r_b.addOrReplaceChild("leg0_r_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-37F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg0_r_saw = p_leg0_r_a.addOrReplaceChild("leg0_r_saw", CubeListBuilder.create()
                .texOffs(142, 40).addBox(-18F, -3F, 0F, 17F, 4F, 0F),
                PartPose.offsetAndRotation(0F, -2.5F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg0_l = p_body.addOrReplaceChild("leg0_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(6F, 1F, -4F, -0F, 0.55F, 0F));
        PartDefinition p_leg0_l_a = p_leg0_l.addOrReplaceChild("leg0_l_a", CubeListBuilder.create()
                .texOffs(88, 28).mirror().addBox(-1F, -2.5F, -3F, 20F, 5F, 6F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, -0.5F));
        PartDefinition p_leg0_l_b = p_leg0_l_a.addOrReplaceChild("leg0_l_b", CubeListBuilder.create()
                .texOffs(88, 39).mirror().addBox(-2F, -2.5F, -3.1F, 21F, 5F, 6F).mirror(false)
                .texOffs(142, 32).mirror().addBox(17F, -2F, -2F, 20F, 4F, 4F).mirror(false),
                PartPose.offsetAndRotation(19F, 0F, 0F, -0F, -0F, 1.608F));
        PartDefinition p_leg0_l_saw2 = p_leg0_l_b.addOrReplaceChild("leg0_l_saw2", CubeListBuilder.create()
                .texOffs(142, 44).mirror().addBox(1F, -3F, 0F, 16F, 4F, 0F).mirror(false),
                PartPose.offsetAndRotation(0F, -2.5F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg0_l_tip = p_leg0_l_b.addOrReplaceChild("leg0_l_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(37F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg0_l_saw = p_leg0_l_a.addOrReplaceChild("leg0_l_saw", CubeListBuilder.create()
                .texOffs(142, 40).mirror().addBox(1F, -3F, 0F, 17F, 4F, 0F).mirror(false),
                PartPose.offsetAndRotation(0F, -2.5F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg1_r = p_body.addOrReplaceChild("leg1_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-6F, 1F, 2F, -0F, -0.05F, 0F));
        PartDefinition p_leg1_r_a = p_leg1_r.addOrReplaceChild("leg1_r_a", CubeListBuilder.create()
                .texOffs(88, 28).addBox(-19F, -2.5F, -3F, 20F, 5F, 6F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, 0.5F));
        PartDefinition p_leg1_r_b = p_leg1_r_a.addOrReplaceChild("leg1_r_b", CubeListBuilder.create()
                .texOffs(88, 39).addBox(-19F, -2.5F, -3.1F, 21F, 5F, 6F)
                .texOffs(142, 32).addBox(-37F, -2F, -2F, 20F, 4F, 4F),
                PartPose.offsetAndRotation(-19F, 0F, 0F, -0F, -0F, -1.608F));
        PartDefinition p_leg1_r_saw2 = p_leg1_r_b.addOrReplaceChild("leg1_r_saw2", CubeListBuilder.create()
                .texOffs(142, 44).addBox(-17F, -3F, 0F, 16F, 4F, 0F),
                PartPose.offsetAndRotation(0F, -2.5F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg1_r_tip = p_leg1_r_b.addOrReplaceChild("leg1_r_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-37F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg1_r_saw = p_leg1_r_a.addOrReplaceChild("leg1_r_saw", CubeListBuilder.create()
                .texOffs(142, 40).addBox(-18F, -3F, 0F, 17F, 4F, 0F),
                PartPose.offsetAndRotation(0F, -2.5F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg1_l = p_body.addOrReplaceChild("leg1_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(6F, 1F, 2F, -0F, 0.05F, 0F));
        PartDefinition p_leg1_l_a = p_leg1_l.addOrReplaceChild("leg1_l_a", CubeListBuilder.create()
                .texOffs(88, 28).mirror().addBox(-1F, -2.5F, -3F, 20F, 5F, 6F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, -0.5F));
        PartDefinition p_leg1_l_b = p_leg1_l_a.addOrReplaceChild("leg1_l_b", CubeListBuilder.create()
                .texOffs(88, 39).mirror().addBox(-2F, -2.5F, -3.1F, 21F, 5F, 6F).mirror(false)
                .texOffs(142, 32).mirror().addBox(17F, -2F, -2F, 20F, 4F, 4F).mirror(false),
                PartPose.offsetAndRotation(19F, 0F, 0F, -0F, -0F, 1.608F));
        PartDefinition p_leg1_l_saw2 = p_leg1_l_b.addOrReplaceChild("leg1_l_saw2", CubeListBuilder.create()
                .texOffs(142, 44).mirror().addBox(1F, -3F, 0F, 16F, 4F, 0F).mirror(false),
                PartPose.offsetAndRotation(0F, -2.5F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg1_l_tip = p_leg1_l_b.addOrReplaceChild("leg1_l_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(37F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg1_l_saw = p_leg1_l_a.addOrReplaceChild("leg1_l_saw", CubeListBuilder.create()
                .texOffs(142, 40).mirror().addBox(1F, -3F, 0F, 17F, 4F, 0F).mirror(false),
                PartPose.offsetAndRotation(0F, -2.5F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg2_r = p_body.addOrReplaceChild("leg2_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-6F, 1F, 7F, -0F, 0.5F, 0F));
        PartDefinition p_leg2_r_a = p_leg2_r.addOrReplaceChild("leg2_r_a", CubeListBuilder.create()
                .texOffs(88, 28).addBox(-19F, -2.5F, -3F, 20F, 5F, 6F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, 0.5F));
        PartDefinition p_leg2_r_b = p_leg2_r_a.addOrReplaceChild("leg2_r_b", CubeListBuilder.create()
                .texOffs(88, 39).addBox(-19F, -2.5F, -2.9F, 21F, 5F, 6F)
                .texOffs(142, 32).addBox(-37F, -2F, -2F, 20F, 4F, 4F),
                PartPose.offsetAndRotation(-19F, 0F, 0F, -0F, -0F, -1.608F));
        PartDefinition p_leg2_r_saw2 = p_leg2_r_b.addOrReplaceChild("leg2_r_saw2", CubeListBuilder.create()
                .texOffs(142, 44).addBox(-17F, -3F, 0F, 16F, 4F, 0F),
                PartPose.offsetAndRotation(0F, -2.5F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg2_r_tip = p_leg2_r_b.addOrReplaceChild("leg2_r_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-37F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg2_r_saw = p_leg2_r_a.addOrReplaceChild("leg2_r_saw", CubeListBuilder.create()
                .texOffs(142, 40).addBox(-18F, -3F, 0F, 17F, 4F, 0F),
                PartPose.offsetAndRotation(0F, -2.5F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg2_l = p_body.addOrReplaceChild("leg2_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(6F, 1F, 7F, -0F, -0.5F, 0F));
        PartDefinition p_leg2_l_a = p_leg2_l.addOrReplaceChild("leg2_l_a", CubeListBuilder.create()
                .texOffs(88, 28).mirror().addBox(-1F, -2.5F, -3F, 20F, 5F, 6F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, -0.5F));
        PartDefinition p_leg2_l_b = p_leg2_l_a.addOrReplaceChild("leg2_l_b", CubeListBuilder.create()
                .texOffs(88, 39).mirror().addBox(-2F, -2.5F, -2.9F, 21F, 5F, 6F).mirror(false)
                .texOffs(142, 32).mirror().addBox(17F, -2F, -2F, 20F, 4F, 4F).mirror(false),
                PartPose.offsetAndRotation(19F, 0F, 0F, -0F, -0F, 1.608F));
        PartDefinition p_leg2_l_saw2 = p_leg2_l_b.addOrReplaceChild("leg2_l_saw2", CubeListBuilder.create()
                .texOffs(142, 44).mirror().addBox(1F, -3F, 0F, 16F, 4F, 0F).mirror(false),
                PartPose.offsetAndRotation(0F, -2.5F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg2_l_tip = p_leg2_l_b.addOrReplaceChild("leg2_l_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(37F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg2_l_saw = p_leg2_l_a.addOrReplaceChild("leg2_l_saw", CubeListBuilder.create()
                .texOffs(142, 40).mirror().addBox(1F, -3F, 0F, 17F, 4F, 0F).mirror(false),
                PartPose.offsetAndRotation(0F, -2.5F, 0F, -0F, -0F, 0F));
        PartDefinition p_right_arm = p_body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(142, 48).addBox(-3F, -3F, -17F, 6F, 6F, 18F),
                PartPose.offsetAndRotation(-6F, 0F, -7F, -0.1F, 0.75F, 0F));
        PartDefinition p_right_arm_saw = p_right_arm.addOrReplaceChild("right_arm_saw", CubeListBuilder.create()
                .texOffs(88, 50).addBox(0F, -3F, -17F, 0F, 3F, 16F),
                PartPose.offsetAndRotation(0F, -3F, 0F, -0F, -0F, 0F));
        PartDefinition p_right_claw = p_right_arm.addOrReplaceChild("right_claw", CubeListBuilder.create()
                .texOffs(0, 69).addBox(-3.5F, -4F, -13F, 7F, 8F, 14F),
                PartPose.offsetAndRotation(0F, 0F, -16F, -0.85F, -0.35F, 0F));
        PartDefinition p_right_finger = p_right_claw.addOrReplaceChild("right_finger", CubeListBuilder.create()
                .texOffs(42, 69).addBox(-2.5F, -2.5F, -12F, 5F, 5F, 13F),
                PartPose.offsetAndRotation(0F, -2.5F, -12F, -0.45F, -0F, 0F));
        PartDefinition p_right_finger_saw = p_right_finger.addOrReplaceChild("right_finger_saw", CubeListBuilder.create()
                .texOffs(120, 50).addBox(0F, 0F, -12F, 0F, 3F, 10F),
                PartPose.offsetAndRotation(0F, 2.5F, 0F, -0F, -0F, 0F));
        PartDefinition p_right_thumb = p_right_claw.addOrReplaceChild("right_thumb", CubeListBuilder.create()
                .texOffs(78, 69).addBox(-2F, -2F, -10F, 4F, 4F, 11F),
                PartPose.offsetAndRotation(0F, 2.5F, -12F, 0.35F, -0F, 0F));
        PartDefinition p_right_thumb_saw = p_right_thumb.addOrReplaceChild("right_thumb_saw", CubeListBuilder.create()
                .texOffs(120, 63).addBox(0.08F, -3F, -10F, 0F, 3F, 9F),
                PartPose.offsetAndRotation(0F, -2F, 0F, -0F, -0F, 0F));
        PartDefinition p_left_arm = p_body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(138, 72).addBox(-3F, -3F, -15F, 6F, 6F, 16F),
                PartPose.offsetAndRotation(6F, 1F, -7F, 0.1F, -0.55F, 0F));
        PartDefinition p_left_arm_saw = p_left_arm.addOrReplaceChild("left_arm_saw", CubeListBuilder.create()
                .texOffs(108, 75).addBox(0F, -3F, -15F, 0F, 3F, 14F),
                PartPose.offsetAndRotation(0F, -3F, 0F, -0F, -0F, 0F));
        PartDefinition p_left_claw = p_left_arm.addOrReplaceChild("left_claw", CubeListBuilder.create()
                .texOffs(42, 87).addBox(-4F, -5F, -12F, 8F, 10F, 13F),
                PartPose.offsetAndRotation(0F, 0F, -14F, 0.25F, 1.75F, 0F));
        PartDefinition p_left_finger = p_left_claw.addOrReplaceChild("left_finger", CubeListBuilder.create()
                .texOffs(0, 91).addBox(-2.5F, -3F, -9F, 5F, 5F, 10F),
                PartPose.offsetAndRotation(0F, -2F, -11.5F, 0.12F, -0F, 0F));
        PartDefinition p_left_thumb = p_left_claw.addOrReplaceChild("left_thumb", CubeListBuilder.create()
                .texOffs(84, 92).addBox(-2F, -2F, -8F, 4F, 4F, 9F),
                PartPose.offsetAndRotation(0F, 3F, -11.5F, -0.05F, -0F, 0F));
        return LayerDefinition.create(mesh, 192, 192);
    }
}
