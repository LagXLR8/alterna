package com.huwng.alterna.client.wyrm;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.client.ModModelLayers;
import com.huwng.alterna.entity.wyrm.VinewyrmEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

public class VinewyrmRenderer extends MobRenderer<VinewyrmEntity, VinewyrmRenderState, VinewyrmModel> {
    private static final Identifier TEXTURE = Alterna.id("textures/entity/vinewyrm/vinewyrm.png");
    private static final Identifier GLOW = Alterna.id("textures/entity/vinewyrm/vinewyrm_glow.png");

    public VinewyrmRenderer(EntityRendererProvider.Context context) {
        super(context, new VinewyrmModel(context.bakeLayer(ModModelLayers.VINEWYRM)), 0.8F);
        this.addLayer(new ThroatGlowLayer(this));
    }

    @Override
    public Identifier getTextureLocation(VinewyrmRenderState state) {
        return TEXTURE;
    }

    @Override
    public VinewyrmRenderState createRenderState() {
        return new VinewyrmRenderState();
    }

    @Override
    public void extractRenderState(VinewyrmEntity entity, VinewyrmRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        if (entity.body().placed()) state.wyrm.extract(entity, partialTicks, entity.getPosition(partialTicks));
        state.fins = entity.fins(partialTicks);
        state.jaw = entity.jawOpen(partialTicks);
        state.sac = entity.throatSac(partialTicks);
        state.glow = entity.throatGlow(partialTicks);
        state.clinging = entity.clinging();
    }

    /** The pieces already know where they are in the world. */
    @Override
    protected void setupRotations(VinewyrmRenderState state, PoseStack poseStack, float bodyRot, float entityScale) {
    }

    /** The neck and the tail reach far out of its box. */
    @Override
    protected AABB getBoundingBoxForCulling(VinewyrmEntity entity) {
        return entity.getBoundingBox().inflate(7.0);
    }

    @Override
    protected float getShadowRadius(VinewyrmRenderState state) {
        return state.clinging ? 0.0F : super.getShadowRadius(state);
    }

    /** Smoke lit up from inside while it holds its breath. */
    static class ThroatGlowLayer extends RenderLayer<VinewyrmRenderState, VinewyrmModel> {
        private static final RenderType TYPE = RenderTypes.eyes(GLOW);

        ThroatGlowLayer(RenderLayerParent<VinewyrmRenderState, VinewyrmModel> parent) {
            super(parent);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords, VinewyrmRenderState state, float yRot, float xRot) {
            float g = Mth.clamp(state.glow * (0.8F + 0.2F * Mth.sin(state.ageInTicks * 0.6F)), 0.0F, 1.0F);
            if (g <= 0.02F || state.isInvisible) return;
            collector.order(1).submitModel(this.getParentModel(), state, poseStack, TYPE, lightCoords, OverlayTexture.NO_OVERLAY,
                    ARGB.color((int) (g * 255.0F), 255, 255, 255), null, state.outlineColor, null);
        }
    }
}
