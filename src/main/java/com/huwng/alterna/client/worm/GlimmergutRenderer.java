package com.huwng.alterna.client.worm;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.client.scanner.ScanGlow;
import com.huwng.alterna.entity.worm.GlimmergutEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;

/** Draws the Glimmergut: glowing insides first, then the see-through skin over them. */
public class GlimmergutRenderer extends EntityRenderer<GlimmergutEntity, GlimmergutRenderState> {
    private static final Identifier TEXTURE = Alterna.id("textures/entity/glimmergut/glimmergut.png");
    private static final RenderType SOLID = RenderTypes.entityCutoutCull(TEXTURE);
    private static final RenderType GLOW = RenderTypes.eyes(Alterna.id("textures/entity/glimmergut/glimmergut_glow.png"));
    /** Vanilla's translucent entity type, but without the far side of the skin showing. */
    private static final RenderType SKIN = RenderType.create("alterna_glimmergut_skin",
            RenderSetup.builder(RenderPipelines.ENTITY_TRANSLUCENT_CULL).withTexture("Sampler0", TEXTURE).useLightmap().useOverlay().sortOnUpload().createRenderSetup());

    public GlimmergutRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public GlimmergutRenderState createRenderState() {
        return new GlimmergutRenderState();
    }

    @Override
    public void extractRenderState(GlimmergutEntity entity, GlimmergutRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.pose.extract(entity, partialTick, entity.getPosition(partialTick));
        state.scan = ScanGlow.strength(entity, partialTick);
    }

    /** The body reaches far out of the little box in the hole. */
    @Override
    public boolean shouldRender(GlimmergutEntity entity, Frustum frustum, double camX, double camY, double camZ) {
        return frustum.isVisible(entity.getBoundingBox().inflate(entity.phase() == GlimmergutEntity.Phase.HIDDEN ? 1.5 : 6.5))
                && entity.distanceToSqr(camX, camY, camZ) < 96.0 * 96.0;
    }

    @Override
    public void submit(GlimmergutRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.isInvisible) {
            GlimmergutPose p = state.pose;
            collector.submitCustomGeometry(poseStack, SOLID, (pose, buffer) -> GlimmergutMesh.solid(pose, buffer, p));
            collector.submitCustomGeometry(poseStack, GLOW, (pose, buffer) -> GlimmergutMesh.glow(pose, buffer, p));
            collector.order(1).submitCustomGeometry(poseStack, SKIN, (pose, buffer) -> GlimmergutMesh.skin(pose, buffer, p));
            if (state.scan > 0.0F) {
                int color = ScanGlow.color(state.scan);
                collector.order(2).submitCustomGeometry(poseStack, ScanGlow.type(state.ageInTicks), (pose, buffer) -> GlimmergutMesh.scan(pose, buffer, p, color));
            }
        }
        super.submit(state, poseStack, collector, camera);
    }
}
