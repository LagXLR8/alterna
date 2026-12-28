package com.huwng.alterna.client.fauna;

import java.util.Set;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Written out from atomic_dragonfly.bbmodel - edit the model there, not here. */
final class AtomicDragonflyGeometry {
    /** Every bone and the bone it hangs on. */
    static final String[][] BONES = {
            {"body", ""}, {"plate0_r", "body"}, {"plate0_l", "body"}, {"plate1_r", "body"},
            {"plate1_l", "body"}, {"plate2_r", "body"}, {"plate2_l", "body"}, {"neck", "body"},
            {"head", "neck"}, {"right_eye", "head"}, {"left_eye", "head"}, {"right_jaw", "head"},
            {"left_jaw", "head"}, {"right_feeler", "head"}, {"left_feeler", "head"}, {"tail1", "body"},
            {"tail2", "tail1"}, {"tail3", "tail2"}, {"tail4", "tail3"}, {"clasp0", "tail4"},
            {"clasp1", "tail4"}, {"clasp2", "tail4"}, {"sac", "body"}, {"sac_c0", "sac"},
            {"egg0", "sac"}, {"egg1", "sac"}, {"egg2", "sac"}, {"egg3", "sac"},
            {"egg4", "sac"}, {"egg5", "sac"}, {"egg6", "sac"}, {"egg7", "sac"},
            {"egg8", "sac"}, {"egg9", "sac"}, {"right_fore_wing", "body"}, {"right_fore_wing_tip", "right_fore_wing"},
            {"left_fore_wing", "body"}, {"left_fore_wing_tip", "left_fore_wing"}, {"right_hind_wing", "body"}, {"right_hind_wing_tip", "right_hind_wing"},
            {"left_hind_wing", "body"}, {"left_hind_wing_tip", "left_hind_wing"}, {"leg0_r", "body"}, {"leg0_r_shin", "leg0_r"},
            {"leg0_l", "body"}, {"leg0_l_shin", "leg0_l"}, {"leg1_r", "body"}, {"leg1_r_shin", "leg1_r"},
            {"leg1_l", "body"}, {"leg1_l_shin", "leg1_l"}, {"leg2_r", "body"}, {"leg2_r_shin", "leg2_r"},
            {"leg2_l", "body"}, {"leg2_l_shin", "leg2_l"}, {"right_fore_wing_film", "right_fore_wing"}, {"left_fore_wing_film", "left_fore_wing"},
            {"right_hind_wing_film", "right_hind_wing"}, {"left_hind_wing_film", "left_hind_wing"}};
    /** Bones made of see-through cubes, drawn after everything else. */
    static final Set<String> CLEAR = Set.of("sac_c0", "right_fore_wing_film", "left_fore_wing_film", "right_hind_wing_film", "left_hind_wing_film");

    private AtomicDragonflyGeometry() {}

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4F, -3.5F, -5F, 8F, 8F, 11F)
                .texOffs(38, 0).addBox(-3F, -4.4F, -6F, 6F, 2F, 5F),
                PartPose.offsetAndRotation(0F, -2F, 0F, -0.18F, -0F, 0F));
        PartDefinition p_plate0_r = p_body.addOrReplaceChild("plate0_r", CubeListBuilder.create()
                .texOffs(60, 0).addBox(-1F, -1F, -1.5F, 2F, 6F, 4F),
                PartPose.offsetAndRotation(-3.6F, -1.5F, -3F, 0.25F, -0F, 0.35F));
        PartDefinition p_plate0_l = p_body.addOrReplaceChild("plate0_l", CubeListBuilder.create()
                .texOffs(60, 0).mirror().addBox(-1F, -1F, -1.5F, 2F, 6F, 4F).mirror(false),
                PartPose.offsetAndRotation(3.6F, -1.5F, -3F, 0.25F, -0F, -0.35F));
        PartDefinition p_plate1_r = p_body.addOrReplaceChild("plate1_r", CubeListBuilder.create()
                .texOffs(60, 0).mirror().addBox(-1.043F, -0.944F, -0.804F, 2F, 6F, 4F).mirror(false),
                PartPose.offsetAndRotation(-3.6F, -1.5F, 0.4F, 0.25F, -0F, 0.35F));
        PartDefinition p_plate1_l = p_body.addOrReplaceChild("plate1_l", CubeListBuilder.create()
                .texOffs(60, 0).mirror().addBox(-0.957F, -0.944F, -0.804F, 2F, 6F, 4F).mirror(false),
                PartPose.offsetAndRotation(3.6F, -1.5F, 0.4F, 0.25F, -0F, -0.35F));
        PartDefinition p_plate2_r = p_body.addOrReplaceChild("plate2_r", CubeListBuilder.create()
                .texOffs(60, 0).mirror().addBox(-1.043F, -0.944F, -0.104F, 2F, 6F, 4F).mirror(false),
                PartPose.offsetAndRotation(-3.6F, -1.5F, 3.8F, 0.25F, -0F, 0.35F));
        PartDefinition p_plate2_l = p_body.addOrReplaceChild("plate2_l", CubeListBuilder.create()
                .texOffs(60, 0).mirror().addBox(-0.957F, -0.944F, -0.104F, 2F, 6F, 4F).mirror(false),
                PartPose.offsetAndRotation(3.6F, -1.5F, 3.8F, 0.25F, -0F, -0.35F));
        PartDefinition p_neck = p_body.addOrReplaceChild("neck", CubeListBuilder.create()
                .texOffs(72, 0).addBox(-2F, -2F, -2F, 4F, 4F, 3F),
                PartPose.offsetAndRotation(0F, -0.5F, -5F, -0F, -0F, 0F));
        PartDefinition p_head = p_neck.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(86, 0).addBox(-3F, -3.5F, -5F, 6F, 7F, 5F)
                .texOffs(108, 0).addBox(-2F, -4.2F, -5.6F, 4F, 3F, 2F)
                .texOffs(120, 0).addBox(-1.5F, 1.5F, -6F, 3F, 3F, 2F),
                PartPose.offsetAndRotation(0F, 0F, -1.5F, 0.3F, -0F, 0F));
        PartDefinition p_right_eye = p_head.addOrReplaceChild("right_eye", CubeListBuilder.create()
                .texOffs(130, 0).addBox(-2.5F, -3F, -3F, 5F, 6F, 6F),
                PartPose.offsetAndRotation(-3.4F, -0.6F, -2.8F, -0F, 0.12F, 0F));
        PartDefinition p_left_eye = p_head.addOrReplaceChild("left_eye", CubeListBuilder.create()
                .texOffs(130, 0).mirror().addBox(-2.5F, -3F, -3F, 5F, 6F, 6F).mirror(false),
                PartPose.offsetAndRotation(3.4F, -0.6F, -2.8F, -0F, -0.12F, 0F));
        PartDefinition p_right_jaw = p_head.addOrReplaceChild("right_jaw", CubeListBuilder.create()
                .texOffs(152, 0).addBox(0F, 0F, -2F, 0F, 5F, 4F),
                PartPose.offsetAndRotation(-1.6F, 3.6F, -5F, 0.15F, -0F, -0.12F));
        PartDefinition p_left_jaw = p_head.addOrReplaceChild("left_jaw", CubeListBuilder.create()
                .texOffs(152, 0).mirror().addBox(0F, 0F, -2F, 0F, 5F, 4F).mirror(false),
                PartPose.offsetAndRotation(1.6F, 3.6F, -5F, 0.15F, -0F, 0.12F));
        PartDefinition p_right_feeler = p_head.addOrReplaceChild("right_feeler", CubeListBuilder.create()
                .texOffs(160, 0).addBox(0F, -1F, -8F, 0F, 2F, 8F),
                PartPose.offsetAndRotation(-1.6F, -3.8F, -4.6F, -0.45F, 0.75F, 0.8F));
        PartDefinition p_left_feeler = p_head.addOrReplaceChild("left_feeler", CubeListBuilder.create()
                .texOffs(160, 0).mirror().addBox(0F, -1F, -8F, 0F, 2F, 8F).mirror(false),
                PartPose.offsetAndRotation(1.6F, -3.8F, -4.6F, -0.45F, -0.75F, 0.8F));
        PartDefinition p_tail1 = p_body.addOrReplaceChild("tail1", CubeListBuilder.create()
                .texOffs(176, 0).addBox(-2.5F, -2.5F, 0F, 5F, 5F, 8F),
                PartPose.offsetAndRotation(0F, 1.5F, 5F, -0.62F, -0F, 0F));
        PartDefinition p_tail2 = p_tail1.addOrReplaceChild("tail2", CubeListBuilder.create()
                .texOffs(202, 0).addBox(-2.5F, -2.5F, 0F, 5F, 5F, 8F, new CubeDeformation(-0.14F)),
                PartPose.offsetAndRotation(0F, 0F, 7.4F, -0.22F, -0F, 0F));
        PartDefinition p_tail3 = p_tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                .texOffs(228, 0).addBox(-2F, -2F, 0F, 4F, 4F, 8F),
                PartPose.offsetAndRotation(0F, 0F, 7.4F, -0.1F, -0F, 0F));
        PartDefinition p_tail4 = p_tail3.addOrReplaceChild("tail4", CubeListBuilder.create()
                .texOffs(0, 19).addBox(-2.5F, -2F, 0F, 5F, 4F, 6F),
                PartPose.offsetAndRotation(0F, 0F, 7.4F, 0.12F, -0F, 0F));
        PartDefinition p_clasp0 = p_tail4.addOrReplaceChild("clasp0", CubeListBuilder.create()
                .texOffs(22, 19).addBox(0F, 0F, -1F, 0F, 4F, 2F),
                PartPose.offsetAndRotation(-1.5F, 0F, 5.8F, 1.57F, -0F, 0.21F));
        PartDefinition p_clasp1 = p_tail4.addOrReplaceChild("clasp1", CubeListBuilder.create()
                .texOffs(22, 19).mirror().addBox(0F, 0F, -1F, 0F, 4F, 2F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 5.8F, 1.72F, -0F, 0F));
        PartDefinition p_clasp2 = p_tail4.addOrReplaceChild("clasp2", CubeListBuilder.create()
                .texOffs(22, 19).mirror().addBox(0F, 0F, -1F, 0F, 4F, 2F).mirror(false),
                PartPose.offsetAndRotation(1.5F, 0F, 5.8F, 1.57F, -0F, -0.21F));
        PartDefinition p_sac = p_body.addOrReplaceChild("sac", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -3.5F, 3.5F, 0.18F, -0F, 0F));
        PartDefinition p_sac_c0 = p_sac.addOrReplaceChild("sac_c0", CubeListBuilder.create()
                .texOffs(0, 31).addBox(-9F, -15.5F, -4F, 16F, 16F, 16F),
                PartPose.offsetAndRotation(1F, 0F, -4.8F, -0.175F, -0F, 0F));
        PartDefinition p_egg0 = p_sac.addOrReplaceChild("egg0", CubeListBuilder.create()
                .texOffs(26, 19).addBox(-2.5F, -2.5F, -2.5F, 5F, 5F, 5F),
                PartPose.offsetAndRotation(-3.6F, -3.2F, -2.6F, 0.092F, 0.141F, 0F));
        PartDefinition p_egg1 = p_sac.addOrReplaceChild("egg1", CubeListBuilder.create()
                .texOffs(46, 19).addBox(-2.5F, -2.5F, -2.5F, 5F, 5F, 5F),
                PartPose.offsetAndRotation(3.4F, -3.4F, -2.2F, -0.055F, 0.452F, 0F));
        PartDefinition p_egg2 = p_sac.addOrReplaceChild("egg2", CubeListBuilder.create()
                .texOffs(66, 19).addBox(-3F, -3F, -3F, 6F, 6F, 6F),
                PartPose.offsetAndRotation(0F, -4.2F, 3F, 0.059F, 0.065F, 0F));
        PartDefinition p_egg3 = p_sac.addOrReplaceChild("egg3", CubeListBuilder.create()
                .texOffs(90, 19).addBox(-2.5F, -2.5F, -2.5F, 5F, 5F, 5F),
                PartPose.offsetAndRotation(-3.8F, -7.2F, 1.2F, 0.004F, 0.129F, 0F));
        PartDefinition p_egg4 = p_sac.addOrReplaceChild("egg4", CubeListBuilder.create()
                .texOffs(110, 19).addBox(-2.5F, -2.5F, -2.5F, 5F, 5F, 5F),
                PartPose.offsetAndRotation(3.8F, -7F, 2F, 0.03F, 0.423F, 0F));
        PartDefinition p_egg5 = p_sac.addOrReplaceChild("egg5", CubeListBuilder.create()
                .texOffs(130, 19).addBox(-2.5F, -2.5F, -2.5F, 5F, 5F, 5F),
                PartPose.offsetAndRotation(0F, -8.6F, -1.8F, 0.138F, 0.215F, 0F));
        PartDefinition p_egg6 = p_sac.addOrReplaceChild("egg6", CubeListBuilder.create()
                .texOffs(150, 19).addBox(-2.5F, -2.5F, -2.5F, 5F, 5F, 5F),
                PartPose.offsetAndRotation(-0.4F, -11F, 2.2F, 0.133F, 0.346F, 0F));
        PartDefinition p_egg7 = p_sac.addOrReplaceChild("egg7", CubeListBuilder.create()
                .texOffs(170, 19).addBox(-1.586F, -2.128F, -2.901F, 4F, 4F, 4F),
                PartPose.offsetAndRotation(-3.4F, -3.2F, 5.2F, 0.142F, 0.427F, 0F));
        PartDefinition p_egg8 = p_sac.addOrReplaceChild("egg8", CubeListBuilder.create()
                .texOffs(186, 19).addBox(-1.588F, -2.037F, -2.91F, 4F, 4F, 4F),
                PartPose.offsetAndRotation(3.8F, -3F, 5.4F, 0.04F, 0.425F, 0F));
        PartDefinition p_egg9 = p_sac.addOrReplaceChild("egg9", CubeListBuilder.create()
                .texOffs(202, 19).addBox(-2F, -2F, -2F, 4F, 4F, 4F),
                PartPose.offsetAndRotation(0F, -3.4F, -5F, 0.014F, 0.053F, 0F));
        PartDefinition p_right_fore_wing = p_body.addOrReplaceChild("right_fore_wing", CubeListBuilder.create()
                .texOffs(82, 95).addBox(-33F, -1F, -1.5F, 33F, 2F, 2F),
                PartPose.offsetAndRotation(-3.6F, -2.6F, -3.5F, -0.42F, -0.34F, 0.62F));
        PartDefinition p_right_fore_wing_tip = p_right_fore_wing.addOrReplaceChild("right_fore_wing_tip", CubeListBuilder.create()
                .texOffs(152, 95).addBox(-1.5F, -0.9F, -1F, 3F, 2F, 4F),
                PartPose.offsetAndRotation(-32F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_left_fore_wing = p_body.addOrReplaceChild("left_fore_wing", CubeListBuilder.create()
                .texOffs(82, 95).mirror().addBox(0F, -1F, -1.5F, 33F, 2F, 2F).mirror(false),
                PartPose.offsetAndRotation(3.6F, -2.6F, -3.5F, -0.42F, 0.34F, -0.62F));
        PartDefinition p_left_fore_wing_tip = p_left_fore_wing.addOrReplaceChild("left_fore_wing_tip", CubeListBuilder.create()
                .texOffs(152, 95).mirror().addBox(-1.5F, -0.9F, -1F, 3F, 2F, 4F).mirror(false),
                PartPose.offsetAndRotation(32F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_right_hind_wing = p_body.addOrReplaceChild("right_hind_wing", CubeListBuilder.create()
                .texOffs(0, 104).addBox(-31F, -1F, -1.5F, 31F, 2F, 2F),
                PartPose.offsetAndRotation(-3.6F, -2.6F, 1.5F, -0.42F, 0.3F, 0.05F));
        PartDefinition p_right_hind_wing_tip = p_right_hind_wing.addOrReplaceChild("right_hind_wing_tip", CubeListBuilder.create()
                .texOffs(152, 95).mirror().addBox(-1.5F, -0.9F, -1F, 3F, 2F, 4F).mirror(false),
                PartPose.offsetAndRotation(-30F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_left_hind_wing = p_body.addOrReplaceChild("left_hind_wing", CubeListBuilder.create()
                .texOffs(0, 104).mirror().addBox(0F, -1F, -1.5F, 31F, 2F, 2F).mirror(false),
                PartPose.offsetAndRotation(3.6F, -2.6F, 1.5F, -0.42F, -0.3F, -0.05F));
        PartDefinition p_left_hind_wing_tip = p_left_hind_wing.addOrReplaceChild("left_hind_wing_tip", CubeListBuilder.create()
                .texOffs(152, 95).mirror().addBox(-1.5F, -0.9F, -1F, 3F, 2F, 4F).mirror(false),
                PartPose.offsetAndRotation(30F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg0_r = p_body.addOrReplaceChild("leg0_r", CubeListBuilder.create()
                .texOffs(66, 104).addBox(0F, 0F, -1.5F, 0F, 8F, 3F),
                PartPose.offsetAndRotation(-2.6F, 3.8F, -3.5F, -0.55F, -0F, 0.55F));
        PartDefinition p_leg0_r_shin = p_leg0_r.addOrReplaceChild("leg0_r_shin", CubeListBuilder.create()
                .texOffs(72, 104).addBox(0F, 0F, -2F, 0F, 11F, 4F),
                PartPose.offsetAndRotation(0F, 7.4F, 0F, 0.35F, -0F, -0.65F));
        PartDefinition p_leg0_l = p_body.addOrReplaceChild("leg0_l", CubeListBuilder.create()
                .texOffs(66, 104).mirror().addBox(0F, 0F, -1.5F, 0F, 8F, 3F).mirror(false),
                PartPose.offsetAndRotation(2.6F, 3.8F, -3.5F, -0.55F, -0F, -0.55F));
        PartDefinition p_leg0_l_shin = p_leg0_l.addOrReplaceChild("leg0_l_shin", CubeListBuilder.create()
                .texOffs(72, 104).mirror().addBox(0F, 0F, -2F, 0F, 11F, 4F).mirror(false),
                PartPose.offsetAndRotation(0F, 7.4F, 0F, 0.35F, -0F, 0.65F));
        PartDefinition p_leg1_r = p_body.addOrReplaceChild("leg1_r", CubeListBuilder.create()
                .texOffs(66, 104).mirror().addBox(0F, 0F, -1.5F, 0F, 8F, 3F).mirror(false),
                PartPose.offsetAndRotation(-2.6F, 3.8F, -1F, -0.3F, -0F, 0.55F));
        PartDefinition p_leg1_r_shin = p_leg1_r.addOrReplaceChild("leg1_r_shin", CubeListBuilder.create()
                .texOffs(72, 104).mirror().addBox(0F, 0F, -2F, 0F, 11F, 4F).mirror(false),
                PartPose.offsetAndRotation(0F, 7.4F, 0F, 0.35F, -0F, -0.65F));
        PartDefinition p_leg1_l = p_body.addOrReplaceChild("leg1_l", CubeListBuilder.create()
                .texOffs(66, 104).mirror().addBox(0F, 0F, -1.5F, 0F, 8F, 3F).mirror(false),
                PartPose.offsetAndRotation(2.6F, 3.8F, -1F, -0.3F, -0F, -0.55F));
        PartDefinition p_leg1_l_shin = p_leg1_l.addOrReplaceChild("leg1_l_shin", CubeListBuilder.create()
                .texOffs(72, 104).mirror().addBox(0F, 0F, -2F, 0F, 11F, 4F).mirror(false),
                PartPose.offsetAndRotation(0F, 7.4F, 0F, 0.35F, -0F, 0.65F));
        PartDefinition p_leg2_r = p_body.addOrReplaceChild("leg2_r", CubeListBuilder.create()
                .texOffs(66, 104).mirror().addBox(0F, 0F, -1.5F, 0F, 8F, 3F).mirror(false),
                PartPose.offsetAndRotation(-2.6F, 3.8F, 1.5F, -0.05F, -0F, 0.55F));
        PartDefinition p_leg2_r_shin = p_leg2_r.addOrReplaceChild("leg2_r_shin", CubeListBuilder.create()
                .texOffs(72, 104).mirror().addBox(0F, 0F, -2F, 0F, 11F, 4F).mirror(false),
                PartPose.offsetAndRotation(0F, 7.4F, 0F, 0.35F, -0F, -0.65F));
        PartDefinition p_leg2_l = p_body.addOrReplaceChild("leg2_l", CubeListBuilder.create()
                .texOffs(66, 104).mirror().addBox(0F, 0F, -1.5F, 0F, 8F, 3F).mirror(false),
                PartPose.offsetAndRotation(2.6F, 3.8F, 1.5F, -0.05F, -0F, -0.55F));
        PartDefinition p_leg2_l_shin = p_leg2_l.addOrReplaceChild("leg2_l_shin", CubeListBuilder.create()
                .texOffs(72, 104).mirror().addBox(0F, 0F, -2F, 0F, 11F, 4F).mirror(false),
                PartPose.offsetAndRotation(0F, 7.4F, 0F, 0.35F, -0F, 0.65F));
        PartDefinition p_right_fore_wing_film = p_right_fore_wing.addOrReplaceChild("right_fore_wing_film", CubeListBuilder.create()
                .texOffs(0, 95).addBox(-32F, 0F, 0.5F, 32F, 0F, 9F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_left_fore_wing_film = p_left_fore_wing.addOrReplaceChild("left_fore_wing_film", CubeListBuilder.create()
                .texOffs(0, 95).mirror().addBox(0F, 0F, 0.5F, 32F, 0F, 9F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_hind_wing_film = p_right_hind_wing.addOrReplaceChild("right_hind_wing_film", CubeListBuilder.create()
                .texOffs(166, 95).addBox(-30F, 0F, 0.5F, 30F, 0F, 9F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_left_hind_wing_film = p_left_hind_wing.addOrReplaceChild("left_hind_wing_film", CubeListBuilder.create()
                .texOffs(166, 95).mirror().addBox(0F, 0F, 0.5F, 30F, 0F, 9F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 256, 256);
    }
}
