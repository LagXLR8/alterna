package com.huwng.alterna.client.fauna;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** The legs are bent so that every foot reaches the spot it stands on, whatever the body does above them. */
public class SilkbackModel extends FaunaModel<SilkSpiderRenderState> {
    private static final float THIGH = 14.5F, SHIN = 19.5F;
    /** Where the feet hang when they stand on nothing, seen from the body: out, down, back. */
    private static final float[][] REST = {{18, 12, -22}, {25, 12, -8}, {25, 12, 8}, {19, 12, 22}};

    private final ModelPart body, head, waist, abdomen, spinner;
    private final ModelPart[] jaws, fangs, palps, palpTips, hips = new ModelPart[8], thighs = new ModelPart[8], shins = new ModelPart[8], wisps;

    SilkbackModel(ModelPart root, boolean clearOnly) {
        super(root, SilkbackGeometry.BONES, SilkbackGeometry.CLEAR, clearOnly);
        this.body = this.bone("body");
        this.head = this.bone("head");
        this.waist = this.bone("waist");
        this.abdomen = this.bone("abdomen");
        this.spinner = this.bone("spinner");
        this.jaws = this.bones("right_jaw", "left_jaw");
        this.fangs = this.bones("right_fang", "left_fang");
        this.palps = this.bones("right_palp", "left_palp");
        this.palpTips = this.bones("right_palp_tip", "left_palp_tip");
        this.wisps = this.bones("wisp_r", "wisp_l", "wisp_b");
        for (int i = 0; i < 8; i++) {
            String n = i / 2 + (i % 2 == 0 ? "_r" : "_l");
            this.hips[i] = this.bone("hip" + n);
            this.thighs[i] = this.bone("leg" + n);
            this.shins[i] = this.bone("shin" + n);
        }
    }

    public static LayerDefinition createBodyLayer() {
        return SilkbackGeometry.create();
    }

    @Override
    public void setupAnim(SilkSpiderRenderState s) {
        super.setupAnim(s);
        float age = s.ageInTicks, walk = Math.min(1.0F, s.walkAnimationSpeed * 1.5F), breath = Mth.sin(age * 0.07F), free = 1.0F - s.climb;
        this.body.y += breath * 0.25F + Mth.cos(s.walkAnimationPos * 1.3F) * 0.5F * walk + (s.crouch * 5.0F - s.spit * 3.0F - s.leap * 2.0F) * free;
        this.body.z += s.crouch * 4.0F - s.climb * 5.0F;
        this.body.xRot += -s.pitch * free + s.crouch * 0.16F - s.spit * 0.42F - s.leap * 0.25F - s.climb * 1.45F - s.lay * 0.18F;
        this.body.zRot += s.roll * free + Mth.sin(s.walkAnimationPos * 0.65F) * 0.03F * walk;
        this.head.xRot += s.xRot * Mth.DEG_TO_RAD * 0.45F + s.spit * 0.12F - s.bite * 0.3F;
        this.head.yRot += Mth.clamp(s.yRot, -50.0F, 50.0F) * Mth.DEG_TO_RAD * 0.7F;
        this.waist.xRot += breath * 0.02F - s.spit * 0.35F + s.lay * -0.55F + s.leap * 0.2F + s.climb * 0.18F;
        this.waist.yRot -= Mth.sin(s.walkAnimationPos * 0.65F) * 0.07F * walk;
        this.abdomen.xRot += s.lay * -0.25F + s.dying * 0.2F;
        this.abdomen.xScale = this.abdomen.yScale = 1.0F + breath * 0.012F + s.lay * Mth.sin(age * 0.5F) * 0.02F;
        this.spinner.xRot += s.lay * (-0.4F + Mth.sin(age * 0.8F) * 0.25F);
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? 1.0F : -1.0F, nibble = Mth.sin(age * 0.23F + i * 1.7F);
            this.jaws[i].zRot += side * (nibble * 0.04F + s.bite * 0.3F + s.spit * 0.28F + s.crouch * 0.15F);
            this.jaws[i].xRot -= s.bite * 0.7F + s.leap * 0.5F + s.spit * 0.4F;
            this.fangs[i].xRot += s.bite * 0.8F + s.spit * 0.3F;
            this.palps[i].xRot += Mth.sin(age * 0.19F + i * 2.6F) * 0.13F - s.spit * 0.5F;
            this.palpTips[i].xRot += Mth.sin(age * 0.27F + i * 2.1F) * 0.16F;
        }
        for (int i = 0; i < 3; i++) this.wisps[i].xRot += Mth.sin(age * 0.06F + i * 1.9F) * 0.12F + walk * 0.25F;

        Quaternionf back = new Quaternionf().rotationZYX(this.body.zRot, this.body.yRot, this.body.xRot).conjugate();
        Vector3f to = new Vector3f();
        for (int i = 0; i < 8; i++) {
            float side = i % 2 == 0 ? -1.0F : 1.0F;
            float[] rest = REST[i / 2];
            float at = s.walkAnimationPos * 1.6F + (i / 2 + i) % 2 * Mth.PI;
            float hx = side * rest[0], hy = rest[1] - Math.max(0.0F, Mth.cos(at)) * 5.0F * walk, hz = rest[2] + Mth.sin(at) * 6.0F * walk;
            if (s.leap > 0.0F) {
                hz = Mth.lerp(s.leap, hz, i < 4 ? rest[2] - 8.0F : rest[2] + 9.0F);
                hy = Mth.lerp(s.leap, hy, i < 4 ? 0.0F : 9.0F);
            }
            float hang = s.planted ? Math.max(s.climb, s.leap) : 1.0F;
            if (hang < 1.0F) {
                to.set(s.feet[i * 3] - this.body.x, s.feet[i * 3 + 1] - this.body.y, s.feet[i * 3 + 2] - this.body.z).rotate(back);
                hx = Mth.lerp(hang, to.x, hx);
                hy = Mth.lerp(hang, to.y, hy);
                hz = Mth.lerp(hang, to.z, hz);
            }
            // rears up on the back legs, feeling ahead with the front ones
            float up = i < 2 ? s.spit : i < 4 ? s.spit * 0.55F : 0.0F;
            if (up > 0.0F) {
                hx = Mth.lerp(up, hx, side * (13.0F + i));
                hy = Mth.lerp(up, hy, -13.0F + Mth.sin(age * 0.5F + i) * 2.0F);
                hz = Mth.lerp(up, hz, -21.0F);
            }
            if (s.dying > 0.0F) {
                hx = Mth.lerp(s.dying, hx, side * 5.0F);
                hy = Mth.lerp(s.dying, hy, 15.0F);
                hz = Mth.lerp(s.dying, hz, rest[2] * 0.25F);
            }
            this.reach(i, hx - this.hips[i].x, hy - this.hips[i].y, hz - this.hips[i].z);
        }
    }

    /** Two bones and a target: the knee always points up and out. */
    private void reach(int i, float x, float y, float z) {
        float flat = Mth.sqrt(x * x + z * z), dist = Mth.clamp(Mth.sqrt(flat * flat + y * y), 7.0F, THIGH + SHIN - 0.3F);
        this.hips[i].yRot = (float) Mth.atan2(-z, x);
        this.hips[i].xRot = this.hips[i].zRot = 0.0F;
        float down = (float) Mth.atan2(y, flat);
        float hip = (float) Math.acos(Mth.clamp((THIGH * THIGH + dist * dist - SHIN * SHIN) / (2.0F * THIGH * dist), -1.0F, 1.0F));
        float knee = (float) Math.acos(Mth.clamp((THIGH * THIGH + SHIN * SHIN - dist * dist) / (2.0F * THIGH * SHIN), -1.0F, 1.0F));
        this.thighs[i].zRot = down - hip - Mth.HALF_PI;
        this.shins[i].zRot = Mth.PI - knee;
    }
}
