package com.huwng.alterna.client.water;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.client.flashlight.FlashlightRenderer;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import java.util.OptionalInt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.Level;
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

/**
 * Makes the rift sea murky seen from above. The game knows no fog between a camera in the air and
 * things under water, so the surface is drawn once more, right before the real water: every pixel
 * of it looks up how much water, and how much silt in it, lies behind it and fades the scene there
 * accordingly. A diver in the clear water looks down into the silt the same way: the game's fog is
 * alike in all directions, so what lies in the murk further down is laid over the picture on top.
 *
 * A shader pack draws water its own way and ignores the game's fog, so with one in use all of it,
 * the view of a diver included, is laid over the finished picture instead.
 */
@EventBusSubscriber(modid = Alterna.MODID, value = Dist.CLIENT)
public final class RiftSeaRenderer {
    private static final VertexFormat FORMAT = VertexFormat.builder().add("Position", VertexFormatElement.POSITION).add("UV2", VertexFormatElement.UV2).build();
    private static final int INFO_SIZE = new Std140SizeCalculator().putVec4().putVec4().putVec4().get();
    /** Further up than this the sea is out of any render distance. */
    private static final float MAX_HEIGHT = 300.0F;
    /** Over a finished picture some of the water's own surface has to stay visible, and nothing brightens it afterwards. */
    private static final float PACK_STRENGTH = 0.86F, PACK_DEEP = 0.75F;

    private static @Nullable RenderPipeline above, inside;
    private static @Nullable MappableRingBuffer info;
    private static @Nullable GpuBuffer surface;
    private static @Nullable TextureTarget opaque;
    private static @Nullable ClientLevel seen;
    private static final RiftSeaMesh MESH = new RiftSeaMesh();
    private static int quads;
    private static boolean pending;

    private RiftSeaRenderer() {
    }

    @SubscribeEvent
    public static void onRegisterPipelines(RegisterRenderPipelinesEvent event) {
        // Both read the depth of the scene, so neither can have it attached: no depth state, the
        // shaders compare for themselves.
        above = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET, RenderPipelines.GLOBALS_SNIPPET)
                .withLocation(Alterna.id("pipeline/rift_sea"))
                .withVertexShader(Alterna.id("core/rift_sea"))
                .withFragmentShader(Alterna.id("core/rift_sea"))
                .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                .withVertexFormat(FORMAT, VertexFormat.Mode.QUADS)
                .withUniform("RiftSeaInfo", UniformType.UNIFORM_BUFFER)
                .withSampler("DepthSampler")
                .withSampler("Sampler2")
                .withCull(false)
                .build();
        event.registerPipeline(above);
        inside = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET, RenderPipelines.GLOBALS_SNIPPET)
                .withLocation(Alterna.id("pipeline/rift_sea_inside"))
                .withVertexShader(Alterna.id("core/rift_fog"))
                .withFragmentShader(Alterna.id("core/rift_sea_inside"))
                .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
                .withUniform("RiftSeaInfo", UniformType.UNIFORM_BUFFER)
                .withSampler("DepthSampler")
                .withCull(false)
                .build();
        event.registerPipeline(inside);
    }

    @SubscribeEvent
    public static void onAfterSky(RenderLevelStageEvent.AfterSky event) {
        // Sun and moon know no fog and would shine down through hundreds of blocks of water.
        if (ShaderPacks.active() || !RiftSea.cameraInside()) return;
        Minecraft mc = Minecraft.getInstance();
        Vector3f color = RiftSea.colorInside(mc.gameRenderer.getMainCamera().position().y);
        RenderSystem.getDevice().createCommandEncoder().clearColorTexture(mc.getMainRenderTarget().getColorTexture(), ARGB.colorFromFloat(1.0F, color.x, color.y, color.z));
    }

    @SubscribeEvent
    public static void onAfterOpaque(RenderLevelStageEvent.AfterOpaqueFeatures event) {
        pending = false;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || level.dimension() != Level.OVERWORLD) return;
        Vec3 cam = mc.gameRenderer.getMainCamera().position();
        if (cam.y <= RiftSea.SURFACE || cam.y > RiftSea.SURFACE + MAX_HEIGHT || RiftSea.cameraInside()) return;
        if (level != seen) {
            seen = level;
            MESH.clear();
        }
        MESH.update(level, cam.x, cam.z, Math.min(16, mc.options.getEffectiveRenderDistance()));
        if (MESH.dirty) rebuild();
        if (quads == 0) return;
        RenderTarget main = mc.getMainRenderTarget();
        if (ShaderPacks.active()) {
            if (opaque == null) opaque = new TextureTarget("Rift Sea Depth", main.width, main.height, true);
            else if (opaque.width != main.width || opaque.height != main.height) opaque.resize(main.width, main.height);
            opaque.copyDepthFrom(main);
            pending = true;
        } else {
            drawAbove(mc, cam, event.getModelViewMatrix(), main.getDepthTextureView(), 1.0F, RiftSea.DEEP);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH) // under the beams of flashlights
    public static void onAfterLevelFirst(RenderLevelStageEvent.AfterLevel event) {
        if (ShaderPacks.active() || !RiftSea.cameraInside()) return;
        Minecraft mc = Minecraft.getInstance();
        drawInside(mc, mc.gameRenderer.getMainCamera().position(), event.getModelViewMatrix(), 0.0F);
    }

    @SubscribeEvent(priority = EventPriority.HIGH) // flashlights light what this leaves of the picture
    public static void onAfterLevel(RenderLevelStageEvent.AfterLevel event) {
        if (!ShaderPacks.active()) return;
        Minecraft mc = Minecraft.getInstance();
        Vec3 cam = mc.gameRenderer.getMainCamera().position();
        if (RiftSea.cameraInside()) drawInside(mc, cam, event.getModelViewMatrix(), 1.0F + RiftSea.packDark(cam.y) - FlashlightRenderer.darkLeftToOverlay());
        else if (pending && opaque != null) drawAbove(mc, cam, event.getModelViewMatrix(), opaque.getDepthTextureView(), PACK_STRENGTH, PACK_DEEP);
        pending = false;
    }

    private static void rebuild() {
        try (ByteBufferBuilder bytes = new ByteBufferBuilder(1 << 16)) {
            BufferBuilder builder = new BufferBuilder(bytes, VertexFormat.Mode.QUADS, FORMAT);
            quads = MESH.build((x, z, block, sky) -> builder.addVertex(x, 0.0F, z).setUv2(block, sky));
            try (MeshData data = builder.build()) {
                if (surface != null) surface.close();
                surface = data == null ? null : RenderSystem.getDevice().createBuffer(() -> "Rift Sea Surface", GpuBuffer.USAGE_VERTEX, data.vertexBuffer());
            }
        }
    }

    private static GpuBuffer writeInfo(Vector4f a, Vector4f b, Vector4f c) {
        if (info == null) info = new MappableRingBuffer(() -> "Rift Sea Info", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_MAP_WRITE, INFO_SIZE);
        info.rotate();
        try (GpuBuffer.MappedView view = RenderSystem.getDevice().createCommandEncoder().mapBuffer(info.currentBuffer(), false, true)) {
            Std140Builder.intoBuffer(view.data()).putVec4(a).putVec4(b).putVec4(c);
        }
        return info.currentBuffer();
    }

    private static void drawAbove(Minecraft mc, Vec3 cam, Matrix4fc modelView, GpuTextureView depth, float strength, float deep) {
        if (above == null || surface == null) return;
        if (strength < 0.01F) return;
        GpuBuffer uniforms = writeInfo(
                new Vector4f((float) (MESH.originX - cam.x), (float) (RiftSea.SURFACE - cam.y), (float) (MESH.originZ - cam.z), strength),
                new Vector4f(RiftSea.hue(), deep),
                new Vector4f((float) (RiftSea.CLEAR_TO - cam.y), RiftSea.MURK_FALLOFF, RiftSea.SILT, RiftSea.haze()));
        var transforms = RenderSystem.getDynamicUniforms().writeTransform(new Matrix4f(modelView), new Vector4f(1.0F), new Vector3f(), new Matrix4f());
        RenderSystem.AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS);
        GpuBuffer indexBuffer = indices.getBuffer(6 * quads);
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Rift Sea", mc.getMainRenderTarget().getColorTextureView(), OptionalInt.empty())) {
            pass.setPipeline(above);
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("DynamicTransforms", transforms);
            pass.setUniform("RiftSeaInfo", uniforms);
            pass.bindTexture("DepthSampler", depth, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            pass.bindTexture("Sampler2", mc.gameRenderer.levelLightmap(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            pass.setVertexBuffer(0, surface);
            pass.setIndexBuffer(indexBuffer, indices.type());
            pass.drawIndexed(0, 0, 6 * quads, 1);
        }
    }

    /** fog is 1 where the game's own is missing from the picture, and more where the picture has to be darker altogether. */
    private static void drawInside(Minecraft mc, Vec3 cam, Matrix4fc modelView, float fog) {
        if (inside == null) return;
        Vector3f below = RiftSea.colorInside(Math.min(cam.y, RiftSea.CLEAR_TO) - RiftSea.MURK_FALLOFF);
        GpuBuffer uniforms = writeInfo(
                new Vector4f(below, (float) (RiftSea.SURFACE - cam.y)),
                new Vector4f(RiftSea.colorInside(cam.y), RiftSea.viewDistance(cam.y)),
                new Vector4f((float) (RiftSea.CLEAR_TO - cam.y), RiftSea.MURK_FALLOFF, RiftSea.SILT, fog));
        var transforms = RenderSystem.getDynamicUniforms().writeTransform(new Matrix4f(modelView), new Vector4f(1.0F), new Vector3f(), new Matrix4f());
        RenderTarget main = mc.getMainRenderTarget();
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Rift Sea Diver", main.getColorTextureView(), OptionalInt.empty())) {
            pass.setPipeline(inside);
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("DynamicTransforms", transforms);
            pass.setUniform("RiftSeaInfo", uniforms);
            pass.bindTexture("DepthSampler", main.getDepthTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            pass.draw(0, 3);
        }
    }
}
