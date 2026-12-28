package com.huwng.alterna.mixin.client;

import com.huwng.alterna.client.frost.BlizzardClient;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.framegraph.FrameGraphBuilder;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Inside the ice cave the haze takes the place of the sky; otherwise its dark half shows through wherever the view ends. */
@Mixin(LevelRenderer.class)
public class BlizzardSkyMixin {
    @Inject(method = "addSkyPass(Lcom/mojang/blaze3d/framegraph/FrameGraphBuilder;Lnet/minecraft/client/renderer/state/level/CameraRenderState;Lcom/mojang/blaze3d/buffers/GpuBufferSlice;Lorg/joml/Matrix4fc;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void alterna$noSkyInTheStorm(FrameGraphBuilder frame, CameraRenderState camera, GpuBufferSlice fog, Matrix4fc view, CallbackInfo ci) {
        if (BlizzardClient.inside(1) > 0.4F) ci.cancel();
    }
}
