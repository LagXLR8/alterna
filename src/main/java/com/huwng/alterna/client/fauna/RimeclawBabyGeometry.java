package com.huwng.alterna.client.fauna;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Written out from rimeclaw_baby.bbmodel - edit the model there, not here. */
public final class RimeclawBabyGeometry {
    /** Every bone and the bone it hangs on. */
    static final String[][] BONES = {
            {"body", ""}, {"polyp0", "body"}, {"polyp1", "body"}, {"polyp2", "body"},
            {"crest_r", "body"}, {"crest_l", "body"}, {"head", "body"}, {"right_eye", "head"},
            {"left_eye", "head"}, {"leg0_r", "body"}, {"leg0_r_a", "leg0_r"}, {"leg0_r_b", "leg0_r_a"},
            {"leg0_r_tip", "leg0_r_b"}, {"leg0_l", "body"}, {"leg0_l_a", "leg0_l"}, {"leg0_l_b", "leg0_l_a"},
            {"leg0_l_tip", "leg0_l_b"}, {"leg1_r", "body"}, {"leg1_r_a", "leg1_r"}, {"leg1_r_b", "leg1_r_a"},
            {"leg1_r_tip", "leg1_r_b"}, {"leg1_l", "body"}, {"leg1_l_a", "leg1_l"}, {"leg1_l_b", "leg1_l_a"},
            {"leg1_l_tip", "leg1_l_b"}, {"leg2_r", "body"}, {"leg2_r_a", "leg2_r"}, {"leg2_r_b", "leg2_r_a"},
            {"leg2_r_tip", "leg2_r_b"}, {"leg2_l", "body"}, {"leg2_l_a", "leg2_l"}, {"leg2_l_b", "leg2_l_a"},
            {"leg2_l_tip", "leg2_l_b"}, {"right_arm", "body"}, {"right_claw", "right_arm"}, {"lure", "right_claw"},
            {"right_finger", "right_claw"}, {"teeth", "right_finger"}, {"right_thumb", "right_claw"}, {"left_arm", "body"},
            {"left_claw", "left_arm"}};

    private RimeclawBabyGeometry() {}

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-7F, -4F, -6F, 14F, 7F, 12F),
                PartPose.offsetAndRotation(-0F, 14.5F, 0F, -0F, -0F, 0F));
        PartDefinition p_polyp0 = p_body.addOrReplaceChild("polyp0", CubeListBuilder.create()
                .texOffs(52, 0).addBox(-2.5F, -4F, -2.5F, 5F, 5F, 5F),
                PartPose.offsetAndRotation(-2.5F, -3.6F, 1.5F, -0F, 0.3F, -0.075F));
        PartDefinition p_polyp1 = p_body.addOrReplaceChild("polyp1", CubeListBuilder.create()
                .texOffs(72, 0).addBox(-1.5F, -2F, -1.5F, 3F, 3F, 3F),
                PartPose.offsetAndRotation(3F, -3.6F, -0.5F, -0F, -0.3F, 0.09F));
        PartDefinition p_polyp2 = p_body.addOrReplaceChild("polyp2", CubeListBuilder.create()
                .texOffs(84, 0).addBox(-1.5F, -2F, -1.5F, 3F, 3F, 3F),
                PartPose.offsetAndRotation(1.5F, -3.6F, 3.8F, -0F, 0.2F, 0.045F));
        PartDefinition p_crest_r = p_body.addOrReplaceChild("crest_r", CubeListBuilder.create()
                .texOffs(96, 0).addBox(0F, -4F, -6F, 0F, 4F, 12F),
                PartPose.offsetAndRotation(-6.5F, -4F, 0F, -0F, -0F, -0.4F));
        PartDefinition p_crest_l = p_body.addOrReplaceChild("crest_l", CubeListBuilder.create()
                .texOffs(96, 0).mirror().addBox(0F, -4F, -6F, 0F, 4F, 12F).mirror(false),
                PartPose.offsetAndRotation(6.5F, -4F, 0F, -0F, -0F, 0.4F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(72, 6).addBox(-4.5F, -2.5F, -2.5F, 9F, 5F, 3F),
                PartPose.offsetAndRotation(0F, 0.6F, -5.5F, -0F, -0F, 0F));
        PartDefinition p_right_eye = p_head.addOrReplaceChild("right_eye", CubeListBuilder.create()
                .texOffs(52, 10).addBox(-1.5F, -1.5F, -1.5F, 3F, 3F, 2F, new CubeDeformation(0.08F)),
                PartPose.offsetAndRotation(-3F, -1.6F, -2.2F, -0F, -0F, 0F));
        PartDefinition p_left_eye = p_head.addOrReplaceChild("left_eye", CubeListBuilder.create()
                .texOffs(52, 10).mirror().addBox(-1.5F, -1.5F, -1.5F, 3F, 3F, 2F, new CubeDeformation(0.08F)).mirror(false),
                PartPose.offsetAndRotation(3F, -1.6F, -2.2F, -0F, -0F, 0F));
        PartDefinition p_leg0_r = p_body.addOrReplaceChild("leg0_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-6F, 0.5F, -3.4F, -0F, -0.6F, 0F));
        PartDefinition p_leg0_r_a = p_leg0_r.addOrReplaceChild("leg0_r_a", CubeListBuilder.create()
                .texOffs(62, 14).addBox(-9F, -2F, -2F, 10F, 4F, 4F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, 0.55F));
        PartDefinition p_leg0_r_b = p_leg0_r_a.addOrReplaceChild("leg0_r_b", CubeListBuilder.create()
                .texOffs(0, 19).addBox(-15.25F, -1.5F, -1.5F, 17F, 3F, 3F),
                PartPose.offsetAndRotation(-8F, 0F, 0F, -0F, -0F, -1.623F));
        PartDefinition p_leg0_r_tip = p_leg0_r_b.addOrReplaceChild("leg0_r_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-15F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg0_l = p_body.addOrReplaceChild("leg0_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(6F, 0.5F, -3.4F, -0F, 0.6F, 0F));
        PartDefinition p_leg0_l_a = p_leg0_l.addOrReplaceChild("leg0_l_a", CubeListBuilder.create()
                .texOffs(62, 14).mirror().addBox(-1F, -2F, -2F, 10F, 4F, 4F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, -0.55F));
        PartDefinition p_leg0_l_b = p_leg0_l_a.addOrReplaceChild("leg0_l_b", CubeListBuilder.create()
                .texOffs(0, 19).mirror().addBox(-1.75F, -1.5F, -1.5F, 17F, 3F, 3F).mirror(false),
                PartPose.offsetAndRotation(8F, 0F, 0F, -0F, -0F, 1.623F));
        PartDefinition p_leg0_l_tip = p_leg0_l_b.addOrReplaceChild("leg0_l_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(15F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg1_r = p_body.addOrReplaceChild("leg1_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-6F, 0.5F, 0.4F, -0F, -0F, 0F));
        PartDefinition p_leg1_r_a = p_leg1_r.addOrReplaceChild("leg1_r_a", CubeListBuilder.create()
                .texOffs(62, 14).addBox(-9F, -2F, -2F, 10F, 4F, 4F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, 0.55F));
        PartDefinition p_leg1_r_b = p_leg1_r_a.addOrReplaceChild("leg1_r_b", CubeListBuilder.create()
                .texOffs(0, 19).addBox(-15.25F, -1.5F, -1.5F, 17F, 3F, 3F),
                PartPose.offsetAndRotation(-8F, 0F, 0F, -0F, -0F, -1.623F));
        PartDefinition p_leg1_r_tip = p_leg1_r_b.addOrReplaceChild("leg1_r_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-15F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg1_l = p_body.addOrReplaceChild("leg1_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(6F, 0.5F, 0.4F, -0F, -0F, 0F));
        PartDefinition p_leg1_l_a = p_leg1_l.addOrReplaceChild("leg1_l_a", CubeListBuilder.create()
                .texOffs(62, 14).mirror().addBox(-1F, -2F, -2F, 10F, 4F, 4F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, -0.55F));
        PartDefinition p_leg1_l_b = p_leg1_l_a.addOrReplaceChild("leg1_l_b", CubeListBuilder.create()
                .texOffs(0, 19).mirror().addBox(-1.75F, -1.5F, -1.5F, 17F, 3F, 3F).mirror(false),
                PartPose.offsetAndRotation(8F, 0F, 0F, -0F, -0F, 1.623F));
        PartDefinition p_leg1_l_tip = p_leg1_l_b.addOrReplaceChild("leg1_l_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(15F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg2_r = p_body.addOrReplaceChild("leg2_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-6F, 0.5F, 4.2F, -0F, 0.6F, 0F));
        PartDefinition p_leg2_r_a = p_leg2_r.addOrReplaceChild("leg2_r_a", CubeListBuilder.create()
                .texOffs(62, 14).addBox(-9F, -2F, -2F, 10F, 4F, 4F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, 0.55F));
        PartDefinition p_leg2_r_b = p_leg2_r_a.addOrReplaceChild("leg2_r_b", CubeListBuilder.create()
                .texOffs(0, 19).addBox(-15.25F, -1.5F, -1.5F, 17F, 3F, 3F),
                PartPose.offsetAndRotation(-8F, 0F, 0F, -0F, -0F, -1.623F));
        PartDefinition p_leg2_r_tip = p_leg2_r_b.addOrReplaceChild("leg2_r_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-15F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg2_l = p_body.addOrReplaceChild("leg2_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(6F, 0.5F, 4.2F, -0F, -0.6F, 0F));
        PartDefinition p_leg2_l_a = p_leg2_l.addOrReplaceChild("leg2_l_a", CubeListBuilder.create()
                .texOffs(62, 14).mirror().addBox(-1F, -2F, -2F, 10F, 4F, 4F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, -0.55F));
        PartDefinition p_leg2_l_b = p_leg2_l_a.addOrReplaceChild("leg2_l_b", CubeListBuilder.create()
                .texOffs(0, 19).mirror().addBox(-1.75F, -1.5F, -1.5F, 17F, 3F, 3F).mirror(false),
                PartPose.offsetAndRotation(8F, 0F, 0F, -0F, -0F, 1.623F));
        PartDefinition p_leg2_l_tip = p_leg2_l_b.addOrReplaceChild("leg2_l_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(15F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_right_arm = p_body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(90, 16).addBox(-2F, -2F, -7F, 4F, 4F, 8F),
                PartPose.offsetAndRotation(-5F, 1.4F, -5F, 0.42F, 0.62F, 0F));
        PartDefinition p_right_claw = p_right_arm.addOrReplaceChild("right_claw", CubeListBuilder.create()
                .texOffs(40, 22).addBox(-4F, -3.5F, -7F, 8F, 7F, 8F),
                PartPose.offsetAndRotation(0F, 0F, -6.4F, -0.34F, -0.95F, 0F));
        PartDefinition p_lure = p_right_claw.addOrReplaceChild("lure", CubeListBuilder.create()
                .texOffs(114, 16).addBox(-1.5F, -2.5F, -1.5F, 3F, 3F, 3F),
                PartPose.offsetAndRotation(-3F, -3F, -4F, -0F, 0.1F, -0.1F));
        PartDefinition p_right_finger = p_right_claw.addOrReplaceChild("right_finger", CubeListBuilder.create()
                .texOffs(0, 25).addBox(-3F, -2F, -8F, 6F, 4F, 9F, new CubeDeformation(-0.08F)),
                PartPose.offsetAndRotation(0F, -1.5F, -6.6F, -0F, -0F, 0F));
        PartDefinition p_teeth = p_right_finger.addOrReplaceChild("teeth", CubeListBuilder.create()
                .texOffs(72, 22).addBox(-2.4F, 0F, -7F, 0F, 2F, 6F)
                .texOffs(114, 22).addBox(2.4F, 0F, -7F, 0F, 2F, 6F),
                PartPose.offsetAndRotation(0F, 1.8F, 0F, -0F, -0F, 0F));
        PartDefinition p_right_thumb = p_right_claw.addOrReplaceChild("right_thumb", CubeListBuilder.create()
                .texOffs(84, 28).addBox(-2.5F, -1F, -7F, 5F, 3F, 8F),
                PartPose.offsetAndRotation(0F, 2F, -6.6F, 0.28F, -0F, 0F));
        PartDefinition p_left_arm = p_body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(110, 30).addBox(-1.5F, -1.5F, -5F, 3F, 3F, 6F),
                PartPose.offsetAndRotation(5F, 1.6F, -5F, 0.35F, -0.45F, 0F));
        PartDefinition p_left_claw = p_left_arm.addOrReplaceChild("left_claw", CubeListBuilder.create()
                .texOffs(30, 37).addBox(-2F, -2F, -5F, 4F, 4F, 6F),
                PartPose.offsetAndRotation(0F, 0F, -4.4F, 0.2F, 0.8F, 0F));
        return LayerDefinition.create(mesh, 128, 96);
    }
}
