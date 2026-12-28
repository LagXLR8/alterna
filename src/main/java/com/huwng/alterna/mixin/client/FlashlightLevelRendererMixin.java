package com.huwng.alterna.mixin.client;

import com.huwng.alterna.client.flashlight.FlashlightRenderer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.joml.Matrix4fc;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The world is drawn in one go here: shadow maps of the flashlights right before, their shaders in use meanwhile. */
@Mixin(LevelRenderer.class)
public class FlashlightLevelRendererMixin {
    private static final String EXECUTE = "Lcom/mojang/blaze3d/framegraph/FrameGraphBuilder;execute(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;Lcom/mojang/blaze3d/framegraph/FrameGraphBuilder$Inspector;)V";

    @Inject(method = "renderLevel", at = @At(value = "INVOKE", target = EXECUTE))
    private void alterna$beginFlashlights(GraphicsResourceAllocator allocator, DeltaTracker deltaTracker, boolean outline, CameraRenderState camera, Matrix4fc modelView,
                                          GpuBufferSlice fog, Vector4f fogColor, boolean sky, ChunkSectionsToRender sections, CallbackInfo ci) {
        FlashlightRenderer.begin((LevelRenderer) (Object) this, fog);
    }

    @Inject(method = "renderLevel", at = @At(value = "INVOKE", target = EXECUTE, shift = At.Shift.AFTER))
    private void alterna$endFlashlights(GraphicsResourceAllocator allocator, DeltaTracker deltaTracker, boolean outline, CameraRenderState camera, Matrix4fc modelView,
                                        GpuBufferSlice fog, Vector4f fogColor, boolean sky, ChunkSectionsToRender sections, CallbackInfo ci) {
        FlashlightRenderer.end();
    }
}
