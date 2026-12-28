package com.huwng.alterna.client.fauna;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Written out from lobster.bbmodel - edit the model there, not here. */
public final class LobsterGeometry {
    /** Every bone and the bone it hangs on. */
    static final String[][] BONES = {
            {"body", ""}, {"head", "body"}, {"rostrum", "head"}, {"right_feeler", "head"},
            {"left_feeler", "head"}, {"right_eye", "body"}, {"left_eye", "body"}, {"tail1", "body"},
            {"tail2", "tail1"}, {"tail3", "tail2"}, {"fan", "tail3"}, {"fan_r", "tail3"},
            {"fan_l", "tail3"}, {"right_arm", "body"}, {"right_claw", "right_arm"}, {"right_finger", "right_claw"},
            {"right_thumb", "right_claw"}, {"left_arm", "body"}, {"left_claw", "left_arm"}, {"left_finger", "left_claw"},
            {"left_thumb", "left_claw"}, {"leg0_r", "body"}, {"leg0_r_a", "leg0_r"}, {"leg0_r_b", "leg0_r_a"},
            {"leg0_r_tip", "leg0_r_b"}, {"leg0_l", "body"}, {"leg0_l_a", "leg0_l"}, {"leg0_l_b", "leg0_l_a"},
            {"leg0_l_tip", "leg0_l_b"}, {"leg1_r", "body"}, {"leg1_r_a", "leg1_r"}, {"leg1_r_b", "leg1_r_a"},
            {"leg1_r_tip", "leg1_r_b"}, {"leg1_l", "body"}, {"leg1_l_a", "leg1_l"}, {"leg1_l_b", "leg1_l_a"},
            {"leg1_l_tip", "leg1_l_b"}, {"leg2_r", "body"}, {"leg2_r_a", "leg2_r"}, {"leg2_r_b", "leg2_r_a"},
            {"leg2_r_tip", "leg2_r_b"}, {"leg2_l", "body"}, {"leg2_l_a", "leg2_l"}, {"leg2_l_b", "leg2_l_a"},
            {"leg2_l_tip", "leg2_l_b"}};

    private LobsterGeometry() {}

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3F, -2.5F, -6F, 6F, 5F, 10F),
                PartPose.offsetAndRotation(0F, 18.5F, 0F, -0F, -0F, 0F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(32, 0).addBox(-2F, -1.5F, -3F, 4F, 3F, 3F),
                PartPose.offsetAndRotation(0F, -0.4F, -6F, -0F, -0F, 0F));
        PartDefinition p_rostrum = p_head.addOrReplaceChild("rostrum", CubeListBuilder.create()
                .texOffs(46, 0).addBox(-1F, 0F, -4F, 2F, 0F, 4F),
                PartPose.offsetAndRotation(0F, -1.5F, -2F, -0F, -0F, 0F));
        PartDefinition p_right_feeler = p_head.addOrReplaceChild("right_feeler", CubeListBuilder.create()
                .texOffs(66, 0).addBox(-0.435F, -8.095F, -14.004F, 0F, 10F, 15F),
                PartPose.offsetAndRotation(-1.2F, -1F, -2.5F, -0.1F, 0.45F, 0F));
        PartDefinition p_left_feeler = p_head.addOrReplaceChild("left_feeler", CubeListBuilder.create()
                .texOffs(66, 0).mirror().addBox(0.435F, -8.095F, -14.004F, 0F, 10F, 15F).mirror(false),
                PartPose.offsetAndRotation(1.2F, -1F, -2.5F, -0.1F, -0.45F, 0F));
        PartDefinition p_right_eye = p_body.addOrReplaceChild("right_eye", CubeListBuilder.create()
                .texOffs(58, 0).addBox(-1F, -1.5F, -1F, 2F, 2F, 2F),
                PartPose.offsetAndRotation(-2.6F, -2.2F, -5.2F, -0F, -0F, 0F));
        PartDefinition p_left_eye = p_body.addOrReplaceChild("left_eye", CubeListBuilder.create()
                .texOffs(58, 0).mirror().addBox(-1F, -1.5F, -1F, 2F, 2F, 2F).mirror(false),
                PartPose.offsetAndRotation(2.6F, -2.2F, -5.2F, -0F, -0F, 0F));
        PartDefinition p_tail1 = p_body.addOrReplaceChild("tail1", CubeListBuilder.create()
                .texOffs(46, 4).addBox(-3F, -2F, 0F, 6F, 5F, 4F, new CubeDeformation(-0.08F)),
                PartPose.offsetAndRotation(0F, -0.3F, 4F, -0.1F, -0F, 0F));
        PartDefinition p_tail2 = p_tail1.addOrReplaceChild("tail2", CubeListBuilder.create()
                .texOffs(32, 13).addBox(-2.5F, -2F, 0F, 5F, 4F, 4F),
                PartPose.offsetAndRotation(0F, 0F, 3.6F, -0.22F, -0F, 0F));
        PartDefinition p_tail3 = p_tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                .texOffs(0, 15).addBox(-2.5F, -2F, 0F, 5F, 3F, 4F, new CubeDeformation(-0.08F)),
                PartPose.offsetAndRotation(0F, 0F, 3.6F, -0.28F, -0F, 0F));
        PartDefinition p_fan = p_tail3.addOrReplaceChild("fan", CubeListBuilder.create()
                .texOffs(50, 13).addBox(-1.5F, 0F, 0F, 3F, 0F, 5F),
                PartPose.offsetAndRotation(0F, -0.6F, 3.6F, -0.1F, -0F, 0F));
        PartDefinition p_fan_r = p_tail3.addOrReplaceChild("fan_r", CubeListBuilder.create()
                .texOffs(50, 18).addBox(-2.5F, 0F, 0F, 3F, 0F, 5F),
                PartPose.offsetAndRotation(-1.4F, -0.4F, 3.2F, -0.05F, -0.55F, 0F));
        PartDefinition p_fan_l = p_tail3.addOrReplaceChild("fan_l", CubeListBuilder.create()
                .texOffs(50, 18).mirror().addBox(-0.5F, 0F, 0F, 3F, 0F, 5F).mirror(false),
                PartPose.offsetAndRotation(1.4F, -0.4F, 3.2F, -0.05F, 0.55F, 0F));
        PartDefinition p_right_arm = p_body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(18, 15).addBox(-1F, -1F, -5F, 2F, 2F, 5F),
                PartPose.offsetAndRotation(-2.4F, 0.8F, -5F, 0.05F, 0.75F, 0F));
        PartDefinition p_right_claw = p_right_arm.addOrReplaceChild("right_claw", CubeListBuilder.create()
                .texOffs(0, 22).addBox(-1.5F, -2.5F, -6F, 3F, 5F, 7F),
                PartPose.offsetAndRotation(0F, 0F, -4.6F, -0.05F, -0.85F, 0F));
        PartDefinition p_right_finger = p_right_claw.addOrReplaceChild("right_finger", CubeListBuilder.create()
                .texOffs(32, 21).addBox(-1.5F, -1.5F, -5F, 3F, 3F, 5F, new CubeDeformation(-0.16F)),
                PartPose.offsetAndRotation(0F, -1.2F, -5.6F, -0.08F, -0F, 0F));
        PartDefinition p_right_thumb = p_right_claw.addOrReplaceChild("right_thumb", CubeListBuilder.create()
                .texOffs(48, 23).addBox(-1.5F, -1F, -5F, 3F, 2F, 5F, new CubeDeformation(-0.08F)),
                PartPose.offsetAndRotation(0F, 1.6F, -5.6F, 0.14F, -0F, 0F));
        PartDefinition p_left_arm = p_body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(18, 15).mirror().addBox(-1F, -1F, -5F, 2F, 2F, 5F).mirror(false),
                PartPose.offsetAndRotation(2.4F, 0.8F, -5F, 0.05F, -0.75F, 0F));
        PartDefinition p_left_claw = p_left_arm.addOrReplaceChild("left_claw", CubeListBuilder.create()
                .texOffs(0, 22).mirror().addBox(-1.5F, -2.5F, -6F, 3F, 5F, 7F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, -4.6F, -0.05F, 0.85F, 0F));
        PartDefinition p_left_finger = p_left_claw.addOrReplaceChild("left_finger", CubeListBuilder.create()
                .texOffs(32, 21).mirror().addBox(-1.5F, -1.5F, -5F, 3F, 3F, 5F, new CubeDeformation(-0.16F)).mirror(false),
                PartPose.offsetAndRotation(0F, -1.2F, -5.6F, -0.08F, -0F, 0F));
        PartDefinition p_left_thumb = p_left_claw.addOrReplaceChild("left_thumb", CubeListBuilder.create()
                .texOffs(48, 23).mirror().addBox(-1.5F, -1F, -5F, 3F, 2F, 5F, new CubeDeformation(-0.08F)).mirror(false),
                PartPose.offsetAndRotation(0F, 1.6F, -5.6F, 0.14F, -0F, 0F));
        PartDefinition p_leg0_r = p_body.addOrReplaceChild("leg0_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.6F, 1.6F, -3F, -0F, -0.4F, 0F));
        PartDefinition p_leg0_r_a = p_leg0_r.addOrReplaceChild("leg0_r_a", CubeListBuilder.create()
                .texOffs(20, 22).addBox(-4F, -1F, 0F, 4F, 2F, 0F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, 0.3F));
        PartDefinition p_leg0_r_b = p_leg0_r_a.addOrReplaceChild("leg0_r_b", CubeListBuilder.create()
                .texOffs(20, 24).addBox(-5F, -1F, 0F, 5F, 2F, 0F),
                PartPose.offsetAndRotation(-3.6F, 0F, 0F, -0F, -0F, -1.568F));
        PartDefinition p_leg0_r_tip = p_leg0_r_b.addOrReplaceChild("leg0_r_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5.2F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg0_l = p_body.addOrReplaceChild("leg0_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(2.6F, 1.6F, -3F, -0F, 0.4F, 0F));
        PartDefinition p_leg0_l_a = p_leg0_l.addOrReplaceChild("leg0_l_a", CubeListBuilder.create()
                .texOffs(20, 22).mirror().addBox(0F, -1F, 0F, 4F, 2F, 0F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, -0.3F));
        PartDefinition p_leg0_l_b = p_leg0_l_a.addOrReplaceChild("leg0_l_b", CubeListBuilder.create()
                .texOffs(20, 24).mirror().addBox(0F, -1F, 0F, 5F, 2F, 0F).mirror(false),
                PartPose.offsetAndRotation(3.6F, 0F, 0F, -0F, -0F, 1.568F));
        PartDefinition p_leg0_l_tip = p_leg0_l_b.addOrReplaceChild("leg0_l_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(5.2F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg1_r = p_body.addOrReplaceChild("leg1_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.6F, 1.6F, -0.5F, -0F, -0F, 0F));
        PartDefinition p_leg1_r_a = p_leg1_r.addOrReplaceChild("leg1_r_a", CubeListBuilder.create()
                .texOffs(20, 22).addBox(-4F, -1F, 0F, 4F, 2F, 0F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, 0.3F));
        PartDefinition p_leg1_r_b = p_leg1_r_a.addOrReplaceChild("leg1_r_b", CubeListBuilder.create()
                .texOffs(20, 24).addBox(-5F, -1F, 0F, 5F, 2F, 0F),
                PartPose.offsetAndRotation(-3.6F, 0F, 0F, -0F, -0F, -1.568F));
        PartDefinition p_leg1_r_tip = p_leg1_r_b.addOrReplaceChild("leg1_r_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5.2F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg1_l = p_body.addOrReplaceChild("leg1_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(2.6F, 1.6F, -0.5F, -0F, -0F, 0F));
        PartDefinition p_leg1_l_a = p_leg1_l.addOrReplaceChild("leg1_l_a", CubeListBuilder.create()
                .texOffs(20, 22).mirror().addBox(0F, -1F, 0F, 4F, 2F, 0F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, -0.3F));
        PartDefinition p_leg1_l_b = p_leg1_l_a.addOrReplaceChild("leg1_l_b", CubeListBuilder.create()
                .texOffs(20, 24).mirror().addBox(0F, -1F, 0F, 5F, 2F, 0F).mirror(false),
                PartPose.offsetAndRotation(3.6F, 0F, 0F, -0F, -0F, 1.568F));
        PartDefinition p_leg1_l_tip = p_leg1_l_b.addOrReplaceChild("leg1_l_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(5.2F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg2_r = p_body.addOrReplaceChild("leg2_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.6F, 1.6F, 2F, -0F, 0.4F, 0F));
        PartDefinition p_leg2_r_a = p_leg2_r.addOrReplaceChild("leg2_r_a", CubeListBuilder.create()
                .texOffs(20, 22).addBox(-4F, -1F, 0F, 4F, 2F, 0F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, 0.3F));
        PartDefinition p_leg2_r_b = p_leg2_r_a.addOrReplaceChild("leg2_r_b", CubeListBuilder.create()
                .texOffs(20, 24).addBox(-5F, -1F, 0F, 5F, 2F, 0F),
                PartPose.offsetAndRotation(-3.6F, 0F, 0F, -0F, -0F, -1.568F));
        PartDefinition p_leg2_r_tip = p_leg2_r_b.addOrReplaceChild("leg2_r_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5.2F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg2_l = p_body.addOrReplaceChild("leg2_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(2.6F, 1.6F, 2F, -0F, -0.4F, 0F));
        PartDefinition p_leg2_l_a = p_leg2_l.addOrReplaceChild("leg2_l_a", CubeListBuilder.create()
                .texOffs(20, 22).mirror().addBox(0F, -1F, 0F, 4F, 2F, 0F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, -0.3F));
        PartDefinition p_leg2_l_b = p_leg2_l_a.addOrReplaceChild("leg2_l_b", CubeListBuilder.create()
                .texOffs(20, 24).mirror().addBox(0F, -1F, 0F, 5F, 2F, 0F).mirror(false),
                PartPose.offsetAndRotation(3.6F, 0F, 0F, -0F, -0F, 1.568F));
        PartDefinition p_leg2_l_tip = p_leg2_l_b.addOrReplaceChild("leg2_l_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(5.2F, 0F, 0F, -0F, -0F, 0F));
        return LayerDefinition.create(mesh, 96, 64);
    }
}
