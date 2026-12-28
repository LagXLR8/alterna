package com.huwng.alterna.client.render;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.client.ModModelLayers;
import com.huwng.alterna.client.model.ReefbackModel;
import com.huwng.alterna.client.render.state.ReefbackRenderState;
import com.huwng.alterna.entity.ReefbackAnimator;
import com.huwng.alterna.entity.ReefbackEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

public class ReefbackRenderer extends MobRenderer<ReefbackEntity, ReefbackRenderState, ReefbackModel> {
    private static final Identifier TEXTURE = Alterna.id("textures/entity/reefback/reefback.png");
    private static final Identifier GLOW = Alterna.id("textures/entity/reefback/reefback_glow.png");
    private static final BlockDisplayContext NODE_CONTEXT = BlockDisplayContext.create();

    private final BlockModelResolver blockModelResolver;

    public ReefbackRenderer(EntityRendererProvider.Context context) {
        super(context, new ReefbackModel(context.bakeLayer(ModModelLayers.REEFBACK)), 4.2F);
        this.blockModelResolver = context.getBlockModelResolver();
        this.addLayer(new VeinGlowLayer(this));
    }

    @Override
    public Identifier getTextureLocation(ReefbackRenderState state) {
        return TEXTURE;
    }

    @Override
    public ReefbackRenderState createRenderState() {
        return new ReefbackRenderState();
    }

    @Override
    public void extractRenderState(ReefbackEntity entity, ReefbackRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        ReefbackAnimator.extract(entity, state, partialTicks, this.blockModelResolver, NODE_CONTEXT);
    }

    /** The front limbs reach four blocks out to each side and the coral towers over the hump. */
    @Override
    protected AABB getBoundingBoxForCulling(ReefbackEntity entity) {
        return entity.getBoundingBox().inflate(6.0, 4.5, 6.0);
    }

    @Override
    protected void scale(ReefbackRenderState state, PoseStack poseStack) {
        float s = ReefbackEntity.SCALE;
        poseStack.scale(s, s, s);
    }

    /** It sinks onto its folded limbs (see the model) instead of flipping over. */
    @Override
    protected float getFlipDegrees() {
        return 0.0F;
    }

    @Override
    public void submit(ReefbackRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, poseStack, collector, camera);
        // what grows on its back: real block models, half sunk into the shell
        for (int i = 0; i < state.nodes.length; i++) {
            float s = state.nodeScale[i];
            if (s <= 0.0F || state.nodes[i].isEmpty()) continue;
            poseStack.pushPose();
            poseStack.translate(state.nodeX[i], state.nodeY[i], state.nodeZ[i]);
            poseStack.mulPose(Axis.YP.rotationDegrees(-state.bodyRot + i * 37.0F));
            poseStack.scale(s, s, s);
            poseStack.translate(-0.5F, s < 0.9F ? -0.45F : -0.2F, -0.5F);
            state.nodes[i].submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
            poseStack.popPose();
        }
    }

    /** The blue veins and eyes glow faintly asleep and brightly when it is roused. */
    static class VeinGlowLayer extends RenderLayer<ReefbackRenderState, ReefbackModel> {
        private static final RenderType TYPE = RenderTypes.eyes(GLOW);

        VeinGlowLayer(RenderLayerParent<ReefbackRenderState, ReefbackModel> parent) {
            super(parent);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords, ReefbackRenderState state, float yRot, float xRot) {
            float g = Mth.clamp(state.glow * (0.85F + 0.15F * Mth.sin(state.ageInTicks * 0.08F)), 0.0F, 1.0F);
            if (g <= 0.02F) return;
            int c = (int) (g * 255.0F);
            collector.order(1).submitModel(this.getParentModel(), state, poseStack, TYPE, lightCoords, OverlayTexture.NO_OVERLAY,
                    ARGB.color(255, c, c, c), null, state.outlineColor, null);
        }
    }
}
