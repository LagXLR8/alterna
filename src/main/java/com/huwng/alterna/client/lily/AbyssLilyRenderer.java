package com.huwng.alterna.client.lily;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.client.glow.GlowField;
import com.huwng.alterna.client.scanner.ScanGlow;
import com.huwng.alterna.entity.lily.AbyssLilyEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Draws the Abyss Lily: its body, its light on top, and a bloom around crown and heart. */
public class AbyssLilyRenderer extends EntityRenderer<AbyssLilyEntity, AbyssLilyRenderState> {
    private static final RenderType BODY = RenderTypes.entityCutout(Alterna.id("textures/entity/abyss_lily/abyss_lily.png"));
    private static final RenderType GLOW = RenderTypes.eyes(Alterna.id("textures/entity/abyss_lily/abyss_lily_glow.png"));

    public AbyssLilyRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public AbyssLilyRenderState createRenderState() {
        return new AbyssLilyRenderState();
    }

    @Override
    public void extractRenderState(AbyssLilyEntity lily, AbyssLilyRenderState state, float partialTick) {
        super.extractRenderState(lily, state, partialTick);
        Vec3 origin = lily.getPosition(partialTick);
        for (int i = 0; i <= AbyssLilyMesh.RINGS; i++) state.stalk[i] = lily.stalk(i / (double) AbyssLilyMesh.RINGS, partialTick).subtract(origin);
        state.scale = lily.bodyScale();
        state.open = lily.open(partialTick);
        state.stir = lily.stir(partialTick);
        state.time = lily.tickCount + partialTick;
        state.seed = lily.getId() & 63;
        state.dying = lily.deathTime > 0 ? Mth.clamp((lily.deathTime + partialTick) / 38.0F, 0.0F, 1.0F) : 0.0F;
        state.hurt = lily.hurtTime > 0 || lily.deathTime > 0 ? 1.0F : 0.0F;
        state.ambient = LevelRenderer.getLightCoords(lily.level(), BlockPos.containing(lily.stalk(0.6, partialTick)));
        state.scan = ScanGlow.strength(lily, partialTick);
    }

    @Override
    public boolean shouldRender(AbyssLilyEntity lily, Frustum frustum, double camX, double camY, double camZ) {
        double s = lily.bodyScale();
        return lily.distanceToSqr(camX, camY, camZ) < 96.0 * 96.0 && frustum.isVisible(lily.getBoundingBox().inflate(4.5 * s, 0.0, 4.5 * s).expandTowards(0.0, (AbyssLilyEntity.STALK + 2.5) * s, 0.0));
    }

    @Override
    public void submit(AbyssLilyRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.isInvisible) {
            poseStack.pushPose();
            if (state.dying > 0.0F) { // it wilts
                float s = 1.0F - 0.55F * state.dying * state.dying;
                poseStack.scale(1.0F, s, 1.0F);
            }
            collector.submitCustomGeometry(poseStack, BODY, (pose, buffer) -> AbyssLilyMesh.draw(pose, buffer, state, false, -1));
            collector.submitCustomGeometry(poseStack, GLOW, (pose, buffer) -> AbyssLilyMesh.draw(pose, buffer, state, true, -1));
            float light = 1.0F - state.dying;
            Vec3 crown = state.stalk[AbyssLilyMesh.RINGS];
            if (light > 0.01F) {
                collector.order(1).submitCustomGeometry(poseStack, GlowField.HALO_TYPE, (pose, buffer) -> {
                    float s = state.scale, breath = 0.85F + 0.15F * Mth.sin(state.time * 0.04F + state.seed);
                    GlowField.single(pose, buffer, camera, (float) crown.x, (float) crown.y + 0.8F * s, (float) crown.z, 4.6F * s, 0.17F * light * breath, 0x9CE8FF);
                    GlowField.single(pose, buffer, camera, (float) crown.x, (float) crown.y + 0.5F * s, (float) crown.z, 1.8F * s, 0.26F * light * breath, 0xC8F6FF);
                    GlowField.single(pose, buffer, camera, 0.0F, 0.52F * s, 0.0F, (1.5F + 0.4F * state.stir) * s, 0.34F * light * breath, 0xFF3A2A);
                });
            }
            if (state.scan > 0.0F) {
                int color = ScanGlow.color(state.scan);
                collector.order(2).submitCustomGeometry(poseStack, ScanGlow.type(state.ageInTicks), (pose, buffer) -> AbyssLilyMesh.draw(pose, buffer, state, false, color));
            }
            poseStack.popPose();
        }
        super.submit(state, poseStack, collector, camera);
    }
}
