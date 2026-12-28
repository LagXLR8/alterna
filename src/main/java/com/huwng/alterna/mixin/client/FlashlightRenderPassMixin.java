package com.huwng.alterna.mixin.client;

import com.huwng.alterna.client.flashlight.FlashlightRenderer;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderPass;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** While the shaders of the world are swapped, whoever picks one gets the flashlights along with it. */
@Mixin(RenderPass.class)
public class FlashlightRenderPassMixin {
    @Inject(method = "setPipeline", at = @At("TAIL"))
    private void alterna$bindFlashlights(RenderPipeline pipeline, CallbackInfo ci) {
        FlashlightRenderer.bind((RenderPass) (Object) this);
    }
}
