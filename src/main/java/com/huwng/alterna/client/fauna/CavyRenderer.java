package com.huwng.alterna.client.fauna;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.client.ModModelLayers;
import com.huwng.alterna.entity.burrow.CavyEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public class CavyRenderer extends MobRenderer<CavyEntity, CritterRenderState, CavyModel> {
    private static final Identifier[] TEXTURES = new Identifier[CavyEntity.VARIANTS];

    static {
        for (int i = 0; i < TEXTURES.length; i++) TEXTURES[i] = Alterna.id("textures/entity/cavy/cavy_" + i + ".png");
    }

    public CavyRenderer(EntityRendererProvider.Context context) {
        super(context, new CavyModel(context.bakeLayer(ModModelLayers.CAVY)), 0.28F);
    }

    @Override
    public Identifier getTextureLocation(CritterRenderState s) {
        return TEXTURES[s.variant];
    }

    @Override
    protected void scale(CritterRenderState s, PoseStack pose) {
        float k = s.isBaby ? 0.6F : 1.12F;
        pose.scale(k, k, k);
    }

    @Override
    protected float getShadowRadius(CritterRenderState s) {
        return super.getShadowRadius(s) * (s.isBaby ? 0.55F : 1.0F);
    }

    @Override
    public CritterRenderState createRenderState() {
        return new CritterRenderState();
    }

    @Override
    public void extractRenderState(CavyEntity e, CritterRenderState s, float partial) {
        super.extractRenderState(e, s, partial);
        s.variant = e.variant();
        s.air = e.airAnim.get(partial);
        s.nibble = e.nibbleAnim.get(partial);
        s.rest = e.restAnim.get(partial);
    }
}
