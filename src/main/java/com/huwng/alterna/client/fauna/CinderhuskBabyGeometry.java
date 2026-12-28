package com.huwng.alterna.client.fauna;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Written out from cinderhusk_baby.bbmodel - edit the model there, not here. */
public final class CinderhuskBabyGeometry {
    /** Every bone and the bone it hangs on. */
    static final String[][] BONES = {
            {"body", ""}, {"head", "body"}, {"right_eye", "head"}, {"left_eye", "head"},
            {"right_mandible", "head"}, {"left_mandible", "head"}, {"right_palp", "head"}, {"left_palp", "head"},
            {"right_feeler", "head"}, {"right_feeler_c0", "right_feeler"}, {"left_feeler", "head"}, {"left_feeler_c0", "left_feeler"},
            {"husk", "body"}, {"twig", "husk"}, {"leg0_r", "body"}, {"leg0_r_a", "leg0_r"},
            {"leg0_r_b", "leg0_r_a"}, {"leg0_r_tip", "leg0_r_b"}, {"leg0_l", "body"}, {"leg0_l_a", "leg0_l"},
            {"leg0_l_b", "leg0_l_a"}, {"leg0_l_tip", "leg0_l_b"}, {"leg1_r", "body"}, {"leg1_r_a", "leg1_r"},
            {"leg1_r_b", "leg1_r_a"}, {"leg1_r_tip", "leg1_r_b"}, {"leg1_l", "body"}, {"leg1_l_a", "leg1_l"},
            {"leg1_l_b", "leg1_l_a"}, {"leg1_l_tip", "leg1_l_b"}};

    private CinderhuskBabyGeometry() {}

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4F, -3F, -5F, 8F, 5F, 10F),
                PartPose.offsetAndRotation(0F, 14.6F, 0F, -0F, -0F, 0F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 46).addBox(-4.5F, -2.4F, -4F, 9F, 2F, 5F)
                .texOffs(28, 46).addBox(-3.5F, -0.4F, -3.4F, 7F, 3F, 4F),
                PartPose.offsetAndRotation(0F, -1.4F, -4.6F, -0F, -0F, 0F));
        PartDefinition p_right_eye = p_head.addOrReplaceChild("right_eye", CubeListBuilder.create()
                .texOffs(50, 46).addBox(-1F, -2F, -1F, 2F, 2F, 2F)
                .texOffs(58, 46).addBox(-2F, -5.4F, -2.4F, 4F, 4F, 4F),
                PartPose.offsetAndRotation(-2.7F, -2.4F, -3F, -0.08F, 0.1F, -0.16F));
        PartDefinition p_left_eye = p_head.addOrReplaceChild("left_eye", CubeListBuilder.create()
                .texOffs(50, 46).mirror().addBox(-1F, -2F, -1F, 2F, 2F, 2F).mirror(false)
                .texOffs(58, 46).mirror().addBox(-2F, -5.4F, -2.4F, 4F, 4F, 4F).mirror(false),
                PartPose.offsetAndRotation(2.7F, -2.4F, -3F, -0.08F, -0.1F, 0.16F));
        PartDefinition p_right_mandible = p_head.addOrReplaceChild("right_mandible", CubeListBuilder.create()
                .texOffs(74, 46).addBox(-1F, -0.6F, -1F, 2F, 4F, 2F),
                PartPose.offsetAndRotation(-1.9F, 0.8F, -3.8F, 0.1F, 0.1F, 0.2F));
        PartDefinition p_left_mandible = p_head.addOrReplaceChild("left_mandible", CubeListBuilder.create()
                .texOffs(74, 46).mirror().addBox(-1F, -0.6F, -1F, 2F, 4F, 2F).mirror(false),
                PartPose.offsetAndRotation(1.9F, 0.8F, -3.8F, 0.1F, -0.1F, -0.2F));
        PartDefinition p_right_palp = p_head.addOrReplaceChild("right_palp", CubeListBuilder.create()
                .texOffs(82, 46).addBox(-1.5F, 0F, -0.6F, 3F, 3F, 0F),
                PartPose.offsetAndRotation(-0.7F, 0.4F, -3.8F, -0.25F, -0F, 0.12F));
        PartDefinition p_left_palp = p_head.addOrReplaceChild("left_palp", CubeListBuilder.create()
                .texOffs(82, 46).mirror().addBox(-1.5F, 0F, -0.6F, 3F, 3F, 0F).mirror(false),
                PartPose.offsetAndRotation(0.7F, 0.4F, -3.8F, -0.25F, -0F, -0.12F));
        PartDefinition p_right_feeler = p_head.addOrReplaceChild("right_feeler", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-4.2F, -2.2F, -1F, 0.05F, 0.95F, 0F));
        PartDefinition p_right_feeler_c0 = p_right_feeler.addOrReplaceChild("right_feeler_c0", CubeListBuilder.create()
                .texOffs(62, 0).addBox(0F, -12F, -11F, 0F, 13F, 12F),
                PartPose.offsetAndRotation(2F, 1F, -8F, -0F, 3.054F, 0F));
        PartDefinition p_left_feeler = p_head.addOrReplaceChild("left_feeler", CubeListBuilder.create(),
                PartPose.offsetAndRotation(4.2F, -2.2F, -1F, 0.05F, -0.95F, 0F));
        PartDefinition p_left_feeler_c0 = p_left_feeler.addOrReplaceChild("left_feeler_c0", CubeListBuilder.create()
                .texOffs(62, 0).addBox(0F, -12F, -11F, 0F, 13F, 12F),
                PartPose.offsetAndRotation(1F, 1F, -9F, -0F, 3.054F, 0F));
        PartDefinition p_husk = p_body.addOrReplaceChild("husk", CubeListBuilder.create()
                .texOffs(0, 15).addBox(-7F, -6F, -6F, 14F, 7F, 13F)
                .texOffs(54, 25).addBox(-5F, -10F, -4F, 10F, 4F, 9F),
                PartPose.offsetAndRotation(0F, -3F, 0.5F, -0.06F, -0F, 0.07F));
        PartDefinition p_twig = p_husk.addOrReplaceChild("twig", CubeListBuilder.create()
                .texOffs(0, 35).addBox(-3F, -6F, 0F, 7F, 7F, 0F),
                PartPose.offsetAndRotation(1.5F, -9.6F, 1F, -0F, -0.5F, 0.08F));
        PartDefinition p_leg0_r = p_body.addOrReplaceChild("leg0_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-3F, 0.6F, -3F, -0F, -0.62F, 0F));
        PartDefinition p_leg0_r_a = p_leg0_r.addOrReplaceChild("leg0_r_a", CubeListBuilder.create()
                .texOffs(14, 35).addBox(-5.5F, -2F, -2F, 7F, 4F, 4F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, -0.62F));
        PartDefinition p_leg0_r_b = p_leg0_r_a.addOrReplaceChild("leg0_r_b", CubeListBuilder.create()
                .texOffs(36, 38).addBox(-9.5F, -2F, -2.1F, 11F, 4F, 4F),
                PartPose.offsetAndRotation(-4.6F, 0F, 0F, -0F, -0F, -0.072F));
        PartDefinition p_leg0_r_tip = p_leg0_r_b.addOrReplaceChild("leg0_r_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-9.6F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg0_l = p_body.addOrReplaceChild("leg0_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(3F, 0.6F, -3F, -0F, 0.62F, 0F));
        PartDefinition p_leg0_l_a = p_leg0_l.addOrReplaceChild("leg0_l_a", CubeListBuilder.create()
                .texOffs(14, 35).mirror().addBox(-1.5F, -2F, -2F, 7F, 4F, 4F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, 0.62F));
        PartDefinition p_leg0_l_b = p_leg0_l_a.addOrReplaceChild("leg0_l_b", CubeListBuilder.create()
                .texOffs(36, 38).mirror().addBox(-1.5F, -2F, -2.1F, 11F, 4F, 4F).mirror(false),
                PartPose.offsetAndRotation(4.6F, 0F, 0F, -0F, -0F, 0.072F));
        PartDefinition p_leg0_l_tip = p_leg0_l_b.addOrReplaceChild("leg0_l_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(9.6F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg1_r = p_body.addOrReplaceChild("leg1_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-3F, 0.6F, 3F, -0F, 0.62F, 0F));
        PartDefinition p_leg1_r_a = p_leg1_r.addOrReplaceChild("leg1_r_a", CubeListBuilder.create()
                .texOffs(14, 35).addBox(-5.5F, -2F, -2F, 7F, 4F, 4F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, -0.62F));
        PartDefinition p_leg1_r_b = p_leg1_r_a.addOrReplaceChild("leg1_r_b", CubeListBuilder.create()
                .texOffs(36, 38).addBox(-9.5F, -2F, -2.1F, 11F, 4F, 4F),
                PartPose.offsetAndRotation(-4.6F, 0F, 0F, -0F, -0F, -0.072F));
        PartDefinition p_leg1_r_tip = p_leg1_r_b.addOrReplaceChild("leg1_r_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-9.6F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg1_l = p_body.addOrReplaceChild("leg1_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(3F, 0.6F, 3F, -0F, -0.62F, 0F));
        PartDefinition p_leg1_l_a = p_leg1_l.addOrReplaceChild("leg1_l_a", CubeListBuilder.create()
                .texOffs(14, 35).mirror().addBox(-1.5F, -2F, -2F, 7F, 4F, 4F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, 0.62F));
        PartDefinition p_leg1_l_b = p_leg1_l_a.addOrReplaceChild("leg1_l_b", CubeListBuilder.create()
                .texOffs(36, 38).mirror().addBox(-1.5F, -2F, -2.1F, 11F, 4F, 4F).mirror(false),
                PartPose.offsetAndRotation(4.6F, 0F, 0F, -0F, -0F, 0.072F));
        PartDefinition p_leg1_l_tip = p_leg1_l_b.addOrReplaceChild("leg1_l_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(9.6F, 0F, 0F, -0F, -0F, 0F));
        return LayerDefinition.create(mesh, 96, 96);
    }
}
