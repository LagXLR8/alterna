package com.huwng.alterna.client.fauna;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Written out from silkmaw.bbmodel - edit the model there, not here. */
public final class SilkmawGeometry {
    /** Every bone and the bone it hangs on. */
    static final String[][] BONES = {
            {"head", ""}, {"jaw0", "head"}, {"jaw0_t1", "jaw0"}, {"jaw0_t0", "jaw0"},
            {"jaw0_b", "jaw0"}, {"jaw0_b_t1", "jaw0_b"}, {"jaw0_b_t0", "jaw0_b"}, {"jaw0_c", "jaw0_b"},
            {"jaw0_c_t1", "jaw0_c"}, {"jaw0_c_t0", "jaw0_c"}, {"jaw1", "head"}, {"jaw1_t0", "jaw1"},
            {"jaw1_t1", "jaw1"}, {"jaw1_b", "jaw1"}, {"jaw1_b_t0", "jaw1_b"}, {"jaw1_b_t1", "jaw1_b"},
            {"jaw1_c", "jaw1_b"}, {"jaw1_c_t0", "jaw1_c"}, {"jaw1_c_t1", "jaw1_c"}, {"jaw2", "head"},
            {"jaw2_t1", "jaw2"}, {"jaw2_t0", "jaw2"}, {"jaw2_b", "jaw2"}, {"jaw2_b_t1", "jaw2_b"},
            {"jaw2_b_t0", "jaw2_b"}, {"jaw2_c", "jaw2_b"}, {"jaw2_c_t1", "jaw2_c"}, {"jaw2_c_t0", "jaw2_c"},
            {"jaw3", "head"}, {"jaw3_t0", "jaw3"}, {"jaw3_t1", "jaw3"}, {"jaw3_b", "jaw3"},
            {"jaw3_b_t0", "jaw3_b"}, {"jaw3_b_t1", "jaw3_b"}, {"jaw3_c", "jaw3_b"}, {"jaw3_c_t0", "jaw3_c"},
            {"jaw3_c_t1", "jaw3_c"}, {"right_feeler", "head"}, {"left_feeler", "head"}, {"right_mane", "head"},
            {"left_mane", "head"}, {"seg0", ""}, {"seg1", ""}, {"seg2", ""},
            {"seg2_hair_r", "seg2"}, {"seg2_hair_l", "seg2"}, {"seg3", ""}, {"seg4", ""},
            {"seg5", ""}, {"seg5_hair_r", "seg5"}, {"seg5_hair_l", "seg5"}, {"seg6", ""},
            {"seg7", ""}, {"seg8", ""}, {"seg8_hair_r", "seg8"}, {"seg8_hair_l", "seg8"},
            {"seg9", ""}, {"seg10", ""}, {"seg11", ""}, {"seg11_hair_r", "seg11"},
            {"seg11_hair_l", "seg11"}, {"seg12", ""}, {"seg13", ""}};

    private SilkmawGeometry() {}

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8F, -6F, -12F, 16F, 10F, 14F)
                .texOffs(60, 0).addBox(-5F, -3F, -14F, 10F, 7F, 2F),
                PartPose.offsetAndRotation(-0F, -38.221F, -64F, 0.1F, -0F, 0F));
        PartDefinition p_jaw0 = p_head.addOrReplaceChild("jaw0", CubeListBuilder.create()
                .texOffs(84, 0).addBox(-3.5F, -2.5F, -12F, 7F, 5F, 12F),
                PartPose.offsetAndRotation(-4.6F, -0.4F, -12.5F, -0.55F, -0F, -1.082F));
        PartDefinition p_jaw0_t1 = p_jaw0.addOrReplaceChild("jaw0_t1", CubeListBuilder.create()
                .texOffs(122, 0).addBox(0F, 0F, -12F, 0F, 5F, 12F),
                PartPose.offsetAndRotation(-3.48F, 2.5F, 0F, -0F, -0F, 0.35F));
        PartDefinition p_jaw0_t0 = p_jaw0.addOrReplaceChild("jaw0_t0", CubeListBuilder.create()
                .texOffs(122, 0).mirror().addBox(0F, 0F, -12F, 0F, 5F, 12F).mirror(false),
                PartPose.offsetAndRotation(3.48F, 2.5F, 0F, -0F, -0F, -0.35F));
        PartDefinition p_jaw0_b = p_jaw0.addOrReplaceChild("jaw0_b", CubeListBuilder.create()
                .texOffs(146, 0).addBox(-3F, -2F, -11F, 6F, 4F, 11F),
                PartPose.offsetAndRotation(0F, 0.4F, -11F, 0.227F, -0F, 0F));
        PartDefinition p_jaw0_b_t1 = p_jaw0_b.addOrReplaceChild("jaw0_b_t1", CubeListBuilder.create()
                .texOffs(180, 0).addBox(0F, 0F, -11F, 0F, 6F, 11F),
                PartPose.offsetAndRotation(-2.98F, 2F, 0F, -0F, -0F, 0.35F));
        PartDefinition p_jaw0_b_t0 = p_jaw0_b.addOrReplaceChild("jaw0_b_t0", CubeListBuilder.create()
                .texOffs(180, 0).mirror().addBox(0F, 0F, -11F, 0F, 6F, 11F).mirror(false),
                PartPose.offsetAndRotation(2.98F, 2F, 0F, -0F, -0F, -0.35F));
        PartDefinition p_jaw0_c = p_jaw0_b.addOrReplaceChild("jaw0_c", CubeListBuilder.create()
                .texOffs(146, 15).addBox(-2F, -1.5F, -9F, 4F, 3F, 9F),
                PartPose.offsetAndRotation(0F, 0.4F, -10F, 0.297F, -0F, 0F));
        PartDefinition p_jaw0_c_t1 = p_jaw0_c.addOrReplaceChild("jaw0_c_t1", CubeListBuilder.create()
                .texOffs(202, 0).addBox(0F, 0F, -9F, 0F, 4F, 9F),
                PartPose.offsetAndRotation(-1.98F, 1.5F, 0F, -0F, -0F, 0.35F));
        PartDefinition p_jaw0_c_t0 = p_jaw0_c.addOrReplaceChild("jaw0_c_t0", CubeListBuilder.create()
                .texOffs(202, 0).mirror().addBox(0F, 0F, -9F, 0F, 4F, 9F).mirror(false),
                PartPose.offsetAndRotation(1.98F, 1.5F, 0F, -0F, -0F, -0.35F));
        PartDefinition p_jaw1 = p_head.addOrReplaceChild("jaw1", CubeListBuilder.create()
                .texOffs(84, 0).mirror().addBox(-3.5F, -2.5F, -12F, 7F, 5F, 12F).mirror(false),
                PartPose.offsetAndRotation(4.6F, -0.4F, -12.5F, -0.55F, -0F, 1.082F));
        PartDefinition p_jaw1_t0 = p_jaw1.addOrReplaceChild("jaw1_t0", CubeListBuilder.create()
                .texOffs(122, 0).addBox(0F, 0F, -12F, 0F, 5F, 12F),
                PartPose.offsetAndRotation(-3.48F, 2.5F, 0F, -0F, -0F, 0.35F));
        PartDefinition p_jaw1_t1 = p_jaw1.addOrReplaceChild("jaw1_t1", CubeListBuilder.create()
                .texOffs(122, 0).mirror().addBox(0F, 0F, -12F, 0F, 5F, 12F).mirror(false),
                PartPose.offsetAndRotation(3.48F, 2.5F, 0F, -0F, -0F, -0.35F));
        PartDefinition p_jaw1_b = p_jaw1.addOrReplaceChild("jaw1_b", CubeListBuilder.create()
                .texOffs(146, 0).mirror().addBox(-3F, -2F, -11F, 6F, 4F, 11F).mirror(false),
                PartPose.offsetAndRotation(0F, 0.4F, -11F, 0.227F, -0F, 0F));
        PartDefinition p_jaw1_b_t0 = p_jaw1_b.addOrReplaceChild("jaw1_b_t0", CubeListBuilder.create()
                .texOffs(180, 0).addBox(0F, 0F, -11F, 0F, 6F, 11F),
                PartPose.offsetAndRotation(-2.98F, 2F, 0F, -0F, -0F, 0.35F));
        PartDefinition p_jaw1_b_t1 = p_jaw1_b.addOrReplaceChild("jaw1_b_t1", CubeListBuilder.create()
                .texOffs(180, 0).mirror().addBox(0F, 0F, -11F, 0F, 6F, 11F).mirror(false),
                PartPose.offsetAndRotation(2.98F, 2F, 0F, -0F, -0F, -0.35F));
        PartDefinition p_jaw1_c = p_jaw1_b.addOrReplaceChild("jaw1_c", CubeListBuilder.create()
                .texOffs(146, 15).mirror().addBox(-2F, -1.5F, -9F, 4F, 3F, 9F).mirror(false),
                PartPose.offsetAndRotation(0F, 0.4F, -10F, 0.297F, -0F, 0F));
        PartDefinition p_jaw1_c_t0 = p_jaw1_c.addOrReplaceChild("jaw1_c_t0", CubeListBuilder.create()
                .texOffs(202, 0).addBox(0F, 0F, -9F, 0F, 4F, 9F),
                PartPose.offsetAndRotation(-1.98F, 1.5F, 0F, -0F, -0F, 0.35F));
        PartDefinition p_jaw1_c_t1 = p_jaw1_c.addOrReplaceChild("jaw1_c_t1", CubeListBuilder.create()
                .texOffs(202, 0).mirror().addBox(0F, 0F, -9F, 0F, 4F, 9F).mirror(false),
                PartPose.offsetAndRotation(1.98F, 1.5F, 0F, -0F, -0F, -0.35F));
        PartDefinition p_jaw2 = p_head.addOrReplaceChild("jaw2", CubeListBuilder.create()
                .texOffs(84, 0).addBox(-3.5F, -2.5F, -12F, 7F, 5F, 12F),
                PartPose.offsetAndRotation(-2.6F, 2.8F, -12.5F, -0.55F, -0F, -2.583F));
        PartDefinition p_jaw2_t1 = p_jaw2.addOrReplaceChild("jaw2_t1", CubeListBuilder.create()
                .texOffs(122, 0).addBox(0F, 0F, -12F, 0F, 5F, 12F),
                PartPose.offsetAndRotation(-3.48F, 2.5F, 0F, -0F, -0F, 0.35F));
        PartDefinition p_jaw2_t0 = p_jaw2.addOrReplaceChild("jaw2_t0", CubeListBuilder.create()
                .texOffs(122, 0).mirror().addBox(0F, 0F, -12F, 0F, 5F, 12F).mirror(false),
                PartPose.offsetAndRotation(3.48F, 2.5F, 0F, -0F, -0F, -0.35F));
        PartDefinition p_jaw2_b = p_jaw2.addOrReplaceChild("jaw2_b", CubeListBuilder.create()
                .texOffs(146, 0).addBox(-3F, -2F, -11F, 6F, 4F, 11F),
                PartPose.offsetAndRotation(0F, 0.4F, -11F, 0.227F, -0F, 0F));
        PartDefinition p_jaw2_b_t1 = p_jaw2_b.addOrReplaceChild("jaw2_b_t1", CubeListBuilder.create()
                .texOffs(180, 0).addBox(0F, 0F, -11F, 0F, 6F, 11F),
                PartPose.offsetAndRotation(-2.98F, 2F, 0F, -0F, -0F, 0.35F));
        PartDefinition p_jaw2_b_t0 = p_jaw2_b.addOrReplaceChild("jaw2_b_t0", CubeListBuilder.create()
                .texOffs(180, 0).mirror().addBox(0F, 0F, -11F, 0F, 6F, 11F).mirror(false),
                PartPose.offsetAndRotation(2.98F, 2F, 0F, -0F, -0F, -0.35F));
        PartDefinition p_jaw2_c = p_jaw2_b.addOrReplaceChild("jaw2_c", CubeListBuilder.create()
                .texOffs(146, 15).addBox(-2F, -1.5F, -9F, 4F, 3F, 9F),
                PartPose.offsetAndRotation(0F, 0.4F, -10F, 0.297F, -0F, 0F));
        PartDefinition p_jaw2_c_t1 = p_jaw2_c.addOrReplaceChild("jaw2_c_t1", CubeListBuilder.create()
                .texOffs(202, 0).addBox(0F, 0F, -9F, 0F, 4F, 9F),
                PartPose.offsetAndRotation(-1.98F, 1.5F, 0F, -0F, -0F, 0.35F));
        PartDefinition p_jaw2_c_t0 = p_jaw2_c.addOrReplaceChild("jaw2_c_t0", CubeListBuilder.create()
                .texOffs(202, 0).mirror().addBox(0F, 0F, -9F, 0F, 4F, 9F).mirror(false),
                PartPose.offsetAndRotation(1.98F, 1.5F, 0F, -0F, -0F, -0.35F));
        PartDefinition p_jaw3 = p_head.addOrReplaceChild("jaw3", CubeListBuilder.create()
                .texOffs(84, 0).mirror().addBox(-3.5F, -2.5F, -12F, 7F, 5F, 12F).mirror(false),
                PartPose.offsetAndRotation(2.6F, 2.8F, -12.5F, -0.55F, -0F, 2.583F));
        PartDefinition p_jaw3_t0 = p_jaw3.addOrReplaceChild("jaw3_t0", CubeListBuilder.create()
                .texOffs(122, 0).addBox(0F, 0F, -12F, 0F, 5F, 12F),
                PartPose.offsetAndRotation(-3.48F, 2.5F, 0F, -0F, -0F, 0.35F));
        PartDefinition p_jaw3_t1 = p_jaw3.addOrReplaceChild("jaw3_t1", CubeListBuilder.create()
                .texOffs(122, 0).mirror().addBox(0F, 0F, -12F, 0F, 5F, 12F).mirror(false),
                PartPose.offsetAndRotation(3.48F, 2.5F, 0F, -0F, -0F, -0.35F));
        PartDefinition p_jaw3_b = p_jaw3.addOrReplaceChild("jaw3_b", CubeListBuilder.create()
                .texOffs(146, 0).mirror().addBox(-3F, -2F, -11F, 6F, 4F, 11F).mirror(false),
                PartPose.offsetAndRotation(0F, 0.4F, -11F, 0.227F, -0F, 0F));
        PartDefinition p_jaw3_b_t0 = p_jaw3_b.addOrReplaceChild("jaw3_b_t0", CubeListBuilder.create()
                .texOffs(180, 0).addBox(0F, 0F, -11F, 0F, 6F, 11F),
                PartPose.offsetAndRotation(-2.98F, 2F, 0F, -0F, -0F, 0.35F));
        PartDefinition p_jaw3_b_t1 = p_jaw3_b.addOrReplaceChild("jaw3_b_t1", CubeListBuilder.create()
                .texOffs(180, 0).mirror().addBox(0F, 0F, -11F, 0F, 6F, 11F).mirror(false),
                PartPose.offsetAndRotation(2.98F, 2F, 0F, -0F, -0F, -0.35F));
        PartDefinition p_jaw3_c = p_jaw3_b.addOrReplaceChild("jaw3_c", CubeListBuilder.create()
                .texOffs(146, 15).mirror().addBox(-2F, -1.5F, -9F, 4F, 3F, 9F).mirror(false),
                PartPose.offsetAndRotation(0F, 0.4F, -10F, 0.297F, -0F, 0F));
        PartDefinition p_jaw3_c_t0 = p_jaw3_c.addOrReplaceChild("jaw3_c_t0", CubeListBuilder.create()
                .texOffs(202, 0).addBox(0F, 0F, -9F, 0F, 4F, 9F),
                PartPose.offsetAndRotation(-1.98F, 1.5F, 0F, -0F, -0F, 0.35F));
        PartDefinition p_jaw3_c_t1 = p_jaw3_c.addOrReplaceChild("jaw3_c_t1", CubeListBuilder.create()
                .texOffs(202, 0).mirror().addBox(0F, 0F, -9F, 0F, 4F, 9F).mirror(false),
                PartPose.offsetAndRotation(1.98F, 1.5F, 0F, -0F, -0F, -0.35F));
        PartDefinition p_right_feeler = p_head.addOrReplaceChild("right_feeler", CubeListBuilder.create()
                .texOffs(60, 17).addBox(0F, -7F, -15F, 0F, 9F, 15F),
                PartPose.offsetAndRotation(-6F, -5F, -10F, 0.25F, 0.9F, 0F));
        PartDefinition p_left_feeler = p_head.addOrReplaceChild("left_feeler", CubeListBuilder.create()
                .texOffs(60, 17).mirror().addBox(0F, -7F, -15F, 0F, 9F, 15F).mirror(false),
                PartPose.offsetAndRotation(6F, -5F, -10F, 0.25F, -0.9F, 0F));
        PartDefinition p_right_mane = p_head.addOrReplaceChild("right_mane", CubeListBuilder.create()
                .texOffs(90, 17).addBox(0F, -16F, 0F, 0F, 18F, 18F),
                PartPose.offsetAndRotation(-5F, -5F, 1F, 0.35F, -0.35F, -0.25F));
        PartDefinition p_left_mane = p_head.addOrReplaceChild("left_mane", CubeListBuilder.create()
                .texOffs(90, 17).mirror().addBox(0F, -16F, 0F, 0F, 18F, 18F).mirror(false),
                PartPose.offsetAndRotation(5F, -5F, 1F, 0.35F, 0.35F, 0.25F));
        PartDefinition p_seg0 = root.addOrReplaceChild("seg0", CubeListBuilder.create()
                .texOffs(172, 17).addBox(-6.5F, -5.5F, 0F, 13F, 11F, 11F),
                PartPose.offsetAndRotation(-0F, -39.221F, -63F, -0.95F, -0F, 0F));
        PartDefinition p_seg1 = root.addOrReplaceChild("seg1", CubeListBuilder.create()
                .texOffs(0, 24).addBox(-6.5F, -5.5F, 0F, 13F, 11F, 11F, new CubeDeformation(-0.35F)),
                PartPose.offsetAndRotation(-0F, -31.086F, -57.183F, -1.15F, -0F, 0F));
        PartDefinition p_seg2 = root.addOrReplaceChild("seg2", CubeListBuilder.create()
                .texOffs(126, 39).addBox(-6.5F, -5.5F, 0F, 13F, 11F, 11F),
                PartPose.offsetAndRotation(-0F, -21.959F, -53.098F, -1.25F, -0F, 0F));
        PartDefinition p_seg2_hair_r = p_seg2.addOrReplaceChild("seg2_hair_r", CubeListBuilder.create()
                .texOffs(174, 39).addBox(-14F, -10F, 0F, 14F, 12F, 0F),
                PartPose.offsetAndRotation(-6.5F, 2F, 4F, -0F, -0.5F, 0.5F));
        PartDefinition p_seg2_hair_l = p_seg2.addOrReplaceChild("seg2_hair_l", CubeListBuilder.create()
                .texOffs(174, 39).mirror().addBox(0F, -10F, 0F, 14F, 12F, 0F).mirror(false),
                PartPose.offsetAndRotation(6.5F, 2F, 4F, -0F, 0.5F, -0.5F));
        PartDefinition p_seg3 = root.addOrReplaceChild("seg3", CubeListBuilder.create()
                .texOffs(172, 17).addBox(-6.5F, -5.5F, 0F, 13F, 11F, 11F, new CubeDeformation(-0.35F)),
                PartPose.offsetAndRotation(-0F, -12.469F, -49.945F, -1.1F, -0F, 0F));
        PartDefinition p_seg4 = root.addOrReplaceChild("seg4", CubeListBuilder.create()
                .texOffs(0, 24).addBox(-6.5F, -5.5F, 0F, 13F, 11F, 11F),
                PartPose.offsetAndRotation(-0F, -3.557F, -45.409F, -0.85F, -0F, 0F));
        PartDefinition p_seg5 = root.addOrReplaceChild("seg5", CubeListBuilder.create()
                .texOffs(126, 39).addBox(-6.5F, -5.5F, 0F, 13F, 11F, 11F, new CubeDeformation(-0.35F)),
                PartPose.offsetAndRotation(-0F, 3.956F, -38.809F, -0.62F, -0F, 0F));
        PartDefinition p_seg5_hair_r = p_seg5.addOrReplaceChild("seg5_hair_r", CubeListBuilder.create()
                .texOffs(174, 39).addBox(-14F, -10F, 0F, 14F, 12F, 0F),
                PartPose.offsetAndRotation(-6.5F, -2F, 4F, -0F, -0.5F, 0F));
        PartDefinition p_seg5_hair_l = p_seg5.addOrReplaceChild("seg5_hair_l", CubeListBuilder.create()
                .texOffs(174, 39).mirror().addBox(0F, -10F, 0F, 14F, 12F, 0F).mirror(false),
                PartPose.offsetAndRotation(6.5F, -2F, 4F, -0F, 0.5F, 0F));
        PartDefinition p_seg6 = root.addOrReplaceChild("seg6", CubeListBuilder.create()
                .texOffs(172, 17).addBox(-6.5F, -5.5F, 0F, 13F, 11F, 11F),
                PartPose.offsetAndRotation(-0F, 9.766F, -30.671F, -0.42F, -0F, 0F));
        PartDefinition p_seg7 = root.addOrReplaceChild("seg7", CubeListBuilder.create()
                .texOffs(0, 24).addBox(-6.5F, -5.5F, 0F, 13F, 11F, 11F, new CubeDeformation(-0.35F)),
                PartPose.offsetAndRotation(-0F, 13.844F, -21.54F, -0.28F, -0F, 0F));
        PartDefinition p_seg8 = root.addOrReplaceChild("seg8", CubeListBuilder.create()
                .texOffs(126, 39).addBox(-6.5F, -5.5F, 0F, 13F, 11F, 11F),
                PartPose.offsetAndRotation(-0F, 16.608F, -11.929F, -0.16F, -0F, 0F));
        PartDefinition p_seg8_hair_r = p_seg8.addOrReplaceChild("seg8_hair_r", CubeListBuilder.create()
                .texOffs(174, 39).addBox(-14F, -10F, 0F, 14F, 12F, 0F),
                PartPose.offsetAndRotation(-6.5F, 2F, 4F, -0F, -0.5F, 0.5F));
        PartDefinition p_seg8_hair_l = p_seg8.addOrReplaceChild("seg8_hair_l", CubeListBuilder.create()
                .texOffs(174, 39).mirror().addBox(0F, -10F, 0F, 14F, 12F, 0F).mirror(false),
                PartPose.offsetAndRotation(6.5F, 2F, 4F, -0F, 0.5F, -0.5F));
        PartDefinition p_seg9 = root.addOrReplaceChild("seg9", CubeListBuilder.create()
                .texOffs(172, 17).addBox(-6.5F, -5.5F, 0F, 13F, 11F, 11F, new CubeDeformation(-0.35F)),
                PartPose.offsetAndRotation(-0F, 18.201F, -2.057F, -0.08F, -0F, 0F));
        PartDefinition p_seg10 = root.addOrReplaceChild("seg10", CubeListBuilder.create()
                .texOffs(0, 24).addBox(-6.5F, -5.5F, 0F, 13F, 11F, 11F),
                PartPose.offsetAndRotation(-0F, 19F, 7.911F, -0.03F, -0F, 0F));
        PartDefinition p_seg11 = root.addOrReplaceChild("seg11", CubeListBuilder.create()
                .texOffs(0, 46).addBox(-6F, -5.5F, 0F, 12F, 11F, 11F, new CubeDeformation(-0.35F)),
                PartPose.offsetAndRotation(-0F, 19.3F, 17.907F, -0F, -0F, 0F));
        PartDefinition p_seg11_hair_r = p_seg11.addOrReplaceChild("seg11_hair_r", CubeListBuilder.create()
                .texOffs(174, 39).addBox(-14F, -10F, 0F, 14F, 12F, 0F),
                PartPose.offsetAndRotation(-6F, -2F, 4F, -0F, -0.5F, 0F));
        PartDefinition p_seg11_hair_l = p_seg11.addOrReplaceChild("seg11_hair_l", CubeListBuilder.create()
                .texOffs(174, 39).mirror().addBox(0F, -10F, 0F, 14F, 12F, 0F).mirror(false),
                PartPose.offsetAndRotation(6F, -2F, 4F, -0F, 0.5F, 0F));
        PartDefinition p_seg12 = root.addOrReplaceChild("seg12", CubeListBuilder.create()
                .texOffs(0, 46).addBox(-6F, -5.5F, 0F, 12F, 11F, 11F),
                PartPose.offsetAndRotation(-0F, 19.3F, 27.907F, 0.03F, -0F, 0F));
        PartDefinition p_seg13 = root.addOrReplaceChild("seg13", CubeListBuilder.create()
                .texOffs(0, 46).addBox(-6F, -5.5F, 0F, 12F, 11F, 11F, new CubeDeformation(-0.35F)),
                PartPose.offsetAndRotation(-0F, 19F, 37.902F, 0.05F, -0F, 0F));
        return LayerDefinition.create(mesh, 224, 192);
    }
}
