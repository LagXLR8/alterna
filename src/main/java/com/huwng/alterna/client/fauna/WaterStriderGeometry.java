package com.huwng.alterna.client.fauna;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Written out from water_strider.bbmodel - edit the model there, not here. */
public final class WaterStriderGeometry {
    /** Every bone and the bone it hangs on. */
    static final String[][] BONES = {
            {"body", ""}, {"abdomen", "body"}, {"wings", "body"}, {"head", "body"},
            {"right_eye", "head"}, {"left_eye", "head"}, {"beak", "head"}, {"right_feeler", "head"},
            {"left_feeler", "head"}, {"right_hand", "body"}, {"right_hand_low", "right_hand"}, {"left_hand", "body"},
            {"left_hand_low", "left_hand"}, {"leg0_r", "body"}, {"leg0_r_a", "leg0_r"}, {"leg0_r_b", "leg0_r_a"},
            {"leg0_r_tip", "leg0_r_b"}, {"leg0_r_b_sheet", "leg0_r_b"}, {"leg0_r_a_sheet", "leg0_r_a"}, {"leg0_l", "body"},
            {"leg0_l_a", "leg0_l"}, {"leg0_l_b", "leg0_l_a"}, {"leg0_l_tip", "leg0_l_b"}, {"leg0_l_b_sheet", "leg0_l_b"},
            {"leg0_l_a_sheet", "leg0_l_a"}, {"leg1_r", "body"}, {"leg1_r_a", "leg1_r"}, {"leg1_r_b", "leg1_r_a"},
            {"leg1_r_tip", "leg1_r_b"}, {"leg1_r_b_sheet", "leg1_r_b"}, {"leg1_r_a_sheet", "leg1_r_a"}, {"leg1_l", "body"},
            {"leg1_l_a", "leg1_l"}, {"leg1_l_b", "leg1_l_a"}, {"leg1_l_tip", "leg1_l_b"}, {"leg1_l_b_sheet", "leg1_l_b"},
            {"leg1_l_a_sheet", "leg1_l_a"}, {"ring0", ""}, {"ring1", ""}, {"ring2", ""},
            {"ring3", ""}};

    private WaterStriderGeometry() {}

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3F, -2.5F, -8F, 6F, 5F, 9F),
                PartPose.offsetAndRotation(0F, 13F, 0F, -0F, -0F, 0F));
        PartDefinition p_abdomen = p_body.addOrReplaceChild("abdomen", CubeListBuilder.create()
                .texOffs(30, 0).addBox(-2.5F, -2F, -1F, 5F, 4F, 15F),
                PartPose.offsetAndRotation(0F, -0.5F, 1F, -0.06F, -0F, 0F));
        PartDefinition p_wings = p_body.addOrReplaceChild("wings", CubeListBuilder.create()
                .texOffs(70, 0).addBox(-3.5F, 0F, -4F, 7F, 1F, 20F),
                PartPose.offsetAndRotation(0F, -2.8F, -3F, 0.03F, -0F, 0F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 14).addBox(-2.5F, -2.5F, -5F, 5F, 5F, 5F),
                PartPose.offsetAndRotation(0F, 0.2F, -8F, -0F, -0F, 0F));
        PartDefinition p_right_eye = p_head.addOrReplaceChild("right_eye", CubeListBuilder.create()
                .texOffs(20, 19).addBox(-1F, -3F, -2F, 2F, 4F, 4F),
                PartPose.offsetAndRotation(-2.5F, -0.8F, -2.6F, -0F, -0F, 0F));
        PartDefinition p_left_eye = p_head.addOrReplaceChild("left_eye", CubeListBuilder.create()
                .texOffs(20, 19).mirror().addBox(-1F, -3F, -2F, 2F, 4F, 4F).mirror(false),
                PartPose.offsetAndRotation(2.5F, -0.8F, -2.6F, -0F, -0F, 0F));
        PartDefinition p_beak = p_head.addOrReplaceChild("beak", CubeListBuilder.create()
                .texOffs(124, 0).addBox(-0.5F, 0F, -1F, 1F, 5F, 1F),
                PartPose.offsetAndRotation(0F, 1.5F, -4.5F, 0.55F, -0F, 0F));
        PartDefinition p_right_feeler = p_head.addOrReplaceChild("right_feeler", CubeListBuilder.create()
                .texOffs(32, 19).addBox(0F, -6F, -9F, 0F, 7F, 9F),
                PartPose.offsetAndRotation(-1.4F, -2.2F, -4.5F, -0F, 0.45F, 0F));
        PartDefinition p_left_feeler = p_head.addOrReplaceChild("left_feeler", CubeListBuilder.create()
                .texOffs(32, 19).mirror().addBox(0F, -6F, -9F, 0F, 7F, 9F).mirror(false),
                PartPose.offsetAndRotation(1.4F, -2.2F, -4.5F, -0F, -0.45F, 0F));
        PartDefinition p_right_hand = p_body.addOrReplaceChild("right_hand", CubeListBuilder.create()
                .texOffs(50, 19).addBox(0F, -1F, -7F, 0F, 2F, 7F),
                PartPose.offsetAndRotation(-2F, 1.5F, -7F, 0.35F, 0.35F, 0F));
        PartDefinition p_right_hand_low = p_right_hand.addOrReplaceChild("right_hand_low", CubeListBuilder.create()
                .texOffs(64, 19).addBox(0F, -0.5F, -2F, 0F, 10F, 3F),
                PartPose.offsetAndRotation(0F, 0F, -6.6F, -0.15F, -0F, 0F));
        PartDefinition p_left_hand = p_body.addOrReplaceChild("left_hand", CubeListBuilder.create()
                .texOffs(50, 19).mirror().addBox(0F, -1F, -7F, 0F, 2F, 7F).mirror(false),
                PartPose.offsetAndRotation(2F, 1.5F, -7F, 0.35F, -0.35F, 0F));
        PartDefinition p_left_hand_low = p_left_hand.addOrReplaceChild("left_hand_low", CubeListBuilder.create()
                .texOffs(64, 19).mirror().addBox(0F, -0.5F, -2F, 0F, 10F, 3F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, -6.6F, -0.15F, -0F, 0F));
        PartDefinition p_leg0_r = p_body.addOrReplaceChild("leg0_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.5F, 1F, -4F, -0F, -0.6F, 0F));
        PartDefinition p_leg0_r_a = p_leg0_r.addOrReplaceChild("leg0_r_a", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, 0.22F));
        PartDefinition p_leg0_r_b = p_leg0_r_a.addOrReplaceChild("leg0_r_b", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-20F, 0F, 0F, -0F, -0F, -0.862F));
        PartDefinition p_leg0_r_tip = p_leg0_r_b.addOrReplaceChild("leg0_r_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-24F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg0_r_b_sheet = p_leg0_r_b.addOrReplaceChild("leg0_r_b_sheet", CubeListBuilder.create()
                .texOffs(70, 24).addBox(-24F, -1.5F, 0F, 24F, 3F, 0F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.785F, -0F, 0F));
        PartDefinition p_leg0_r_a_sheet = p_leg0_r_a.addOrReplaceChild("leg0_r_a_sheet", CubeListBuilder.create()
                .texOffs(70, 21).addBox(-21F, -1.5F, 0F, 21F, 3F, 0F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.785F, -0F, 0F));
        PartDefinition p_leg0_l = p_body.addOrReplaceChild("leg0_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(2.5F, 1F, -4F, -0F, 0.6F, 0F));
        PartDefinition p_leg0_l_a = p_leg0_l.addOrReplaceChild("leg0_l_a", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, -0.22F));
        PartDefinition p_leg0_l_b = p_leg0_l_a.addOrReplaceChild("leg0_l_b", CubeListBuilder.create(),
                PartPose.offsetAndRotation(20F, 0F, 0F, -0F, -0F, 0.862F));
        PartDefinition p_leg0_l_tip = p_leg0_l_b.addOrReplaceChild("leg0_l_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(24F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg0_l_b_sheet = p_leg0_l_b.addOrReplaceChild("leg0_l_b_sheet", CubeListBuilder.create()
                .texOffs(70, 24).mirror().addBox(0F, -1.5F, 0F, 24F, 3F, 0F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.785F, -0F, 0F));
        PartDefinition p_leg0_l_a_sheet = p_leg0_l_a.addOrReplaceChild("leg0_l_a_sheet", CubeListBuilder.create()
                .texOffs(70, 21).mirror().addBox(0F, -1.5F, 0F, 21F, 3F, 0F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.785F, -0F, 0F));
        PartDefinition p_leg1_r = p_body.addOrReplaceChild("leg1_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.5F, 1F, 0F, -0F, 0.55F, 0F));
        PartDefinition p_leg1_r_a = p_leg1_r.addOrReplaceChild("leg1_r_a", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, 0.22F));
        PartDefinition p_leg1_r_b = p_leg1_r_a.addOrReplaceChild("leg1_r_b", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-22F, 0F, 0F, -0F, -0F, -0.826F));
        PartDefinition p_leg1_r_tip = p_leg1_r_b.addOrReplaceChild("leg1_r_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-26F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg1_r_b_sheet = p_leg1_r_b.addOrReplaceChild("leg1_r_b_sheet", CubeListBuilder.create()
                .texOffs(70, 30).addBox(-26F, -1.5F, 0F, 26F, 3F, 0F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.785F, -0F, 0F));
        PartDefinition p_leg1_r_a_sheet = p_leg1_r_a.addOrReplaceChild("leg1_r_a_sheet", CubeListBuilder.create()
                .texOffs(70, 27).addBox(-23F, -1.5F, 0F, 23F, 3F, 0F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.785F, -0F, 0F));
        PartDefinition p_leg1_l = p_body.addOrReplaceChild("leg1_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(2.5F, 1F, 0F, -0F, -0.55F, 0F));
        PartDefinition p_leg1_l_a = p_leg1_l.addOrReplaceChild("leg1_l_a", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, -0.22F));
        PartDefinition p_leg1_l_b = p_leg1_l_a.addOrReplaceChild("leg1_l_b", CubeListBuilder.create(),
                PartPose.offsetAndRotation(22F, 0F, 0F, -0F, -0F, 0.826F));
        PartDefinition p_leg1_l_tip = p_leg1_l_b.addOrReplaceChild("leg1_l_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(26F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg1_l_b_sheet = p_leg1_l_b.addOrReplaceChild("leg1_l_b_sheet", CubeListBuilder.create()
                .texOffs(70, 30).mirror().addBox(0F, -1.5F, 0F, 26F, 3F, 0F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.785F, -0F, 0F));
        PartDefinition p_leg1_l_a_sheet = p_leg1_l_a.addOrReplaceChild("leg1_l_a_sheet", CubeListBuilder.create()
                .texOffs(70, 27).mirror().addBox(0F, -1.5F, 0F, 23F, 3F, 0F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.785F, -0F, 0F));
        PartDefinition p_ring0 = root.addOrReplaceChild("ring0", CubeListBuilder.create()
                .texOffs(50, 33).addBox(-8F, 0F, -8F, 16F, 0F, 16F),
                PartPose.offsetAndRotation(-34.477F, 23.8F, -25.877F, -0F, -0F, 0F));
        PartDefinition p_ring1 = root.addOrReplaceChild("ring1", CubeListBuilder.create()
                .texOffs(50, 33).addBox(-8F, 0F, -8F, 16F, 0F, 16F),
                PartPose.offsetAndRotation(34.477F, 23.8F, -25.877F, -0F, -0F, 0F));
        PartDefinition p_ring2 = root.addOrReplaceChild("ring2", CubeListBuilder.create()
                .texOffs(50, 33).addBox(-8F, 0F, -8F, 16F, 0F, 16F),
                PartPose.offsetAndRotation(-39.027F, 23.8F, 22.395F, -0F, -0F, 0F));
        PartDefinition p_ring3 = root.addOrReplaceChild("ring3", CubeListBuilder.create()
                .texOffs(50, 33).addBox(-8F, 0F, -8F, 16F, 0F, 16F),
                PartPose.offsetAndRotation(39.027F, 23.8F, 22.395F, -0F, -0F, 0F));
        return LayerDefinition.create(mesh, 128, 96);
    }
}
