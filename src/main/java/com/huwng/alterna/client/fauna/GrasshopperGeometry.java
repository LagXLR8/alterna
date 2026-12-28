package com.huwng.alterna.client.fauna;

import java.util.Set;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Written out from grasshopper.bbmodel - edit the model there, not here. */
final class GrasshopperGeometry {
    /** Every bone and the bone it hangs on. */
    static final String[][] BONES = {
            {"body", ""}, {"head", "body"}, {"collar", "body"}, {"right_wing", "body"},
            {"right_feeler", "head"}, {"right_front_leg", "body"}, {"right_mid_leg", "body"}, {"right_thigh", "body"},
            {"right_shin", "right_thigh"}, {"left_wing", "body"}, {"left_feeler", "head"}, {"left_front_leg", "body"},
            {"left_mid_leg", "body"}, {"left_thigh", "body"}, {"left_shin", "left_thigh"},
    };
    static final Set<String> CLEAR = Set.of();

    private GrasshopperGeometry() {}

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, -2F, -1F, 3F, 4F, 10F),
                PartPose.offsetAndRotation(0F, 20F, 0F, 0F, 0F, 0F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(16, 14).addBox(-1.5F, -2F, -4F, 3F, 4F, 4F),
                PartPose.offsetAndRotation(0F, 0F, -1F, 0F, 0F, 0F));
        PartDefinition p_collar = p_body.addOrReplaceChild("collar", CubeListBuilder.create().texOffs(44, 14).addBox(-1.65F, -2.1F, -1F, 3.3F, 4.2F, 3F, new CubeDeformation(0.06F)),
                PartPose.offsetAndRotation(0F, -0.1F, -1F, 0F, 0F, 0F));
        PartDefinition p_right_wing = p_body.addOrReplaceChild("right_wing", CubeListBuilder.create().texOffs(26, 0).addBox(-1F, 0F, 0F, 2F, 0F, 11F, new CubeDeformation(0F, 0.04F, 0F)),
                PartPose.offsetAndRotation(-0.82F, -2.3F, 1.4F, 0.0873F, -0.0698F, 0F));
        PartDefinition p_right_feeler = p_head.addOrReplaceChild("right_feeler", CubeListBuilder.create().texOffs(52, 0).addBox(0F, -5F, -4F, 0F, 6F, 4F, new CubeDeformation(0.04F, 0F, 0F)),
                PartPose.offsetAndRotation(-0.9F, -1.5F, -3.6F, 0F, 0.2443F, 0F));
        PartDefinition p_right_front_leg = p_body.addOrReplaceChild("right_front_leg", CubeListBuilder.create().texOffs(58, 14).addBox(0F, 0F, -0.5F, 0F, 3F, 1F),
                PartPose.offsetAndRotation(-1.5F, 1F, -1.2F, 0F, 0F, 0.733F));
        PartDefinition p_right_mid_leg = p_body.addOrReplaceChild("right_mid_leg", CubeListBuilder.create().texOffs(58, 14).addBox(0F, 0F, -0.5F, 0F, 3F, 1F),
                PartPose.offsetAndRotation(-1.5F, 1F, 1.4F, 0F, 0F, 0.733F));
        PartDefinition p_right_thigh = p_body.addOrReplaceChild("right_thigh", CubeListBuilder.create().texOffs(0, 14).addBox(-0.45F, -0.75F, 0F, 0.9F, 1.5F, 7F),
                PartPose.offsetAndRotation(-1.95F, 1.2F, 1.6F, 0.6283F, -0.0698F, 0F));
        PartDefinition p_right_shin = p_right_thigh.addOrReplaceChild("right_shin", CubeListBuilder.create().texOffs(30, 14).addBox(0F, -0.5F, -7F, 0F, 1F, 7F),
                PartPose.offsetAndRotation(0F, -0.2F, 6.6F, 1.2915F, 0F, 0F));
        PartDefinition p_left_wing = p_body.addOrReplaceChild("left_wing", CubeListBuilder.create().texOffs(26, 0).addBox(-1F, -0.16F, 0F, 2F, 0F, 11F, new CubeDeformation(0F, 0.04F, 0F)),
                PartPose.offsetAndRotation(0.82F, -2.3F, 1.4F, 0.0873F, 0.0698F, 0F));
        PartDefinition p_left_feeler = p_head.addOrReplaceChild("left_feeler", CubeListBuilder.create().texOffs(52, 0).addBox(0F, -5F, -4F, 0F, 6F, 4F, new CubeDeformation(0.04F, 0F, 0F)),
                PartPose.offsetAndRotation(0.9F, -1.5F, -3.6F, 0F, -0.2443F, 0F));
        PartDefinition p_left_front_leg = p_body.addOrReplaceChild("left_front_leg", CubeListBuilder.create().texOffs(58, 14).addBox(0F, 0F, -0.5F, 0F, 3F, 1F),
                PartPose.offsetAndRotation(1.5F, 1F, -1.2F, 0F, 0F, -0.733F));
        PartDefinition p_left_mid_leg = p_body.addOrReplaceChild("left_mid_leg", CubeListBuilder.create().texOffs(58, 14).addBox(0F, 0F, -0.5F, 0F, 3F, 1F),
                PartPose.offsetAndRotation(1.5F, 1F, 1.4F, 0F, 0F, -0.733F));
        PartDefinition p_left_thigh = p_body.addOrReplaceChild("left_thigh", CubeListBuilder.create().texOffs(0, 14).addBox(-0.45F, -0.75F, 0F, 0.9F, 1.5F, 7F),
                PartPose.offsetAndRotation(1.95F, 1.2F, 1.6F, 0.6283F, 0.0698F, 0F));
        PartDefinition p_left_shin = p_left_thigh.addOrReplaceChild("left_shin", CubeListBuilder.create().texOffs(30, 14).addBox(0F, -0.5F, -7F, 0F, 1F, 7F),
                PartPose.offsetAndRotation(0F, -0.2F, 6.6F, 1.2915F, 0F, 0F));
        return LayerDefinition.create(mesh, 64, 32);
    }
}
