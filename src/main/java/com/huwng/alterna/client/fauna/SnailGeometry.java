package com.huwng.alterna.client.fauna;

import java.util.Set;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Written out from snail.bbmodel - edit the model there, not here. */
final class SnailGeometry {
    /** Every bone and the bone it hangs on. */
    static final String[][] BONES = {
            {"snail", ""}, {"body", "snail"}, {"head", "snail"}, {"right_eye", "head"},
            {"left_eye", "head"}, {"shell", "snail"},
    };
    static final Set<String> CLEAR = Set.of();

    private SnailGeometry() {}

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_snail = root.addOrReplaceChild("snail", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 24F, 0F, 0F, 0F, 0F));
        PartDefinition p_body = p_snail.addOrReplaceChild("body", CubeListBuilder.create().texOffs(16, 0).addBox(-1F, -2F, -1F, 2F, 2F, 5F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_head = p_snail.addOrReplaceChild("head", CubeListBuilder.create().texOffs(30, 0).addBox(-1F, -1F, -3F, 2F, 2F, 3F),
                PartPose.offsetAndRotation(0F, -1F, -1F, 0F, 0F, 0F));
        PartDefinition p_right_eye = p_head.addOrReplaceChild("right_eye", CubeListBuilder.create().texOffs(40, 0).addBox(0F, -1.9F, -2F, 0F, 2F, 2F),
                PartPose.offsetAndRotation(-1.02F, -0.07F, -2.6F, 0F, 0F, 0F));
        PartDefinition p_left_eye = p_head.addOrReplaceChild("left_eye", CubeListBuilder.create().texOffs(40, 0).addBox(0F, -1.9F, -2F, 0F, 2F, 2F),
                PartPose.offsetAndRotation(1.02F, -0.07F, -2.6F, 0F, 0F, 0F));
        PartDefinition p_shell = p_snail.addOrReplaceChild("shell", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, -5F, -5F, 3F, 5F, 5F),
                PartPose.offsetAndRotation(0F, -1.27F, 3.8F, 0.2967F, 0F, 0F));
        return LayerDefinition.create(mesh, 64, 16);
    }
}
