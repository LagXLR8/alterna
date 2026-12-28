package com.huwng.alterna.client.fauna;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Written out from stonelodger_baby.bbmodel - edit the model there, not here. */
public final class StonelodgerBabyGeometry {
    /** Every bone and the bone it hangs on. */
    static final String[][] BONES = {
            {"body", ""}, {"head", "body"}, {"right_feeler", "head"}, {"left_feeler", "head"},
            {"shell", "body"}, {"shell_lip", "shell"}, {"leg0_r", "body"}, {"leg0_r_a", "leg0_r"},
            {"leg0_r_b", "leg0_r_a"}, {"leg0_r_tip", "leg0_r_b"}, {"leg0_l", "body"}, {"leg0_l_a", "leg0_l"},
            {"leg0_l_b", "leg0_l_a"}, {"leg0_l_tip", "leg0_l_b"}, {"leg1_r", "body"}, {"leg1_r_a", "leg1_r"},
            {"leg1_r_b", "leg1_r_a"}, {"leg1_r_tip", "leg1_r_b"}, {"leg1_l", "body"}, {"leg1_l_a", "leg1_l"},
            {"leg1_l_b", "leg1_l_a"}, {"leg1_l_tip", "leg1_l_b"}, {"leg2_r", "body"}, {"leg2_r_a", "leg2_r"},
            {"leg2_r_b", "leg2_r_a"}, {"leg2_r_tip", "leg2_r_b"}, {"leg2_l", "body"}, {"leg2_l_a", "leg2_l"},
            {"leg2_l_b", "leg2_l_a"}, {"leg2_l_tip", "leg2_l_b"}, {"right_arm", "body"}, {"right_claw", "right_arm"},
            {"right_finger", "right_claw"}, {"right_thumb", "right_claw"}, {"left_arm", "body"}, {"left_claw", "left_arm"},
            {"left_finger", "left_claw"}, {"left_thumb", "left_claw"}};

    private StonelodgerBabyGeometry() {}

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4F, -3F, -5F, 8F, 5F, 11F),
                PartPose.offsetAndRotation(-0F, 17F, 0F, -0F, -0F, 0F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(38, 0).addBox(-4F, -3F, -3F, 8F, 6F, 4F, new CubeDeformation(0.05F))
                .texOffs(62, 0).addBox(-5F, -4F, -4F, 10F, 2F, 5F, new CubeDeformation(0.12F)),
                PartPose.offsetAndRotation(0F, -0.6F, -4.6F, -0F, -0F, 0F));
        PartDefinition p_right_feeler = p_head.addOrReplaceChild("right_feeler", CubeListBuilder.create()
                .texOffs(62, 7).addBox(0F, -5F, -4F, 0F, 6F, 5F),
                PartPose.offsetAndRotation(-2.5F, -3.8F, -3F, -0.1F, 0.4F, 0F));
        PartDefinition p_left_feeler = p_head.addOrReplaceChild("left_feeler", CubeListBuilder.create()
                .texOffs(62, 7).mirror().addBox(0F, -5F, -4F, 0F, 6F, 5F).mirror(false),
                PartPose.offsetAndRotation(2.5F, -3.8F, -3F, -0.1F, -0.4F, 0F));
        PartDefinition p_shell = p_body.addOrReplaceChild("shell", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-6F, -10F, -4F, 12F, 11F, 11F),
                PartPose.offsetAndRotation(0F, -2F, 3F, -0.16F, 0.12F, 0.08F));
        PartDefinition p_shell_lip = p_shell.addOrReplaceChild("shell_lip", CubeListBuilder.create()
                .texOffs(72, 7).addBox(-4.5F, -4F, -1F, 9F, 5F, 2F, new CubeDeformation(0.08F)),
                PartPose.offsetAndRotation(0F, 0F, -4F, -0F, -0F, 0F));
        PartDefinition p_leg0_r = p_body.addOrReplaceChild("leg0_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-3.6F, 0.6F, -3F, -0F, -0.55F, 0F));
        PartDefinition p_leg0_r_a = p_leg0_r.addOrReplaceChild("leg0_r_a", CubeListBuilder.create()
                .texOffs(72, 14).addBox(-7.75F, -1.5F, -1.5F, 9F, 3F, 3F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, 0.5F));
        PartDefinition p_leg0_r_b = p_leg0_r_a.addOrReplaceChild("leg0_r_b", CubeListBuilder.create()
                .texOffs(46, 20).addBox(-11.8F, -1.5F, -1.5F, 13F, 3F, 3F, new CubeDeformation(-0.08F)),
                PartPose.offsetAndRotation(-7F, 0F, 0F, -0F, -0F, -1.449F));
        PartDefinition p_leg0_r_tip = p_leg0_r_b.addOrReplaceChild("leg0_r_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-12F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg0_l = p_body.addOrReplaceChild("leg0_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(3.6F, 0.6F, -3F, -0F, 0.55F, 0F));
        PartDefinition p_leg0_l_a = p_leg0_l.addOrReplaceChild("leg0_l_a", CubeListBuilder.create()
                .texOffs(72, 14).mirror().addBox(-1.25F, -1.5F, -1.5F, 9F, 3F, 3F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, -0.5F));
        PartDefinition p_leg0_l_b = p_leg0_l_a.addOrReplaceChild("leg0_l_b", CubeListBuilder.create()
                .texOffs(46, 20).mirror().addBox(-1.2F, -1.5F, -1.5F, 13F, 3F, 3F, new CubeDeformation(-0.08F)).mirror(false),
                PartPose.offsetAndRotation(7F, 0F, 0F, -0F, -0F, 1.449F));
        PartDefinition p_leg0_l_tip = p_leg0_l_b.addOrReplaceChild("leg0_l_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(12F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg1_r = p_body.addOrReplaceChild("leg1_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-3.6F, 0.6F, 0F, -0F, -0.02F, 0F));
        PartDefinition p_leg1_r_a = p_leg1_r.addOrReplaceChild("leg1_r_a", CubeListBuilder.create()
                .texOffs(72, 14).addBox(-7.75F, -1.5F, -1.5F, 9F, 3F, 3F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, 0.5F));
        PartDefinition p_leg1_r_b = p_leg1_r_a.addOrReplaceChild("leg1_r_b", CubeListBuilder.create()
                .texOffs(46, 20).addBox(-11.8F, -1.5F, -1.5F, 13F, 3F, 3F, new CubeDeformation(-0.08F)),
                PartPose.offsetAndRotation(-7F, 0F, 0F, -0F, -0F, -1.449F));
        PartDefinition p_leg1_r_tip = p_leg1_r_b.addOrReplaceChild("leg1_r_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-12F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg1_l = p_body.addOrReplaceChild("leg1_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(3.6F, 0.6F, 0F, -0F, 0.02F, 0F));
        PartDefinition p_leg1_l_a = p_leg1_l.addOrReplaceChild("leg1_l_a", CubeListBuilder.create()
                .texOffs(72, 14).mirror().addBox(-1.25F, -1.5F, -1.5F, 9F, 3F, 3F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, -0.5F));
        PartDefinition p_leg1_l_b = p_leg1_l_a.addOrReplaceChild("leg1_l_b", CubeListBuilder.create()
                .texOffs(46, 20).mirror().addBox(-1.2F, -1.5F, -1.5F, 13F, 3F, 3F, new CubeDeformation(-0.08F)).mirror(false),
                PartPose.offsetAndRotation(7F, 0F, 0F, -0F, -0F, 1.449F));
        PartDefinition p_leg1_l_tip = p_leg1_l_b.addOrReplaceChild("leg1_l_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(12F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg2_r = p_body.addOrReplaceChild("leg2_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-3.6F, 0.6F, 3F, -0F, 0.55F, 0F));
        PartDefinition p_leg2_r_a = p_leg2_r.addOrReplaceChild("leg2_r_a", CubeListBuilder.create()
                .texOffs(72, 14).addBox(-7.75F, -1.5F, -1.5F, 9F, 3F, 3F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, 0.5F));
        PartDefinition p_leg2_r_b = p_leg2_r_a.addOrReplaceChild("leg2_r_b", CubeListBuilder.create()
                .texOffs(46, 20).addBox(-11.8F, -1.5F, -1.5F, 13F, 3F, 3F, new CubeDeformation(-0.08F)),
                PartPose.offsetAndRotation(-7F, 0F, 0F, -0F, -0F, -1.449F));
        PartDefinition p_leg2_r_tip = p_leg2_r_b.addOrReplaceChild("leg2_r_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-12F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg2_l = p_body.addOrReplaceChild("leg2_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(3.6F, 0.6F, 3F, -0F, -0.55F, 0F));
        PartDefinition p_leg2_l_a = p_leg2_l.addOrReplaceChild("leg2_l_a", CubeListBuilder.create()
                .texOffs(72, 14).mirror().addBox(-1.25F, -1.5F, -1.5F, 9F, 3F, 3F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, -0.5F));
        PartDefinition p_leg2_l_b = p_leg2_l_a.addOrReplaceChild("leg2_l_b", CubeListBuilder.create()
                .texOffs(46, 20).mirror().addBox(-1.2F, -1.5F, -1.5F, 13F, 3F, 3F, new CubeDeformation(-0.08F)).mirror(false),
                PartPose.offsetAndRotation(7F, 0F, 0F, -0F, -0F, 1.449F));
        PartDefinition p_leg2_l_tip = p_leg2_l_b.addOrReplaceChild("leg2_l_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(12F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_right_arm = p_body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(78, 20).addBox(-1.5F, -1.5F, -5F, 3F, 3F, 6F),
                PartPose.offsetAndRotation(-3.6F, 0.4F, -4F, 0.12F, 0.62F, 0F));
        PartDefinition p_right_claw = p_right_arm.addOrReplaceChild("right_claw", CubeListBuilder.create()
                .texOffs(46, 26).addBox(-2F, -2.5F, -5F, 4F, 5F, 6F),
                PartPose.offsetAndRotation(0F, 0F, -4.6F, -0.1F, -1F, 0F));
        PartDefinition p_right_finger = p_right_claw.addOrReplaceChild("right_finger", CubeListBuilder.create()
                .texOffs(66, 29).addBox(-1.5F, -1.5F, -4F, 3F, 3F, 5F),
                PartPose.offsetAndRotation(0F, -1F, -4.6F, -0.15F, -0F, 0F));
        PartDefinition p_right_thumb = p_right_claw.addOrReplaceChild("right_thumb", CubeListBuilder.create()
                .texOffs(82, 29).addBox(-1F, -1F, -3F, 2F, 2F, 4F),
                PartPose.offsetAndRotation(0F, 1.4F, -4.6F, 0.18F, -0F, 0F));
        PartDefinition p_left_arm = p_body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(78, 20).mirror().addBox(-1.5F, -1.5F, -5F, 3F, 3F, 6F).mirror(false),
                PartPose.offsetAndRotation(3.6F, 0.4F, -4F, 0.12F, -0.62F, 0F));
        PartDefinition p_left_claw = p_left_arm.addOrReplaceChild("left_claw", CubeListBuilder.create()
                .texOffs(46, 26).mirror().addBox(-2F, -2.5F, -5F, 4F, 5F, 6F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, -4.6F, -0.1F, 1F, 0F));
        PartDefinition p_left_finger = p_left_claw.addOrReplaceChild("left_finger", CubeListBuilder.create()
                .texOffs(66, 29).mirror().addBox(-1.5F, -1.5F, -4F, 3F, 3F, 5F).mirror(false),
                PartPose.offsetAndRotation(0F, -1F, -4.6F, -0.15F, -0F, 0F));
        PartDefinition p_left_thumb = p_left_claw.addOrReplaceChild("left_thumb", CubeListBuilder.create()
                .texOffs(82, 29).mirror().addBox(-1F, -1F, -3F, 2F, 2F, 4F).mirror(false),
                PartPose.offsetAndRotation(0F, 1.4F, -4.6F, 0.18F, -0F, 0F));
        return LayerDefinition.create(mesh, 96, 96);
    }
}
