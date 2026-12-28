package com.huwng.alterna.client.fauna;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Written out from frondling.bbmodel - edit the model there, not here. */
public final class FrondlingGeometry {
    /** Every bone and the bone it hangs on. */
    static final String[][] BONES = {
            {"body", ""}, {"neck", "body"}, {"head", "neck"}, {"right_eye", "head"},
            {"left_eye", "head"}, {"right_frond", "head"}, {"left_frond", "head"}, {"stalk0_r", "body"},
            {"stalk0_l", "body"}, {"stalk1_r", "body"}, {"stalk1_l", "body"}, {"leg0_r", "body"},
            {"leg0_r_a", "leg0_r"}, {"leg0_r_b", "leg0_r_a"}, {"leg0_r_tip", "leg0_r_b"}, {"leg0_l", "body"},
            {"leg0_l_a", "leg0_l"}, {"leg0_l_b", "leg0_l_a"}, {"leg0_l_tip", "leg0_l_b"}, {"leg1_r", "body"},
            {"leg1_r_a", "leg1_r"}, {"leg1_r_b", "leg1_r_a"}, {"leg1_r_tip", "leg1_r_b"}, {"leg1_l", "body"},
            {"leg1_l_a", "leg1_l"}, {"leg1_l_b", "leg1_l_a"}, {"leg1_l_tip", "leg1_l_b"}};

    private FrondlingGeometry() {}

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-0F, 6F, 0F, -0F, -0F, 0F));
        PartDefinition p_neck = p_body.addOrReplaceChild("neck", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -16F, 0F, -0F, -0F, 0F));
        PartDefinition p_head = p_neck.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(12, 0).addBox(-6F, -10F, -6F, 12F, 11F, 10F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, -0.1F));
        PartDefinition p_right_eye = p_head.addOrReplaceChild("right_eye", CubeListBuilder.create()
                .texOffs(56, 0).addBox(-2.5F, -3F, -2F, 5F, 6F, 3F),
                PartPose.offsetAndRotation(-3.6F, -4.5F, -6F, -0F, -0F, 0F));
        PartDefinition p_left_eye = p_head.addOrReplaceChild("left_eye", CubeListBuilder.create()
                .texOffs(56, 0).mirror().addBox(-2.5F, -3F, -2F, 5F, 6F, 3F).mirror(false),
                PartPose.offsetAndRotation(3.6F, -4.5F, -6F, -0F, -0F, 0F));
        PartDefinition p_right_frond = p_head.addOrReplaceChild("right_frond", CubeListBuilder.create()
                .texOffs(72, 0).addBox(-23F, -25F, 0F, 24F, 26F, 0F),
                PartPose.offsetAndRotation(-3.5F, -10F, -1F, 0.12F, -0.35F, -0.1F));
        PartDefinition p_left_frond = p_head.addOrReplaceChild("left_frond", CubeListBuilder.create()
                .texOffs(72, 0).mirror().addBox(-1F, -25F, 0F, 24F, 26F, 0F).mirror(false),
                PartPose.offsetAndRotation(3.5F, -10F, -1F, 0.12F, 0.35F, 0.1F));
        PartDefinition p_stalk0_r = p_body.addOrReplaceChild("stalk0_r", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-1.5F, -18.25F, -1.5F, 3F, 20F, 3F),
                PartPose.offsetAndRotation(-4.6F, 0F, -4.2F, -0.047F, -0F, 0.094F));
        PartDefinition p_stalk0_l = p_body.addOrReplaceChild("stalk0_l", CubeListBuilder.create()
                .texOffs(0, 0).mirror().addBox(-1.5F, -18.25F, -1.5F, 3F, 20F, 3F).mirror(false),
                PartPose.offsetAndRotation(4.6F, 0F, -4.2F, -0.047F, -0F, -0.094F));
        PartDefinition p_stalk1_r = p_body.addOrReplaceChild("stalk1_r", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-1.5F, -18.25F, -1.5F, 3F, 20F, 3F),
                PartPose.offsetAndRotation(-6F, 0F, 5.6F, 0.218F, -0F, 0.14F));
        PartDefinition p_stalk1_l = p_body.addOrReplaceChild("stalk1_l", CubeListBuilder.create()
                .texOffs(0, 0).mirror().addBox(-1.5F, -18.25F, -1.5F, 3F, 20F, 3F).mirror(false),
                PartPose.offsetAndRotation(6F, 0F, 5.6F, 0.218F, -0F, -0.14F));
        PartDefinition p_leg0_r = p_body.addOrReplaceChild("leg0_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-4.6F, 0F, -4.2F, -0F, -0.6F, 0F));
        PartDefinition p_leg0_r_a = p_leg0_r.addOrReplaceChild("leg0_r_a", CubeListBuilder.create()
                .texOffs(12, 21).addBox(-16F, -1.5F, -1.5F, 17F, 3F, 3F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, 0.42F));
        PartDefinition p_leg0_r_b = p_leg0_r_a.addOrReplaceChild("leg0_r_b", CubeListBuilder.create()
                .texOffs(52, 26).addBox(-24.5F, -1.5F, -1.5F, 26F, 3F, 3F, new CubeDeformation(-0.08F)),
                PartPose.offsetAndRotation(-16F, 0F, 0F, -0F, -0F, -1.795F));
        PartDefinition p_leg0_r_tip = p_leg0_r_b.addOrReplaceChild("leg0_r_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-25F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg0_l = p_body.addOrReplaceChild("leg0_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(4.6F, 0F, -4.2F, -0F, 0.6F, 0F));
        PartDefinition p_leg0_l_a = p_leg0_l.addOrReplaceChild("leg0_l_a", CubeListBuilder.create()
                .texOffs(12, 21).mirror().addBox(-1F, -1.5F, -1.5F, 17F, 3F, 3F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, -0.42F));
        PartDefinition p_leg0_l_b = p_leg0_l_a.addOrReplaceChild("leg0_l_b", CubeListBuilder.create()
                .texOffs(52, 26).mirror().addBox(-1.5F, -1.5F, -1.5F, 26F, 3F, 3F, new CubeDeformation(-0.08F)).mirror(false),
                PartPose.offsetAndRotation(16F, 0F, 0F, -0F, -0F, 1.795F));
        PartDefinition p_leg0_l_tip = p_leg0_l_b.addOrReplaceChild("leg0_l_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(25F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg1_r = p_body.addOrReplaceChild("leg1_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-6F, 0F, 5.6F, -0F, 0.55F, 0F));
        PartDefinition p_leg1_r_a = p_leg1_r.addOrReplaceChild("leg1_r_a", CubeListBuilder.create()
                .texOffs(12, 21).addBox(-16F, -1.5F, -1.5F, 17F, 3F, 3F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, 0.42F));
        PartDefinition p_leg1_r_b = p_leg1_r_a.addOrReplaceChild("leg1_r_b", CubeListBuilder.create()
                .texOffs(52, 26).addBox(-24.5F, -1.5F, -1.5F, 26F, 3F, 3F, new CubeDeformation(-0.08F)),
                PartPose.offsetAndRotation(-16F, 0F, 0F, -0F, -0F, -1.795F));
        PartDefinition p_leg1_r_tip = p_leg1_r_b.addOrReplaceChild("leg1_r_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-25F, 0F, 0F, -0F, -0F, 0F));
        PartDefinition p_leg1_l = p_body.addOrReplaceChild("leg1_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(6F, 0F, 5.6F, -0F, -0.55F, 0F));
        PartDefinition p_leg1_l_a = p_leg1_l.addOrReplaceChild("leg1_l_a", CubeListBuilder.create()
                .texOffs(12, 21).mirror().addBox(-1F, -1.5F, -1.5F, 17F, 3F, 3F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0F, -0F, -0.42F));
        PartDefinition p_leg1_l_b = p_leg1_l_a.addOrReplaceChild("leg1_l_b", CubeListBuilder.create()
                .texOffs(52, 26).mirror().addBox(-1.5F, -1.5F, -1.5F, 26F, 3F, 3F, new CubeDeformation(-0.08F)).mirror(false),
                PartPose.offsetAndRotation(16F, 0F, 0F, -0F, -0F, 1.795F));
        PartDefinition p_leg1_l_tip = p_leg1_l_b.addOrReplaceChild("leg1_l_tip", CubeListBuilder.create(),
                PartPose.offsetAndRotation(25F, 0F, 0F, -0F, -0F, 0F));
        return LayerDefinition.create(mesh, 128, 96);
    }
}
