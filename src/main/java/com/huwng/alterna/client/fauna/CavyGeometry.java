package com.huwng.alterna.client.fauna;

import java.util.Set;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Written out from cavy.bbmodel - edit the model there, not here. */
final class CavyGeometry {
    /** Every bone and the bone it hangs on. */
    static final String[][] BONES = {
            {"body", ""}, {"right_ear", "body"}, {"right_front_foot", "body"}, {"right_hind_foot", "body"},
            {"left_ear", "body"}, {"left_front_foot", "body"}, {"left_hind_foot", "body"},
    };
    static final Set<String> CLEAR = Set.of();

    private CavyGeometry() {}

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-2.5F, -6F, -4F, 5F, 6F, 8F),
                PartPose.offsetAndRotation(0F, 23.6F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_ear = p_body.addOrReplaceChild("right_ear", CubeListBuilder.create().texOffs(0, 14).addBox(-2F, 0F, -1F, 2F, 0F, 3F, new CubeDeformation(0F, 0.02F, 0F)),
                PartPose.offsetAndRotation(-2.5F, -4.6F, -1.6F, 0F, 0F, -0.2443F));
        PartDefinition p_right_front_foot = p_body.addOrReplaceChild("right_front_foot", CubeListBuilder.create().texOffs(20, 14).addBox(-1F, -0.04F, -1.4F, 2F, 0F, 2F, new CubeDeformation(0F, 0.02F, 0F)),
                PartPose.offsetAndRotation(-1.6F, -0.05F, -2.2F, 0F, 0F, 0F));
        PartDefinition p_right_hind_foot = p_body.addOrReplaceChild("right_hind_foot", CubeListBuilder.create().texOffs(10, 14).addBox(-1F, -0.04F, -1.6F, 2F, 0F, 3F, new CubeDeformation(0F, 0.02F, 0F)),
                PartPose.offsetAndRotation(-1.7F, -0.05F, 2.4F, 0F, 0F, 0F));
        PartDefinition p_left_ear = p_body.addOrReplaceChild("left_ear", CubeListBuilder.create().texOffs(0, 14).addBox(0F, 0F, -1F, 2F, 0F, 3F, new CubeDeformation(0F, 0.02F, 0F)),
                PartPose.offsetAndRotation(2.5F, -4.6F, -1.6F, 0F, 0F, 0.2443F));
        PartDefinition p_left_front_foot = p_body.addOrReplaceChild("left_front_foot", CubeListBuilder.create().texOffs(20, 14).addBox(-1F, -0.04F, -1.4F, 2F, 0F, 2F, new CubeDeformation(0F, 0.02F, 0F)),
                PartPose.offsetAndRotation(1.6F, -0.05F, -2.2F, 0F, 0F, 0F));
        PartDefinition p_left_hind_foot = p_body.addOrReplaceChild("left_hind_foot", CubeListBuilder.create().texOffs(10, 14).addBox(-1F, -0.04F, -1.6F, 2F, 0F, 3F, new CubeDeformation(0F, 0.02F, 0F)),
                PartPose.offsetAndRotation(1.7F, -0.05F, 2.4F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 32, 32);
    }
}
