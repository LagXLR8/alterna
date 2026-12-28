package com.huwng.alterna.client.fauna;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Written out from stiltcrab.bbmodel - edit the model there, not here. */
public final class StiltcrabGeometry {
    /** Every bone and the bone it hangs on. */
    static final String[][] BONES = {
            {"body", ""}, {"rostrum", "body"}, {"right_eye", "body"}, {"left_eye", "body"},
            {"spines", "body"}, {"spines_r", "body"}, {"spines_l", "body"}, {"leg0_r", "body"},
            {"leg0_r_a", "leg0_r"}, {"leg0_r_b", "leg0_r_a"}, {"leg0_r_tip", "leg0_r_b"}, {"leg0_l", "body"},
            {"leg0_l_a", "leg0_l"}, {"leg0_l_b", "leg0_l_a"}, {"leg0_l_tip", "leg0_l_b"}, {"leg1_r", "body"},
            {"leg1_r_a", "leg1_r"}, {"leg1_r_b", "leg1_r_a"}, {"leg1_r_tip", "leg1_r_b"}, {"leg1_l", "body"},
            {"leg1_l_a", "leg1_l"}, {"leg1_l_b", "leg1_l_a"}, {"leg1_l_tip", "leg1_l_b"}, {"leg2_r", "body"},
            {"leg2_r_a", "leg2_r"}, {"leg2_r_b", "leg2_r_a"}, {"leg2_r_tip", "leg2_r_b"}, {"leg2_l", "body"},
            {"leg2_l_a", "leg2_l"}, {"leg2_l_b", "leg2_l_a"}, {"leg2_l_tip", "leg2_l_b"}, {"leg3_r", "body"},
            {"leg3_r_a", "leg3_r"}, {"leg3_r_b", "leg3_r_a"}, {"leg3_r_tip", "leg3_r_b"}, {"leg3_l", "body"},
            {"leg3_l_a", "leg3_l"}, {"leg3_l_b", "leg3_l_a"}, {"leg3_l_tip", "leg3_l_b"}, {"right_arm", "body"},
            {"right_fore", "right_arm"}, {"right_claw", "right_fore"}, {"right_finger", "right_claw"}, {"right_thumb", "right_claw"},
            {"right_feeler", "body"}, {"left_arm", "body"}, {"left_fore", "left_arm"}, {"left_claw", "left_fore"},
            {"left_finger", "left_claw"}, {"left_thumb", "left_claw"}, {"left_feeler", "body"}};

    private StiltcrabGeometry() {}

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-7F, -4F, -7F, 14F, 7F, 14F)
                .texOffs(56, 0).addBox(-5F, -5.5F, -4F, 10F, 2F, 10F),
                PartPose.offsetAndRotation(-0F, -16F, 0F, -0F, -0F, 0F));
        PartDefinition p_rostrum = p_body.addOrReplaceChild("rostrum", CubeListBuilder.create()
                .texOffs(96, 0).addBox(-2F, 0F, -5F, 4F, 0F, 5F),
                PartPose.offsetAndRotation(0F, -3.5F, -7F, -0.15F, -0F, 0F));
        PartDefinition p_right_eye = p_body.addOrReplaceChild("right_eye", CubeListBuilder.create()
                .texOffs(114, 0).addBox(-1.5F, -2F, -1.5F, 3F, 3F, 3F),
                PartPose.offsetAndRotation(-4F, -3F, -7F, -0F, -0F, 0F));
        PartDefinition p_left_eye = p_body.addOrReplaceChild("left_eye", CubeListBuilder.create()
                .texOffs(114, 0).mirror().addBox(-1.5F, -2F, -1.5F, 3F, 3F, 3F).mirror(false),
                PartPose.offsetAndRotation(4F, -3F, -7F, -0F, -0F, 0F));
        PartDefinition p_spines = p_body.addOrReplaceChild("spines", CubeListBuilder.create()
                .texOffs(96, 5).addBox(-4F, -3F, 0F, 8F, 3F, 0F)
                .texOffs(96, 8).addBox(0F, -3F, -5F, 0F, 3F, 10F),
                PartPose.offsetAndRotation(0F, -5.5F, 1F, -0F, -0F, 0F));
        PartDefinition p_spines_r = p_body.addOrReplaceChild("spines_r", CubeListBuilder.create()
                .texOffs(56, 12).addBox(-3F, 0F, -6F, 3F, 0F, 12F),
                PartPose.offsetAndRotation(-7F, -2.5F, 0F, -0F, -0F, 0F));
        PartDefinition p_spines_l = p_body.addOrReplaceChild("spines_l", CubeListBuilder.create()
                .texOffs(56, 12).mirror().addBox(0F, 0F, -6F, 3F, 0F, 12F).mirror(false),
                PartPose.offsetAndRotation(7F, -2.5F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg0_r = p_body.addOrReplaceChild("leg0_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-6F, 0F, -4F, -0F, -0.72F, 0F));
        PartDefinition p_leg0_r_a = p_leg0_r.addOrReplaceChild("leg0_r_a", CubeListBuilder.create()
                .texOffs(0, 24).addBox(-33F, -1.5F, -1.5F, 34F, 3F, 3F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, 0.62F));
        PartDefinition p_leg0_r_b = p_leg0_r_a.addOrReplaceChild("leg0_r_b", CubeListBuilder.create()
                .texOffs(0, 30).addBox(-46.5F, -1.5F, -1.5F, 48F, 3F, 3F, new CubeDeformation(-0.08F))
                .texOffs(0, 36).addBox(-63F, -1F, -1F, 17F, 2F, 2F),
                PartPose.offsetAndRotation(-32F, 0F, 0F, -0F, -0F, -1.815F));
        PartDefinition p_leg0_r_tip = p_leg0_r_b.addOrReplaceChild("leg0_r_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-63F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg0_l = p_body.addOrReplaceChild("leg0_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(6F, 0F, -4F, -0F, 0.72F, 0F));
        PartDefinition p_leg0_l_a = p_leg0_l.addOrReplaceChild("leg0_l_a", CubeListBuilder.create()
                .texOffs(0, 24).mirror().addBox(-1F, -1.5F, -1.5F, 34F, 3F, 3F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, -0.62F));
        PartDefinition p_leg0_l_b = p_leg0_l_a.addOrReplaceChild("leg0_l_b", CubeListBuilder.create()
                .texOffs(0, 30).mirror().addBox(-1.5F, -1.5F, -1.5F, 48F, 3F, 3F, new CubeDeformation(-0.08F)).mirror(false)
                .texOffs(0, 36).mirror().addBox(46F, -1F, -1F, 17F, 2F, 2F).mirror(false),
                PartPose.offsetAndRotation(32F, 0F, 0F, -0F, -0F, 1.815F));
        PartDefinition p_leg0_l_tip = p_leg0_l_b.addOrReplaceChild("leg0_l_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(63F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg1_r = p_body.addOrReplaceChild("leg1_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-6F, 0F, -1F, -0F, -0.26F, 0F));
        PartDefinition p_leg1_r_a = p_leg1_r.addOrReplaceChild("leg1_r_a", CubeListBuilder.create()
                .texOffs(0, 24).addBox(-33F, -1.5F, -1.5F, 34F, 3F, 3F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, 0.62F));
        PartDefinition p_leg1_r_b = p_leg1_r_a.addOrReplaceChild("leg1_r_b", CubeListBuilder.create()
                .texOffs(0, 30).addBox(-46.5F, -1.5F, -1.5F, 48F, 3F, 3F, new CubeDeformation(-0.08F))
                .texOffs(0, 36).addBox(-63F, -1F, -1F, 17F, 2F, 2F),
                PartPose.offsetAndRotation(-32F, 0F, 0F, -0F, -0F, -1.815F));
        PartDefinition p_leg1_r_tip = p_leg1_r_b.addOrReplaceChild("leg1_r_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-63F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg1_l = p_body.addOrReplaceChild("leg1_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(6F, 0F, -1F, -0F, 0.26F, 0F));
        PartDefinition p_leg1_l_a = p_leg1_l.addOrReplaceChild("leg1_l_a", CubeListBuilder.create()
                .texOffs(0, 24).mirror().addBox(-1F, -1.5F, -1.5F, 34F, 3F, 3F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, -0.62F));
        PartDefinition p_leg1_l_b = p_leg1_l_a.addOrReplaceChild("leg1_l_b", CubeListBuilder.create()
                .texOffs(0, 30).mirror().addBox(-1.5F, -1.5F, -1.5F, 48F, 3F, 3F, new CubeDeformation(-0.08F)).mirror(false)
                .texOffs(0, 36).mirror().addBox(46F, -1F, -1F, 17F, 2F, 2F).mirror(false),
                PartPose.offsetAndRotation(32F, 0F, 0F, -0F, -0F, 1.815F));
        PartDefinition p_leg1_l_tip = p_leg1_l_b.addOrReplaceChild("leg1_l_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(63F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg2_r = p_body.addOrReplaceChild("leg2_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-6F, 0F, 2F, -0F, 0.22F, 0F));
        PartDefinition p_leg2_r_a = p_leg2_r.addOrReplaceChild("leg2_r_a", CubeListBuilder.create()
                .texOffs(0, 24).addBox(-33F, -1.5F, -1.5F, 34F, 3F, 3F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, 0.62F));
        PartDefinition p_leg2_r_b = p_leg2_r_a.addOrReplaceChild("leg2_r_b", CubeListBuilder.create()
                .texOffs(0, 30).addBox(-46.5F, -1.5F, -1.5F, 48F, 3F, 3F, new CubeDeformation(-0.08F))
                .texOffs(0, 36).addBox(-63F, -1F, -1F, 17F, 2F, 2F),
                PartPose.offsetAndRotation(-32F, 0F, 0F, -0F, -0F, -1.815F));
        PartDefinition p_leg2_r_tip = p_leg2_r_b.addOrReplaceChild("leg2_r_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-63F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg2_l = p_body.addOrReplaceChild("leg2_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(6F, 0F, 2F, -0F, -0.22F, 0F));
        PartDefinition p_leg2_l_a = p_leg2_l.addOrReplaceChild("leg2_l_a", CubeListBuilder.create()
                .texOffs(0, 24).mirror().addBox(-1F, -1.5F, -1.5F, 34F, 3F, 3F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, -0.62F));
        PartDefinition p_leg2_l_b = p_leg2_l_a.addOrReplaceChild("leg2_l_b", CubeListBuilder.create()
                .texOffs(0, 30).mirror().addBox(-1.5F, -1.5F, -1.5F, 48F, 3F, 3F, new CubeDeformation(-0.08F)).mirror(false)
                .texOffs(0, 36).mirror().addBox(46F, -1F, -1F, 17F, 2F, 2F).mirror(false),
                PartPose.offsetAndRotation(32F, 0F, 0F, -0F, -0F, 1.815F));
        PartDefinition p_leg2_l_tip = p_leg2_l_b.addOrReplaceChild("leg2_l_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(63F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg3_r = p_body.addOrReplaceChild("leg3_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-6F, 0F, 5F, -0F, 0.7F, 0F));
        PartDefinition p_leg3_r_a = p_leg3_r.addOrReplaceChild("leg3_r_a", CubeListBuilder.create()
                .texOffs(0, 24).addBox(-33F, -1.5F, -1.5F, 34F, 3F, 3F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, 0.62F));
        PartDefinition p_leg3_r_b = p_leg3_r_a.addOrReplaceChild("leg3_r_b", CubeListBuilder.create()
                .texOffs(0, 30).addBox(-46.5F, -1.5F, -1.5F, 48F, 3F, 3F, new CubeDeformation(-0.08F))
                .texOffs(0, 36).addBox(-63F, -1F, -1F, 17F, 2F, 2F),
                PartPose.offsetAndRotation(-32F, 0F, 0F, -0F, -0F, -1.815F));
        PartDefinition p_leg3_r_tip = p_leg3_r_b.addOrReplaceChild("leg3_r_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-63F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg3_l = p_body.addOrReplaceChild("leg3_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(6F, 0F, 5F, -0F, -0.7F, 0F));
        PartDefinition p_leg3_l_a = p_leg3_l.addOrReplaceChild("leg3_l_a", CubeListBuilder.create()
                .texOffs(0, 24).mirror().addBox(-1F, -1.5F, -1.5F, 34F, 3F, 3F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, -0.62F));
        PartDefinition p_leg3_l_b = p_leg3_l_a.addOrReplaceChild("leg3_l_b", CubeListBuilder.create()
                .texOffs(0, 30).mirror().addBox(-1.5F, -1.5F, -1.5F, 48F, 3F, 3F, new CubeDeformation(-0.08F)).mirror(false)
                .texOffs(0, 36).mirror().addBox(46F, -1F, -1F, 17F, 2F, 2F).mirror(false),
                PartPose.offsetAndRotation(32F, 0F, 0F, -0F, -0F, 1.815F));
        PartDefinition p_leg3_l_tip = p_leg3_l_b.addOrReplaceChild("leg3_l_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(63F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_right_arm = p_body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(38, 36).addBox(-1.5F, -1.5F, -24F, 3F, 3F, 25F),
                PartPose.offsetAndRotation(-5F, 1F, -6F, -0.42F, 0.85F, 0F));
        PartDefinition p_right_fore = p_right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(0, 40).addBox(-1.5F, -1.5F, -15F, 3F, 3F, 16F),
                PartPose.offsetAndRotation(0F, 0F, -23F, 1.05F, -0.75F, 0F));
        PartDefinition p_right_claw = p_right_fore.addOrReplaceChild("right_claw", CubeListBuilder.create()
                .texOffs(94, 36).addBox(-2F, -2F, -10F, 4F, 4F, 11F),
                PartPose.offsetAndRotation(0F, 0F, -14.5F, 0.55F, -0.25F, 0F));
        PartDefinition p_right_finger = p_right_claw.addOrReplaceChild("right_finger", CubeListBuilder.create()
                .texOffs(94, 51).addBox(0F, -1.5F, -11F, 0F, 3F, 11F),
                PartPose.offsetAndRotation(0F, -1.2F, -9.5F, -0.08F, -0F, 0F));
        PartDefinition p_right_thumb = p_right_claw.addOrReplaceChild("right_thumb", CubeListBuilder.create()
                .texOffs(0, 59).addBox(0F, -1.5F, -11F, 0F, 3F, 11F),
                PartPose.offsetAndRotation(0F, 1.2F, -9.5F, 0.16F, -0F, 0F));
        PartDefinition p_right_feeler = p_body.addOrReplaceChild("right_feeler", CubeListBuilder.create()
                .texOffs(22, 64).addBox(0F, -5F, -9F, 0F, 6F, 9F),
                PartPose.offsetAndRotation(-1.8F, -2F, -7F, -0F, 0.35F, 0F));
        PartDefinition p_left_arm = p_body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(38, 36).mirror().addBox(-1.5F, -1.5F, -24F, 3F, 3F, 25F).mirror(false),
                PartPose.offsetAndRotation(5F, 1F, -6F, -0.42F, -0.85F, 0F));
        PartDefinition p_left_fore = p_left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(0, 40).mirror().addBox(-1.5F, -1.5F, -15F, 3F, 3F, 16F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, -23F, 1.05F, 0.75F, 0F));
        PartDefinition p_left_claw = p_left_fore.addOrReplaceChild("left_claw", CubeListBuilder.create()
                .texOffs(94, 36).mirror().addBox(-2F, -2F, -10F, 4F, 4F, 11F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, -14.5F, 0.55F, 0.25F, 0F));
        PartDefinition p_left_finger = p_left_claw.addOrReplaceChild("left_finger", CubeListBuilder.create()
                .texOffs(94, 51).mirror().addBox(0F, -1.5F, -11F, 0F, 3F, 11F).mirror(false),
                PartPose.offsetAndRotation(0F, -1.2F, -9.5F, -0.08F, -0F, 0F));
        PartDefinition p_left_thumb = p_left_claw.addOrReplaceChild("left_thumb", CubeListBuilder.create()
                .texOffs(0, 59).mirror().addBox(0F, -1.5F, -11F, 0F, 3F, 11F).mirror(false),
                PartPose.offsetAndRotation(0F, 1.2F, -9.5F, 0.16F, -0F, 0F));
        PartDefinition p_left_feeler = p_body.addOrReplaceChild("left_feeler", CubeListBuilder.create()
                .texOffs(22, 64).mirror().addBox(0F, -5F, -9F, 0F, 6F, 9F).mirror(false),
                PartPose.offsetAndRotation(1.8F, -2F, -7F, -0F, -0.35F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
    }
}
