package com.huwng.alterna.client.fauna;

import java.util.Set;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Written out from silkback.bbmodel - edit the model there, not here. */
final class SilkbackGeometry {
    /** Every bone and the bone it hangs on. */
    static final String[][] BONES = {
            {"body", ""}, {"head", "body"}, {"right_jaw", "head"}, {"right_fang", "right_jaw"},
            {"right_palp", "head"}, {"right_palp_tip", "right_palp"}, {"left_jaw", "head"}, {"left_fang", "left_jaw"},
            {"left_palp", "head"}, {"left_palp_tip", "left_palp"}, {"waist", "body"}, {"abdomen", "waist"},
            {"spinner", "abdomen"}, {"wisp_r", "abdomen"}, {"wisp_l", "abdomen"}, {"wisp_b", "abdomen"},
            {"hip0_r", "body"}, {"leg0_r", "hip0_r"}, {"shin0_r", "leg0_r"}, {"hip0_l", "body"},
            {"leg0_l", "hip0_l"}, {"shin0_l", "leg0_l"}, {"hip1_r", "body"}, {"leg1_r", "hip1_r"},
            {"shin1_r", "leg1_r"}, {"hip1_l", "body"}, {"leg1_l", "hip1_l"}, {"shin1_l", "leg1_l"},
            {"hip2_r", "body"}, {"leg2_r", "hip2_r"}, {"shin2_r", "leg2_r"}, {"hip2_l", "body"},
            {"leg2_l", "hip2_l"}, {"shin2_l", "leg2_l"}, {"hip3_r", "body"}, {"leg3_r", "hip3_r"},
            {"shin3_r", "leg3_r"}, {"hip3_l", "body"}, {"leg3_l", "hip3_l"}, {"shin3_l", "leg3_l"},
    };
    static final Set<String> CLEAR = Set.of();

    private SilkbackGeometry() {}

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 44).addBox(-6F, -4F, -6F, 12F, 8F, 12F),
                PartPose.offsetAndRotation(0F, 11F, 0F, 0F, 0F, 0F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(108, 0).addBox(-7F, -6F, -11F, 14F, 11F, 11F),
                PartPose.offsetAndRotation(0F, 0F, -5F, 0.0698F, 0F, 0F));
        PartDefinition p_right_jaw = p_head.addOrReplaceChild("right_jaw", CubeListBuilder.create().texOffs(64, 44).addBox(-2.5F, -1F, -3F, 5F, 8F, 5F),
                PartPose.offsetAndRotation(-3.6F, 3F, -9.5F, -0.4887F, 0F, 0F));
        PartDefinition p_right_fang = p_right_jaw.addOrReplaceChild("right_fang", CubeListBuilder.create().texOffs(34, 64).addBox(-1F, 0F, 0F, 2F, 5F, 0F),
                PartPose.offsetAndRotation(0F, 6.5F, -0.5F, 0.4189F, 0F, 0F));
        PartDefinition p_right_palp = p_head.addOrReplaceChild("right_palp", CubeListBuilder.create().texOffs(84, 44).addBox(-1.5F, -1F, -1.5F, 3F, 9F, 3F),
                PartPose.offsetAndRotation(-6.6F, 3F, -8F, -0.8727F, 0.384F, 0F));
        PartDefinition p_right_palp_tip = p_right_palp.addOrReplaceChild("right_palp_tip", CubeListBuilder.create().texOffs(96, 44).addBox(-1.5F, 0F, -1.5F, 3F, 7F, 3F, new CubeDeformation(-0.08F)),
                PartPose.offsetAndRotation(0F, 7F, 0F, 1.0821F, 0F, 0F));
        PartDefinition p_left_jaw = p_head.addOrReplaceChild("left_jaw", CubeListBuilder.create().texOffs(64, 44).addBox(-2.5F, -1F, -3F, 5F, 8F, 5F),
                PartPose.offsetAndRotation(3.6F, 3F, -9.5F, -0.4887F, 0F, 0F));
        PartDefinition p_left_fang = p_left_jaw.addOrReplaceChild("left_fang", CubeListBuilder.create().texOffs(34, 64).addBox(-1F, 0F, 0F, 2F, 5F, 0F),
                PartPose.offsetAndRotation(0F, 6.5F, -0.5F, 0.4189F, 0F, 0F));
        PartDefinition p_left_palp = p_head.addOrReplaceChild("left_palp", CubeListBuilder.create().texOffs(84, 44).addBox(-1.5F, -1F, -1.5F, 3F, 9F, 3F),
                PartPose.offsetAndRotation(6.6F, 3F, -8F, -0.8727F, -0.384F, 0F));
        PartDefinition p_left_palp_tip = p_left_palp.addOrReplaceChild("left_palp_tip", CubeListBuilder.create().texOffs(96, 44).addBox(-1.5F, 0F, -1.5F, 3F, 7F, 3F, new CubeDeformation(-0.08F)),
                PartPose.offsetAndRotation(0F, 7F, 0F, 1.0821F, 0F, 0F));
        PartDefinition p_waist = p_body.addOrReplaceChild("waist", CubeListBuilder.create().texOffs(108, 44).addBox(-3F, -2.5F, -1F, 6F, 5F, 5F),
                PartPose.offsetAndRotation(0F, -1F, 5F, 0.3491F, 0F, 0F));
        PartDefinition p_abdomen = p_waist.addOrReplaceChild("abdomen", CubeListBuilder.create().texOffs(0, 0).addBox(-11F, -11F, 0F, 22F, 18F, 26F),
                PartPose.offsetAndRotation(0F, 0F, 3F, 0F, 0F, 0F));
        PartDefinition p_spinner = p_abdomen.addOrReplaceChild("spinner", CubeListBuilder.create().texOffs(0, 64).addBox(-3F, -2F, 0F, 6F, 4F, 3F),
                PartPose.offsetAndRotation(0F, 4F, 25.5F, -0.2618F, 0F, 0F));
        PartDefinition p_wisp_r = p_abdomen.addOrReplaceChild("wisp_r", CubeListBuilder.create().texOffs(18, 64).addBox(-4F, 0F, 0F, 8F, 7F, 0F),
                PartPose.offsetAndRotation(-7F, 7F, 24F, 0.2094F, 0F, 0.1047F));
        PartDefinition p_wisp_l = p_abdomen.addOrReplaceChild("wisp_l", CubeListBuilder.create().texOffs(18, 64).addBox(-4F, 0F, 0F, 8F, 7F, 0F),
                PartPose.offsetAndRotation(6F, 7F, 22F, 0.1745F, 0F, -0.0873F));
        PartDefinition p_wisp_b = p_abdomen.addOrReplaceChild("wisp_b", CubeListBuilder.create().texOffs(130, 44).addBox(-7F, 0F, 0F, 14F, 9F, 0F),
                PartPose.offsetAndRotation(0F, 4F, 26F, 0.2443F, 0F, 0F));
        PartDefinition p_hip0_r = p_body.addOrReplaceChild("hip0_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5.2F, 0.5F, -5F, 0F, 2.6529F, 0F));
        PartDefinition p_leg0_r = p_hip0_r.addOrReplaceChild("leg0_r", CubeListBuilder.create().texOffs(48, 44).addBox(-2F, -1F, -2F, 4F, 16F, 4F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -2.1817F));
        PartDefinition p_shin0_r = p_leg0_r.addOrReplaceChild("shin0_r", CubeListBuilder.create().texOffs(96, 0).addBox(-1.5F, -1F, -1.5F, 3F, 21F, 3F),
                PartPose.offsetAndRotation(0F, 14.5F, 0F, 0F, 0F, 1.9199F));
        PartDefinition p_hip0_l = p_body.addOrReplaceChild("hip0_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(5.2F, 0.5F, -5F, 0F, 0.4887F, 0F));
        PartDefinition p_leg0_l = p_hip0_l.addOrReplaceChild("leg0_l", CubeListBuilder.create().texOffs(48, 44).addBox(-2F, -1F, -2F, 4F, 16F, 4F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -2.1817F));
        PartDefinition p_shin0_l = p_leg0_l.addOrReplaceChild("shin0_l", CubeListBuilder.create().texOffs(96, 0).addBox(-1.5F, -1F, -1.5F, 3F, 21F, 3F),
                PartPose.offsetAndRotation(0F, 14.5F, 0F, 0F, 0F, 1.9199F));
        PartDefinition p_hip1_r = p_body.addOrReplaceChild("hip1_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5.2F, 0.5F, -1.8F, 0F, 2.9845F, 0F));
        PartDefinition p_leg1_r = p_hip1_r.addOrReplaceChild("leg1_r", CubeListBuilder.create().texOffs(48, 44).addBox(-2F, -1F, -2F, 4F, 16F, 4F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -2.1817F));
        PartDefinition p_shin1_r = p_leg1_r.addOrReplaceChild("shin1_r", CubeListBuilder.create().texOffs(96, 0).addBox(-1.5F, -1F, -1.5F, 3F, 21F, 3F),
                PartPose.offsetAndRotation(0F, 14.5F, 0F, 0F, 0F, 1.9199F));
        PartDefinition p_hip1_l = p_body.addOrReplaceChild("hip1_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(5.2F, 0.5F, -1.8F, 0F, 0.1571F, 0F));
        PartDefinition p_leg1_l = p_hip1_l.addOrReplaceChild("leg1_l", CubeListBuilder.create().texOffs(48, 44).addBox(-2F, -1F, -2F, 4F, 16F, 4F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -2.1817F));
        PartDefinition p_shin1_l = p_leg1_l.addOrReplaceChild("shin1_l", CubeListBuilder.create().texOffs(96, 0).addBox(-1.5F, -1F, -1.5F, 3F, 21F, 3F),
                PartPose.offsetAndRotation(0F, 14.5F, 0F, 0F, 0F, 1.9199F));
        PartDefinition p_hip2_r = p_body.addOrReplaceChild("hip2_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5.2F, 0.5F, 1.8F, 0F, 3.3161F, 0F));
        PartDefinition p_leg2_r = p_hip2_r.addOrReplaceChild("leg2_r", CubeListBuilder.create().texOffs(48, 44).addBox(-2F, -1F, -2F, 4F, 16F, 4F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -2.1817F));
        PartDefinition p_shin2_r = p_leg2_r.addOrReplaceChild("shin2_r", CubeListBuilder.create().texOffs(96, 0).addBox(-1.5F, -1F, -1.5F, 3F, 21F, 3F),
                PartPose.offsetAndRotation(0F, 14.5F, 0F, 0F, 0F, 1.9199F));
        PartDefinition p_hip2_l = p_body.addOrReplaceChild("hip2_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(5.2F, 0.5F, 1.8F, 0F, -0.1745F, 0F));
        PartDefinition p_leg2_l = p_hip2_l.addOrReplaceChild("leg2_l", CubeListBuilder.create().texOffs(48, 44).addBox(-2F, -1F, -2F, 4F, 16F, 4F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -2.1817F));
        PartDefinition p_shin2_l = p_leg2_l.addOrReplaceChild("shin2_l", CubeListBuilder.create().texOffs(96, 0).addBox(-1.5F, -1F, -1.5F, 3F, 21F, 3F),
                PartPose.offsetAndRotation(0F, 14.5F, 0F, 0F, 0F, 1.9199F));
        PartDefinition p_hip3_r = p_body.addOrReplaceChild("hip3_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5.2F, 0.5F, 5F, 0F, 3.7001F, 0F));
        PartDefinition p_leg3_r = p_hip3_r.addOrReplaceChild("leg3_r", CubeListBuilder.create().texOffs(48, 44).addBox(-2F, -1F, -2F, 4F, 16F, 4F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -2.1817F));
        PartDefinition p_shin3_r = p_leg3_r.addOrReplaceChild("shin3_r", CubeListBuilder.create().texOffs(96, 0).addBox(-1.5F, -1F, -1.5F, 3F, 21F, 3F),
                PartPose.offsetAndRotation(0F, 14.5F, 0F, 0F, 0F, 1.9199F));
        PartDefinition p_hip3_l = p_body.addOrReplaceChild("hip3_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(5.2F, 0.5F, 5F, 0F, -0.5585F, 0F));
        PartDefinition p_leg3_l = p_hip3_l.addOrReplaceChild("leg3_l", CubeListBuilder.create().texOffs(48, 44).addBox(-2F, -1F, -2F, 4F, 16F, 4F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -2.1817F));
        PartDefinition p_shin3_l = p_leg3_l.addOrReplaceChild("shin3_l", CubeListBuilder.create().texOffs(96, 0).addBox(-1.5F, -1F, -1.5F, 3F, 21F, 3F),
                PartPose.offsetAndRotation(0F, 14.5F, 0F, 0F, 0F, 1.9199F));
        return LayerDefinition.create(mesh, 160, 80);
    }
}
