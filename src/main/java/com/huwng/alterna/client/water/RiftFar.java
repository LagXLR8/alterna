package com.huwng.alterna.client.water;

import com.huwng.alterna.Alterna;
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
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

/**
 * The rift is deeper than most people see far: with a short render distance the sky shows behind the last chunks where there
 * would be rock. This stands a wall of haze at the edge of the view, up to the rim of the rift (core/rift_far.fsh); above that
 * the real sky stays.
 */
@EventBusSubscriber(modid = Alterna.MODID, value = Dist.CLIENT)
public final class RiftFar {
    private static final int INFO_SIZE = new Std140SizeCalculator().putVec4().putVec4().putVec4().putVec4().get();
    /** A column whose highest block is below this is open rift. */
    private static final int OPEN_BELOW = -40;

    private static @Nullable RenderPipeline pipeline;
    private static @Nullable MappableRingBuffer info;
    private static @Nullable ClientLevel seen;
    /** How much of it there is, this tick and the last; and the height of the land around the rift. */
    private static float now, before, rim = 66.0F;
    private static boolean open;
    /** Below this no sky belongs into the view at all, whatever is overhead: the bays reach far in under the rock. */
    private static final double UNDER_GROUND = -20.0;
    /** How much of the ceiling of a bay is over the camera; from under one no sky is seen along the rift. */
    private static float roof;
    /** Which way the rift runs, as a vector of twice the angle, and how much of the edge of the view is open rift. */
    private static float runX, runZ, wide;

    private RiftFar() {}

    @SubscribeEvent
    public static void onRegisterPipelines(RegisterRenderPipelinesEvent event) {
        pipeline = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET, RenderPipelines.GLOBALS_SNIPPET)
                .withLocation(Alterna.id("pipeline/rift_far"))
                .withVertexShader(Alterna.id("core/rift_fog"))
                .withFragmentShader(Alterna.id("core/rift_far"))
                .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
                .withUniform("RiftFarInfo", UniformType.UNIFORM_BUFFER)
                .withSampler("DepthSampler")
                .withCull(false)
                .build();
        event.registerPipeline(pipeline);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        before = now;
        if (level == null || mc.player == null || level.dimension() != Level.OVERWORLD) {
            now = before = 0.0F;
            seen = null;
            return;
        }
        boolean fresh = level != seen;
        if (fresh || mc.player.tickCount % 10 == 0) look(level, mc.gameRenderer.getMainCamera().position(), reach(mc), fresh);
        seen = level;
        now = Mth.clamp(now + (open ? 0.05F : -0.05F), 0.0F, 1.0F);
    }

    /** Looks at the heights of the land around: is the rift open here, and how high is its rim. */
    private static void look(ClientLevel level, Vec3 cam, float reach, boolean fresh) {
        int deep = 0, count = 0, close = 0, covered = 0;
        double sum = 0.0;
        for (int i = 0; i < 48; i++) {
            double turn = i * 2.39996, far = i < 24 ? 3.0 * i : reach * (0.25 + 0.65 * (i - 24) / 24.0);
            int x = Mth.floor(cam.x + Math.cos(turn) * far), z = Mth.floor(cam.z + Math.sin(turn) * far);
            if (!level.hasChunk(x >> 4, z >> 4)) continue;
            int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
            if (y <= level.getMinY()) continue; // not there yet
            if (i < 10) {
                close++;
                if (y > cam.y + 20.0) covered++;
            }
            if (y < OPEN_BELOW) {
                if (i < 24) deep++;
            } else if (y > 30) {
                sum += Math.min(y, 140);
                count++;
            }
        }
        open = deep >= 2 || cam.y < UNDER_GROUND;
        float along = 0.0F, across = 0.0F, east = 0.0F, south = 0.0F;
        int gaps = 0, known = 0;
        for (int i = 0; i < 96; i++) {
            double turn = (i % 32) * Math.PI / 16.0, far = reach * (0.5 + 0.2 * (i / 32));
            int x = Mth.floor(cam.x + Math.cos(turn) * far), z = Mth.floor(cam.z + Math.sin(turn) * far);
            if (!level.hasChunk(x >> 4, z >> 4)) continue;
            int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
            if (y <= level.getMinY()) continue;
            known++;
            if (y >= OPEN_BELOW) continue;
            gaps++;
            along += (float) Math.cos(turn * 2.0);
            across += (float) Math.sin(turn * 2.0);
            east += (float) Math.cos(turn);
            south += (float) Math.sin(turn);
        }
        float share = fresh ? 1.0F : 0.12F;
        if (close > 0) roof += (covered / (float) close - roof) * share;
        if (known > 24) {
            // open on one side only: that is the way out into the rift, not the way it runs
            float both = 1.0F - Mth.sqrt(east * east + south * south) / Math.max(gaps, 1);
            runX += (along * both / Math.max(gaps, 1) - runX) * share;
            runZ += (across * both / Math.max(gaps, 1) - runZ) * share;
            wide += (gaps / (float) known - wide) * share;
        }
        if (count >= 4) rim += ((float) (sum / count) - rim) * share;
    }

    private static float reach(Minecraft mc) {
        return mc.options.getEffectiveRenderDistance() * 16.0F;
    }

    @SubscribeEvent
    public static void onAfterTranslucent(RenderLevelStageEvent.AfterTranslucentBlocks event) {
        if (!ShaderPacks.active()) draw(event.getModelViewMatrix(), false);
    }

    /** The clouds are drawn after everything else and would hang in front of the wall. */
    @SubscribeEvent
    public static void onAfterWeather(RenderLevelStageEvent.AfterWeather event) {
        if (!ShaderPacks.active()) draw(event.getModelViewMatrix(), true);
    }

    /** A shader pack finishes its picture first. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAfterLevel(RenderLevelStageEvent.AfterLevel event) {
        if (ShaderPacks.active()) draw(event.getModelViewMatrix(), false);
    }

    private static void draw(Matrix4fc modelView, boolean clouds) {
        Minecraft mc = Minecraft.getInstance();
        float strength = Mth.lerp(mc.getDeltaTracker().getGameTimeDeltaPartialTick(false), before, now);
        // the blizzard of the ice cave has been laid over this by then
        if (clouds) strength *= 1.0F - com.huwng.alterna.client.frost.BlizzardClient.inside(1.0F);
        if (pipeline == null || strength <= 0.0F || mc.level == null || RiftSea.cameraInside()) return;
        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 cam = camera.position();
        int sky = camera.attributeProbe().getValue(EnvironmentAttributes.SKY_COLOR, 1.0F);
        Vector3f light = new Vector3f(ARGB.redFloat(sky), ARGB.greenFloat(sky), ARGB.blueFloat(sky));
        // rock in the shade: the sky's color, but grayer the brighter it is
        float gray = (light.x + light.y + light.z) / 3.0F;
        light.lerp(new Vector3f(gray), 0.35F);
        Vector3f high = new Vector3f(light).mul(0.80F), low = new Vector3f(light).mul(0.085F).add(0.004F, 0.007F, 0.009F);
        double run = Math.atan2(runZ, runX) * 0.5;
        if (info == null) info = new MappableRingBuffer(() -> "Rift Far Info", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_MAP_WRITE, INFO_SIZE);
        info.rotate();
        try (GpuBuffer.MappedView view = RenderSystem.getDevice().createCommandEncoder().mapBuffer(info.currentBuffer(), false, true)) {
            Std140Builder.intoBuffer(view.data()).putVec4(new Vector4f(high, clouds ? -strength : strength)).putVec4(new Vector4f(low, reach(mc)))
                    .putVec4(new Vector4f((float) Mth.positiveModulo(cam.x, 7168.0), (float) cam.y, (float) Mth.positiveModulo(cam.z, 7168.0), rim + 120.0F * roof))
                    .putVec4(new Vector4f((float) Math.cos(run), (float) Math.sin(run), Mth.clamp(Mth.sqrt(runX * runX + runZ * runZ) * 1.6F, 0.0F, 1.0F) * (1.0F - roof), wide * (1.0F - roof)));
        }
        var transforms = RenderSystem.getDynamicUniforms().writeTransform(new Matrix4f(modelView), new Vector4f(1.0F), new Vector3f(), new Matrix4f());
        RenderTarget main = mc.getMainRenderTarget();
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Rift Far", main.getColorTextureView(), OptionalInt.empty())) {
            pass.setPipeline(pipeline);
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("DynamicTransforms", transforms);
            pass.setUniform("RiftFarInfo", info.currentBuffer());
            pass.bindTexture("DepthSampler", main.getDepthTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            pass.draw(0, 3);
        }
    }
}
