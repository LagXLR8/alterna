package com.huwng.alterna.client.fish;

import com.huwng.alterna.entity.fish.SwimAnim;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

/**
 * One renderer for all the Fungite Bay fish. Motion comes from the entity's SwimAnim (smoothed phase,
 * turn bend and pitch), so nothing is derived from raw per-frame velocity: no twitching. Optional
 * full-bright glow layer for spots / lures.
 */
public class BayFishRenderer<T extends Mob> extends MobRenderer<T, BayFishRenderState, EntityModel<BayFishRenderState>> {
    private final Identifier texture;
    private final float rollAmount;
    private float cull;
    private final @Nullable Consumer<StateFiller<T>> extra;

    /** Hook for species-specific state (gliding, jaw, puff...). */
    public record StateFiller<T>(T entity, BayFishRenderState state, float partialTicks) {}

    public BayFishRenderer(EntityRendererProvider.Context context, EntityModel<BayFishRenderState> model, Identifier texture,
                           @Nullable Identifier glowTexture, float shadow, float rollAmount, @Nullable Consumer<StateFiller<T>> extra) {
        super(context, model, shadow);
        this.texture = texture;
        this.rollAmount = rollAmount;
        this.extra = extra;
        if (glowTexture != null) {
            final RenderType glow = RenderTypes.eyes(glowTexture);
            this.addLayer(new EyesLayer<>(this) {
                @Override
                public RenderType renderType() {
                    return glow;
                }

                @Override
                public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, BayFishRenderState state, float yRot, float xRot) {
                    if (state.glowing) super.submit(poseStack, collector, light, state, yRot, xRot);
                }
            });
        }
    }

    /** Grow the frustum-culling box for bodies much longer/wider than the hitbox. */
    public BayFishRenderer<T> withCull(float inflate) {
        this.cull = inflate;
        return this;
    }

    @Override
    protected net.minecraft.world.phys.AABB getBoundingBoxForCulling(T entity) {
        net.minecraft.world.phys.AABB box = super.getBoundingBoxForCulling(entity);
        return this.cull > 0.0F ? box.inflate(this.cull, this.cull * 0.4F, this.cull) : box;
    }

    @Override
    public Identifier getTextureLocation(BayFishRenderState state) {
        return this.texture;
    }

    @Override
    public BayFishRenderState createRenderState() {
        return new BayFishRenderState();
    }

    @Override
    public void extractRenderState(T entity, BayFishRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        if (entity instanceof SwimAnim.Holder h) {
            SwimAnim a = h.swimAnim();
            state.swim = a.phase(partialTicks);
            state.bend = a.bend(partialTicks);
            state.pitch = a.pitch(partialTicks);
        } else {
            state.swim = state.ageInTicks * 0.3F;
        }
        state.glowing = true;
        if (this.extra != null) this.extra.accept(new StateFiller<>(entity, state, partialTicks));
    }

    @Override
    protected void setupRotations(BayFishRenderState state, PoseStack poseStack, float bodyRot, float entityScale) {
        super.setupRotations(state, poseStack, bodyRot, entityScale);
        if (state.isInWater || state.gliding) {
            poseStack.mulPose(Axis.XP.rotationDegrees(state.pitch));
            // bank into turns
            poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.clamp(state.bend * this.rollAmount, -30.0F, 30.0F)));
        } else {
            // flopping on land
            poseStack.translate(0.1F, 0.1F, -0.1F);
            poseStack.mulPose(Axis.ZP.rotationDegrees(90.0F));
            poseStack.mulPose(Axis.YP.rotationDegrees(15.0F * Mth.sin(state.swim)));
        }
    }
}
