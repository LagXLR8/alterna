package com.huwng.alterna.client.fauna;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Written out from cinderhusk.bbmodel - edit the model there, not here. */
public final class CinderhuskGeometry {
    /** Every bone and the bone it hangs on. */
    static final String[][] BONES = {
            {"body", ""}, {"husk", "body"}, {"twig", "husk"}, {"head", "body"},
            {"right_eye", "head"}, {"left_eye", "head"}, {"right_mandible", "head"}, {"left_mandible", "head"},
            {"right_palp", "head"}, {"left_palp", "head"}, {"right_feeler", "head"}, {"left_feeler", "head"},
            {"leg0_r", "body"}, {"leg0_r_a", "leg0_r"}, {"leg0_r_b", "leg0_r_a"}, {"leg0_r_tip", "leg0_r_b"},
            {"leg0_l", "body"}, {"leg0_l_a", "leg0_l"}, {"leg0_l_b", "leg0_l_a"}, {"leg0_l_tip", "leg0_l_b"},
            {"leg1_r", "body"}, {"leg1_r_a", "leg1_r"}, {"leg1_r_b", "leg1_r_a"}, {"leg1_r_tip", "leg1_r_b"},
            {"leg1_l", "body"}, {"leg1_l_a", "leg1_l"}, {"leg1_l_b", "leg1_l_a"}, {"leg1_l_tip", "leg1_l_b"}};

    private CinderhuskGeometry() {}

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5F, -2F, -9F, 10F, 8F, 18F),
                PartPose.offsetAndRotation(-0F, -5F, 0F, -0F, -0F, 0F));
        PartDefinition p_husk = p_body.addOrReplaceChild("husk", CubeListBuilder.create()
                .texOffs(56, 0).addBox(-13F, -9F, -10F, 26F, 11F, 21F)
                .texOffs(0, 32).addBox(-9F, -17F, -7F, 18F, 8F, 17F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.04F, -0F, 0.02F));
        PartDefinition p_twig = p_husk.addOrReplaceChild("twig", CubeListBuilder.create()
                .texOffs(70, 32).addBox(-4F, -7F, 0F, 8F, 7F, 0F),
                PartPose.offsetAndRotation(6F, -16F, 4F, 0.1F, 0.6F, 0.35F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 95).addBox(-5.5F, -3F, -6F, 11F, 3F, 7F)
                .texOffs(36, 95).addBox(-4.5F, 0F, -5F, 9F, 4F, 6F),
                PartPose.offsetAndRotation(0F, 0.6F, -9F, -0F, -0F, 0F));
        PartDefinition p_right_eye = p_head.addOrReplaceChild("right_eye", CubeListBuilder.create()
                .texOffs(66, 95).addBox(-1F, -3F, -1F, 2F, 3F, 2F)
                .texOffs(74, 95).addBox(-2F, -6.4F, -2.4F, 4F, 4F, 4F),
                PartPose.offsetAndRotation(-3.4F, -3F, -4.6F, -0.08F, 0.1F, -0.16F));
        PartDefinition p_left_eye = p_head.addOrReplaceChild("left_eye", CubeListBuilder.create()
                .texOffs(66, 95).mirror().addBox(-1F, -3F, -1F, 2F, 3F, 2F).mirror(false)
                .texOffs(74, 95).mirror().addBox(-2F, -6.4F, -2.4F, 4F, 4F, 4F).mirror(false),
                PartPose.offsetAndRotation(3.4F, -3F, -4.6F, -0.08F, -0.1F, 0.16F));
        PartDefinition p_right_mandible = p_head.addOrReplaceChild("right_mandible", CubeListBuilder.create()
                .texOffs(90, 95).addBox(-1.5F, -0.6F, -1F, 3F, 5F, 2F),
                PartPose.offsetAndRotation(-2.6F, 1.6F, -5.2F, 0.1F, 0.1F, 0.2F));
        PartDefinition p_left_mandible = p_head.addOrReplaceChild("left_mandible", CubeListBuilder.create()
                .texOffs(90, 95).mirror().addBox(-1.5F, -0.6F, -1F, 3F, 5F, 2F).mirror(false),
                PartPose.offsetAndRotation(2.6F, 1.6F, -5.2F, 0.1F, -0.1F, -0.2F));
        PartDefinition p_right_palp = p_head.addOrReplaceChild("right_palp", CubeListBuilder.create()
                .texOffs(100, 95).addBox(-1.5F, 0F, -0.6F, 3F, 4F, 0F),
                PartPose.offsetAndRotation(-1F, 1F, -5.4F, -0.25F, -0F, 0.12F));
        PartDefinition p_left_palp = p_head.addOrReplaceChild("left_palp", CubeListBuilder.create()
                .texOffs(100, 95).mirror().addBox(-1.5F, 0F, -0.6F, 3F, 4F, 0F).mirror(false),
                PartPose.offsetAndRotation(1F, 1F, -5.4F, -0.25F, -0F, -0.12F));
        PartDefinition p_right_feeler = p_head.addOrReplaceChild("right_feeler", CubeListBuilder.create()
                .texOffs(70, 47).addBox(0F, -20F, -24F, 0F, 24F, 24F),
                PartPose.offsetAndRotation(-5.9F, -2.2F, -1.8F, -0.1F, 0.42F, 0F));
        PartDefinition p_left_feeler = p_head.addOrReplaceChild("left_feeler", CubeListBuilder.create()
                .texOffs(70, 47).mirror().addBox(0F, -20F, -24F, 0F, 24F, 24F).mirror(false),
                PartPose.offsetAndRotation(5.9F, -2.2F, -1.8F, -0.1F, -0.42F, 0F));
        PartDefinition p_leg0_r = p_body.addOrReplaceChild("leg0_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-4F, 4F, -5F, -0F, -0.62F, 0F));
        PartDefinition p_leg0_r_a = p_leg0_r.addOrReplaceChild("leg0_r_a", CubeListBuilder.create()
                .texOffs(118, 32).addBox(-10F, -3.5F, -3.5F, 12F, 7F, 7F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, -0.72F));
        PartDefinition p_leg0_r_b = p_leg0_r_a.addOrReplaceChild("leg0_r_b", CubeListBuilder.create()
                .texOffs(0, 57).addBox(-21F, -2.5F, -2.5F, 22F, 5F, 5F),
                PartPose.offsetAndRotation(-9F, 0F, 0F, -0F, -0F, -0.418F));
        PartDefinition p_leg0_r_tip = p_leg0_r_b.addOrReplaceChild("leg0_r_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-21F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg0_l = p_body.addOrReplaceChild("leg0_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(4F, 4F, -5F, -0F, 0.62F, 0F));
        PartDefinition p_leg0_l_a = p_leg0_l.addOrReplaceChild("leg0_l_a", CubeListBuilder.create()
                .texOffs(118, 32).mirror().addBox(-2F, -3.5F, -3.5F, 12F, 7F, 7F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, 0.72F));
        PartDefinition p_leg0_l_b = p_leg0_l_a.addOrReplaceChild("leg0_l_b", CubeListBuilder.create()
                .texOffs(0, 57).mirror().addBox(-1F, -2.5F, -2.5F, 22F, 5F, 5F).mirror(false),
                PartPose.offsetAndRotation(9F, 0F, 0F, -0F, -0F, 0.418F));
        PartDefinition p_leg0_l_tip = p_leg0_l_b.addOrReplaceChild("leg0_l_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(21F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg1_r = p_body.addOrReplaceChild("leg1_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-4F, 4F, 5F, -0F, 0.62F, 0F));
        PartDefinition p_leg1_r_a = p_leg1_r.addOrReplaceChild("leg1_r_a", CubeListBuilder.create()
                .texOffs(118, 32).addBox(-10F, -3.5F, -3.5F, 12F, 7F, 7F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, -0.72F));
        PartDefinition p_leg1_r_b = p_leg1_r_a.addOrReplaceChild("leg1_r_b", CubeListBuilder.create()
                .texOffs(0, 57).addBox(-21F, -2.5F, -2.5F, 22F, 5F, 5F),
                PartPose.offsetAndRotation(-9F, 0F, 0F, -0F, -0F, -0.418F));
        PartDefinition p_leg1_r_tip = p_leg1_r_b.addOrReplaceChild("leg1_r_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-21F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg1_l = p_body.addOrReplaceChild("leg1_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(4F, 4F, 5F, -0F, -0.62F, 0F));
        PartDefinition p_leg1_l_a = p_leg1_l.addOrReplaceChild("leg1_l_a", CubeListBuilder.create()
                .texOffs(118, 32).mirror().addBox(-2F, -3.5F, -3.5F, 12F, 7F, 7F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, 0.72F));
        PartDefinition p_leg1_l_b = p_leg1_l_a.addOrReplaceChild("leg1_l_b", CubeListBuilder.create()
                .texOffs(0, 57).mirror().addBox(-1F, -2.5F, -2.5F, 22F, 5F, 5F).mirror(false),
                PartPose.offsetAndRotation(9F, 0F, 0F, -0F, -0F, 0.418F));
        PartDefinition p_leg1_l_tip = p_leg1_l_b.addOrReplaceChild("leg1_l_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(21F, 0F, 0F, -0F, -0F, 0F));
        return LayerDefinition.create(mesh, 160, 160);
    }
}
