package com.huwng.alterna.client.fauna;

import java.util.Set;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Written out from rift_darter.bbmodel - edit the model there, not here. */
final class RiftDarterGeometry {
    /** Every bone and the bone it hangs on. */
    static final String[][] BONES = {
            {"body", ""}, {"head", "body"}, {"right_eye", "head"}, {"left_eye", "head"},
            {"leaf0", "head"}, {"leaf1", "head"}, {"leaf2", "head"}, {"tail1", "body"},
            {"tail2", "tail1"}, {"tail3", "tail2"}, {"tail4", "tail3"}, {"tail5", "tail4"},
            {"tail6", "tail5"}, {"tail_fork", "tail6"}, {"right_fore_wing", "body"}, {"left_fore_wing", "body"},
            {"right_hind_wing", "body"}, {"left_hind_wing", "body"}, {"leg0_r", "body"}, {"leg0_r_shin", "leg0_r"},
            {"leg0_l", "body"}, {"leg0_l_shin", "leg0_l"}, {"leg1_r", "body"}, {"leg1_r_shin", "leg1_r"},
            {"leg1_l", "body"}, {"leg1_l_shin", "leg1_l"}, {"leg2_r", "body"}, {"leg2_r_shin", "leg2_r"},
            {"leg2_l", "body"}, {"leg2_l_shin", "leg2_l"}};
    /** Bones made of see-through cubes, drawn after everything else. */
    static final Set<String> CLEAR = Set.of("right_fore_wing", "left_fore_wing", "right_hind_wing", "left_hind_wing");

    private RiftDarterGeometry() {}

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-2.5F, -2.5F, -1F, 5F, 5F, 5F)
                .texOffs(20, 0).addBox(-1.5F, -3.2F, -1.5F, 3F, 1F, 5F),
                PartPose.offsetAndRotation(0F, 14F, 0F, -0F, -0F, 0F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(36, 0).addBox(-2F, -2.6F, -4F, 4F, 5F, 4F)
                .texOffs(52, 0).addBox(-1F, -3.2F, -3.6F, 2F, 1F, 3F),
                PartPose.offsetAndRotation(0F, -0.4F, -1F, -0F, -0F, 0F));
        PartDefinition p_right_eye = p_head.addOrReplaceChild("right_eye", CubeListBuilder.create()
                .texOffs(62, 0).addBox(-1.5F, -1.9F, -2F, 3F, 4F, 4F, new CubeDeformation(-0.08F)),
                PartPose.offsetAndRotation(-2.3F, -0.6F, -2.6F, -0F, 0.12F, 0F));
        PartDefinition p_left_eye = p_head.addOrReplaceChild("left_eye", CubeListBuilder.create()
                .texOffs(62, 0).mirror().addBox(-1.5F, -1.9F, -2F, 3F, 4F, 4F, new CubeDeformation(-0.08F)).mirror(false),
                PartPose.offsetAndRotation(2.3F, -0.6F, -2.6F, -0F, -0.12F, 0F));
        PartDefinition p_leaf0 = p_head.addOrReplaceChild("leaf0", CubeListBuilder.create()
                .texOffs(76, 0).addBox(0F, 0F, -2F, 0F, 5F, 4F),
                PartPose.offsetAndRotation(-1.4F, 1.8F, -1.6F, 0.3F, -0F, -0.28F));
        PartDefinition p_leaf1 = p_head.addOrReplaceChild("leaf1", CubeListBuilder.create()
                .texOffs(84, 0).addBox(0F, 0F, -2F, 0F, 5F, 4F),
                PartPose.offsetAndRotation(1.4F, 1.8F, -1.6F, 0.15F, -0F, 0.28F));
        PartDefinition p_leaf2 = p_head.addOrReplaceChild("leaf2", CubeListBuilder.create()
                .texOffs(0, 10).addBox(-2F, 0F, 0F, 4F, 7F, 0F),
                PartPose.offsetAndRotation(0F, 2F, -3.2F, 0.3F, -0F, 0F));
        PartDefinition p_tail1 = p_body.addOrReplaceChild("tail1", CubeListBuilder.create()
                .texOffs(8, 10).addBox(-1F, -1F, 0F, 2F, 2F, 4F),
                PartPose.offsetAndRotation(0F, -0.6F, 3.5F, -0.05F, -0F, 0F));
        PartDefinition p_tail2 = p_tail1.addOrReplaceChild("tail2", CubeListBuilder.create()
                .texOffs(20, 10).addBox(-1F, -1F, 0F, 2F, 2F, 4F, new CubeDeformation(-0.14F)),
                PartPose.offsetAndRotation(0F, 0F, 3.8F, -0.05F, -0F, 0F));
        PartDefinition p_tail3 = p_tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                .texOffs(32, 10).addBox(-1F, -1F, 0F, 2F, 2F, 4F),
                PartPose.offsetAndRotation(0F, 0F, 3.8F, -0.05F, -0F, 0F));
        PartDefinition p_tail4 = p_tail3.addOrReplaceChild("tail4", CubeListBuilder.create()
                .texOffs(44, 10).addBox(-1F, -1F, 0F, 2F, 2F, 4F, new CubeDeformation(-0.14F)),
                PartPose.offsetAndRotation(0F, 0F, 3.8F, 0.05F, -0F, 0F));
        PartDefinition p_tail5 = p_tail4.addOrReplaceChild("tail5", CubeListBuilder.create()
                .texOffs(56, 10).addBox(-1F, -1F, 0F, 2F, 2F, 4F),
                PartPose.offsetAndRotation(0F, 0F, 3.8F, 0.05F, -0F, 0F));
        PartDefinition p_tail6 = p_tail5.addOrReplaceChild("tail6", CubeListBuilder.create()
                .texOffs(68, 10).addBox(-1F, -1F, 0F, 2F, 2F, 4F, new CubeDeformation(-0.14F)),
                PartPose.offsetAndRotation(0F, 0F, 3.8F, 0.05F, -0F, 0F));
        PartDefinition p_tail_fork = p_tail6.addOrReplaceChild("tail_fork", CubeListBuilder.create()
                .texOffs(80, 10).addBox(-1.5F, 0F, 0F, 3F, 0F, 4F),
                PartPose.offsetAndRotation(0F, 0F, 3.6F, 0.35F, -0F, 0F));
        PartDefinition p_right_fore_wing = p_body.addOrReplaceChild("right_fore_wing", CubeListBuilder.create()
                .texOffs(0, 17).addBox(-16F, 0F, -0.5F, 16F, 0F, 5F),
                PartPose.offsetAndRotation(-1F, -3F, -0.2F, -0F, -0.1F, 0.42F));
        PartDefinition p_left_fore_wing = p_body.addOrReplaceChild("left_fore_wing", CubeListBuilder.create()
                .texOffs(0, 17).mirror().addBox(0F, 0F, -0.5F, 16F, 0F, 5F).mirror(false),
                PartPose.offsetAndRotation(1F, -3F, -0.2F, -0F, 0.1F, -0.42F));
        PartDefinition p_right_hind_wing = p_body.addOrReplaceChild("right_hind_wing", CubeListBuilder.create()
                .texOffs(42, 17).addBox(-12F, 0F, -0.5F, 12F, 0F, 5F),
                PartPose.offsetAndRotation(-1F, -3F, 1.8F, -0F, 0.38F, 0.22F));
        PartDefinition p_left_hind_wing = p_body.addOrReplaceChild("left_hind_wing", CubeListBuilder.create()
                .texOffs(42, 17).mirror().addBox(0F, 0F, -0.5F, 12F, 0F, 5F).mirror(false),
                PartPose.offsetAndRotation(1F, -3F, 1.8F, -0F, -0.38F, -0.22F));
        PartDefinition p_leg0_r = p_body.addOrReplaceChild("leg0_r", CubeListBuilder.create()
                .texOffs(76, 17).addBox(0F, 0F, -1F, 0F, 4F, 2F),
                PartPose.offsetAndRotation(-1.4F, 2.2F, -0.5F, 0.15F, -0F, 0.7F));
        PartDefinition p_leg0_r_shin = p_leg0_r.addOrReplaceChild("leg0_r_shin", CubeListBuilder.create()
                .texOffs(80, 17).addBox(0F, 0F, -1F, 0F, 3F, 2F),
                PartPose.offsetAndRotation(0F, 3.8F, 0F, 0.4F, -0F, -1F));
        PartDefinition p_leg0_l = p_body.addOrReplaceChild("leg0_l", CubeListBuilder.create()
                .texOffs(76, 17).mirror().addBox(0F, 0F, -1F, 0F, 4F, 2F).mirror(false),
                PartPose.offsetAndRotation(1.4F, 2.2F, -0.5F, 0.15F, -0F, -0.7F));
        PartDefinition p_leg0_l_shin = p_leg0_l.addOrReplaceChild("leg0_l_shin", CubeListBuilder.create()
                .texOffs(80, 17).mirror().addBox(0F, 0F, -1F, 0F, 3F, 2F).mirror(false),
                PartPose.offsetAndRotation(0F, 3.8F, 0F, 0.4F, -0F, 1F));
        PartDefinition p_leg1_r = p_body.addOrReplaceChild("leg1_r", CubeListBuilder.create()
                .texOffs(76, 17).mirror().addBox(0F, 0F, -1F, 0F, 4F, 2F).mirror(false),
                PartPose.offsetAndRotation(-1.4F, 2.2F, 0.8F, 0.5F, -0F, 0.7F));
        PartDefinition p_leg1_r_shin = p_leg1_r.addOrReplaceChild("leg1_r_shin", CubeListBuilder.create()
                .texOffs(80, 17).mirror().addBox(0F, 0F, -1F, 0F, 3F, 2F).mirror(false),
                PartPose.offsetAndRotation(0F, 3.8F, 0F, 0.4F, -0F, -1F));
        PartDefinition p_leg1_l = p_body.addOrReplaceChild("leg1_l", CubeListBuilder.create()
                .texOffs(76, 17).mirror().addBox(0F, 0F, -1F, 0F, 4F, 2F).mirror(false),
                PartPose.offsetAndRotation(1.4F, 2.2F, 0.8F, 0.5F, -0F, -0.7F));
        PartDefinition p_leg1_l_shin = p_leg1_l.addOrReplaceChild("leg1_l_shin", CubeListBuilder.create()
                .texOffs(80, 17).mirror().addBox(0F, 0F, -1F, 0F, 3F, 2F).mirror(false),
                PartPose.offsetAndRotation(0F, 3.8F, 0F, 0.4F, -0F, 1F));
        PartDefinition p_leg2_r = p_body.addOrReplaceChild("leg2_r", CubeListBuilder.create()
                .texOffs(76, 17).mirror().addBox(0F, 0F, -1F, 0F, 4F, 2F).mirror(false),
                PartPose.offsetAndRotation(-1.4F, 2.2F, 2.1F, 0.85F, -0F, 0.7F));
        PartDefinition p_leg2_r_shin = p_leg2_r.addOrReplaceChild("leg2_r_shin", CubeListBuilder.create()
                .texOffs(80, 17).mirror().addBox(0F, 0F, -1F, 0F, 3F, 2F).mirror(false),
                PartPose.offsetAndRotation(0F, 3.8F, 0F, 0.4F, -0F, -1F));
        PartDefinition p_leg2_l = p_body.addOrReplaceChild("leg2_l", CubeListBuilder.create()
                .texOffs(76, 17).mirror().addBox(0F, 0F, -1F, 0F, 4F, 2F).mirror(false),
                PartPose.offsetAndRotation(1.4F, 2.2F, 2.1F, 0.85F, -0F, -0.7F));
        PartDefinition p_leg2_l_shin = p_leg2_l.addOrReplaceChild("leg2_l_shin", CubeListBuilder.create()
                .texOffs(80, 17).mirror().addBox(0F, 0F, -1F, 0F, 3F, 2F).mirror(false),
                PartPose.offsetAndRotation(0F, 3.8F, 0F, 0.4F, -0F, 1F));
        return LayerDefinition.create(mesh, 96, 96);
    }
}
