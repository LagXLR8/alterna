package com.huwng.alterna.client.fauna;

import com.huwng.alterna.entity.wild.LobsterEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Animals that stand on their legs the way the crabs do (see CrabModel) without being any. */
final class WildModels {
    private WildModels() {}

    static final class Cinderhusk extends CrabModel {
        private final ModelPart husk = this.bone("husk"), head = this.bone("head"), twig = this.bone("twig");
        private final ModelPart[] feelers = this.bones("right_feeler", "left_feeler"), eyes = this.bones("right_eye", "left_eye"), jaws = this.bones("right_mandible", "left_mandible"), palps = this.bones("right_palp", "left_palp");

        Cinderhusk(ModelPart root) {
            super(root, CinderhuskGeometry.BONES, 2);
        }

        @Override
        void pose(CrabRenderState s, float age) {
            float walk = Math.min(1.0F, s.walkAnimationSpeed * 2.0F), sway = Mth.sin(s.walkAnimationPos * 0.9F) * walk, shake = s.busy * Mth.sin(age * 1.3F);
            this.husk.zRot += sway * 0.05F + shake * 0.025F;
            this.husk.y -= s.busy * (1.6F + Mth.sin(age * 0.5F) * 0.5F);
            this.husk.xRot -= s.busy * 0.05F + s.flinch * 0.12F;
            this.body.y += s.busy * 3.0F;
            this.head.yRot += Mth.clamp(s.yRot * Mth.DEG_TO_RAD, -0.6F, 0.6F) * 0.6F;
            this.head.xRot += s.xRot * Mth.DEG_TO_RAD * 0.35F;
            this.head.z -= Mth.sin(age * 0.06F) * 0.4F - s.busy * 2.5F - s.flinch * 3.0F;
            this.twig.zRot += Mth.sin(age * 0.07F) * 0.04F + sway * 0.1F;
            for (int i = 0; i < 2; i++) {
                this.feelers[i].xRot += Mth.sin(age * 0.05F + i * 1.9F) * 0.12F - walk * 0.1F;
                this.feelers[i].yRot += Mth.sin(age * 0.037F + i * 2.6F) * 0.16F;
                mouth(this.eyes[i], this.jaws[i], this.palps[i], i, age, s.flinch, s.busy);
            }
        }

        /** Chews its food while the others only pick at it. */
        @Override
        void feed(float eat, float time) {
            this.dip(eat, 6.0F, 0.16F);
            for (int i = 0; i < 2; i++) this.jaws[i].zRot += eat * (i == 0 ? 1.0F : -1.0F) * Mth.sin(time * 0.9F) * 0.35F;
        }
    }

    /** The eyes turn on their stalks, each for itself; the jaws work a little all the time. i: 0 right, 1 left. */
    static void mouth(ModelPart eye, ModelPart jaw, ModelPart palp, int i, float age, float flinch, float busy) {
        float side = i == 0 ? 1.0F : -1.0F;
        eye.zRot += side * Mth.sin(age * 0.043F + i * 2.4F) * 0.10F;
        eye.xRot += Mth.sin(age * 0.031F + i * 1.3F) * 0.10F - flinch * 0.7F;
        jaw.zRot += side * (Mth.sin(age * 0.13F) * 0.07F + busy * Mth.sin(age * 0.6F) * 0.18F);
        palp.xRot += Mth.sin(age * 0.27F + i * 1.6F) * 0.22F;
    }

    static final class Strider extends CrabModel {
        private final ModelPart head = this.bone("head"), abdomen = this.bone("abdomen"), wings = this.bone("wings");
        private final ModelPart[] feelers = this.bones("right_feeler", "left_feeler"), hands = this.bones("right_hand", "left_hand"), rings = this.bones("ring0", "ring1", "ring2", "ring3");

        Strider(ModelPart root) {
            super(root, WaterStriderGeometry.BONES, 2);
        }

        @Override
        void pose(CrabRenderState s, float age) {
            this.body.y += Mth.sin(age * 0.08F) * 0.4F;
            this.abdomen.xRot += Mth.sin(age * 0.11F) * 0.05F;
            this.wings.xRot += Mth.sin(age * 0.11F) * 0.03F + s.flinch * 0.35F;
            this.head.yRot += Mth.clamp(s.yRot * Mth.DEG_TO_RAD, -0.6F, 0.6F) * 0.5F;
            for (int i = 0; i < 2; i++) {
                this.feelers[i].yRot += Mth.sin(age * 0.13F + i * 2.0F) * 0.2F;
                this.hands[i].xRot += Mth.sin(age * 0.17F + i * Mth.PI) * 0.18F * Math.max(0.0F, Mth.sin(age * 0.021F));
            }
            // dimples in the water, spreading from every foot in its own time
            for (int i = 0; i < 4; i++) {
                ModelPart ring = this.rings[i];
                boolean there = s.afloat && s.feet.length >= (i + 1) * 3 && Math.abs(s.feet[i * 3 + 1] - 24.0F) < 5.0F;
                ring.visible = there;
                if (!there) continue;
                ring.x = s.feet[i * 3];
                ring.y = s.feet[i * 3 + 1] - 0.25F;
                ring.z = s.feet[i * 3 + 2];
                scale(ring, 0.55F + 0.55F * ((age * 0.035F + i * 0.27F) % 1.0F));
            }
        }
    }

    static final class Lobster extends CrabModel {
        private final ModelPart[] tail = this.bones("tail1", "tail2", "tail3"), fan = this.bones("fan_r", "fan_l"), feelers = this.bones("right_feeler", "left_feeler"), arms = this.bones("right_arm", "left_arm"),
                fingers = this.bones("right_finger", "left_finger"), thumbs = this.bones("right_thumb", "left_thumb");

        Lobster(ModelPart root) {
            super(root, LobsterGeometry.BONES, 3);
        }

        @Override
        void pose(CrabRenderState s, float age) {
            float curl = when(s, LobsterEntity.FLICK, 0, 2, 4, 12), stretch = when(s, LobsterEntity.FLICK, 0, 1, 1.5F, 3);
            for (int i = 0; i < 3; i++) this.tail[i].xRot += -curl * 0.85F + stretch * 0.2F + Mth.sin(age * 0.06F + i * 0.8F) * 0.03F;
            for (int i = 0; i < 2; i++) {
                float side = i == 0 ? 1.0F : -1.0F, snap = Math.max(0.0F, Mth.sin(age * 0.07F + i * 2.1F));
                this.fan[i].yRot -= side * curl * 0.3F;
                this.arms[i].xRot += Mth.sin(age * 0.05F + i) * 0.05F - curl * 0.15F;
                this.arms[i].yRot -= side * curl * 0.45F;
                this.fingers[i].xRot -= snap * 0.18F;
                this.thumbs[i].xRot += snap * 0.18F;
                this.feelers[i].yRot += Mth.sin(age * 0.09F + i * 2.4F) * 0.22F;
                this.feelers[i].xRot += Mth.sin(age * 0.07F + i * 1.1F) * 0.12F - curl * 0.5F;
            }
        }
    }

    static final class Frondling extends CrabModel {
        private final ModelPart neck = this.bone("neck"), head = this.bone("head");
        private final ModelPart[] fronds = this.bones("right_frond", "left_frond"), eyes = this.bones("right_eye", "left_eye");

        Frondling(ModelPart root) {
            super(root, FrondlingGeometry.BONES, 2);
        }

        @Override
        void pose(CrabRenderState s, float age) {
            float walk = Math.min(1.0F, s.walkAnimationSpeed * 2.0F), still = 1.0F - walk;
            this.body.y += Mth.sin(age * 0.09F) * 0.5F;
            this.neck.xRot += walk * 0.12F + Mth.sin(age * 0.05F) * 0.03F;
            this.neck.zRot += Mth.sin(s.walkAnimationPos * 0.8F) * 0.08F * walk;
            this.head.yRot += Mth.clamp(s.yRot * Mth.DEG_TO_RAD, -1.2F, 1.2F);
            this.head.xRot += s.xRot * Mth.DEG_TO_RAD * 0.7F - walk * 0.1F;
            // now and then the head tips over to the other side, the way a bird looks at something new
            this.head.zRot += still * 0.28F * smooth(Mth.sin(age * 0.023F) * 3.0F + 0.5F);
            float blink = age % 83.0F < 4.0F ? 0.12F : 1.0F;
            for (int i = 0; i < 2; i++) {
                float side = i == 0 ? 1.0F : -1.0F;
                this.eyes[i].yScale = blink;
                this.fronds[i].zRot += side * (Mth.sin(age * 0.045F + i * 0.9F) * 0.09F - s.flinch * 0.6F);
                this.fronds[i].xRot += Mth.sin(age * 0.038F + i * 2.0F) * 0.10F + walk * 0.22F;
            }
        }
    }
}
