package com.huwng.alterna.client.fauna;

import com.huwng.alterna.entity.crab.CrabEntity;
import java.util.Set;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * All the crabs of the rift. The legs reach for the places where the feet stand; everything is measured off the bones
 * themselves, so the models may be reshaped freely as long as the bones keep their names. A leg is legN_r / legN_l
 * (turns sideways), its _a and _b (thigh and shin, bend up and down) and _tip (where it touches the ground).
 */
abstract class CrabModel extends FaunaModel<CrabRenderState> {
    final ModelPart body;
    private final ModelPart[] hips, thighs, shins, tips;
    /** How far each leg is drawn in, 0 .. 1. */
    private final float[] drawn;
    private final Vector3f v = new Vector3f();
    private final Quaternionf q = new Quaternionf();

    CrabModel(ModelPart root, String[][] tree, int pairs) {
        super(root, tree, Set.of(), false);
        this.body = this.bone("body");
        int n = pairs * 2;
        this.drawn = new float[n];
        this.hips = new ModelPart[n];
        this.thighs = new ModelPart[n];
        this.shins = new ModelPart[n];
        this.tips = new ModelPart[n];
        for (int i = 0; i < n; i++) {
            String leg = "leg" + i / 2 + (i % 2 == 0 ? "_r" : "_l");
            this.hips[i] = this.bone(leg);
            this.thighs[i] = this.bone(leg + "_a");
            this.shins[i] = this.bone(leg + "_b");
            this.tips[i] = this.bone(leg + "_tip");
        }
    }

    /** Bends down to its food and picks at it, one claw after the other. eat: 0 upright .. 1 bent down. */
    void feed(float eat, float time) {
        this.dip(eat, 2.0F, 0.12F);
        this.pick("right", eat, Mth.sin(time * 0.62F), 1.0F);
        this.pick("left", eat, -Mth.sin(time * 0.62F), -1.0F);
        this.bone("head").xRot += eat * (0.12F + 0.05F * Mth.sin(time * 1.4F));
    }

    final void dip(float eat, float down, float tilt) {
        this.body.y += eat * down;
        this.body.xRot += eat * tilt;
    }

    final void pick(String side, float eat, float swing, float out) {
        this.bone(side + "_arm").xRot += eat * (0.12F + 0.26F * swing);
        this.bone(side + "_claw").xRot -= eat * 0.22F * swing;
        this.bone(side + "_claw").yRot += eat * out * Math.max(0.0F, -swing) * 0.35F;
        this.bone(side + "_finger").xRot += eat * Math.max(0.0F, swing) * -0.25F;
    }

    /** Everything but the legs. */
    abstract void pose(CrabRenderState s, float age);

    @Override
    public void setupAnim(CrabRenderState s) {
        super.setupAnim(s);
        float age = s.ageInTicks;
        this.body.y += Mth.sin(age * 0.07F) * 0.35F - s.flinch * 1.2F;
        int n = Math.min(this.hips.length, s.feet.length / 3);
        if (n > 0) this.lean(s.feet, n);
        java.util.Arrays.fill(this.drawn, 0.0F);
        this.pose(s, age);
        float eat = when(s, CrabEntity.EAT, 0.0F, 9.0F, 37.0F, 46.0F);
        if (eat > 0.0F) this.feed(eat, s.actTime);
        for (int i = 0; i < n; i++) this.leg(i, s.feet[i * 3], s.feet[i * 3 + 1], s.feet[i * 3 + 2]);
    }

    /** The body rides on its feet: up and down with them, and tilted like the ground they stand on. */
    private void lean(float[] feet, int n) {
        float all = 0.0F, xz = 0.0F, zz = 0.01F, xy = 0.0F, xx = 0.01F;
        for (int i = 0; i < n; i++) all += feet[i * 3 + 1] / n;
        for (int i = 0; i < n; i++) {
            float x = feet[i * 3], y = feet[i * 3 + 1] - all, z = feet[i * 3 + 2];
            xz += y * z;
            zz += z * z;
            xy += y * x;
            xx += x * x;
        }
        this.body.y += Mth.clamp((all - 24.0F) * 0.6F, -14.0F, 14.0F);
        this.body.xRot -= Mth.clamp(xz / zz * 0.6F, -0.35F, 0.35F);
        this.body.zRot += Mth.clamp(xy / xx * 0.6F, -0.35F, 0.35F);
    }

    private void leg(int i, float x, float y, float z) {
        ModelPart hip = this.hips[i], thigh = this.thighs[i], shin = this.shins[i];
        float in = this.drawn[i], small = 1.0F - 0.8F * in;
        if (in > 0.0F) {
            // the foot slides in under the body, and the leg gets short enough to go into the shell after it
            x = Mth.lerp(in, x, this.body.x + (x - this.body.x) * 0.12F);
            z = Mth.lerp(in, z, this.body.z + (z - this.body.z) * 0.12F);
            y = Mth.lerp(in * in, y, this.body.y + 4.0F);
            hip.x *= 1.0F - 0.8F * in;
            hip.z *= 1.0F - 0.6F * in;
            scale(hip, small);
        }
        hip.visible = in < 0.97F;
        this.q.rotationZYX(this.body.zRot, this.body.yRot, this.body.xRot).conjugate();
        this.v.set(x - this.body.x, y - this.body.y, z - this.body.z).rotate(this.q).sub(hip.x, hip.y, hip.z).div(small);
        float side = i % 2 == 0 ? -1.0F : 1.0F, out = Math.max(0.5F, Mth.sqrt(this.v.x * this.v.x + this.v.z * this.v.z)), down = this.v.y;
        hip.xRot = hip.zRot = 0.0F;
        hip.yRot = (float) (side < 0.0F ? Math.atan2(this.v.z, -this.v.x) : Math.atan2(-this.v.z, this.v.x));
        PartPose knee = shin.getInitialPose(), toe = this.tips[i].getInitialPose();
        float a = (float) Math.hypot(knee.x(), knee.y()), b = (float) Math.hypot(toe.x(), toe.y());
        if (a < 0.1F || b < 0.1F) return;
        float d = (float) Math.hypot(out, down), far = Mth.clamp(d, Math.abs(a - b) + 0.5F, a + b - 0.05F), base = (float) Math.atan2(down, out);
        out *= far / d;
        down *= far / d;
        float first = base - (float) Math.acos(Mth.clamp((a * a + far * far - b * b) / (2.0F * a * far), -1.0F, 1.0F));
        float second = (float) Math.atan2(down - a * Mth.sin(first), out - a * Mth.cos(first));
        // the bones need not lie quite straight in the model
        float turn = first - (float) Math.atan2(knee.y(), knee.x() * side);
        thigh.xRot = thigh.yRot = shin.xRot = shin.yRot = 0.0F;
        thigh.zRot = side * turn;
        shin.zRot = side * (second - turn - (float) Math.atan2(toe.y(), toe.x() * side));
    }

    /** Draws the legs in one after the other, while h goes from 0 to 1. */
    final void drawLegsIn(float h) {
        for (int i = 0; i < this.drawn.length; i++) this.drawn[i] = smooth((h - 0.30F - (i * 5 % this.drawn.length) * 0.035F) / 0.42F);
    }

    /** Pulls a limb into the shell: to a place inside, small, and out of sight at the end. */
    static void drawIn(ModelPart p, float k, float x, float y, float z) {
        p.x = Mth.lerp(k, p.x, x);
        p.y = Mth.lerp(k, p.y, y);
        p.z = Mth.lerp(k, p.z, z);
        scale(p, 1.0F - 0.75F * k);
        p.visible = k < 0.97F;
    }

    // ------------------------------------------------------------------ helpers
    static float smooth(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    /** 0 until a, 1 from b to c, 0 again after d. */
    static float bump(float t, float a, float b, float c, float d) {
        return smooth((t - a) / (b - a)) * (1.0F - smooth((t - c) / (d - c)));
    }

    static float when(CrabRenderState s, int act, float a, float b, float c, float d) {
        return s.act == act ? bump(s.actTime, a, b, c, d) : 0.0F;
    }

    static void toward(ModelPart p, float k, float x, float y, float z) {
        p.xRot = Mth.lerp(k, p.xRot, x);
        p.yRot = Mth.lerp(k, p.yRot, y);
        p.zRot = Mth.lerp(k, p.zRot, z);
    }

    // ------------------------------------------------------------------ one class for each
    static final class Rimeclaw extends CrabModel {
        private final ModelPart arm = this.bone("arm"), claw = this.bone("claw"), low = this.bone("jaw_low"), top = this.bone("jaw_top"), small = this.bone("small_arm"), pincers = this.bone("small_claw"),
                thumb = this.bone("small_thumb"), head = this.bone("head");
        private final ModelPart[] polyps = this.bones("polyp0", "polyp1", "polyp2", "polyp3", "polyp4", "polyp5", "polyp6", "polyp7", "polyp8", "polyp9", "polyp10", "lure0", "lure1"),
                mandibles = this.bones("right_mandible", "left_mandible"), palps = this.bones("palp0_r", "palp0_l", "palp1_r", "palp1_l");

        Rimeclaw(ModelPart root) {
            super(root, RimeclawGeometry.BONES, 3);
        }

        /** The small claw does the feeding. */
        @Override
        void feed(float eat, float time) {
            this.dip(eat, 9.0F, 0.14F);
            float swing = Mth.sin(time * 0.45F);
            this.small.xRot += eat * (0.18F + 0.30F * swing);
            this.pincers.xRot -= eat * 0.30F * swing;
            this.pincers.yRot += eat * Math.max(0.0F, -swing) * 0.5F;
            for (int i = 0; i < 2; i++) this.mandibles[i].zRot += eat * (i == 0 ? 1.0F : -1.0F) * Mth.sin(time * 0.9F) * 0.22F;
        }

        @Override
        void pose(CrabRenderState s, float age) {
            float h = s.hide, open = 0.10F * (1.0F + Mth.sin(age * 0.05F)) * 0.5F + 0.10F * s.aggro;
            this.body.y += h * 21.0F;
            // the long claw follows whoever is near; its orbs look like the eyes of a head
            this.claw.yRot += Mth.clamp(s.yRot * Mth.DEG_TO_RAD, -0.7F, 0.7F) * 0.45F * (1.0F - h) + s.aggro * 0.35F;
            this.arm.xRot += Mth.sin(age * 0.045F) * 0.03F - h * 0.62F;
            this.arm.yRot += Mth.cos(age * 0.037F) * 0.03F;
            this.claw.xRot += h * 0.10F;
            open += h * 0.14F;

            float back = when(s, CrabEntity.PINCH, 0, 11, 12, 15), hit = when(s, CrabEntity.PINCH, 11, 14, 18, 30);
            this.arm.yRot += back * 0.45F - hit * 0.28F;
            this.arm.xRot -= back * 0.22F + hit * 0.10F;
            this.claw.yRot += back * 0.25F + hit * 0.42F;
            this.body.z += back * 5.0F - hit * 12.0F;
            open += back * 0.65F;
            open *= 1.0F - hit;
            this.low.xRot -= hit * 0.26F;

            float up = when(s, CrabEntity.SLAM, 0, 15, 17, 20), fall = when(s, CrabEntity.SLAM, 17, 20, 26, 42);
            this.arm.xRot += -up * 1.35F + fall * 0.10F;
            this.claw.xRot -= up * 0.35F;
            this.body.xRot += -up * 0.24F + fall * 0.16F;
            this.body.y += -up * 9.0F + fall * 10.0F;
            open += up * 0.25F;

            float wake = when(s, CrabEntity.WAKE, 2, 12, 24, 34);
            this.arm.xRot -= wake * 0.85F;
            this.body.xRot -= wake * 0.16F;
            open += wake * 0.8F;
            this.low.xRot += open;
            this.top.xRot -= open * 0.25F;

            float feed = (1.0F - s.aggro) * Math.max(0.0F, Mth.sin(age * 0.03F));
            this.small.xRot -= feed * 0.35F;
            this.pincers.yRot += feed * 0.4F;
            this.thumb.xRot += Math.abs(Mth.sin(age * 0.16F)) * 0.25F * feed;
            for (int i = 0; i < this.polyps.length; i++) scale(this.polyps[i], 1.0F + 0.10F * Mth.sin(age * 0.06F + i * 1.7F) + s.flinch * 0.15F);
            for (int i = 0; i < 2; i++) this.mandibles[i].zRot += (i == 0 ? 1.0F : -1.0F) * (Mth.sin(age * 0.11F) * 0.10F + wake * 0.35F);
            for (int i = 0; i < 4; i++) this.palps[i].xRot += Mth.sin(age * 0.23F + i * 1.3F) * 0.22F;
            this.head.xRot += Mth.sin(age * 0.05F) * 0.02F;
        }
    }

    static final class Stonelodger extends CrabModel {
        private final ModelPart head = this.bone("head"), shell = this.bone("shell"), rArm = this.bone("right_arm"), lArm = this.bone("left_arm"), rClaw = this.bone("right_claw"), lClaw = this.bone("left_claw"),
                rFinger = this.bone("right_finger"), rThumb = this.bone("right_thumb"), lFinger = this.bone("left_finger");
        private final ModelPart[] feelers = this.bones("right_feeler", "left_feeler");

        Stonelodger(ModelPart root) {
            super(root, StonelodgerGeometry.BONES, 3);
        }

        @Override
        void pose(CrabRenderState s, float age) {
            float wake = when(s, CrabEntity.WAKE, 0, 6, 12, 22);
            this.head.yRot += Mth.clamp(s.yRot * Mth.DEG_TO_RAD, -0.6F, 0.6F) * 0.6F;
            this.head.xRot += s.xRot * Mth.DEG_TO_RAD * 0.4F;
            this.rArm.xRot += Mth.sin(age * 0.05F) * 0.05F;
            this.lArm.xRot += Mth.cos(age * 0.05F) * 0.04F;
            this.rFinger.xRot += Mth.sin(age * 0.09F) * 0.08F - s.aggro * 0.15F;
            float back = when(s, CrabEntity.PINCH, 0, 8, 9, 12), hit = when(s, CrabEntity.PINCH, 8, 11, 14, 24);
            this.rArm.xRot += -back * 0.55F + hit * 0.35F;
            this.rArm.yRot -= hit * 0.65F;
            this.rClaw.xRot += -back * 0.25F + hit * 1.05F;
            this.rFinger.xRot += -back * 0.35F + hit * 0.42F;
            this.rThumb.xRot += back * 0.30F - hit * 0.32F;
            this.body.z += back * 2.5F - hit * 6.0F;
            float shove = when(s, CrabEntity.SHOVE, 3, 7, 10, 18), draw = when(s, CrabEntity.SHOVE, 0, 3, 4, 7);
            this.lArm.yRot += -draw * 0.35F + shove * 0.6F;
            this.lArm.xRot -= shove * 0.25F;
            this.lClaw.yRot -= shove * 0.9F;
            this.lFinger.xRot -= shove * 0.1F;
            this.body.z -= shove * 5.0F;
            this.body.yRot += shove * 0.25F;
            this.body.y -= wake * 5.0F;
            this.rArm.xRot -= wake * 0.5F;
            this.lArm.xRot -= wake * 0.6F;
            for (int i = 0; i < 2; i++) {
                this.feelers[i].yRot += Mth.sin(age * 0.08F + i * 2.0F) * 0.18F;
                this.feelers[i].xRot += Mth.sin(age * 0.11F + i) * 0.12F;
            }
            // it squats, the claws fold before the face, the boulder comes down over it, and one leg after the other goes in
            float squat = smooth(s.hide / 0.62F), cover = smooth((s.hide - 0.12F) / 0.62F), fold = smooth(s.hide / 0.4F), in = smooth((s.hide - 0.34F) / 0.40F);
            this.body.y += squat * 17.0F;
            this.shell.y += cover * 9.0F;
            this.shell.z -= cover * 12.0F;
            this.shell.xRot *= 1.0F - cover;
            this.shell.yRot *= 1.0F - cover;
            this.shell.zRot *= 1.0F - cover;
            toward(this.rArm, fold, -0.35F, -0.25F, 0.0F);
            toward(this.rClaw, fold, 0.75F, -1.05F, 0.0F);
            toward(this.lArm, fold, -0.35F, 0.25F, 0.0F);
            drawIn(this.rArm, in, -2.0F, 1.0F, 2.0F);
            drawIn(this.lArm, in, 2.0F, 1.0F, 2.0F);
            this.head.z += cover * 5.0F;
            for (ModelPart f : this.feelers) drawIn(f, in, f.x, f.y + 2.0F, f.z + 4.0F);
            this.drawLegsIn(s.hide);
        }
    }

    static final class Marbleback extends CrabModel {
        private final ModelPart head = this.bone("head"), rArm = this.bone("right_arm"), lArm = this.bone("left_arm"), rClaw = this.bone("right_claw"), lClaw = this.bone("left_claw"), finger = this.bone("right_finger"),
                thumb = this.bone("right_thumb"), lFinger = this.bone("left_finger"), lThumb = this.bone("left_thumb");
        private final ModelPart[] mandibles = this.bones("right_mandible", "left_mandible"), eyes = this.bones("right_eye", "left_eye"), feelers = this.bones("right_eye_feeler", "left_eye_feeler");

        Marbleback(ModelPart root) {
            super(root, MarblebackGeometry.BONES, 3);
        }

        @Override
        void pose(CrabRenderState s, float age) {
            float back = when(s, CrabEntity.PINCH, 0, 10, 11, 14), hit = when(s, CrabEntity.PINCH, 10, 13, 17, 30), draw = when(s, CrabEntity.SHOVE, 0, 6, 7, 10), shove = when(s, CrabEntity.SHOVE, 6, 9, 13, 24);
            float guard = s.aggro * (1.0F - Math.max(back, hit)) * (1.0F - Math.max(draw, shove)), chew = Mth.sin(age * 0.14F);
            // both claws up before the face, like shields
            this.rArm.xRot -= guard * 0.42F;
            this.rArm.yRot -= guard * 0.10F;
            this.lArm.xRot -= guard * 0.42F;
            this.lArm.yRot += guard * 0.10F;
            this.lClaw.xRot -= guard * 0.45F;
            this.lClaw.yRot += guard * 0.55F;
            this.finger.xRot += chew * 0.03F - back * 0.55F + hit * 0.14F;
            this.thumb.xRot += -chew * 0.03F + back * 0.45F - hit * 0.16F;
            this.rArm.yRot += back * 0.35F - hit * 0.30F;
            this.rClaw.yRot += back * 0.45F + hit * 0.85F;
            this.rArm.xRot -= (back + hit) * 0.25F;
            this.body.z += back * 2.5F - hit * 6.0F + draw * 2.5F - shove * 8.0F;
            this.rArm.yRot += shove * 0.35F - draw * 0.2F;
            this.lArm.yRot -= shove * 0.35F - draw * 0.2F;
            this.rArm.xRot -= shove * 0.4F;
            this.lArm.xRot -= shove * 0.4F;
            this.lClaw.xRot -= shove * 0.5F;
            this.body.xRot += draw * 0.10F - shove * 0.08F;
            this.lFinger.yRot -= Math.max(0.0F, Mth.sin(age * 0.05F)) * 0.12F;
            this.lThumb.yRot += Math.max(0.0F, Mth.sin(age * 0.05F)) * 0.12F;
            for (int i = 0; i < 2; i++) {
                float side = i == 0 ? 1.0F : -1.0F;
                this.mandibles[i].zRot += side * (0.10F + chew * 0.12F);
                this.eyes[i].yRot += Mth.clamp(s.yRot * Mth.DEG_TO_RAD, -0.5F, 0.5F) * 0.7F;
                this.eyes[i].y += s.flinch * 2.0F + Mth.sin(age * 0.06F + i) * 0.15F;
                this.feelers[i].xRot += Mth.sin(age * 0.19F + i * 1.8F) * 0.2F;
            }
            this.head.xRot += chew * 0.01F;
        }
    }

    static final class Stiltcrab extends CrabModel {
        private final ModelPart[] arms = this.bones("right_arm", "left_arm"), fores = this.bones("right_fore", "left_fore"), claws = this.bones("right_claw", "left_claw"), fingers = this.bones("right_finger", "left_finger"),
                thumbs = this.bones("right_thumb", "left_thumb"), feelers = this.bones("right_feeler", "left_feeler");

        Stiltcrab(ModelPart root) {
            super(root, StiltcrabGeometry.BONES, 4);
        }

        /** All the way down, until the long arms reach the ground. */
        @Override
        void feed(float eat, float time) {
            this.dip(eat, 13.0F, 0.10F);
            this.pick("right", eat, Mth.sin(time * 0.5F), 1.0F);
            this.pick("left", eat, -Mth.sin(time * 0.5F), -1.0F);
        }

        @Override
        void pose(CrabRenderState s, float age) {
            this.body.y += Mth.sin(age * 0.045F) * 0.8F;
            this.body.zRot += Mth.sin(age * 0.03F) * 0.02F;
            float nip = when(s, CrabEntity.PINCH, 0, 8, 10, 18);
            for (int i = 0; i < 2; i++) {
                // by turns one hand goes down to the ground and up to the mouth
                float side = i == 0 ? 1.0F : -1.0F, t = Mth.sin(age * 0.055F + i * Mth.PI), pick = Math.max(0.0F, t), eat = Math.max(0.0F, -t);
                this.arms[i].xRot += pick * 0.45F + eat * 0.12F - nip * 0.2F;
                this.arms[i].yRot -= side * (eat * 0.30F + nip * 0.55F);
                this.fores[i].xRot += -pick * 0.35F + eat * 0.25F - nip * 0.9F;
                this.fores[i].yRot -= side * eat * 0.6F;
                this.claws[i].yRot -= side * eat * 0.5F;
                this.claws[i].xRot -= nip * 0.4F;
                float open = 0.12F + 0.14F * Mth.sin(age * 0.2F + i) + when(s, CrabEntity.PINCH, 0, 5, 6, 9) * 0.4F;
                this.fingers[i].xRot -= open * 0.6F;
                this.thumbs[i].xRot += open * 0.6F;
                this.feelers[i].yRot += Mth.sin(age * 0.13F + i * 2.2F) * 0.2F;
            }
        }
    }

    static final class HermitCrab extends CrabModel {
        private final ModelPart head = this.bone("head"), shell = this.bone("shell"), rClaw = this.bone("right_claw"), lClaw = this.bone("left_claw"), rFinger = this.bone("right_finger"), lFinger = this.bone("left_finger");
        private final ModelPart[] eyes = this.bones("right_eye", "left_eye"), feelers = this.bones("right_feeler", "left_feeler");

        HermitCrab(ModelPart root) {
            super(root, HermitCrabGeometry.BONES, 3);
        }

        @Override
        void pose(CrabRenderState s, float age) {
            float walk = Math.min(1.0F, s.walkAnimationSpeed * 2.0F);
            this.shell.zRot += Mth.sin(s.walkAnimationPos * 1.6F) * 0.07F * walk;
            this.rClaw.xRot += Mth.sin(age * 0.07F) * 0.05F;
            this.lClaw.xRot += Mth.sin(age * 0.07F + 2.0F) * 0.05F;
            this.rFinger.xRot -= Math.max(0.0F, Mth.sin(age * 0.13F)) * 0.18F;
            this.lFinger.xRot -= Math.max(0.0F, Mth.sin(age * 0.13F + 2.0F)) * 0.18F;
            for (int i = 0; i < 2; i++) {
                this.eyes[i].zRot += Mth.sin(age * 0.09F + i * 1.7F) * 0.10F;
                this.eyes[i].xRot += Mth.sin(age * 0.06F + i) * 0.08F;
                this.feelers[i].yRot += Mth.sin(age * 0.2F + i * 2.0F) * 0.25F;
            }
            float cover = smooth(s.hide / 0.7F), in = smooth((s.hide - 0.15F) / 0.5F);
            this.body.y += cover;
            this.shell.y += cover * 3.0F;
            this.shell.z -= cover * 4.5F;
            this.shell.xRot *= 1.0F - cover * 0.9F;
            this.shell.zRot *= 1.0F - cover * 0.8F;
            this.head.z += cover * 3.0F;
            for (int i = 0; i < 2; i++) {
                drawIn(this.eyes[i], in, this.eyes[i].x, this.eyes[i].y + 1.0F, this.eyes[i].z + 1.0F);
                drawIn(this.feelers[i], in, this.feelers[i].x, this.feelers[i].y, this.feelers[i].z + 2.0F);
            }
            drawIn(this.rClaw, in, -1.0F, 0.0F, -1.0F);
            drawIn(this.lClaw, in, 1.0F, 0.0F, -1.0F);
            this.drawLegsIn(s.hide);
        }
    }
}
