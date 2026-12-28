package com.huwng.alterna.client.fauna;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;

/**
 * A two-legged runner. Each foot follows its own path over the ground - and stands on what is really under it - and the leg is
 * solved to reach it; the tail trails behind the turns, and the head stays level while the body bobs.
 */
public class EmberquillModel extends FaunaModel<EmberquillRenderState> {
    static final float SIZE = 0.82F, BABY_SIZE = 0.4F;
    private static final float THIGH = 10.0F, SHIN = 10.5F;
    private final ModelPart body, chest, hips, neck, neck2, head, jaw;
    private final ModelPart[] tail, leg, shin, ankle, foot, arm, hand, crest, back, neckQuills, fan, horns;
    private final float hipY, hipZ, footY, footZ;

    public EmberquillModel(ModelPart root, boolean clearOnly) {
        super(root, EmberquillGeometry.BONES, EmberquillGeometry.CLEAR, clearOnly);
        this.body = this.bone("body");
        this.chest = this.bone("chest");
        this.hips = this.bone("hips");
        this.neck = this.bone("neck");
        this.neck2 = this.bone("neck2");
        this.head = this.bone("head");
        this.jaw = this.bone("jaw");
        this.tail = this.bones("tail1", "tail2", "tail3", "tail4");
        this.leg = this.bones("right_leg", "left_leg");
        this.shin = this.bones("right_leg_shin", "left_leg_shin");
        this.ankle = this.bones("right_leg_ankle", "left_leg_ankle");
        this.foot = this.bones("right_leg_foot", "left_leg_foot");
        this.arm = this.bones("right_arm", "left_arm");
        this.hand = this.bones("right_arm_hand", "left_arm_hand");
        this.crest = this.bones("crest", "right_crest", "left_crest");
        this.back = this.bones("back_quills", "right_back_quills", "left_back_quills", "tail_top");
        this.neckQuills = this.bones("neck_quills");
        this.fan = this.bones("right_tail_fan", "left_tail_fan");
        this.horns = this.bones("right_horn", "left_horn");
        this.hipY = this.leg[0].y;
        this.hipZ = this.leg[0].z;
        this.footY = this.foot[0].y;
        this.footZ = this.foot[0].z;
    }

    public static LayerDefinition createBodyLayer() {
        return EmberquillGeometry.create();
    }

    @Override
    public void setupAnim(EmberquillRenderState s) {
        super.setupAnim(s);
        float unit = 16.0F / (s.isBaby ? BABY_SIZE : SIZE);
        float age = s.ageInTicks, run = Math.min(1.0F, s.walkAnimationSpeed), phase = s.walkAnimationPos * (s.isBaby ? 0.8F : 0.5F);
        float air = s.leap, crouch = Math.max(s.crouch * (1.0F - air), s.sit * 1.9F), mane = s.mane;
        float bob = Mth.cos(phase * 2.0F) * 1.1F * run, breath = Mth.sin(age * 0.08F) * 0.3F * (1.0F - run);
        // the lower foot pulls the body down, so the other leg never has to stretch
        float drop = bob + breath + crouch * 4.5F - Math.min(s.groundRight, s.groundLeft) * unit * 0.8F - Math.max(0.0F, Math.max(s.groundRight, s.groundLeft)) * unit * 0.25F;

        this.body.y += drop;
        this.body.xRot += 0.08F * run + crouch * 0.08F - air * 0.42F;
        this.body.zRot += Mth.sin(phase) * 0.05F * run - s.turn * 0.12F + (s.groundLeft - s.groundRight) * 0.12F;

        // the neck reaches forward at a run; the head undoes whatever neck and body do
        float lean = 0.30F * run + 0.25F * crouch + 0.45F * s.bite - 0.22F * s.call + 0.30F * air + 0.25F * s.sit + (s.ownView ? 0.75F : s.ridden ? 0.35F : 0.0F);
        float sway = Mth.sin(age * 0.05F) * 0.03F, look = s.xRot * Mth.DEG_TO_RAD;
        this.neck.xRot += lean + sway;
        this.neck.yRot += s.yRot * Mth.DEG_TO_RAD * 0.25F;
        this.neck2.xRot += lean * 0.4F;
        this.neck2.yRot += s.yRot * Mth.DEG_TO_RAD * 0.25F;
        this.head.xRot += look - lean * 1.4F - sway - (0.08F * run + crouch * 0.08F - air * 0.42F) - 0.45F * s.call + 0.35F * s.bite;
        this.head.yRot += s.yRot * Mth.DEG_TO_RAD * 0.45F;
        this.head.zRot -= this.body.zRot;
        this.jaw.xRot += 0.04F + 0.62F * s.call + 0.55F * Mth.sin(s.bite * Mth.PI) + 0.45F * air;

        // quills lie flat until it is roused
        float flat = 1.0F - mane, tall = (s.leader ? 1.15F : 1.0F) * (s.isBaby ? 0.45F : 1.0F);
        for (int i = 0; i < 3; i++) {
            this.crest[i].xRot += i == 0 ? Mth.lerp(mane, -0.45F, 0.22F) : Mth.lerp(mane, -0.25F, 0.18F);
            this.crest[i].xRot += Mth.sin(age * 0.9F + i) * 0.04F * mane;
            this.crest[i].yScale = Mth.lerp(mane, 0.82F, 1.15F) * tall;
            this.crest[i].zScale = s.isBaby ? 0.6F : 1.0F;
        }
        this.crest[1].zRot -= 0.3F * mane;
        this.crest[2].zRot += 0.3F * mane;
        for (ModelPart q : this.back) q.yScale = Mth.lerp(mane, 0.68F, 1.2F) * tall;
        this.neckQuills[0].yScale = Mth.lerp(mane, 0.85F, 1.15F) * tall;
        for (ModelPart q : this.crest) q.visible = !s.ownView;
        this.neckQuills[0].visible = !s.ownView;
        if (s.ridden) for (ModelPart q : this.back) q.yScale *= 0.45F;
        for (ModelPart q : this.fan) q.xScale = 1.0F + 0.3F * mane;

        for (int i = 0; i < 4; i++) {
            float lag = i * 0.8F;
            this.tail[i].yRot += Mth.sin(age * 0.07F - lag) * 0.06F + Mth.sin(phase - lag) * 0.08F * run + s.turn * (0.16F + 0.09F * i);
            this.tail[i].xRot += Mth.cos(phase * 2.0F - lag) * 0.04F * run + (i == 0 ? mane * 0.10F - this.body.xRot * 0.6F - 0.06F : 0.0F) - crouch * 0.05F;
        }
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? -1.0F : 1.0F;
            this.arm[i].xRot += Mth.sin(phase + i * Mth.PI) * 0.2F * run - air * 1.3F - mane * 0.25F;
            this.arm[i].zRot -= side * (air * 0.5F + mane * 0.4F);
            this.hand[i].xRot += air * 0.7F + Mth.sin(age * 0.06F + i) * 0.05F;
            this.step(i, phase + i * Mth.PI, run, air, drop, (i == 0 ? s.groundRight : s.groundLeft) * unit);
        }
        if (s.isBaby) {
            scale(this.head, 1.4F);
            for (ModelPart q : this.fan) q.xScale = q.zScale = 0.45F;
            for (ModelPart q : this.horns) scale(q, 0.35F);
        }
    }

    /** One leg: the foot is on the ground and slides back under the body for half a cycle, then swings forward. */
    private void step(int i, float phase, float run, float air, float drop, float ground) {
        float c = Mth.positiveModulo(phase, Mth.TWO_PI) / Mth.TWO_PI, stride = 9.5F * run, z, lift, toe;
        if (c < 0.5F) {
            z = Mth.lerp(c * 2.0F, -stride, stride);
            lift = 0.0F;
            toe = Mth.clamp((c - 0.36F) / 0.14F, 0.0F, 1.0F) * 0.6F * run;
        } else {
            float t = (c - 0.5F) * 2.0F, e = t * t * (3.0F - 2.0F * t);
            z = Mth.lerp(e, stride, -stride);
            lift = Mth.sin(t * Mth.PI) * 7.5F * run;
            toe = Mth.lerp(t, 0.6F, -0.25F) * run;
        }
        // in the air both feet come up in front, claws first
        z = Mth.lerp(air, z, -10.0F - i * 2.0F);
        lift = Mth.lerp(air, lift, 8.0F);
        toe = Mth.lerp(air, toe, -0.9F);
        ModelPart l = this.leg[i], f = this.foot[i], a = this.ankle[i];
        f.y = this.footY - lift - ground;
        f.z = this.footZ + z;
        f.xRot += toe;
        float hip = this.hipY + drop, ankleY = f.y - 5.1F * Mth.cos(toe), ankleZ = f.z + 3.2F + 3.0F * Mth.sin(toe);
        float dy = ankleY - hip, dz = ankleZ - this.hipZ, d = Mth.clamp(Mth.sqrt(dy * dy + dz * dz), 2.5F, THIGH + SHIN - 0.05F), to = (float) Mth.atan2(dz, dy);
        float at = (float) Math.acos(Mth.clamp((THIGH * THIGH + d * d - SHIN * SHIN) / (2.0F * THIGH * d), -1.0F, 1.0F));
        float knee = (float) Math.acos(Mth.clamp((THIGH * THIGH + SHIN * SHIN - d * d) / (2.0F * THIGH * SHIN), -1.0F, 1.0F));
        l.y = hip;
        l.xRot = to - at;                       // the knee points forward
        this.shin[i].xRot = Mth.PI - knee;
        // where the shin really ends, so nothing comes apart at full stretch
        float below = l.xRot + this.shin[i].xRot;
        a.y = hip + Mth.cos(l.xRot) * THIGH + Mth.cos(below) * SHIN;
        a.z = this.hipZ + Mth.sin(l.xRot) * THIGH + Mth.sin(below) * SHIN;
        a.xRot = (float) Mth.atan2(f.z - a.z, f.y + 0.3F - a.y);
    }
}
