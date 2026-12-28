package com.huwng.alterna.client.water;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.Config;
import com.huwng.alterna.worldgen.FungiteBay;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.NativeImage;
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
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

/**
 * Daylight in the upper water of the rift sea, for a diver: the sun breaking through the waves on
 * the surface, the glow around it, and shafts of light below. The shader walks along the view of
 * every pixel and adds up the light it crosses. Out at sea light comes in only where the sky really
 * shines on the surface, so there is none under ledges and bridges; the Fungite Bay has a roof but
 * is bright as day, so there it comes in everywhere, at all hours. A small map of that around the
 * camera is read from the blocks and handed to the shader.
 */
@EventBusSubscriber(modid = Alterna.MODID, value = Dist.CLIENT)
public final class LightRays {
    /** Overall strength at noon, and what the moon gives compared to that. */
    private static final float STRENGTH = 0.95F, MOON = 0.08F, BAY = 0.80F;
    private static final float RED = 0.62F, GREEN = 1.0F, BLUE = 0.95F;
    private static final float BAY_RED = 0.66F, BAY_GREEN = 1.0F, BAY_BLUE = 0.86F;
    /** Depth over which the shafts fade, and where nothing is left of them. */
    private static final float FALLOFF = 26.0F, DEEPEST = 90.0F;
    /** No shafts further away than this, even where the water is clearer. */
    private static final float FURTHEST = 44.0F;
    /** They never lean further than this many blocks per block of depth, however low the sun. */
    private static final float STEEPEST = 0.45F;
    /** How far they lean at noon, so that one need not look straight up to see where they come from. */
    private static final float NOON_X = 0.18F, NOON_Z = 0.36F;

    /** The map: cells along each side, blocks per cell. It wraps around, so nothing moves with the camera. */
    private static final int CELLS = 128, CELL = 2, CELLS_PER_TICK = 512;
    private static final int INFO_SIZE = new Std140SizeCalculator().putVec4().putVec4().putVec4().putVec4().get();

    private static @Nullable RenderPipeline shafts, light;
    private static @Nullable TextureTarget half;
    private static @Nullable MappableRingBuffer info;
    private static @Nullable DynamicTexture sky;
    private static @Nullable ClientLevel seen;
    private static final BlockPos.MutableBlockPos POS = new BlockPos.MutableBlockPos();
    private static int cursor, lastX, lastZ;
    private static boolean fresh = true;

    private LightRays() {
    }

    @SubscribeEvent
    public static void onRegisterPipelines(RegisterRenderPipelinesEvent event) {
        shafts = builder("rift_rays").build();
        event.registerPipeline(shafts);
        light = builder("rift_light").withColorTargetState(new ColorTargetState(BlendFunction.ADDITIVE)).withSampler("RaysSampler").build();
        event.registerPipeline(light);
    }

    static RenderPipeline.Builder builder(String name) {
        return RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET, RenderPipelines.GLOBALS_SNIPPET)
                .withLocation(Alterna.id("pipeline/" + name))
                .withVertexShader(Alterna.id("core/rift_fog"))
                .withFragmentShader(Alterna.id("core/" + name))
                .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
                .withUniform("RiftRaysInfo", UniformType.UNIFORM_BUFFER)
                .withSampler("DepthSampler")
                .withSampler("SkySampler")
                .withCull(false);
    }

    private static boolean reach(Vec3 cam) {
        return Config.LIGHT_RAYS.get() && RiftSea.cameraInside() && cam.y > RiftSea.SURFACE - DEEPEST;
    }

    /** Keeps the map of the sky over the sea up to date around the camera. */
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) return;
        Vec3 cam = mc.gameRenderer.getMainCamera().position();
        if (!reach(cam) && !Caustics.reach(cam)) {
            fresh = true;
            return;
        }
        if (sky == null) sky = new DynamicTexture(() -> "Rift Sea Sky", CELLS, CELLS, true);
        int cx = Mth.floor(cam.x / CELL), cz = Mth.floor(cam.z / CELL);
        if (level != seen || Math.abs(cx - lastX) > 8 || Math.abs(cz - lastZ) > 8) fresh = true;
        seen = level;
        lastX = cx;
        lastZ = cz;
        NativeImage map = sky.getPixels();
        boolean changed = false;
        for (int n = fresh ? CELLS * CELLS : CELLS_PER_TICK; n > 0; n--) {
            cursor = (cursor + 1) % (CELLS * CELLS);
            int u = cursor % CELLS, v = cursor / CELLS;
            // the one cell with this place in the map that is nearest to the camera
            int x = cx - CELLS / 2 + Math.floorMod(u - (cx - CELLS / 2), CELLS), z = cz - CELLS / 2 + Math.floorMod(v - (cz - CELLS / 2), CELLS);
            int color = lookUp(level, x * CELL, z * CELL);
            if (map.getPixel(u, v) == color) continue;
            map.setPixel(u, v, color);
            changed = true;
        }
        fresh = false;
        if (changed) sky.upload();
    }

    /** How freely the sky shines on the surface here, in red; in green, whether it is that of the bay. */
    private static int lookUp(ClientLevel level, int x, int z) {
        if (!level.hasChunk(x >> 4, z >> 4)) return 0xFF000000;
        POS.set(x, FungiteBay.WATER_Y, z);
        if (!level.getFluidState(POS).is(FluidTags.WATER)) return 0xFF000000;
        if (RiftSea.inBay(level, POS)) return 0xFF00FF00;
        float light = level.getBrightness(LightLayer.SKY, POS.setY(FungiteBay.WATER_Y + 1)) / 15.0F;
        return 0xFF000000 | Math.round(light * light * 255.0F) << 16;
    }

    @SubscribeEvent(priority = EventPriority.LOW) // after the murk that is laid over a shader pack's picture
    public static void onAfterLevel(RenderLevelStageEvent.AfterLevel event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || shafts == null || light == null || !ready()) return;
        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 cam = camera.position();
        if (!reach(cam)) return;
        if (camera.entity() instanceof LivingEntity viewer && (viewer.hasEffect(MobEffects.BLINDNESS) || viewer.hasEffect(MobEffects.DARKNESS))) return;

        if (info == null) info = newInfo("Rift Rays Info");
        writeInfo(info, level, camera, RiftSea.lightLeft(cam.y), Math.min(RiftSea.viewDistance(cam.y), FURTHEST));
        var transforms = RenderSystem.getDynamicUniforms().writeTransform(new Matrix4f(event.getModelViewMatrix()), new Vector4f(1.0F), new Vector3f(), new Matrix4f());
        // The shafts are soft, so half the resolution is plenty for them; the second pass smooths them out.
        RenderTarget main = mc.getMainRenderTarget();
        int width = Math.max((main.width + 1) / 2, 1), height = Math.max((main.height + 1) / 2, 1);
        if (half == null) half = new TextureTarget("Rift Rays", width, height, false);
        else if (half.width != width || half.height != height) half.resize(width, height);
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Rift Rays", half.getColorTextureView(), OptionalInt.of(0))) {
            draw(pass, shafts, transforms, main);
        }
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Rift Light", main.getColorTextureView(), OptionalInt.empty())) {
            pass.bindTexture("RaysSampler", half.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            draw(pass, light, transforms, main);
        }
    }

    /** Whether the map around the camera has been read. */
    static boolean ready() {
        return sky != null && !fresh;
    }

    static MappableRingBuffer newInfo(String name) {
        return new MappableRingBuffer(() -> name, GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_MAP_WRITE, INFO_SIZE);
    }

    /** Tells the shaders about the daylight now: all of them go by the same sun and the same waves. */
    static void writeInfo(MappableRingBuffer info, ClientLevel level, Camera camera, float share, float shafts) {
        Vec3 cam = camera.position();
        float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float day = Mth.clamp((camera.attributeProbe().getValue(EnvironmentAttributes.SKY_LIGHT_FACTOR, partial) - 0.24F) / 0.76F, 0.0F, 1.0F);
        float strength = STRENGTH * Mth.lerp(day, MOON, 1.0F) * share, inBay = BAY * share;
        // The sun goes east to west overhead; at night the moon stands opposite. Water bends what
        // comes in at a low angle down towards the vertical.
        float angle = camera.attributeProbe().getValue(EnvironmentAttributes.SUN_ANGLE, partial) * Mth.DEG_TO_RAD;
        if (Mth.cos(angle) < 0.0F) angle += Mth.PI;
        float bent = -Mth.sin(angle) / 1.33F, lean = bent / Mth.sqrt(1.0F - bent * bent);
        float slopeX = Mth.clamp(lean, -STEEPEST, STEEPEST) + NOON_X, slopeZ = NOON_Z;
        float time = (level.getGameTime() % 72000L + partial) / 20.0F;

        info.rotate();
        try (GpuBuffer.MappedView view = RenderSystem.getDevice().createCommandEncoder().mapBuffer(info.currentBuffer(), false, true)) {
            Std140Builder.intoBuffer(view.data())
                    // the pattern and the map both repeat over this many blocks, and floats stay exact
                    .putVec4((float) Mth.positiveModulo(cam.x, 4096.0), (float) Mth.positiveModulo(cam.z, 4096.0), (float) (RiftSea.SURFACE - cam.y), time)
                    .putVec4(slopeX, slopeZ, shafts, FALLOFF)
                    .putVec4(RED * strength, GREEN * strength, BLUE * strength, 1.0F / (CELLS * CELL))
                    .putVec4(BAY_RED * inBay, BAY_GREEN * inBay, BAY_BLUE * inBay, RiftSea.viewDistance(cam.y));
        }
    }

    /** What every shader that includes rift_rays needs, but for its own transforms. */
    static void bind(RenderPass pass, MappableRingBuffer info, RenderTarget main) {
        pass.setUniform("RiftRaysInfo", info.currentBuffer());
        pass.bindTexture("DepthSampler", main.getDepthTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
        pass.bindTexture("SkySampler", sky.getTextureView(), RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR));
    }

    private static void draw(RenderPass pass, RenderPipeline pipeline, GpuBufferSlice transforms, RenderTarget main) {
        pass.setPipeline(pipeline);
        RenderSystem.bindDefaultUniforms(pass);
        pass.setUniform("DynamicTransforms", transforms);
        bind(pass, info, main);
        pass.draw(0, 3);
    }
}
