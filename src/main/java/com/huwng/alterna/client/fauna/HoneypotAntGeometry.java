package com.huwng.alterna.client.fauna;

import java.util.Set;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Written out from honeypot_ant.bbmodel - edit the model there, not here. */
final class HoneypotAntGeometry {
    /** Every bone and the bone it hangs on. */
    static final String[][] BONES = {
            {"body", ""}, {"head", "body"}, {"right_eye", "head"}, {"left_eye", "head"},
            {"right_jaw", "head"}, {"left_jaw", "head"}, {"right_antenna", "head"}, {"right_antenna_tip", "right_antenna"},
            {"left_antenna", "head"}, {"left_antenna_tip", "left_antenna"}, {"waist", "body"}, {"honey", "waist"},
            {"core", "honey"}, {"plate0", "honey"}, {"plate0_r", "plate0"}, {"plate0_r_low", "plate0_r"},
            {"thorns0_r", "plate0_r"}, {"plate0_l", "plate0"}, {"plate0_l_low", "plate0_l"}, {"thorns0_l", "plate0_l"},
            {"thorns0", "plate0"}, {"plate1", "honey"}, {"plate1_r", "plate1"}, {"plate1_r_low", "plate1_r"},
            {"thorns1_r", "plate1_r"}, {"plate1_l", "plate1"}, {"plate1_l_low", "plate1_l"}, {"thorns1_l", "plate1_l"},
            {"thorns1", "plate1"}, {"plate2", "honey"}, {"plate2_r", "plate2"}, {"plate2_r_low", "plate2_r"},
            {"thorns2_r", "plate2_r"}, {"plate2_l", "plate2"}, {"plate2_l_low", "plate2_l"}, {"thorns2_l", "plate2_l"},
            {"thorns2", "plate2"}, {"plate3", "honey"}, {"plate3_r", "plate3"}, {"plate3_r_low", "plate3_r"},
            {"thorns3_r", "plate3_r"}, {"plate3_l", "plate3"}, {"plate3_l_low", "plate3_l"}, {"thorns3_l", "plate3_l"},
            {"thorns3", "plate3"}, {"plate4", "honey"}, {"plate4_r", "plate4"}, {"plate4_r_low", "plate4_r"},
            {"thorns4_r", "plate4_r"}, {"plate4_l", "plate4"}, {"plate4_l_low", "plate4_l"}, {"thorns4_l", "plate4_l"},
            {"thorns4", "plate4"}, {"leg0_r", "body"}, {"leg0_r_shin", "leg0_r"}, {"leg0_l", "body"},
            {"leg0_l_shin", "leg0_l"}, {"leg1_r", "body"}, {"leg1_r_shin", "leg1_r"}, {"leg1_l", "body"},
            {"leg1_l_shin", "leg1_l"}, {"leg2_r", "body"}, {"leg2_r_shin", "leg2_r"}, {"leg2_l", "body"},
            {"leg2_l_shin", "leg2_l"}};
    /** Bones made of see-through cubes, drawn after everything else. */
    static final Set<String> CLEAR = Set.of("honey");

    private HoneypotAntGeometry() {}

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-2F, -2F, -4F, 4F, 4F, 7F)
                .texOffs(22, 0).addBox(-1.5F, -3F, -2.5F, 3F, 1F, 4F),
                PartPose.offsetAndRotation(0F, 16.5F, -6F, -0.22F, -0F, 0F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(36, 0).addBox(-3F, -2.5F, -5F, 6F, 5F, 5F)
                .texOffs(58, 0).addBox(-2F, -3.2F, -3.5F, 4F, 1F, 3F)
                .texOffs(72, 0).addBox(-2F, 0F, -5.8F, 4F, 2F, 1F),
                PartPose.offsetAndRotation(0F, -1.2F, -3.6F, 0.42F, -0F, 0F));
        PartDefinition p_right_eye = p_head.addOrReplaceChild("right_eye", CubeListBuilder.create()
                .texOffs(82, 0).addBox(-0.5F, -1F, -1F, 1F, 2F, 2F),
                PartPose.offsetAndRotation(-2.9F, -0.8F, -3.2F, -0F, -0F, 0F));
        PartDefinition p_left_eye = p_head.addOrReplaceChild("left_eye", CubeListBuilder.create()
                .texOffs(82, 0).mirror().addBox(-0.5F, -1F, -1F, 1F, 2F, 2F).mirror(false),
                PartPose.offsetAndRotation(2.9F, -0.8F, -3.2F, -0F, -0F, 0F));
        PartDefinition p_right_jaw = p_head.addOrReplaceChild("right_jaw", CubeListBuilder.create()
                .texOffs(88, 0).addBox(-2F, 0F, -5F, 4F, 0F, 5F),
                PartPose.offsetAndRotation(-2F, 1.6F, -4.6F, 0.1F, -0.25F, 0F));
        PartDefinition p_left_jaw = p_head.addOrReplaceChild("left_jaw", CubeListBuilder.create()
                .texOffs(88, 0).mirror().addBox(-2F, 0F, -5F, 4F, 0F, 5F).mirror(false),
                PartPose.offsetAndRotation(2F, 1.6F, -4.6F, 0.1F, 0.25F, 0F));
        PartDefinition p_right_antenna = p_head.addOrReplaceChild("right_antenna", CubeListBuilder.create()
                .texOffs(106, 0).addBox(0F, -1F, -7F, 0F, 2F, 7F),
                PartPose.offsetAndRotation(-1.6F, -2.4F, -4F, -1F, 0.35F, 0.7F));
        PartDefinition p_right_antenna_tip = p_right_antenna.addOrReplaceChild("right_antenna_tip", CubeListBuilder.create()
                .texOffs(120, 0).addBox(0F, -1.5F, -10F, 0F, 3F, 10F),
                PartPose.offsetAndRotation(0F, 0F, -6.8F, 1.25F, 0.12F, 0F));
        PartDefinition p_left_antenna = p_head.addOrReplaceChild("left_antenna", CubeListBuilder.create()
                .texOffs(106, 0).mirror().addBox(0F, -1F, -7F, 0F, 2F, 7F).mirror(false),
                PartPose.offsetAndRotation(1.6F, -2.4F, -4F, -1F, -0.35F, 0.7F));
        PartDefinition p_left_antenna_tip = p_left_antenna.addOrReplaceChild("left_antenna_tip", CubeListBuilder.create()
                .texOffs(120, 0).mirror().addBox(0F, -1.5F, -10F, 0F, 3F, 10F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, -6.8F, 1.25F, -0.12F, 0F));
        PartDefinition p_waist = p_body.addOrReplaceChild("waist", CubeListBuilder.create()
                .texOffs(0, 64).addBox(-3F, -3.5F, 0F, 6F, 5F, 5F),
                PartPose.offsetAndRotation(0F, -0.4F, 2.8F, 0.3F, -0F, 0F));
        PartDefinition p_honey = p_waist.addOrReplaceChild("honey", CubeListBuilder.create()
                .texOffs(0, 28).addBox(-8F, -9.2F, 1F, 16F, 16F, 16F),
                PartPose.offsetAndRotation(0F, 0.4F, 2F, -0.08F, -0F, 0F));
        PartDefinition p_core = p_honey.addOrReplaceChild("core", CubeListBuilder.create()
                .texOffs(128, 64).addBox(-4F, -4F, -4F, 8F, 8F, 8F),
                PartPose.offsetAndRotation(0F, -0.7F, 9F, -0F, -0F, 0F));
        PartDefinition p_plate0 = p_honey.addOrReplaceChild("plate0", CubeListBuilder.create()
                .texOffs(160, 64).addBox(-4.5F, -12F, -3.9F, 9F, 3F, 8F),
                PartPose.offsetAndRotation(0F, -3.2F, 9F, 1.15F, -0F, 0F));
        PartDefinition p_plate0_r = p_plate0.addOrReplaceChild("plate0_r", CubeListBuilder.create()
                .texOffs(194, 64).addBox(-5F, 0F, -3.5F, 5F, 2F, 7F),
                PartPose.offsetAndRotation(-4.5F, -11.9F, 0F, -0F, -0F, -0.62F));
        PartDefinition p_plate0_r_low = p_plate0_r.addOrReplaceChild("plate0_r_low", CubeListBuilder.create()
                .texOffs(218, 64).addBox(-5F, 0F, -3F, 5F, 2F, 6F),
                PartPose.offsetAndRotation(-4.8F, 0.1F, 0F, -0F, -0F, -0.55F));
        PartDefinition p_thorns0_r = p_plate0_r.addOrReplaceChild("thorns0_r", CubeListBuilder.create()
                .texOffs(64, 100).addBox(0F, -5F, -3F, 0F, 5F, 6F),
                PartPose.offsetAndRotation(-3.2F, 0F, 0F, -0F, -0F, -0.12F));
        PartDefinition p_plate0_l = p_plate0.addOrReplaceChild("plate0_l", CubeListBuilder.create()
                .texOffs(0, 100).addBox(0F, 0F, -3.5F, 5F, 2F, 7F),
                PartPose.offsetAndRotation(4.5F, -11.9F, 0F, -0F, -0F, 0.62F));
        PartDefinition p_plate0_l_low = p_plate0_l.addOrReplaceChild("plate0_l_low", CubeListBuilder.create()
                .texOffs(24, 100).addBox(0F, 0F, -3F, 5F, 2F, 6F),
                PartPose.offsetAndRotation(4.8F, 0.1F, 0F, -0F, -0F, 0.55F));
        PartDefinition p_thorns0_l = p_plate0_l.addOrReplaceChild("thorns0_l", CubeListBuilder.create()
                .texOffs(76, 100).addBox(0F, -5F, -3F, 0F, 5F, 6F),
                PartPose.offsetAndRotation(3.2F, 0F, 0F, -0F, -0F, 0.12F));
        PartDefinition p_thorns0 = p_plate0.addOrReplaceChild("thorns0", CubeListBuilder.create()
                .texOffs(46, 100).addBox(-4.5F, -6F, 0F, 9F, 6F, 0F),
                PartPose.offsetAndRotation(0F, -12F, 1.6F, -0.38F, -0F, 0F));
        PartDefinition p_plate1 = p_honey.addOrReplaceChild("plate1", CubeListBuilder.create()
                .texOffs(90, 102).addBox(-5.5F, -12F, -2.9F, 11F, 3F, 6F),
                PartPose.offsetAndRotation(0F, -3.2F, 9F, 0.62F, -0F, 0F));
        PartDefinition p_plate1_r = p_plate1.addOrReplaceChild("plate1_r", CubeListBuilder.create()
                .texOffs(126, 100).addBox(-5F, 0F, -3.5F, 5F, 2F, 7F),
                PartPose.offsetAndRotation(-5.5F, -11.9F, 0F, -0F, -0F, -0.62F));
        PartDefinition p_plate1_r_low = p_plate1_r.addOrReplaceChild("plate1_r_low", CubeListBuilder.create()
                .texOffs(150, 100).addBox(-5F, 0F, -3F, 5F, 2F, 6F),
                PartPose.offsetAndRotation(-4.8F, 0.1F, 0F, -0F, -0F, -0.55F));
        PartDefinition p_thorns1_r = p_plate1_r.addOrReplaceChild("thorns1_r", CubeListBuilder.create()
                .texOffs(240, 100).addBox(0F, -5F, -3F, 0F, 5F, 6F),
                PartPose.offsetAndRotation(-3.2F, 0F, 0F, -0F, -0F, -0.12F));
        PartDefinition p_plate1_l = p_plate1.addOrReplaceChild("plate1_l", CubeListBuilder.create()
                .texOffs(172, 100).addBox(0F, 0F, -3.5F, 5F, 2F, 7F),
                PartPose.offsetAndRotation(5.5F, -11.9F, 0F, -0F, -0F, 0.62F));
        PartDefinition p_plate1_l_low = p_plate1_l.addOrReplaceChild("plate1_l_low", CubeListBuilder.create()
                .texOffs(196, 100).addBox(0F, 0F, -3F, 5F, 2F, 6F),
                PartPose.offsetAndRotation(4.8F, 0.1F, 0F, -0F, -0F, 0.55F));
        PartDefinition p_thorns1_l = p_plate1_l.addOrReplaceChild("thorns1_l", CubeListBuilder.create()
                .texOffs(0, 111).addBox(0F, -5F, -3F, 0F, 5F, 6F),
                PartPose.offsetAndRotation(3.2F, 0F, 0F, -0F, -0F, 0.12F));
        PartDefinition p_thorns1 = p_plate1.addOrReplaceChild("thorns1", CubeListBuilder.create()
                .texOffs(218, 100).addBox(-5.5F, -6F, 0F, 11F, 6F, 0F),
                PartPose.offsetAndRotation(0F, -12F, 1.6F, -0.38F, -0F, 0F));
        PartDefinition p_plate2 = p_honey.addOrReplaceChild("plate2", CubeListBuilder.create()
                .texOffs(12, 111).addBox(-6F, -12F, -3.9F, 12F, 3F, 8F),
                PartPose.offsetAndRotation(0F, -3.2F, 9F, 0.05F, -0F, 0F));
        PartDefinition p_plate2_r = p_plate2.addOrReplaceChild("plate2_r", CubeListBuilder.create()
                .texOffs(52, 111).addBox(-5F, 0F, -3.5F, 5F, 2F, 7F),
                PartPose.offsetAndRotation(-6F, -11.9F, 0F, -0F, -0F, -0.62F));
        PartDefinition p_plate2_r_low = p_plate2_r.addOrReplaceChild("plate2_r_low", CubeListBuilder.create()
                .texOffs(76, 111).addBox(-5F, 0F, -3F, 5F, 2F, 6F),
                PartPose.offsetAndRotation(-4.8F, 0.1F, 0F, -0F, -0F, -0.55F));
        PartDefinition p_thorns2_r = p_plate2_r.addOrReplaceChild("thorns2_r", CubeListBuilder.create()
                .texOffs(168, 111).addBox(0F, -5F, -3F, 0F, 5F, 6F),
                PartPose.offsetAndRotation(-3.2F, 0F, 0F, -0F, -0F, -0.12F));
        PartDefinition p_plate2_l = p_plate2.addOrReplaceChild("plate2_l", CubeListBuilder.create()
                .texOffs(98, 111).addBox(0F, 0F, -3.5F, 5F, 2F, 7F),
                PartPose.offsetAndRotation(6F, -11.9F, 0F, -0F, -0F, 0.62F));
        PartDefinition p_plate2_l_low = p_plate2_l.addOrReplaceChild("plate2_l_low", CubeListBuilder.create()
                .texOffs(122, 111).addBox(0F, 0F, -3F, 5F, 2F, 6F),
                PartPose.offsetAndRotation(4.8F, 0.1F, 0F, -0F, -0F, 0.55F));
        PartDefinition p_thorns2_l = p_plate2_l.addOrReplaceChild("thorns2_l", CubeListBuilder.create()
                .texOffs(180, 111).addBox(0F, -5F, -3F, 0F, 5F, 6F),
                PartPose.offsetAndRotation(3.2F, 0F, 0F, -0F, -0F, 0.12F));
        PartDefinition p_thorns2 = p_plate2.addOrReplaceChild("thorns2", CubeListBuilder.create()
                .texOffs(144, 111).addBox(-6F, -6F, 0F, 12F, 6F, 0F),
                PartPose.offsetAndRotation(0F, -12F, 1.6F, -0.38F, -0F, 0F));
        PartDefinition p_plate3 = p_honey.addOrReplaceChild("plate3", CubeListBuilder.create()
                .texOffs(194, 113).addBox(-5.5F, -12F, -2.9F, 11F, 3F, 6F),
                PartPose.offsetAndRotation(0F, -3.2F, 9F, -0.52F, -0F, 0F));
        PartDefinition p_plate3_r = p_plate3.addOrReplaceChild("plate3_r", CubeListBuilder.create()
                .texOffs(230, 111).addBox(-5F, 0F, -3.5F, 5F, 2F, 7F),
                PartPose.offsetAndRotation(-5.5F, -11.9F, 0F, -0F, -0F, -0.62F));
        PartDefinition p_plate3_r_low = p_plate3_r.addOrReplaceChild("plate3_r_low", CubeListBuilder.create()
                .texOffs(0, 122).addBox(-5F, 0F, -3F, 5F, 2F, 6F),
                PartPose.offsetAndRotation(-4.8F, 0.1F, 0F, -0F, -0F, -0.55F));
        PartDefinition p_thorns3_r = p_plate3_r.addOrReplaceChild("thorns3_r", CubeListBuilder.create()
                .texOffs(90, 122).addBox(0F, -5F, -3F, 0F, 5F, 6F),
                PartPose.offsetAndRotation(-3.2F, 0F, 0F, -0F, -0F, -0.12F));
        PartDefinition p_plate3_l = p_plate3.addOrReplaceChild("plate3_l", CubeListBuilder.create()
                .texOffs(22, 122).addBox(0F, 0F, -3.5F, 5F, 2F, 7F),
                PartPose.offsetAndRotation(5.5F, -11.9F, 0F, -0F, -0F, 0.62F));
        PartDefinition p_plate3_l_low = p_plate3_l.addOrReplaceChild("plate3_l_low", CubeListBuilder.create()
                .texOffs(46, 122).addBox(0F, 0F, -3F, 5F, 2F, 6F),
                PartPose.offsetAndRotation(4.8F, 0.1F, 0F, -0F, -0F, 0.55F));
        PartDefinition p_thorns3_l = p_plate3_l.addOrReplaceChild("thorns3_l", CubeListBuilder.create()
                .texOffs(102, 122).addBox(0F, -5F, -3F, 0F, 5F, 6F),
                PartPose.offsetAndRotation(3.2F, 0F, 0F, -0F, -0F, 0.12F));
        PartDefinition p_thorns3 = p_plate3.addOrReplaceChild("thorns3", CubeListBuilder.create()
                .texOffs(68, 122).addBox(-5.5F, -6F, 0F, 11F, 6F, 0F),
                PartPose.offsetAndRotation(0F, -12F, 1.6F, -0.38F, -0F, 0F));
        PartDefinition p_plate4 = p_honey.addOrReplaceChild("plate4", CubeListBuilder.create()
                .texOffs(114, 122).addBox(-4.5F, -12F, -3.9F, 9F, 3F, 8F),
                PartPose.offsetAndRotation(0F, -3.2F, 9F, -1.05F, -0F, 0F));
        PartDefinition p_plate4_r = p_plate4.addOrReplaceChild("plate4_r", CubeListBuilder.create()
                .texOffs(148, 122).addBox(-5F, 0F, -3.5F, 5F, 2F, 7F),
                PartPose.offsetAndRotation(-4.5F, -11.9F, 0F, -0F, -0F, -0.62F));
        PartDefinition p_plate4_r_low = p_plate4_r.addOrReplaceChild("plate4_r_low", CubeListBuilder.create()
                .texOffs(172, 122).addBox(-5F, 0F, -3F, 5F, 2F, 6F),
                PartPose.offsetAndRotation(-4.8F, 0.1F, 0F, -0F, -0F, -0.55F));
        PartDefinition p_thorns4_r = p_plate4_r.addOrReplaceChild("thorns4_r", CubeListBuilder.create()
                .texOffs(18, 133).addBox(0F, -5F, -3F, 0F, 5F, 6F),
                PartPose.offsetAndRotation(-3.2F, 0F, 0F, -0F, -0F, -0.12F));
        PartDefinition p_plate4_l = p_plate4.addOrReplaceChild("plate4_l", CubeListBuilder.create()
                .texOffs(194, 122).addBox(0F, 0F, -3.5F, 5F, 2F, 7F),
                PartPose.offsetAndRotation(4.5F, -11.9F, 0F, -0F, -0F, 0.62F));
        PartDefinition p_plate4_l_low = p_plate4_l.addOrReplaceChild("plate4_l_low", CubeListBuilder.create()
                .texOffs(218, 122).addBox(0F, 0F, -3F, 5F, 2F, 6F),
                PartPose.offsetAndRotation(4.8F, 0.1F, 0F, -0F, -0F, 0.55F));
        PartDefinition p_thorns4_l = p_plate4_l.addOrReplaceChild("thorns4_l", CubeListBuilder.create()
                .texOffs(30, 133).addBox(0F, -5F, -3F, 0F, 5F, 6F),
                PartPose.offsetAndRotation(3.2F, 0F, 0F, -0F, -0F, 0.12F));
        PartDefinition p_thorns4 = p_plate4.addOrReplaceChild("thorns4", CubeListBuilder.create()
                .texOffs(0, 133).addBox(-4.5F, -6F, 0F, 9F, 6F, 0F),
                PartPose.offsetAndRotation(0F, -12F, 1.6F, -0.38F, -0F, 0F));
        PartDefinition p_leg0_r = p_body.addOrReplaceChild("leg0_r", CubeListBuilder.create()
                .texOffs(42, 133).addBox(0F, 0F, -1F, 0F, 7F, 2F),
                PartPose.offsetAndRotation(-1.8F, 0.8F, -2.8F, -0.6F, -0F, 2.15F));
        PartDefinition p_leg0_r_shin = p_leg0_r.addOrReplaceChild("leg0_r_shin", CubeListBuilder.create()
                .texOffs(46, 133).addBox(0F, 0F, -1F, 0F, 10F, 2F),
                PartPose.offsetAndRotation(0F, 6.8F, 0F, -0F, -0F, -1.75F));
        PartDefinition p_leg0_l = p_body.addOrReplaceChild("leg0_l", CubeListBuilder.create()
                .texOffs(42, 133).mirror().addBox(0F, 0F, -1F, 0F, 7F, 2F).mirror(false),
                PartPose.offsetAndRotation(1.8F, 0.8F, -2.8F, -0.6F, -0F, -2.15F));
        PartDefinition p_leg0_l_shin = p_leg0_l.addOrReplaceChild("leg0_l_shin", CubeListBuilder.create()
                .texOffs(46, 133).mirror().addBox(0F, 0F, -1F, 0F, 10F, 2F).mirror(false),
                PartPose.offsetAndRotation(0F, 6.8F, 0F, -0F, -0F, 1.75F));
        PartDefinition p_leg1_r = p_body.addOrReplaceChild("leg1_r", CubeListBuilder.create()
                .texOffs(42, 133).mirror().addBox(0F, 0F, -1F, 0F, 7F, 2F).mirror(false),
                PartPose.offsetAndRotation(-1.8F, 0.8F, -0.4F, 0.08F, -0F, 2.15F));
        PartDefinition p_leg1_r_shin = p_leg1_r.addOrReplaceChild("leg1_r_shin", CubeListBuilder.create()
                .texOffs(46, 133).mirror().addBox(0F, 0F, -1F, 0F, 10F, 2F).mirror(false),
                PartPose.offsetAndRotation(0F, 6.8F, 0F, -0F, -0F, -1.75F));
        PartDefinition p_leg1_l = p_body.addOrReplaceChild("leg1_l", CubeListBuilder.create()
                .texOffs(42, 133).mirror().addBox(0F, 0F, -1F, 0F, 7F, 2F).mirror(false),
                PartPose.offsetAndRotation(1.8F, 0.8F, -0.4F, 0.08F, -0F, -2.15F));
        PartDefinition p_leg1_l_shin = p_leg1_l.addOrReplaceChild("leg1_l_shin", CubeListBuilder.create()
                .texOffs(46, 133).mirror().addBox(0F, 0F, -1F, 0F, 10F, 2F).mirror(false),
                PartPose.offsetAndRotation(0F, 6.8F, 0F, -0F, -0F, 1.75F));
        PartDefinition p_leg2_r = p_body.addOrReplaceChild("leg2_r", CubeListBuilder.create()
                .texOffs(42, 133).mirror().addBox(0F, 0F, -1F, 0F, 7F, 2F).mirror(false),
                PartPose.offsetAndRotation(-1.8F, 0.8F, 2F, 0.6F, -0F, 2.15F));
        PartDefinition p_leg2_r_shin = p_leg2_r.addOrReplaceChild("leg2_r_shin", CubeListBuilder.create()
                .texOffs(46, 133).mirror().addBox(0F, 0F, -1F, 0F, 10F, 2F).mirror(false),
                PartPose.offsetAndRotation(0F, 6.8F, 0F, -0F, -0F, -1.75F));
        PartDefinition p_leg2_l = p_body.addOrReplaceChild("leg2_l", CubeListBuilder.create()
                .texOffs(42, 133).mirror().addBox(0F, 0F, -1F, 0F, 7F, 2F).mirror(false),
                PartPose.offsetAndRotation(1.8F, 0.8F, 2F, 0.6F, -0F, -2.15F));
        PartDefinition p_leg2_l_shin = p_leg2_l.addOrReplaceChild("leg2_l_shin", CubeListBuilder.create()
                .texOffs(46, 133).mirror().addBox(0F, 0F, -1F, 0F, 10F, 2F).mirror(false),
                PartPose.offsetAndRotation(0F, 6.8F, 0F, -0F, -0F, 1.75F));
        return LayerDefinition.create(mesh, 256, 256);
    }
}
