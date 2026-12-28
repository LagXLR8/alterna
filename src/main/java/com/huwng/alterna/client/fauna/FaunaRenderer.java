package com.huwng.alterna.client.fauna;

import com.huwng.alterna.Alterna;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.BiFunction;
import java.util.function.Function;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Mob;

/** Solid cubes, then the glowing pixels, then the see-through cubes. */
abstract class FaunaRenderer<T extends Mob, S extends LivingEntityRenderState, M extends FaunaModel<S>> extends MobRenderer<T, S, M> {
    private final Identifier texture;
    private final float size;
    /** The glowing pixels; may be another picture for the young. */
    RenderType glow;

    /** @param size  how big the model stands in the world, 1 = as drawn
     *  @param lit   the see-through parts shine by themselves */
    FaunaRenderer(EntityRendererProvider.Context context, ModelLayerLocation layer, BiFunction<ModelPart, Boolean, M> model, String name, float shadow, float size, boolean clear, boolean lit) {
        super(context, model.apply(context.bakeLayer(layer), false), shadow);
        this.texture = Alterna.id("textures/entity/" + name + "/" + name + ".png");
        this.size = size;
        this.glow = RenderTypes.eyes(Alterna.id("textures/entity/" + name + "/" + name + "_glow.png"));
        this.addLayer(new EyesLayer<S, M>(this) {
            @Override
            public RenderType renderType() {
                return FaunaRenderer.this.glow;
            }
        });
        if (clear) this.addLayer(new Clear<>(this, model.apply(context.bakeLayer(layer), true), this::getTextureLocation, lit));
    }

    @Override
    public Identifier getTextureLocation(S state) {
        return this.texture;
    }

    @Override
    protected void scale(S state, PoseStack pose) {
        pose.scale(this.size, this.size, this.size);
    }

    private static final class Clear<S extends LivingEntityRenderState, M extends FaunaModel<S>> extends RenderLayer<S, M> {
        private final M model;
        private final Function<S, Identifier> texture;
        private final boolean lit;

        Clear(FaunaRenderer<?, S, M> renderer, M model, Function<S, Identifier> texture, boolean lit) {
            super(renderer);
            this.model = model;
            this.texture = texture;
            this.lit = lit;
        }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector out, int light, S state, float yRot, float xRot) {
            if (state.isInvisible) return;
            out.order(2).submitModel(this.model, state, pose, RenderTypes.entityTranslucent(this.texture.apply(state)), this.lit ? 0xF000F0 : light,
                    LivingEntityRenderer.getOverlayCoords(state, 0.0F), state.outlineColor, null);
        }
    }
}
