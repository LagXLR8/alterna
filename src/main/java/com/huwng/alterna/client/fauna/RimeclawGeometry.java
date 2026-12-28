package com.huwng.alterna.client.fauna;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Written out from rimeclaw.bbmodel - edit the model there, not here. */
public final class RimeclawGeometry {
    /** Every bone and the bone it hangs on. */
    static final String[][] BONES = {
            {"body", ""}, {"head", "body"}, {"right_mandible", "head"}, {"left_mandible", "head"},
            {"palp0_r", "head"}, {"palp0_l", "head"}, {"palp1_r", "head"}, {"palp1_l", "head"},
            {"polyp0", "body"}, {"polyp1", "body"}, {"polyp2", "body"}, {"polyp3", "body"},
            {"polyp4", "body"}, {"polyp5", "body"}, {"polyp6", "body"}, {"polyp7", "body"},
            {"polyp8", "body"}, {"polyp9", "body"}, {"polyp10", "body"}, {"crest_r", "body"},
            {"crest_l", "body"}, {"crest_back", "body"}, {"leg0_r", "body"}, {"leg0_r_a", "leg0_r"},
            {"leg0_r_b", "leg0_r_a"}, {"leg0_r_hoar2", "leg0_r_b"}, {"leg0_r_nail0", "leg0_r_b"}, {"leg0_r_nail1", "leg0_r_b"},
            {"leg0_r_tip", "leg0_r_b"}, {"leg0_r_hoar", "leg0_r_a"}, {"leg0_l", "body"}, {"leg0_l_a", "leg0_l"},
            {"leg0_l_b", "leg0_l_a"}, {"leg0_l_hoar2", "leg0_l_b"}, {"leg0_l_nail0", "leg0_l_b"}, {"leg0_l_nail1", "leg0_l_b"},
            {"leg0_l_tip", "leg0_l_b"}, {"leg0_l_hoar", "leg0_l_a"}, {"leg1_r", "body"}, {"leg1_r_a", "leg1_r"},
            {"leg1_r_b", "leg1_r_a"}, {"leg1_r_hoar2", "leg1_r_b"}, {"leg1_r_nail0", "leg1_r_b"}, {"leg1_r_nail1", "leg1_r_b"},
            {"leg1_r_tip", "leg1_r_b"}, {"leg1_r_hoar", "leg1_r_a"}, {"leg1_l", "body"}, {"leg1_l_a", "leg1_l"},
            {"leg1_l_b", "leg1_l_a"}, {"leg1_l_hoar2", "leg1_l_b"}, {"leg1_l_nail0", "leg1_l_b"}, {"leg1_l_nail1", "leg1_l_b"},
            {"leg1_l_tip", "leg1_l_b"}, {"leg1_l_hoar", "leg1_l_a"}, {"leg2_r", "body"}, {"leg2_r_a", "leg2_r"},
            {"leg2_r_b", "leg2_r_a"}, {"leg2_r_hoar2", "leg2_r_b"}, {"leg2_r_nail0", "leg2_r_b"}, {"leg2_r_nail1", "leg2_r_b"},
            {"leg2_r_tip", "leg2_r_b"}, {"leg2_r_hoar", "leg2_r_a"}, {"leg2_l", "body"}, {"leg2_l_a", "leg2_l"},
            {"leg2_l_b", "leg2_l_a"}, {"leg2_l_hoar2", "leg2_l_b"}, {"leg2_l_nail0", "leg2_l_b"}, {"leg2_l_nail1", "leg2_l_b"},
            {"leg2_l_tip", "leg2_l_b"}, {"leg2_l_hoar", "leg2_l_a"}, {"arm", "body"}, {"claw", "arm"},
            {"claw_hoar", "claw"}, {"lure0", "claw"}, {"lure1", "claw"}, {"jaw_top", "claw"},
            {"teeth_top", "jaw_top"}, {"jaw_low", "claw"}, {"teeth_low", "jaw_low"}, {"small_arm", "body"},
            {"small_claw", "small_arm"}, {"small_finger", "small_claw"}, {"small_thumb", "small_claw"}};

    private RimeclawGeometry() {}

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-19F, -6F, -14F, 38F, 9F, 31F)
                .texOffs(138, 0).addBox(-14F, -8F, -9F, 28F, 3F, 22F)
                .texOffs(138, 25).addBox(-13F, 2F, -10F, 26F, 7F, 22F),
                PartPose.offsetAndRotation(-0F, -13F, 0F, -0F, -0F, 0F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 40).addBox(-9F, -2F, -5F, 18F, 10F, 7F),
                PartPose.offsetAndRotation(0F, 3F, -12F, -0F, -0F, 0F));
        PartDefinition p_right_mandible = p_head.addOrReplaceChild("right_mandible", CubeListBuilder.create()
                .texOffs(238, 0).addBox(-2.5F, -1F, -2F, 5F, 10F, 2F),
                PartPose.offsetAndRotation(-4.5F, 2F, -5.2F, 0.12F, -0F, -0.42F));
        PartDefinition p_left_mandible = p_head.addOrReplaceChild("left_mandible", CubeListBuilder.create()
                .texOffs(238, 0).mirror().addBox(-2.5F, -1F, -2F, 5F, 10F, 2F).mirror(false),
                PartPose.offsetAndRotation(4.5F, 2F, -5.2F, 0.12F, -0F, 0.42F));
        PartDefinition p_palp0_r = p_head.addOrReplaceChild("palp0_r", CubeListBuilder.create()
                .texOffs(238, 12).addBox(-1.5F, 0F, 0F, 3F, 7F, 0F),
                PartPose.offsetAndRotation(-3.4F, -1.6F, -5.3F, -0.3F, -0F, 0.3F));
        PartDefinition p_palp0_l = p_head.addOrReplaceChild("palp0_l", CubeListBuilder.create()
                .texOffs(238, 12).mirror().addBox(-1.5F, 0F, 0F, 3F, 7F, 0F).mirror(false),
                PartPose.offsetAndRotation(3.4F, -1.6F, -5.3F, -0.3F, -0F, -0.3F));
        PartDefinition p_palp1_r = p_head.addOrReplaceChild("palp1_r", CubeListBuilder.create()
                .texOffs(244, 12).addBox(-1.5F, 0F, 0F, 3F, 7F, 0F),
                PartPose.offsetAndRotation(-1.2F, -2.2F, -5.6F, -0.3F, -0F, 0.12F));
        PartDefinition p_palp1_l = p_head.addOrReplaceChild("palp1_l", CubeListBuilder.create()
                .texOffs(244, 12).mirror().addBox(-1.5F, 0F, 0F, 3F, 7F, 0F).mirror(false),
                PartPose.offsetAndRotation(1.2F, -2.2F, -5.6F, -0.3F, -0F, -0.12F));
        PartDefinition p_polyp0 = p_body.addOrReplaceChild("polyp0", CubeListBuilder.create()
                .texOffs(50, 40).addBox(-3F, -5F, -3F, 6F, 6F, 6F),
                PartPose.offsetAndRotation(-9F, -7.4F, -6F, 0.1F, 0.3F, -0.1F));
        PartDefinition p_polyp1 = p_body.addOrReplaceChild("polyp1", CubeListBuilder.create()
                .texOffs(238, 19).addBox(-2F, -3F, -2F, 4F, 4F, 4F),
                PartPose.offsetAndRotation(-14F, -5.4F, -1F, 0.1F, 0.7F, -0.3F));
        PartDefinition p_polyp2 = p_body.addOrReplaceChild("polyp2", CubeListBuilder.create()
                .texOffs(234, 27).addBox(-2.5F, -4F, -2.5F, 5F, 5F, 5F),
                PartPose.offsetAndRotation(-6F, -7.4F, 2F, 0.1F, -0.4F, -0.15F));
        PartDefinition p_polyp3 = p_body.addOrReplaceChild("polyp3", CubeListBuilder.create()
                .texOffs(234, 37).addBox(-2F, -3F, -2F, 4F, 4F, 4F),
                PartPose.offsetAndRotation(-13F, -5.4F, 6F, 0.1F, 0.2F, -0.2F));
        PartDefinition p_polyp4 = p_body.addOrReplaceChild("polyp4", CubeListBuilder.create()
                .texOffs(74, 40).addBox(-2F, -3F, -2F, 4F, 4F, 4F),
                PartPose.offsetAndRotation(-4.5F, -7.4F, -9F, 0.1F, 0.5F, 0.1F));
        PartDefinition p_polyp5 = p_body.addOrReplaceChild("polyp5", CubeListBuilder.create()
                .texOffs(90, 40).addBox(-3.5F, -6F, -3.5F, 7F, 7F, 7F),
                PartPose.offsetAndRotation(8F, -7.4F, -3F, 0.1F, 0.25F, 0.12F));
        PartDefinition p_polyp6 = p_body.addOrReplaceChild("polyp6", CubeListBuilder.create()
                .texOffs(118, 40).addBox(-2F, -3F, -2F, 4F, 4F, 4F),
                PartPose.offsetAndRotation(13.5F, -5.4F, 1F, 0.1F, -0.5F, 0.3F));
        PartDefinition p_polyp7 = p_body.addOrReplaceChild("polyp7", CubeListBuilder.create()
                .texOffs(234, 45).addBox(-2F, -3F, -2F, 4F, 4F, 4F),
                PartPose.offsetAndRotation(5.5F, -7.4F, 5F, 0.1F, 0.6F, 0.1F));
        PartDefinition p_polyp8 = p_body.addOrReplaceChild("polyp8", CubeListBuilder.create()
                .texOffs(118, 48).addBox(-2.5F, -4F, -2.5F, 5F, 5F, 5F),
                PartPose.offsetAndRotation(12F, -7.4F, 8F, 0.1F, 0.1F, 0.2F));
        PartDefinition p_polyp9 = p_body.addOrReplaceChild("polyp9", CubeListBuilder.create()
                .texOffs(74, 48).addBox(-2F, -3F, -2F, 4F, 4F, 4F),
                PartPose.offsetAndRotation(-8F, -7.4F, 11F, 0.1F, -0.2F, -0.1F));
        PartDefinition p_polyp10 = p_body.addOrReplaceChild("polyp10", CubeListBuilder.create()
                .texOffs(50, 52).addBox(-2F, -3F, -2F, 4F, 4F, 4F),
                PartPose.offsetAndRotation(15F, -5.4F, -8F, 0.1F, 0.4F, 0.35F));
        PartDefinition p_crest_r = p_body.addOrReplaceChild("crest_r", CubeListBuilder.create()
                .texOffs(138, 54).addBox(0F, -7F, -14F, 0F, 7F, 28F),
                PartPose.offsetAndRotation(-17F, -6F, 2F, -0F, -0F, -0.45F));
        PartDefinition p_crest_l = p_body.addOrReplaceChild("crest_l", CubeListBuilder.create()
                .texOffs(138, 54).mirror().addBox(0F, -7F, -14F, 0F, 7F, 28F).mirror(false),
                PartPose.offsetAndRotation(17F, -6F, 2F, -0F, -0F, 0.45F));
        PartDefinition p_crest_back = p_body.addOrReplaceChild("crest_back", CubeListBuilder.create()
                .texOffs(66, 58).addBox(-16F, -9F, 0F, 32F, 9F, 0F),
                PartPose.offsetAndRotation(0F, -6F, 16F, -0.5F, -0F, 0F));
        PartDefinition p_leg0_r = p_body.addOrReplaceChild("leg0_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-15F, 0F, -8F, -0F, -0.7F, 0F));
        PartDefinition p_leg0_r_a = p_leg0_r.addOrReplaceChild("leg0_r_a", CubeListBuilder.create()
                .texOffs(0, 67).addBox(-37F, -3.5F, -4F, 39F, 7F, 8F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, 0.66F));
        PartDefinition p_leg0_r_b = p_leg0_r_a.addOrReplaceChild("leg0_r_b", CubeListBuilder.create()
                .texOffs(0, 82).addBox(-31F, -3.5F, -3.5F, 34F, 7F, 7F)
                .texOffs(82, 89).addBox(-65F, -2.5F, -2.5F, 34F, 5F, 5F),
                PartPose.offsetAndRotation(-36F, 0F, 0F, -0F, -0F, -1.876F));
        PartDefinition p_leg0_r_hoar2 = p_leg0_r_b.addOrReplaceChild("leg0_r_hoar2", CubeListBuilder.create()
                .texOffs(0, 96).addBox(-26F, -6F, 0F, 28F, 6F, 0F),
                PartPose.offsetAndRotation(0F, -3.5F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg0_r_nail0 = p_leg0_r_b.addOrReplaceChild("leg0_r_nail0", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-56F, 0F, -1.6F, -0F, 0.192F, 0.2F));
        PartDefinition p_leg0_r_nail1 = p_leg0_r_b.addOrReplaceChild("leg0_r_nail1", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-56F, 0F, 1.6F, -0F, -0.192F, 0.2F));
        PartDefinition p_leg0_r_tip = p_leg0_r_b.addOrReplaceChild("leg0_r_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-65F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg0_r_hoar = p_leg0_r_a.addOrReplaceChild("leg0_r_hoar", CubeListBuilder.create()
                .texOffs(160, 89).addBox(-34F, -7F, 0F, 32F, 7F, 0F),
                PartPose.offsetAndRotation(0F, -3.5F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg0_l = p_body.addOrReplaceChild("leg0_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(15F, 0F, -8F, -0F, 0.7F, 0F));
        PartDefinition p_leg0_l_a = p_leg0_l.addOrReplaceChild("leg0_l_a", CubeListBuilder.create()
                .texOffs(0, 67).mirror().addBox(-2F, -3.5F, -4F, 39F, 7F, 8F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, -0.66F));
        PartDefinition p_leg0_l_b = p_leg0_l_a.addOrReplaceChild("leg0_l_b", CubeListBuilder.create()
                .texOffs(0, 82).mirror().addBox(-3F, -3.5F, -3.5F, 34F, 7F, 7F).mirror(false)
                .texOffs(82, 89).mirror().addBox(31F, -2.5F, -2.5F, 34F, 5F, 5F).mirror(false),
                PartPose.offsetAndRotation(36F, 0F, 0F, -0F, -0F, 1.876F));
        PartDefinition p_leg0_l_hoar2 = p_leg0_l_b.addOrReplaceChild("leg0_l_hoar2", CubeListBuilder.create()
                .texOffs(0, 96).mirror().addBox(-2F, -6F, 0F, 28F, 6F, 0F).mirror(false),
                PartPose.offsetAndRotation(0F, -3.5F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg0_l_nail0 = p_leg0_l_b.addOrReplaceChild("leg0_l_nail0", CubeListBuilder.create(),
                PartPose.offsetAndRotation(56F, 0F, -1.6F, -0F, -0.192F, -0.2F));
        PartDefinition p_leg0_l_nail1 = p_leg0_l_b.addOrReplaceChild("leg0_l_nail1", CubeListBuilder.create(),
                PartPose.offsetAndRotation(56F, 0F, 1.6F, -0F, 0.192F, -0.2F));
        PartDefinition p_leg0_l_tip = p_leg0_l_b.addOrReplaceChild("leg0_l_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(65F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg0_l_hoar = p_leg0_l_a.addOrReplaceChild("leg0_l_hoar", CubeListBuilder.create()
                .texOffs(160, 89).mirror().addBox(2F, -7F, 0F, 32F, 7F, 0F).mirror(false),
                PartPose.offsetAndRotation(0F, -3.5F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg1_r = p_body.addOrReplaceChild("leg1_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-15F, 0F, 2F, -0F, -0.05F, 0F));
        PartDefinition p_leg1_r_a = p_leg1_r.addOrReplaceChild("leg1_r_a", CubeListBuilder.create()
                .texOffs(0, 67).addBox(-37F, -3.5F, -4F, 39F, 7F, 8F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, 0.66F));
        PartDefinition p_leg1_r_b = p_leg1_r_a.addOrReplaceChild("leg1_r_b", CubeListBuilder.create()
                .texOffs(0, 82).addBox(-31F, -3.5F, -3.5F, 34F, 7F, 7F)
                .texOffs(82, 89).addBox(-65F, -2.5F, -2.5F, 34F, 5F, 5F),
                PartPose.offsetAndRotation(-36F, 0F, 0F, -0F, -0F, -1.876F));
        PartDefinition p_leg1_r_hoar2 = p_leg1_r_b.addOrReplaceChild("leg1_r_hoar2", CubeListBuilder.create()
                .texOffs(0, 96).addBox(-26F, -6F, 0F, 28F, 6F, 0F),
                PartPose.offsetAndRotation(0F, -3.5F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg1_r_nail0 = p_leg1_r_b.addOrReplaceChild("leg1_r_nail0", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-56F, 0F, -1.6F, -0F, 0.192F, 0.2F));
        PartDefinition p_leg1_r_nail1 = p_leg1_r_b.addOrReplaceChild("leg1_r_nail1", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-56F, 0F, 1.6F, -0F, -0.192F, 0.2F));
        PartDefinition p_leg1_r_tip = p_leg1_r_b.addOrReplaceChild("leg1_r_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-65F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg1_r_hoar = p_leg1_r_a.addOrReplaceChild("leg1_r_hoar", CubeListBuilder.create()
                .texOffs(160, 89).addBox(-34F, -7F, 0F, 32F, 7F, 0F),
                PartPose.offsetAndRotation(0F, -3.5F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg1_l = p_body.addOrReplaceChild("leg1_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(15F, 0F, 2F, -0F, 0.05F, 0F));
        PartDefinition p_leg1_l_a = p_leg1_l.addOrReplaceChild("leg1_l_a", CubeListBuilder.create()
                .texOffs(0, 67).mirror().addBox(-2F, -3.5F, -4F, 39F, 7F, 8F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, -0.66F));
        PartDefinition p_leg1_l_b = p_leg1_l_a.addOrReplaceChild("leg1_l_b", CubeListBuilder.create()
                .texOffs(0, 82).mirror().addBox(-3F, -3.5F, -3.5F, 34F, 7F, 7F).mirror(false)
                .texOffs(82, 89).mirror().addBox(31F, -2.5F, -2.5F, 34F, 5F, 5F).mirror(false),
                PartPose.offsetAndRotation(36F, 0F, 0F, -0F, -0F, 1.876F));
        PartDefinition p_leg1_l_hoar2 = p_leg1_l_b.addOrReplaceChild("leg1_l_hoar2", CubeListBuilder.create()
                .texOffs(0, 96).mirror().addBox(-2F, -6F, 0F, 28F, 6F, 0F).mirror(false),
                PartPose.offsetAndRotation(0F, -3.5F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg1_l_nail0 = p_leg1_l_b.addOrReplaceChild("leg1_l_nail0", CubeListBuilder.create(),
                PartPose.offsetAndRotation(56F, 0F, -1.6F, -0F, -0.192F, -0.2F));
        PartDefinition p_leg1_l_nail1 = p_leg1_l_b.addOrReplaceChild("leg1_l_nail1", CubeListBuilder.create(),
                PartPose.offsetAndRotation(56F, 0F, 1.6F, -0F, 0.192F, -0.2F));
        PartDefinition p_leg1_l_tip = p_leg1_l_b.addOrReplaceChild("leg1_l_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(65F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg1_l_hoar = p_leg1_l_a.addOrReplaceChild("leg1_l_hoar", CubeListBuilder.create()
                .texOffs(160, 89).mirror().addBox(2F, -7F, 0F, 32F, 7F, 0F).mirror(false),
                PartPose.offsetAndRotation(0F, -3.5F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg2_r = p_body.addOrReplaceChild("leg2_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-15F, 0F, 12F, -0F, 0.62F, 0F));
        PartDefinition p_leg2_r_a = p_leg2_r.addOrReplaceChild("leg2_r_a", CubeListBuilder.create()
                .texOffs(0, 67).addBox(-37F, -3.5F, -4F, 39F, 7F, 8F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, 0.66F));
        PartDefinition p_leg2_r_b = p_leg2_r_a.addOrReplaceChild("leg2_r_b", CubeListBuilder.create()
                .texOffs(0, 82).addBox(-31F, -3.5F, -3.5F, 34F, 7F, 7F)
                .texOffs(82, 89).addBox(-65F, -2.5F, -2.5F, 34F, 5F, 5F),
                PartPose.offsetAndRotation(-36F, 0F, 0F, -0F, -0F, -1.876F));
        PartDefinition p_leg2_r_hoar2 = p_leg2_r_b.addOrReplaceChild("leg2_r_hoar2", CubeListBuilder.create()
                .texOffs(0, 96).addBox(-26F, -6F, 0F, 28F, 6F, 0F),
                PartPose.offsetAndRotation(0F, -3.5F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg2_r_nail0 = p_leg2_r_b.addOrReplaceChild("leg2_r_nail0", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-56F, 0F, -1.6F, -0F, 0.192F, 0.2F));
        PartDefinition p_leg2_r_nail1 = p_leg2_r_b.addOrReplaceChild("leg2_r_nail1", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-56F, 0F, 1.6F, -0F, -0.192F, 0.2F));
        PartDefinition p_leg2_r_tip = p_leg2_r_b.addOrReplaceChild("leg2_r_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-65F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg2_r_hoar = p_leg2_r_a.addOrReplaceChild("leg2_r_hoar", CubeListBuilder.create()
                .texOffs(160, 89).addBox(-34F, -7F, 0F, 32F, 7F, 0F),
                PartPose.offsetAndRotation(0F, -3.5F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg2_l = p_body.addOrReplaceChild("leg2_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(15F, 0F, 12F, -0F, -0.62F, 0F));
        PartDefinition p_leg2_l_a = p_leg2_l.addOrReplaceChild("leg2_l_a", CubeListBuilder.create()
                .texOffs(0, 67).mirror().addBox(-2F, -3.5F, -4F, 39F, 7F, 8F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, -0.66F));
        PartDefinition p_leg2_l_b = p_leg2_l_a.addOrReplaceChild("leg2_l_b", CubeListBuilder.create()
                .texOffs(0, 82).mirror().addBox(-3F, -3.5F, -3.5F, 34F, 7F, 7F).mirror(false)
                .texOffs(82, 89).mirror().addBox(31F, -2.5F, -2.5F, 34F, 5F, 5F).mirror(false),
                PartPose.offsetAndRotation(36F, 0F, 0F, -0F, -0F, 1.876F));
        PartDefinition p_leg2_l_hoar2 = p_leg2_l_b.addOrReplaceChild("leg2_l_hoar2", CubeListBuilder.create()
                .texOffs(0, 96).mirror().addBox(-2F, -6F, 0F, 28F, 6F, 0F).mirror(false),
                PartPose.offsetAndRotation(0F, -3.5F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg2_l_nail0 = p_leg2_l_b.addOrReplaceChild("leg2_l_nail0", CubeListBuilder.create(),
                PartPose.offsetAndRotation(56F, 0F, -1.6F, -0F, -0.192F, -0.2F));
        PartDefinition p_leg2_l_nail1 = p_leg2_l_b.addOrReplaceChild("leg2_l_nail1", CubeListBuilder.create(),
                PartPose.offsetAndRotation(56F, 0F, 1.6F, -0F, 0.192F, -0.2F));
        PartDefinition p_leg2_l_tip = p_leg2_l_b.addOrReplaceChild("leg2_l_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(65F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg2_l_hoar = p_leg2_l_a.addOrReplaceChild("leg2_l_hoar", CubeListBuilder.create()
                .texOffs(160, 89).mirror().addBox(2F, -7F, 0F, 32F, 7F, 0F).mirror(false),
                PartPose.offsetAndRotation(0F, -3.5F, 0F, -0F, -0F, 0F));
        PartDefinition p_arm = p_body.addOrReplaceChild("arm", CubeListBuilder.create()
                .texOffs(160, 96).addBox(-4.5F, -4F, -20F, 9F, 9F, 22F),
                PartPose.offsetAndRotation(-13F, 3F, -11F, 0.62F, 0.62F, 0F));
        PartDefinition p_claw = p_arm.addOrReplaceChild("claw", CubeListBuilder.create()
                .texOffs(56, 99).addBox(-9F, -8F, -18F, 18F, 15F, 20F),
                PartPose.offsetAndRotation(0F, 1F, -19F, -0.52F, -1.05F, 0F));
        PartDefinition p_claw_hoar = p_claw.addOrReplaceChild("claw_hoar", CubeListBuilder.create()
                .texOffs(222, 96).addBox(-9F, 0F, -16F, 0F, 8F, 17F)
                .texOffs(0, 102).addBox(9F, 0F, -16F, 0F, 8F, 17F),
                PartPose.offsetAndRotation(0F, 7F, 0F, -0F, -0F, 0F));
        PartDefinition p_lure0 = p_claw.addOrReplaceChild("lure0", CubeListBuilder.create()
                .texOffs(222, 121).addBox(-4F, -4F, -4F, 8F, 8F, 8F),
                PartPose.offsetAndRotation(-7F, -7F, -12F, -0F, 0.1F, -0.15F));
        PartDefinition p_lure1 = p_claw.addOrReplaceChild("lure1", CubeListBuilder.create()
                .texOffs(132, 99).addBox(-2.5F, -2.5F, -2.5F, 5F, 5F, 5F),
                PartPose.offsetAndRotation(-7.6F, -6.2F, -3F, -0F, 0.1F, -0.15F));
        PartDefinition p_jaw_top = p_claw.addOrReplaceChild("jaw_top", CubeListBuilder.create()
                .texOffs(132, 127).addBox(-7F, -4F, -18F, 14F, 8F, 19F)
                .texOffs(0, 134).addBox(-5F, -2.5F, -37F, 10F, 6F, 20F),
                PartPose.offsetAndRotation(0F, -3F, -17F, -0F, -0F, 0F));
        PartDefinition p_teeth_top = p_jaw_top.addOrReplaceChild("teeth_top", CubeListBuilder.create()
                .texOffs(60, 134).addBox(-4.5F, 0F, -36F, 0F, 4F, 33F)
                .texOffs(126, 154).addBox(4.5F, 0F, -36F, 0F, 4F, 33F),
                PartPose.offsetAndRotation(0F, 3.4F, 0F, -0F, -0F, 0F));
        PartDefinition p_jaw_low = p_claw.addOrReplaceChild("jaw_low", CubeListBuilder.create()
                .texOffs(0, 171).addBox(-5F, -1F, -33F, 10F, 5F, 34F),
                PartPose.offsetAndRotation(0F, 4F, -17F, 0.3F, -0F, 0F));
        PartDefinition p_teeth_low = p_jaw_low.addOrReplaceChild("teeth_low", CubeListBuilder.create()
                .texOffs(192, 154).addBox(-4.4F, -3F, -32F, 0F, 3F, 30F)
                .texOffs(192, 187).addBox(4.4F, -3F, -32F, 0F, 3F, 30F),
                PartPose.offsetAndRotation(0F, -0.8F, 0F, -0F, -0F, 0F));
        PartDefinition p_small_arm = p_body.addOrReplaceChild("small_arm", CubeListBuilder.create()
                .texOffs(88, 191).addBox(-3F, -3F, -14F, 6F, 6F, 15F),
                PartPose.offsetAndRotation(12F, 4F, -12F, 0.5F, -0.45F, 0F));
        PartDefinition p_small_claw = p_small_arm.addOrReplaceChild("small_claw", CubeListBuilder.create()
                .texOffs(130, 191).addBox(-3F, -3F, -11F, 6F, 6F, 12F),
                PartPose.offsetAndRotation(0F, 0F, -13F, 0.45F, 0.75F, 0F));
        PartDefinition p_small_finger = p_small_claw.addOrReplaceChild("small_finger", CubeListBuilder.create()
                .texOffs(166, 191).addBox(0F, -1.5F, -13F, 0F, 3F, 13F),
                PartPose.offsetAndRotation(0F, -1.6F, -10.5F, -0.1F, -0F, 0F));
        PartDefinition p_small_thumb = p_small_claw.addOrReplaceChild("small_thumb", CubeListBuilder.create()
                .texOffs(166, 207).addBox(0F, -1.5F, -13F, 0F, 3F, 13F),
                PartPose.offsetAndRotation(0F, 1.8F, -10.5F, 0.22F, -0F, 0F));
        return LayerDefinition.create(mesh, 256, 256);
    }
}
