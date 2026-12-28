package com.huwng.alterna.client.fauna;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.entity.crab.CrabShape;
import com.huwng.alterna.entity.crab.CrabShapes;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The young of the crabs and of the Cinderhusk. They all fidget alike; a bone that one of them does not have is simply not moved. */
@EventBusSubscriber(modid = Alterna.MODID, value = Dist.CLIENT)
final class BabyCrabModel extends CrabModel {
    private final ModelPart head = this.bone("head"), shell = this.bone("shell"), husk = this.bone("husk"), twig = this.bone("twig"), lure = this.bone("lure");
    private final ModelPart[] arms = this.bones("right_arm", "left_arm"), claws = this.bones("right_claw", "left_claw"), fingers = this.bones("right_finger", "left_finger"), thumbs = this.bones("right_thumb", "left_thumb"),
            eyes = this.bones("right_eye", "left_eye"), jaws = this.bones("right_mandible", "left_mandible"), palps = this.bones("right_palp", "left_palp"), feelers = this.bones("right_feeler", "left_feeler"), polyps = this.bones("polyp0", "polyp1", "polyp2");

    private final boolean hasJaws;

    BabyCrabModel(ModelPart root, String[][] bones, int pairs) {
        super(root, bones, pairs);
        this.hasJaws = java.util.Arrays.stream(bones).anyMatch(b -> b[0].equals("right_mandible"));
    }

    static ModelLayerLocation layer(CrabShape shape) {
        return new ModelLayerLocation(Alterna.id(shape.name()), "main");
    }

    @SubscribeEvent
    static void register(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(layer(CrabShapes.RIMECLAW_BABY), RimeclawBabyGeometry::create);
        event.registerLayerDefinition(layer(CrabShapes.STONELODGER_BABY), StonelodgerBabyGeometry::create);
        event.registerLayerDefinition(layer(CrabShapes.MARBLEBACK_BABY), MarblebackBabyGeometry::create);
        event.registerLayerDefinition(layer(CrabShapes.STILTCRAB_BABY), StiltcrabBabyGeometry::create);
        event.registerLayerDefinition(layer(CrabShapes.CINDERHUSK_BABY), CinderhuskBabyGeometry::create);
    }

    @Override
    void pose(CrabRenderState s, float age) {
        float walk = Math.min(1.0F, s.walkAnimationSpeed * 2.0F), trot = s.walkAnimationPos * 1.1F, sway = Mth.sin(trot) * walk;
        // it hops along, and what it carries wobbles after it
        this.body.y -= Math.abs(Mth.cos(trot)) * walk * 0.9F;
        this.body.zRot += sway * 0.05F;
        this.shell.zRot -= sway * 0.10F;
        this.husk.zRot -= sway * 0.12F;
        this.husk.y -= s.flinch * 1.5F + Math.max(0.0F, Mth.sin(age * 0.021F) - 0.93F) * 14.0F;
        this.twig.zRot += Mth.sin(age * 0.09F) * 0.08F - sway * 0.2F;
        this.head.yRot += Mth.clamp(s.yRot * Mth.DEG_TO_RAD, -0.7F, 0.7F) * 0.7F;
        this.head.xRot += s.xRot * Mth.DEG_TO_RAD * 0.4F;
        float blink = age % 71.0F < 3.5F ? 0.15F : 1.0F, wave = smooth(Mth.sin(age * 0.027F) * 5.0F - 3.6F);
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? 1.0F : -1.0F;
            this.eyes[i].yScale = blink;
            if (this.hasJaws) WildModels.mouth(this.eyes[i], this.jaws[i], this.palps[i], i, age, s.flinch, 0.0F);
            this.arms[i].xRot += Mth.sin(age * 0.08F + i * 1.7F) * 0.06F - s.flinch * 0.6F;
            this.arms[i].yRot += side * sway * 0.12F;
            // now and then it waves at nobody in particular
            if (i == 0) this.arms[i].xRot -= wave * (0.55F + 0.25F * Mth.sin(age * 0.7F));
            float snap = Math.max(0.0F, Mth.sin(age * 0.11F + i * 2.3F) - 0.5F) * 0.5F + (i == 0 ? wave * 0.3F : 0.0F);
            this.fingers[i].xRot -= snap;
            this.thumbs[i].xRot += snap * 0.6F;
            this.claws[i].yRot += side * Mth.sin(age * 0.05F + i) * 0.06F;
            this.feelers[i].yRot += Mth.sin(age * 0.09F + i * 2.1F) * 0.2F;
            this.feelers[i].xRot += Mth.sin(age * 0.07F + i) * 0.12F;
        }
        if (s.hide > 0.0F) this.tuckIn(s.hide);
        for (int i = 0; i < 3; i++) scale(this.polyps[i], 1.0F + 0.10F * Mth.sin(age * 0.08F + i * 1.9F));
        scale(this.lure, 1.0F + 0.12F * Mth.sin(age * 0.08F + 1.0F));
    }

    /** The little Stonelodger pops into its pebble: down it goes, the stone over it, and arms and legs inside. */
    private void tuckIn(float hide) {
        float squat = smooth(hide / 0.5F), cover = smooth((hide - 0.10F) / 0.55F), in = smooth((hide - 0.22F) / 0.42F);
        this.body.y += squat * 4.0F;
        this.body.zRot *= 1.0F - squat;
        this.shell.y += cover * 4.0F;
        this.shell.z -= cover * 4.0F;
        this.shell.xRot *= 1.0F - cover;
        this.shell.yRot *= 1.0F - cover;
        this.shell.zRot *= 1.0F - cover;
        scale(this.shell, 1.0F + 0.06F * cover);
        this.head.z += cover * 5.5F;
        this.head.xRot *= 1.0F - cover;
        this.head.yRot *= 1.0F - cover;
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? -1.0F : 1.0F;
            toward(this.arms[i], squat, 0.1F, side * 0.5F, 0.0F);
            drawIn(this.arms[i], in, side * 1.5F, 0.5F, 1.0F);
            drawIn(this.feelers[i], in, side, -1.0F, 2.0F);
        }
        this.drawLegsIn(hide * 1.12F);
    }
}
