package com.huwng.alterna.client.scanner;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** The look of {@link ScanOverlayLayer} for creatures that are drawn without a model. */
public final class ScanGlow {
    private ScanGlow() {}

    public static float strength(Entity entity, float partialTick) {
        LivingEntityRenderState state = new LivingEntityRenderState();
        Vec3 at = entity.getPosition(partialTick);
        state.entityType = entity.getType();
        state.x = at.x;
        state.y = at.y;
        state.z = at.z;
        return ScannerClient.overlayStrengthFor(state);
    }

    public static RenderType type(float age) {
        return RenderTypes.energySwirl(ScanOverlayLayer.TEXTURE, age * 0.003F % 1.0F, -age * 0.02F % 1.0F);
    }

    /** Tint for that strength. */
    public static int color(float strength) {
        int c = (int) (Mth.clamp(strength, 0.0F, 1.0F) * 255);
        return ARGB.color(255, (int) (c * 0.35F), (int) (c * 0.9F), c);
    }
}
