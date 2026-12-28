package com.huwng.alterna.client.fauna;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Written out from hermit_crab.bbmodel - edit the model there, not here. */
public final class HermitCrabGeometry {
    /** Every bone and the bone it hangs on. */
    static final String[][] BONES = {
            {"body", ""}, {"head", "body"}, {"right_eye", "head"}, {"left_eye", "head"},
            {"right_feeler", "head"}, {"left_feeler", "head"}, {"shell", "body"}, {"barnacle0", "shell"},
            {"barnacle1", "shell"}, {"right_claw", "body"}, {"right_finger", "right_claw"}, {"right_thumb", "right_claw"},
            {"left_claw", "body"}, {"left_finger", "left_claw"}, {"left_thumb", "left_claw"}, {"leg0_r", "body"},
            {"leg0_r_a", "leg0_r"}, {"leg0_r_b", "leg0_r_a"}, {"leg0_r_tip", "leg0_r_b"}, {"leg0_l", "body"},
            {"leg0_l_a", "leg0_l"}, {"leg0_l_b", "leg0_l_a"}, {"leg0_l_tip", "leg0_l_b"}, {"leg1_r", "body"},
            {"leg1_r_a", "leg1_r"}, {"leg1_r_b", "leg1_r_a"}, {"leg1_r_tip", "leg1_r_b"}, {"leg1_l", "body"},
            {"leg1_l_a", "leg1_l"}, {"leg1_l_b", "leg1_l_a"}, {"leg1_l_tip", "leg1_l_b"}, {"leg2_r", "body"},
            {"leg2_r_a", "leg2_r"}, {"leg2_r_b", "leg2_r_a"}, {"leg2_r_tip", "leg2_r_b"}, {"leg2_l", "body"},
            {"leg2_l_a", "leg2_l"}, {"leg2_l_b", "leg2_l_a"}, {"leg2_l_tip", "leg2_l_b"}};

    private HermitCrabGeometry() {}

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.5F, -2F, -5F, 7F, 4F, 9F),
                PartPose.offsetAndRotation(-0F, 20F, 0F, -0F, -0F, 0F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(32, 0).addBox(-2F, -1F, -3.5F, 4F, 3F, 3F),
                PartPose.offsetAndRotation(0F, -1F, -4.5F, -0F, -0F, 0F));
        PartDefinition p_right_eye = p_head.addOrReplaceChild("right_eye", CubeListBuilder.create()
                .texOffs(90, 0).addBox(-1F, -5F, 0F, 2F, 5F, 0F),
                PartPose.offsetAndRotation(-1.2F, -0.8F, -2.4F, -0.35F, -0F, -0.22F));
        PartDefinition p_left_eye = p_head.addOrReplaceChild("left_eye", CubeListBuilder.create()
                .texOffs(90, 0).mirror().addBox(-1F, -5F, 0F, 2F, 5F, 0F).mirror(false),
                PartPose.offsetAndRotation(1.2F, -0.8F, -2.4F, -0.35F, -0F, 0.22F));
        PartDefinition p_right_feeler = p_head.addOrReplaceChild("right_feeler", CubeListBuilder.create()
                .texOffs(20, 13).addBox(0F, -3F, -6F, 0F, 4F, 6F),
                PartPose.offsetAndRotation(-0.8F, 0F, -3F, -0.25F, 0.5F, 0F));
        PartDefinition p_left_feeler = p_head.addOrReplaceChild("left_feeler", CubeListBuilder.create()
                .texOffs(20, 13).mirror().addBox(0F, -3F, -6F, 0F, 4F, 6F).mirror(false),
                PartPose.offsetAndRotation(0.8F, 0F, -3F, -0.25F, -0.5F, 0F));
        PartDefinition p_shell = p_body.addOrReplaceChild("shell", CubeListBuilder.create()
                .texOffs(46, 0).addBox(-5.5F, -10F, -4F, 11F, 11F, 11F)
                .texOffs(32, 6).addBox(-6.5F, -7F, -1F, 1F, 5F, 5F),
                PartPose.offsetAndRotation(0F, -1F, 1.5F, -0.32F, 0.12F, 0.1F));
        PartDefinition p_barnacle0 = p_shell.addOrReplaceChild("barnacle0", CubeListBuilder.create()
                .texOffs(0, 13).addBox(-1.5F, -2F, -1.5F, 3F, 3F, 3F),
                PartPose.offsetAndRotation(3F, -10.2F, 3F, -0F, 0.2F, 0F));
        PartDefinition p_barnacle1 = p_shell.addOrReplaceChild("barnacle1", CubeListBuilder.create()
                .texOffs(12, 13).addBox(-1F, -1F, -1F, 2F, 2F, 2F),
                PartPose.offsetAndRotation(-2.5F, -10F, 4F, -0F, 0.6F, 0F));
        PartDefinition p_right_claw = p_body.addOrReplaceChild("right_claw", CubeListBuilder.create()
                .texOffs(32, 22).addBox(-3F, -2.5F, -8F, 5F, 6F, 9F),
                PartPose.offsetAndRotation(-3.2F, 0.3F, -4.5F, 0.02F, 0.55F, 0F));
        PartDefinition p_right_finger = p_right_claw.addOrReplaceChild("right_finger", CubeListBuilder.create()
                .texOffs(0, 19).addBox(-2F, -1.5F, -4F, 4F, 3F, 5F),
                PartPose.offsetAndRotation(-0.5F, -1F, -7.5F, -0.1F, -0F, 0F));
        PartDefinition p_right_thumb = p_right_claw.addOrReplaceChild("right_thumb", CubeListBuilder.create()
                .texOffs(60, 22).addBox(-1.5F, -1F, -3F, 3F, 2F, 4F),
                PartPose.offsetAndRotation(-0.5F, 2F, -7.5F, 0.15F, -0F, 0F));
        PartDefinition p_left_claw = p_body.addOrReplaceChild("left_claw", CubeListBuilder.create()
                .texOffs(74, 22).addBox(-1.5F, -2F, -6F, 4F, 5F, 7F),
                PartPose.offsetAndRotation(3.2F, 0.8F, -4.5F, 0.02F, -0.5F, 0F));
        PartDefinition p_left_finger = p_left_claw.addOrReplaceChild("left_finger", CubeListBuilder.create()
                .texOffs(18, 23).addBox(-1.5F, -1F, -3F, 3F, 2F, 4F),
                PartPose.offsetAndRotation(0.5F, -0.8F, -5.5F, -0.1F, -0F, 0F));
        PartDefinition p_left_thumb = p_left_claw.addOrReplaceChild("left_thumb", CubeListBuilder.create()
                .texOffs(0, 27).addBox(-1F, -1F, -3F, 2F, 2F, 3F),
                PartPose.offsetAndRotation(0.5F, 1.6F, -5.5F, 0.15F, -0F, 0F));
        PartDefinition p_leg0_r = p_body.addOrReplaceChild("leg0_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-3F, 0.5F, -2F, -0F, -0.45F, 0F));
        PartDefinition p_leg0_r_a = p_leg0_r.addOrReplaceChild("leg0_r_a", CubeListBuilder.create()
                .texOffs(60, 28).addBox(-5F, -1F, 0F, 5F, 2F, 0F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, 0.35F));
        PartDefinition p_leg0_r_b = p_leg0_r_a.addOrReplaceChild("leg0_r_b", CubeListBuilder.create()
                .texOffs(10, 29).addBox(-6F, -1F, 0.08F, 6F, 2F, 0F),
                PartPose.offsetAndRotation(-5F, 0F, 0F, -0F, -0F, -1.349F));
        PartDefinition p_leg0_r_tip = p_leg0_r_b.addOrReplaceChild("leg0_r_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-6.2F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg0_l = p_body.addOrReplaceChild("leg0_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(3F, 0.5F, -2F, -0F, 0.45F, 0F));
        PartDefinition p_leg0_l_a = p_leg0_l.addOrReplaceChild("leg0_l_a", CubeListBuilder.create()
                .texOffs(60, 28).mirror().addBox(0F, -1F, 0F, 5F, 2F, 0F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, -0.35F));
        PartDefinition p_leg0_l_b = p_leg0_l_a.addOrReplaceChild("leg0_l_b", CubeListBuilder.create()
                .texOffs(10, 29).mirror().addBox(0F, -1F, 0.08F, 6F, 2F, 0F).mirror(false),
                PartPose.offsetAndRotation(5F, 0F, 0F, -0F, -0F, 1.349F));
        PartDefinition p_leg0_l_tip = p_leg0_l_b.addOrReplaceChild("leg0_l_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(6.2F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg1_r = p_body.addOrReplaceChild("leg1_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-3F, 0.5F, 0.5F, -0F, 0.05F, 0F));
        PartDefinition p_leg1_r_a = p_leg1_r.addOrReplaceChild("leg1_r_a", CubeListBuilder.create()
                .texOffs(60, 28).addBox(-5F, -1F, 0F, 5F, 2F, 0F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, 0.35F));
        PartDefinition p_leg1_r_b = p_leg1_r_a.addOrReplaceChild("leg1_r_b", CubeListBuilder.create()
                .texOffs(10, 29).addBox(-6F, -1F, 0.08F, 6F, 2F, 0F),
                PartPose.offsetAndRotation(-5F, 0F, 0F, -0F, -0F, -1.349F));
        PartDefinition p_leg1_r_tip = p_leg1_r_b.addOrReplaceChild("leg1_r_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-6.2F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg1_l = p_body.addOrReplaceChild("leg1_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(3F, 0.5F, 0.5F, -0F, -0.05F, 0F));
        PartDefinition p_leg1_l_a = p_leg1_l.addOrReplaceChild("leg1_l_a", CubeListBuilder.create()
                .texOffs(60, 28).mirror().addBox(0F, -1F, 0F, 5F, 2F, 0F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, -0.35F));
        PartDefinition p_leg1_l_b = p_leg1_l_a.addOrReplaceChild("leg1_l_b", CubeListBuilder.create()
                .texOffs(10, 29).mirror().addBox(0F, -1F, 0.08F, 6F, 2F, 0F).mirror(false),
                PartPose.offsetAndRotation(5F, 0F, 0F, -0F, -0F, 1.349F));
        PartDefinition p_leg1_l_tip = p_leg1_l_b.addOrReplaceChild("leg1_l_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(6.2F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg2_r = p_body.addOrReplaceChild("leg2_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-3F, 0.5F, 3F, -0F, 0.55F, 0F));
        PartDefinition p_leg2_r_a = p_leg2_r.addOrReplaceChild("leg2_r_a", CubeListBuilder.create()
                .texOffs(60, 28).addBox(-5F, -1F, 0F, 5F, 2F, 0F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, 0.35F));
        PartDefinition p_leg2_r_b = p_leg2_r_a.addOrReplaceChild("leg2_r_b", CubeListBuilder.create()
                .texOffs(10, 29).addBox(-6F, -1F, 0.08F, 6F, 2F, 0F),
                PartPose.offsetAndRotation(-5F, 0F, 0F, -0F, -0F, -1.349F));
        PartDefinition p_leg2_r_tip = p_leg2_r_b.addOrReplaceChild("leg2_r_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-6.2F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg2_l = p_body.addOrReplaceChild("leg2_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(3F, 0.5F, 3F, -0F, -0.55F, 0F));
        PartDefinition p_leg2_l_a = p_leg2_l.addOrReplaceChild("leg2_l_a", CubeListBuilder.create()
                .texOffs(60, 28).mirror().addBox(0F, -1F, 0F, 5F, 2F, 0F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, -0.35F));
        PartDefinition p_leg2_l_b = p_leg2_l_a.addOrReplaceChild("leg2_l_b", CubeListBuilder.create()
                .texOffs(10, 29).mirror().addBox(0F, -1F, 0.08F, 6F, 2F, 0F).mirror(false),
                PartPose.offsetAndRotation(5F, 0F, 0F, -0F, -0F, 1.349F));
        PartDefinition p_leg2_l_tip = p_leg2_l_b.addOrReplaceChild("leg2_l_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(6.2F, 0F, 0F, -0F, -0F, 0F));
        return LayerDefinition.create(mesh, 96, 64);
    }
}
