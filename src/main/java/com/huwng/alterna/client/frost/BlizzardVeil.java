package com.huwng.alterna.client.frost;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.block.frost.StormCave;
import com.huwng.alterna.client.water.RiftSea;
import com.huwng.alterna.client.water.ShaderPacks;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.OptionalInt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

/** Draws the storm into the ice cave, and only there (core/blizzard_veil.fsh). */
@EventBusSubscriber(modid = Alterna.MODID, value = Dist.CLIENT)
public final class BlizzardVeil {
    private static final int INFO_SIZE = new Std140SizeCalculator().putVec4().putVec4().putVec4().putVec4().get();
    /** Further away than this nothing of it is seen. */
    private static final double REACH = 700;

    private static @Nullable RenderPipeline pipeline;
    private static @Nullable MappableRingBuffer info;

    /** The first of the two passes for a diver; the second lays gusts of snow over the surface itself. */
    private static boolean behindWater;

    private BlizzardVeil() {}

    @SubscribeEvent
    public static void onRegisterPipelines(RegisterRenderPipelinesEvent event) {
        pipeline = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET, RenderPipelines.GLOBALS_SNIPPET)
                .withLocation(Alterna.id("pipeline/blizzard_veil"))
                .withVertexShader(Alterna.id("core/rift_fog"))
                .withFragmentShader(Alterna.id("core/blizzard_veil"))
                .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
                .withUniform("BlizzardVeilInfo", UniformType.UNIFORM_BUFFER)
                .withSampler("DepthSampler")
                .withCull(false)
                .build();
        event.registerPipeline(pipeline);
    }

    /** For a diver who looks up it lies behind the surface, so it has to be there before the water is drawn. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onAfterOpaque(RenderLevelStageEvent.AfterOpaqueFeatures event) {
        if (ShaderPacks.active() || !RiftSea.cameraInside()) return;
        behindWater = true;
        draw(event.getModelViewMatrix(), false);
        behindWater = false;
    }

    /** After the water and the dark at the end of the rift, before the flakes. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onAfterTranslucent(RenderLevelStageEvent.AfterTranslucentBlocks event) {
        if (!ShaderPacks.active()) draw(event.getModelViewMatrix(), false);
    }

    /** The clouds of the sky come later and would hang in front of it. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onAfterWeather(RenderLevelStageEvent.AfterWeather event) {
        if (!ShaderPacks.active() && !RiftSea.cameraInside()) draw(event.getModelViewMatrix(), true);
    }

    /** A shader pack finishes its picture first. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAfterLevel(RenderLevelStageEvent.AfterLevel event) {
        if (ShaderPacks.active() && !RiftSea.cameraInside()) draw(event.getModelViewMatrix(), false);
    }

    private static void draw(Matrix4fc modelView, boolean clouds) {
        Minecraft mc = Minecraft.getInstance();
        if (pipeline == null || mc.level == null || mc.player == null) return;
        StormCave cave = StormCave.of(mc.player);
        Vec3 cam = mc.gameRenderer.getMainCamera().position();
        double in = cave.in(cam.x, cam.z), aside = cave.aside(cam.x, cam.z);
        if (!cave.exists() || Math.abs(in) > REACH || Math.abs(aside) > REACH || cam.y > 0) return;
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vector3f color = BlizzardClient.color();
        Vec3 blown = BlizzardClient.blown(partial);
        if (info == null) info = new MappableRingBuffer(() -> "Blizzard Veil Info", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_MAP_WRITE, INFO_SIZE);
        info.rotate();
        try (GpuBuffer.MappedView view = RenderSystem.getDevice().createCommandEncoder().mapBuffer(info.currentBuffer(), false, true)) {
            Std140Builder.intoBuffer(view.data()).putVec4(new Vector4f(cave.dx(), cave.dz(), (float) in, (float) aside))
                    .putVec4(new Vector4f((float) (cam.y - RiftSea.SURFACE), BlizzardClient.viewLow(partial), BlizzardClient.viewHigh(partial), RiftSea.cameraInside() ? -RiftSea.viewDistance(cam.y) : BlizzardClient.start(partial)))
                    .putVec4(new Vector4f(color, clouds ? -1.0F : RiftSea.cameraInside() && !behindWater ? 0.62F : 1.0F))
                    .putVec4(new Vector4f((float) Mth.positiveModulo(cam.x - blown.x, 3840.0), (float) cam.y + 2000.0F, (float) Mth.positiveModulo(cam.z - blown.z, 3840.0), (float) cam.y));
        }
        var transforms = RenderSystem.getDynamicUniforms().writeTransform(new Matrix4f(modelView), new Vector4f(1.0F), new Vector3f(), new Matrix4f());
        RenderTarget main = mc.getMainRenderTarget();
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Blizzard Veil", main.getColorTextureView(), OptionalInt.empty())) {
            pass.setPipeline(pipeline);
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("DynamicTransforms", transforms);
            pass.setUniform("BlizzardVeilInfo", info.currentBuffer());
            pass.bindTexture("DepthSampler", main.getDepthTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            pass.draw(0, 3);
        }
    }
}
