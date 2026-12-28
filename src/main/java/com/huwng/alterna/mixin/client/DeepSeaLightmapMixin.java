package com.huwng.alterna.mixin.client;

import com.huwng.alterna.client.flashlight.FlashlightRenderer;
import com.huwng.alterna.client.water.RiftSea;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The game never lets anything go fully black. Deep in the rift sea it does: the even light that is
 * everywhere, and what is left of the sky, die away with depth. Lamps and night vision still work.
 */
@Mixin(LightmapRenderStateExtractor.class)
public class DeepSeaLightmapMixin {
    @Inject(method = "extract", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/profiling/ProfilerFiller;pop()V"))
    private void alterna$darkenDeepSea(LightmapRenderState state, float partialTicks, CallbackInfo ci) {
        float left = RiftSea.cameraInside() ? RiftSea.lightLeft(Minecraft.getInstance().gameRenderer.getMainCamera().position().y) : 1.0F;
        // never exactly nothing, the shader divides by it
        Vector3f ambient = new Vector3f(state.ambientColor).mul(left).max(new Vector3f(0.0002F));
        float most = ambient.get(ambient.maxComponent());
        float kept = FlashlightRenderer.keepLight(most, left, state.brightness);
        if (left >= 1.0F) return;
        state.ambientColor = kept > most ? new Vector3f(kept) : ambient;
        state.skyFactor *= left;
    }
}
