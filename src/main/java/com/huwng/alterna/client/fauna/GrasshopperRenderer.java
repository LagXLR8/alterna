package com.huwng.alterna.client.fauna;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.client.ModModelLayers;
import com.huwng.alterna.entity.burrow.GrasshopperEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public class GrasshopperRenderer extends MobRenderer<GrasshopperEntity, CritterRenderState, GrasshopperModel> {
    private static final Identifier GREEN = Alterna.id("textures/entity/grasshopper/grasshopper_0.png"), TAN = Alterna.id("textures/entity/grasshopper/grasshopper_1.png");
    private final float size;

    private GrasshopperRenderer(EntityRendererProvider.Context context, float shadow, float size) {
        super(context, new GrasshopperModel(context.bakeLayer(ModModelLayers.GRASSHOPPER)), shadow);
        this.size = size;
    }

    public static GrasshopperRenderer small(EntityRendererProvider.Context context) {
        return new GrasshopperRenderer(context, 0.16F, 0.5F);
    }

    public static GrasshopperRenderer giant(EntityRendererProvider.Context context) {
        return new GrasshopperRenderer(context, 0.6F, 2.0F);
    }

    @Override
    public Identifier getTextureLocation(CritterRenderState s) {
        return s.variant == 0 ? GREEN : TAN;
    }

    @Override
    protected void scale(CritterRenderState s, PoseStack pose) {
        pose.scale(this.size, this.size, this.size);
    }

    @Override
    protected float getFlipDegrees() {
        return 180.0F;
    }

    @Override
    public CritterRenderState createRenderState() {
        return new CritterRenderState();
    }

    @Override
    public void extractRenderState(GrasshopperEntity e, CritterRenderState s, float partial) {
        super.extractRenderState(e, s, partial);
        s.variant = e.variant();
        s.air = e.airAnim.get(partial);
        s.pitch = e.pitchAnim.get(partial);
        s.kick = e.kickAnim.get(partial);
    }
}
