package com.huwng.alterna.client.fish;

import com.huwng.alterna.Alterna;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.PufferfishRenderer;
import net.minecraft.client.renderer.entity.state.PufferfishRenderState;
import net.minecraft.resources.Identifier;

/** The Spinehorn uses the pufferfish's three puff stages with its own yellow spiny skin. */
public class SpinehornRenderer extends PufferfishRenderer {
    private static final Identifier TEXTURE = Alterna.id("textures/entity/fish/spinehorn.png");

    public SpinehornRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public Identifier getTextureLocation(PufferfishRenderState state) {
        return TEXTURE;
    }
}
