package com.huwng.alterna.mixin.client;

import com.huwng.alterna.client.BayLight;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lights the bays through their own lamps instead of through everything on screen, see {@link BayLight}. */
@Mixin(LightmapRenderStateExtractor.class)
public class BayLightmapMixin {
    @Inject(method = "extract", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/profiling/ProfilerFiller;pop()V"))
    private void alterna$bayLight(LightmapRenderState state, float partialTicks, CallbackInfo ci) {
        state.blockFactor *= BayLight.boost(partialTicks);
    }
}
