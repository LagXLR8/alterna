package com.huwng.alterna.client.wyrm;

// Geometry and textures generated from the Alterna model spec (wyrm_spec.py); animation is hand-written.
import com.huwng.alterna.entity.wyrm.WyrmBody;
import com.huwng.alterna.entity.wyrm.WyrmLegs;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Vector3f;

import java.util.EnumSet;

/**
 * Vinewyrm: a bark-coloured body in loose pieces that {@link VinewyrmPose} strings along the vine, folding
 * leaf-shaped fins, a throat that blows up with smoke, and a long hooked beak.
 */
public class VinewyrmModel extends EntityModel<VinewyrmRenderState> {
    private static final int FINS = 8;

    private final ModelPart[] pieces = new ModelPart[VinewyrmPose.PIECES];
    private final ModelPart[] rightFins = new ModelPart[FINS], leftFins = new ModelPart[FINS];
    private final ModelPart sac, jaw, rightFrill, leftFrill, tailLeaf, tailLeafFlat;
    private final Matrix3f turn = new Matrix3f();
    private final Vector3f angles = new Vector3f();

    public VinewyrmModel(ModelPart root) {
        super(root);
        String[] body = {"chest", "waist", "hips", "tail0", "tail1", "tail2", "tail3", "tail4", "tail5", "tail6", "tail7"};
        for (int i = 0; i < WyrmBody.JOINTS; i++) this.pieces[i] = root.getChild(body[i]);
        this.pieces[VinewyrmPose.NECK] = root.getChild("neck0");
        this.pieces[VinewyrmPose.NECK + 1] = root.getChild("neck1");
        this.pieces[VinewyrmPose.SAC] = this.sac = root.getChild("sac");
        ModelPart head = root.getChild("head");
        this.pieces[VinewyrmPose.HEAD] = head;
        for (int i = 0; i < WyrmLegs.LEGS; i++) {
            this.pieces[VinewyrmPose.UPPER + i] = root.getChild("upper" + i);
            this.pieces[VinewyrmPose.LOWER + i] = root.getChild("lower" + i);
            this.pieces[VinewyrmPose.FOOT + i] = root.getChild("foot" + i);
        }
        this.jaw = head.getChild("jaw");
        this.rightFrill = head.getChild("frill_r");
        this.leftFrill = head.getChild("frill_l");
        this.tailLeaf = this.pieces[WyrmBody.JOINTS - 1].getChild("tail_leaf_up");
        this.tailLeafFlat = this.pieces[WyrmBody.JOINTS - 1].getChild("tail_leaf_flat");
        String[] bearers = {"neck1", "chest", "chest", "waist", "hips", "tail0", "tail1", "tail2"};
        for (int i = 0; i < FINS; i++) {
            ModelPart bearer = root.getChild(bearers[i]);
            this.rightFins[i] = bearer.getChild("fin" + i + "_r");
            this.leftFins[i] = bearer.getChild("fin" + i + "_l");
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_chest = root.addOrReplaceChild("chest", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-6.5F, -5.5F, -8F, 13F, 11F, 16F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_waist = root.addOrReplaceChild("waist", CubeListBuilder.create()
                .texOffs(58, 0).addBox(-5.5F, -5F, -8F, 11F, 10F, 16F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_hips = root.addOrReplaceChild("hips", CubeListBuilder.create()
                .texOffs(112, 0).addBox(-5F, -4.5F, -7F, 10F, 9F, 14F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_tail0 = root.addOrReplaceChild("tail0", CubeListBuilder.create()
                .texOffs(160, 0).addBox(-4.5F, -4.5F, -7F, 9F, 9F, 14F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_tail1 = root.addOrReplaceChild("tail1", CubeListBuilder.create()
                .texOffs(206, 22).addBox(-4F, -4F, -7F, 8F, 8F, 14F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_tail2 = root.addOrReplaceChild("tail2", CubeListBuilder.create()
                .texOffs(112, 23).addBox(-3.5F, -3.5F, -7F, 7F, 7F, 13F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("tail3", CubeListBuilder.create()
                .texOffs(58, 26).addBox(-3F, -3F, -7F, 6F, 6F, 13F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("tail4", CubeListBuilder.create()
                .texOffs(208, 44).addBox(-2.5F, -2.5F, -6F, 5F, 5F, 12F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("tail5", CubeListBuilder.create()
                .texOffs(0, 46).addBox(-2F, -2F, -6F, 4F, 4F, 12F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("tail6", CubeListBuilder.create()
                .texOffs(72, 61).addBox(-1.5F, -1.5F, -6F, 3F, 3F, 11F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_tail7 = root.addOrReplaceChild("tail7", CubeListBuilder.create()
                .texOffs(100, 61).addBox(-1F, -1F, -6F, 2F, 2F, 11F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_tail7.addOrReplaceChild("tail_leaf_up", CubeListBuilder.create()
                .texOffs(217, 50).addBox(0F, -3.5F, 0F, 0F, 7F, 11F, EnumSet.of(Direction.EAST)),
                PartPose.offsetAndRotation(0F, 0F, 4F, 0F, 0F, 0F));
        p_tail7.addOrReplaceChild("tail_leaf_flat", CubeListBuilder.create()
                .texOffs(61, 45).addBox(-3.5F, 0F, 0F, 7F, 0F, 11F, EnumSet.of(Direction.DOWN)),
                PartPose.offsetAndRotation(0F, 0F, 4F, 0F, 0F, 0F));
        root.addOrReplaceChild("neck0", CubeListBuilder.create()
                .texOffs(152, 23).addBox(-4.5F, -4.5F, -6F, 9F, 9F, 11F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_neck1 = root.addOrReplaceChild("neck1", CubeListBuilder.create()
                .texOffs(0, 27).addBox(-4F, -4F, -6F, 8F, 8F, 11F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("sac", CubeListBuilder.create()
                .texOffs(96, 43).addBox(-4F, -1F, -6F, 8F, 7F, 11F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(134, 43).addBox(-4.5F, -5F, -9F, 9F, 7F, 10F)
                .texOffs(166, 61).addBox(-5F, -6F, -8F, 3F, 2F, 7F)
                .texOffs(186, 61).addBox(2F, -6F, -8F, 3F, 2F, 7F)
                .texOffs(172, 44).addBox(-2.5F, -3.5F, -22F, 5F, 4F, 13F)
                .texOffs(242, 56).addBox(-1.5F, -3F, -24F, 3F, 6F, 2F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(206, 0).addBox(-2.5F, -1F, -20F, 5F, 2F, 20F)
                .texOffs(192, 39).addBox(-1.5F, -3F, -20F, 3F, 2F, 2F),
                PartPose.offsetAndRotation(0F, 1.5F, -1F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("frill_r", CubeListBuilder.create()
                .texOffs(230, 32).addBox(0F, -6F, 0F, 0F, 12F, 12F, EnumSet.of(Direction.EAST)),
                PartPose.offsetAndRotation(-4.5F, -2F, -1F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("frill_l", CubeListBuilder.create()
                .texOffs(230, 32).addBox(0F, -6F, 0F, 0F, 12F, 12F, EnumSet.of(Direction.EAST)),
                PartPose.offsetAndRotation(4.5F, -2F, -1F, 0F, 0F, 0F));
        p_neck1.addOrReplaceChild("fin0_r", CubeListBuilder.create()
                .texOffs(81, 38).addBox(0F, -9F, -3.5F, 0F, 9F, 7F, EnumSet.of(Direction.EAST)),
                PartPose.offsetAndRotation(-0.6F, -3.6F, 0F, 0F, 0F, 0F));
        p_neck1.addOrReplaceChild("fin0_l", CubeListBuilder.create()
                .texOffs(81, 38).addBox(0F, -9F, -3.5F, 0F, 9F, 7F, EnumSet.of(Direction.EAST)),
                PartPose.offsetAndRotation(0.6F, -3.6F, 0F, 0F, 0F, 0F));
        p_chest.addOrReplaceChild("fin1_r", CubeListBuilder.create()
                .texOffs(28, 17).addBox(0F, -14F, -5F, 0F, 14F, 10F, EnumSet.of(Direction.EAST)),
                PartPose.offsetAndRotation(-0.6F, -5F, -4F, 0F, 0F, 0F));
        p_chest.addOrReplaceChild("fin1_l", CubeListBuilder.create()
                .texOffs(28, 17).addBox(0F, -14F, -5F, 0F, 14F, 10F, EnumSet.of(Direction.EAST)),
                PartPose.offsetAndRotation(0.6F, -5F, -4F, 0F, 0F, 0F));
        p_chest.addOrReplaceChild("fin2_r", CubeListBuilder.create()
                .texOffs(181, 12).addBox(-0.12F, -16F, -5.5F, 0F, 16F, 11F, EnumSet.of(Direction.EAST)),
                PartPose.offsetAndRotation(-0.6F, -5F, 4F, 0F, 0F, 0F));
        p_chest.addOrReplaceChild("fin2_l", CubeListBuilder.create()
                .texOffs(181, 12).addBox(0.12F, -16F, -5.5F, 0F, 16F, 11F, EnumSet.of(Direction.EAST)),
                PartPose.offsetAndRotation(0.6F, -5F, 4F, 0F, 0F, 0F));
        p_waist.addOrReplaceChild("fin3_r", CubeListBuilder.create()
                .texOffs(85, 15).addBox(0F, -15F, -5.5F, 0F, 15F, 11F, EnumSet.of(Direction.EAST)),
                PartPose.offsetAndRotation(-0.6F, -4.6F, 1F, 0F, 0F, 0F));
        p_waist.addOrReplaceChild("fin3_l", CubeListBuilder.create()
                .texOffs(85, 15).addBox(0F, -15F, -5.5F, 0F, 15F, 11F, EnumSet.of(Direction.EAST)),
                PartPose.offsetAndRotation(0.6F, -4.6F, 1F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("fin4_r", CubeListBuilder.create()
                .texOffs(38, 17).addBox(0F, -12F, -5F, 0F, 12F, 10F, EnumSet.of(Direction.EAST)),
                PartPose.offsetAndRotation(-0.6F, -4.1F, 1F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("fin4_l", CubeListBuilder.create()
                .texOffs(38, 17).addBox(0F, -12F, -5F, 0F, 12F, 10F, EnumSet.of(Direction.EAST)),
                PartPose.offsetAndRotation(0.6F, -4.1F, 1F, 0F, 0F, 0F));
        p_tail0.addOrReplaceChild("fin5_r", CubeListBuilder.create()
                .texOffs(70, 36).addBox(0F, -10F, -4.5F, 0F, 10F, 9F, EnumSet.of(Direction.EAST)),
                PartPose.offsetAndRotation(-0.6F, -4F, 1F, 0F, 0F, 0F));
        p_tail0.addOrReplaceChild("fin5_l", CubeListBuilder.create()
                .texOffs(70, 36).addBox(0F, -10F, -4.5F, 0F, 10F, 9F, EnumSet.of(Direction.EAST)),
                PartPose.offsetAndRotation(0.6F, -4F, 1F, 0F, 0F, 0F));
        p_tail1.addOrReplaceChild("fin6_r", CubeListBuilder.create()
                .texOffs(118, 53).addBox(0F, -8F, -4F, 0F, 8F, 8F, EnumSet.of(Direction.EAST)),
                PartPose.offsetAndRotation(-0.6F, -3.5F, 1F, 0F, 0F, 0F));
        p_tail1.addOrReplaceChild("fin6_l", CubeListBuilder.create()
                .texOffs(118, 53).addBox(0F, -8F, -4F, 0F, 8F, 8F, EnumSet.of(Direction.EAST)),
                PartPose.offsetAndRotation(0.6F, -3.5F, 1F, 0F, 0F, 0F));
        p_tail2.addOrReplaceChild("fin7_r", CubeListBuilder.create()
                .texOffs(41, 32).addBox(0F, -6F, -3.5F, 0F, 6F, 7F, EnumSet.of(Direction.EAST)),
                PartPose.offsetAndRotation(-0.6F, -3F, 1F, 0F, 0F, 0F));
        p_tail2.addOrReplaceChild("fin7_l", CubeListBuilder.create()
                .texOffs(41, 32).addBox(0F, -6F, -3.5F, 0F, 6F, 7F, EnumSet.of(Direction.EAST)),
                PartPose.offsetAndRotation(0.6F, -3F, 1F, 0F, 0F, 0F));
        root.addOrReplaceChild("upper0", CubeListBuilder.create()
                .texOffs(38, 45).addBox(-2.5F, -2.5F, -11F, 5F, 5F, 12F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("lower0", CubeListBuilder.create()
                .texOffs(134, 60).addBox(-2F, -2F, -11F, 4F, 4F, 12F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("foot0", CubeListBuilder.create()
                .texOffs(206, 61).addBox(-2.5F, -1F, -5F, 5F, 2F, 6F)
                .texOffs(38, 41).addBox(-2.5F, 0F, -8F, 1F, 1F, 3F)
                .texOffs(88, 54).addBox(-0.5F, 0F, -8F, 1F, 1F, 3F)
                .texOffs(79, 55).addBox(1.5F, 0F, -8F, 1F, 1F, 3F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("upper1", CubeListBuilder.create()
                .texOffs(38, 45).addBox(-2.5F, -2.5F, -11F, 5F, 5F, 12F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("lower1", CubeListBuilder.create()
                .texOffs(134, 60).addBox(-2F, -2F, -11F, 4F, 4F, 12F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("foot1", CubeListBuilder.create()
                .texOffs(206, 61).addBox(-2.5F, -1F, -5F, 5F, 2F, 6F)
                .texOffs(38, 41).addBox(-2.5F, 0F, -8F, 1F, 1F, 3F)
                .texOffs(88, 54).addBox(-0.5F, 0F, -8F, 1F, 1F, 3F)
                .texOffs(79, 55).addBox(1.5F, 0F, -8F, 1F, 1F, 3F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("upper2", CubeListBuilder.create()
                .texOffs(38, 45).addBox(-2.5F, -2.5F, -11F, 5F, 5F, 12F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("lower2", CubeListBuilder.create()
                .texOffs(134, 60).addBox(-2F, -2F, -11F, 4F, 4F, 12F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("foot2", CubeListBuilder.create()
                .texOffs(206, 61).addBox(-2.5F, -1F, -5F, 5F, 2F, 6F)
                .texOffs(38, 41).addBox(-2.5F, 0F, -8F, 1F, 1F, 3F)
                .texOffs(88, 54).addBox(-0.5F, 0F, -8F, 1F, 1F, 3F)
                .texOffs(79, 55).addBox(1.5F, 0F, -8F, 1F, 1F, 3F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("upper3", CubeListBuilder.create()
                .texOffs(38, 45).addBox(-2.5F, -2.5F, -11F, 5F, 5F, 12F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("lower3", CubeListBuilder.create()
                .texOffs(134, 60).addBox(-2F, -2F, -11F, 4F, 4F, 12F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("foot3", CubeListBuilder.create()
                .texOffs(206, 61).addBox(-2.5F, -1F, -5F, 5F, 2F, 6F)
                .texOffs(38, 41).addBox(-2.5F, 0F, -8F, 1F, 1F, 3F)
                .texOffs(88, 54).addBox(-0.5F, 0F, -8F, 1F, 1F, 3F)
                .texOffs(79, 55).addBox(1.5F, 0F, -8F, 1F, 1F, 3F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 256, 128);
    }

    /** World directions to the model's own: x and y run the other way, 16 units to a block. */
    private void place(ModelPart part, Vec3 at, Vec3 forward, Vec3 up) {
        part.x = (float) (-at.x * 16.0);
        part.y = (float) ((1.501 - at.y) * 16.0);
        part.z = (float) (at.z * 16.0);
        Vec3 left = up.cross(forward);
        this.turn.set((float) -left.x, (float) -left.y, (float) left.z, (float) up.x, (float) up.y, (float) -up.z,
                (float) forward.x, (float) forward.y, (float) -forward.z);
        this.turn.getEulerAnglesZYX(this.angles);
        part.xRot = this.angles.x;
        part.yRot = this.angles.y;
        part.zRot = this.angles.z;
    }

    @Override
    public void setupAnim(VinewyrmRenderState state) {
        super.setupAnim(state);
        VinewyrmPose pose = state.wyrm;
        for (int i = 0; i < this.pieces.length; i++) this.place(this.pieces[i], pose.at[i], pose.forward[i], pose.up[i]);
        float age = state.ageInTicks;

        this.jaw.xRot = state.jaw * 0.75F;

        float full = state.sac;
        this.sac.xScale = 0.8F + 0.55F * full;
        this.sac.yScale = 0.35F + 1.15F * full;
        this.sac.zScale = 0.85F + 0.25F * full;

        float spread = state.fins;
        for (int i = 0; i < FINS; i++) {
            // opens from the neck backwards, like a fan
            float open = Mth.clamp(spread * 1.5F - i * 0.07F, 0.0F, 1.0F);
            open = open * open * (3.0F - 2.0F * open);
            float shiver = Mth.sin(age * 0.45F - i * 0.7F) * 0.05F * open + Mth.sin(age * 0.07F - i * 0.5F) * 0.03F;
            float lean = Mth.lerp(open, -1.38F, -0.32F) + shiver;
            float tilt = Mth.lerp(open, 0.95F, 0.3F);
            this.rightFins[i].xRot = this.leftFins[i].xRot = lean;
            this.rightFins[i].zRot = -tilt;
            this.leftFins[i].zRot = tilt;
        }
        float frill = Mth.lerp(spread, 0.1F, 1.05F) + Mth.sin(age * 0.5F) * 0.04F * spread;
        this.rightFrill.yRot = -frill;
        this.leftFrill.yRot = frill;
        this.tailLeaf.yRot = this.tailLeafFlat.yRot = Mth.sin(age * 0.09F) * 0.25F;
    }
}
