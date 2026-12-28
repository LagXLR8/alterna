package com.huwng.alterna.client.crab;

import com.huwng.alterna.client.scanner.ScanGlow;
import com.huwng.alterna.entity.crab.ScuttlerEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;

/** Draws a single crab, running sideways the way crabs do. */
public class ScuttlerRenderer extends EntityRenderer<ScuttlerEntity, ScuttlerRenderState> {
    private final CrabMesh.Stamp stamp = new CrabMesh.Stamp();

    public ScuttlerRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.35F;
    }

    @Override
    public ScuttlerRenderState createRenderState() {
        return new ScuttlerRenderState();
    }

    @Override
    public void extractRenderState(ScuttlerEntity crab, ScuttlerRenderState state, float partialTick) {
        super.extractRenderState(crab, state, partialTick);
        float side = (crab.getId() & 1) == 0 ? 80.0F : -80.0F;
        state.yaw = (Mth.rotLerp(partialTick, crab.yBodyRotO, crab.yBodyRot) + side * crab.sideways(partialTick)) * Mth.DEG_TO_RAD;
        state.size = crab.bodySize();
        state.legs = crab.legs(partialTick);
        state.dead = crab.deathTime > 0 ? Math.min(1.0F, (crab.deathTime + partialTick - 1.0F) / 9.0F) : 0.0F;
        state.bob = crab.isInWater() && !crab.onGround() ? Mth.sin(state.ageInTicks * 0.18F) * 0.05F : 0.0F;
        state.snap = Math.max(crab.snap(partialTick), Mth.sin(crab.getAttackAnim(partialTick) * Mth.PI));
        state.variant = crab.variant();
        state.heavyLeft = (crab.getId() >> 1 & 1) == 0;
        state.red = crab.hurtTime > 0 || crab.deathTime > 0;
        state.angry = crab.isAggressive() && crab.deathTime == 0;
        state.scan = ScanGlow.strength(crab, partialTick);
    }

    /** Rocks a little as it runs, rolls onto its back when it dies. */
    private void place(ScuttlerRenderState state, PoseStack.Pose pose) {
        float fx = -Mth.sin(state.yaw), fz = Mth.cos(state.yaw), roll = Mth.sin(state.legs * 0.8F) * 0.05F + state.dead * Mth.PI * 0.97F, sin = Mth.sin(roll);
        this.stamp.set(pose, 0.0, state.bob + state.dead * 0.42 * state.size, 0.0, fz * sin, Mth.cos(roll), -fx * sin, fx, 0.0F, fz, state.size);
    }

    @Override
    public void submit(ScuttlerRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.isInvisible) {
            float[] claws = CrabMesh.claws(state.heavyLeft, state.snap);
            collector.submitCustomGeometry(poseStack, ScuttleraftRenderer.SOLID, (pose, buffer) -> {
                int overlay = OverlayTexture.pack(0.0F, state.red);
                this.place(state, pose);
                this.stamp.put(buffer, CrabMesh.BODY, state.variant, -1, state.lightCoords, overlay);
                this.stamp.put(buffer, CrabMesh.EYES, state.variant, -1, state.lightCoords, overlay);
                this.stamp.put(buffer, claws, state.variant, -1, state.lightCoords, overlay);
                this.stamp.put(buffer, CrabMesh.legs(state.legs + state.dead * state.ageInTicks), state.variant, -1, state.lightCoords, overlay);
            });
            if (state.angry) {
                collector.submitCustomGeometry(poseStack, ScuttleraftRenderer.GLOW, (pose, buffer) -> {
                    this.place(state, pose);
                    this.stamp.put(buffer, CrabMesh.EYES, 0, -1, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                });
            }
            if (state.scan > 0.0F) {
                int color = ScanGlow.color(state.scan);
                collector.order(1).submitCustomGeometry(poseStack, ScanGlow.type(state.ageInTicks), (pose, buffer) -> {
                    this.place(state, pose);
                    this.stamp.put(buffer, CrabMesh.BODY, 0, color, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                    this.stamp.put(buffer, claws, 0, color, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                });
            }
        }
        super.submit(state, poseStack, collector, camera);
    }
}
