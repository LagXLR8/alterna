package com.huwng.alterna.client.fauna;

import java.util.Set;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Written out from emberquill.bbmodel - edit the model there, not here. */
final class EmberquillGeometry {
    /** Every bone and the bone it hangs on. */
    static final String[][] BONES = {
            {"body", ""}, {"chest", "body"}, {"neck", "chest"}, {"neck2", "neck"},
            {"head", "neck2"}, {"jaw", "head"}, {"right_horn", "head"}, {"left_horn", "head"},
            {"crest", "head"}, {"right_crest", "head"}, {"right_crest_c0", "right_crest"}, {"left_crest", "head"},
            {"left_crest_c0", "left_crest"}, {"neck_quills", "neck"}, {"right_arm", "chest"}, {"right_arm_hand", "right_arm"},
            {"left_arm", "chest"}, {"left_arm_hand", "left_arm"}, {"hips", "body"}, {"tail1", "hips"},
            {"tail2", "tail1"}, {"tail3", "tail2"}, {"tail4", "tail3"}, {"right_tail_fan", "tail4"},
            {"left_tail_fan", "tail4"}, {"tail_top", "tail1"}, {"tail_top_c0", "tail_top"}, {"back_quills", "body"},
            {"right_back_quills", "body"}, {"left_back_quills", "body"}, {"right_leg", ""}, {"right_leg_shin", "right_leg"},
            {"right_leg_ankle", ""}, {"right_leg_foot", ""}, {"right_leg_sickle", "right_leg_foot"}, {"left_leg", ""},
            {"left_leg_shin", "left_leg"}, {"left_leg_ankle", ""}, {"left_leg_foot", ""}, {"left_leg_sickle", "left_leg_foot"}};
    /** Bones made of see-through cubes, drawn after everything else. */
    static final Set<String> CLEAR = Set.of();

    private EmberquillGeometry() {}

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5F, -5F, -8F, 10F, 11F, 17F),
                PartPose.offsetAndRotation(0F, 1F, 1F, -0.1F, -0F, 0F));
        PartDefinition p_chest = p_body.addOrReplaceChild("chest", CubeListBuilder.create()
                .texOffs(54, 0).addBox(-4.5F, -4F, -6F, 9F, 11F, 8F),
                PartPose.offsetAndRotation(0F, -1.5F, -7F, -0.22F, -0F, 0F));
        PartDefinition p_neck = p_chest.addOrReplaceChild("neck", CubeListBuilder.create()
                .texOffs(202, 0).addBox(-3F, -9F, -3.5F, 6F, 11F, 7F),
                PartPose.offsetAndRotation(0F, -1.5F, -4F, 0.62F, -0F, 0F));
        PartDefinition p_neck2 = p_neck.addOrReplaceChild("neck2", CubeListBuilder.create()
                .texOffs(228, 0).addBox(-2.5F, -9F, -3F, 5F, 10F, 6F),
                PartPose.offsetAndRotation(0F, -8F, 0F, -0.55F, -0F, 0F));
        PartDefinition p_head = p_neck2.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(20, 30).addBox(-3F, -5F, -6F, 6F, 7F, 9F)
                .texOffs(0, 96).addBox(-2F, -4.5F, -14.5F, 4F, 5F, 9F),
                PartPose.offsetAndRotation(0F, -8F, -0.5F, -0.02F, -0F, 0F));
        PartDefinition p_jaw = p_head.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(28, 96).addBox(-2F, -1.1F, -11.5F, 4F, 2F, 9F, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(0F, 1F, -3F, -0F, -0F, 0F));
        PartDefinition p_right_horn = p_head.addOrReplaceChild("right_horn", CubeListBuilder.create()
                .texOffs(142, 30).addBox(0F, 0F, -3.5F, 0F, 13F, 7F),
                PartPose.offsetAndRotation(-3.1F, -4.4F, 1.6F, 2.12F, -0F, 0F));
        PartDefinition p_left_horn = p_head.addOrReplaceChild("left_horn", CubeListBuilder.create()
                .texOffs(142, 30).mirror().addBox(0F, 0F, -3.5F, 0F, 13F, 7F).mirror(false),
                PartPose.offsetAndRotation(3.1F, -4.4F, 1.6F, 2.12F, -0F, 0F));
        PartDefinition p_crest = p_head.addOrReplaceChild("crest", CubeListBuilder.create()
                .texOffs(156, 30).addBox(0F, -17F, -2F, 0F, 17F, 15F),
                PartPose.offsetAndRotation(0F, -4.5F, 1F, -0.25F, -0F, 0F));
        PartDefinition p_right_crest = p_head.addOrReplaceChild("right_crest", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.2F, -3F, 1.5F, -0.55F, -0.28F, -0.5F));
        PartDefinition p_right_crest_c0 = p_right_crest.addOrReplaceChild("right_crest_c0", CubeListBuilder.create()
                .texOffs(186, 30).addBox(-4.704F, -9.482F, -3.671F, 0F, 15F, 13F),
                PartPose.offsetAndRotation(4.136F, -2.874F, 5.715F, -0.652F, -0.381F, 0.096F));
        PartDefinition p_left_crest = p_head.addOrReplaceChild("left_crest", CubeListBuilder.create(),
                PartPose.offsetAndRotation(2.2F, -3F, 1.5F, -0.55F, 0.28F, 0.5F));
        PartDefinition p_left_crest_c0 = p_left_crest.addOrReplaceChild("left_crest_c0", CubeListBuilder.create()
                .texOffs(186, 30).mirror().addBox(4.704F, -9.482F, -3.671F, 0F, 15F, 13F).mirror(false),
                PartPose.offsetAndRotation(-4.136F, -2.874F, 5.715F, -0.652F, 0.381F, -0.096F));
        PartDefinition p_neck_quills = p_neck.addOrReplaceChild("neck_quills", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -3F, 3.2F, -0.35F, -0F, 0F));
        PartDefinition p_right_arm = p_chest.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(172, 62).addBox(-1.5F, -1.5F, -1.5F, 3F, 8F, 3F),
                PartPose.offsetAndRotation(-4.6F, 3F, -2.5F, 0.75F, -0F, 0.1F));
        PartDefinition p_right_arm_hand = p_right_arm.addOrReplaceChild("right_arm_hand", CubeListBuilder.create()
                .texOffs(184, 62).addBox(-2.5F, 0F, 0F, 5F, 11F, 0F, new CubeDeformation(0F, 0F, 0.06F)),
                PartPose.offsetAndRotation(0F, 6F, 0F, -1.35F, -0F, 0F));
        PartDefinition p_left_arm = p_chest.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(172, 62).mirror().addBox(-1.5F, -1.5F, -1.5F, 3F, 8F, 3F).mirror(false),
                PartPose.offsetAndRotation(4.6F, 3F, -2.5F, 0.75F, -0F, -0.1F));
        PartDefinition p_left_arm_hand = p_left_arm.addOrReplaceChild("left_arm_hand", CubeListBuilder.create()
                .texOffs(184, 62).mirror().addBox(-2.5F, 0F, 0F, 5F, 11F, 0F, new CubeDeformation(0F, 0F, 0.06F)).mirror(false),
                PartPose.offsetAndRotation(0F, 6F, 0F, -1.35F, -0F, 0F));
        PartDefinition p_hips = p_body.addOrReplaceChild("hips", CubeListBuilder.create()
                .texOffs(88, 0).addBox(-5.5F, -5F, -3F, 11F, 9F, 9F),
                PartPose.offsetAndRotation(0F, -0.5F, 4F, -0F, -0F, 0F));
        PartDefinition p_tail1 = p_hips.addOrReplaceChild("tail1", CubeListBuilder.create()
                .texOffs(212, 30).addBox(-3.5F, -3.5F, 0F, 7F, 7F, 10F),
                PartPose.offsetAndRotation(0F, -1F, 5.5F, 0.02F, -0F, 0F));
        PartDefinition p_tail2 = p_tail1.addOrReplaceChild("tail2", CubeListBuilder.create()
                .texOffs(0, 62).addBox(-2.5F, -2.5F, 0F, 5F, 5F, 12F),
                PartPose.offsetAndRotation(0F, -0.2F, 9F, -0.03F, -0F, 0F));
        PartDefinition p_tail3 = p_tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                .texOffs(34, 62).addBox(-2F, -2F, 0F, 4F, 4F, 12F),
                PartPose.offsetAndRotation(0F, -0.2F, 11F, -0.05F, -0F, 0F));
        PartDefinition p_tail4 = p_tail3.addOrReplaceChild("tail4", CubeListBuilder.create()
                .texOffs(66, 62).addBox(-1.5F, -1.5F, 0F, 3F, 3F, 13F),
                PartPose.offsetAndRotation(0F, -0.2F, 11F, -0.06F, -0F, 0F));
        PartDefinition p_right_tail_fan = p_tail4.addOrReplaceChild("right_tail_fan", CubeListBuilder.create()
                .texOffs(124, 62).addBox(-6F, 0F, 0F, 6F, 0F, 18F),
                PartPose.offsetAndRotation(-1F, 0F, 0F, -0F, -0F, -0.35F));
        PartDefinition p_left_tail_fan = p_tail4.addOrReplaceChild("left_tail_fan", CubeListBuilder.create()
                .texOffs(124, 62).mirror().addBox(0F, 0F, 0F, 6F, 0F, 18F).mirror(false),
                PartPose.offsetAndRotation(1F, 0F, 0F, -0F, -0F, 0.35F));
        PartDefinition p_tail_top = p_tail1.addOrReplaceChild("tail_top", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -3F, 0F, -0F, -0F, 0F));
        PartDefinition p_tail_top_c0 = p_tail_top.addOrReplaceChild("tail_top_c0", CubeListBuilder.create()
                .texOffs(98, 62).addBox(0F, -6F, -2F, 0F, 6F, 13F),
                PartPose.offsetAndRotation(-0F, 0F, 5.5F, -0.087F, -0F, 0F));
        PartDefinition p_back_quills = p_body.addOrReplaceChild("back_quills", CubeListBuilder.create()
                .texOffs(128, 0).addBox(0F, -10F, -7F, 0F, 10F, 20F),
                PartPose.offsetAndRotation(0F, -4.6F, 0F, -0F, -0F, 0F));
        PartDefinition p_right_back_quills = p_body.addOrReplaceChild("right_back_quills", CubeListBuilder.create()
                .texOffs(168, 0).addBox(0F, -7F, -5F, 0F, 7F, 17F),
                PartPose.offsetAndRotation(-2.6F, -4.6F, 0F, -0F, -0F, -0.42F));
        PartDefinition p_left_back_quills = p_body.addOrReplaceChild("left_back_quills", CubeListBuilder.create()
                .texOffs(168, 0).mirror().addBox(0F, -7F, -5F, 0F, 7F, 17F).mirror(false),
                PartPose.offsetAndRotation(2.6F, -4.6F, 0F, -0F, -0F, 0.42F));
        PartDefinition p_right_leg = root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(194, 62).addBox(-3F, -4F, -4F, 6F, 11F, 8F)
                .texOffs(222, 62).addBox(-2.5F, 6F, -2.5F, 5F, 5F, 5F),
                PartPose.offsetAndRotation(-4.4F, 4F, 5F, -0.821F, -0F, 0F));
        PartDefinition p_right_leg_shin = p_right_leg.addOrReplaceChild("right_leg_shin", CubeListBuilder.create()
                .texOffs(242, 62).addBox(-1.5F, -2F, -2F, 3F, 13F, 4F),
                PartPose.offsetAndRotation(0F, 10F, 0F, 1.689F, -0F, 0F));
        PartDefinition p_right_leg_ankle = root.addOrReplaceChild("right_leg_ankle", CubeListBuilder.create()
                .texOffs(0, 81).addBox(-1.6F, -1.2F, -1.5F, 3F, 8F, 3F),
                PartPose.offsetAndRotation(-4.4F, 17.6F, 5.7F, -0.535F, -0F, 0F));
        PartDefinition p_right_leg_foot = root.addOrReplaceChild("right_leg_foot", CubeListBuilder.create()
                .texOffs(12, 81).addBox(-4F, 0F, -9F, 8F, 0F, 10F, new CubeDeformation(0F, 0.06F, 0F)),
                PartPose.offsetAndRotation(-4.4F, 22.7F, 2.5F, 0.15F, -0F, 0F));
        PartDefinition p_right_leg_sickle = p_right_leg_foot.addOrReplaceChild("right_leg_sickle", CubeListBuilder.create()
                .texOffs(48, 81).addBox(0F, 0F, -2.5F, 0F, 6F, 5F),
                PartPose.offsetAndRotation(1.7F, 0.4F, -1.4F, 2.992F, -0F, 0F));
        PartDefinition p_left_leg = root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(194, 62).mirror().addBox(-3F, -4F, -4F, 6F, 11F, 8F).mirror(false)
                .texOffs(222, 62).mirror().addBox(-2.5F, 6F, -2.5F, 5F, 5F, 5F).mirror(false),
                PartPose.offsetAndRotation(4.4F, 4F, 5F, -0.821F, -0F, 0F));
        PartDefinition p_left_leg_shin = p_left_leg.addOrReplaceChild("left_leg_shin", CubeListBuilder.create()
                .texOffs(242, 62).mirror().addBox(-1.5F, -2F, -2F, 3F, 13F, 4F).mirror(false),
                PartPose.offsetAndRotation(0F, 10F, 0F, 1.689F, -0F, 0F));
        PartDefinition p_left_leg_ankle = root.addOrReplaceChild("left_leg_ankle", CubeListBuilder.create()
                .texOffs(0, 81).mirror().addBox(-1.4F, -1.2F, -1.5F, 3F, 8F, 3F).mirror(false),
                PartPose.offsetAndRotation(4.4F, 17.6F, 5.7F, -0.535F, -0F, 0F));
        PartDefinition p_left_leg_foot = root.addOrReplaceChild("left_leg_foot", CubeListBuilder.create()
                .texOffs(12, 81).mirror().addBox(-4F, 0F, -9F, 8F, 0F, 10F, new CubeDeformation(0F, 0.06F, 0F)).mirror(false),
                PartPose.offsetAndRotation(4.4F, 22.7F, 2.5F, 0.15F, -0F, 0F));
        PartDefinition p_left_leg_sickle = p_left_leg_foot.addOrReplaceChild("left_leg_sickle", CubeListBuilder.create()
                .texOffs(48, 81).mirror().addBox(0F, 0F, -2.5F, 0F, 6F, 5F).mirror(false),
                PartPose.offsetAndRotation(-1.7F, 0.4F, -1.4F, 2.992F, -0F, 0F));
        return LayerDefinition.create(mesh, 256, 192);
    }
}
