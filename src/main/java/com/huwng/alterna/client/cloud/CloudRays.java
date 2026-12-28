package com.huwng.alterna.client.cloud;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.Config;
import com.huwng.alterna.client.water.RiftSea;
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
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.SourceFactor;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.OptionalInt;
import net.minecraft.client.Camera;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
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
 * Sunbeams in the rift: they start at its highest clouds, fall through the places where those are thin,
 * lean with the sun, and end where they hit a ledge or a bridge. The dense clouds in the mouth of the rift
 * let only a part of them pass, so they are much weaker below. A map around the camera holds for each place
 * in the highest clouds how much light comes through, how far down that gets, and what is left of it below; the shader walks along the view and asks it. In the sea below, LightRays takes over.
 */
@EventBusSubscriber(modid = Alterna.MODID, value = Dist.CLIENT)
public final class CloudRays {
    /** Strength at noon, and what the moon gives compared to that. */
    private static final float STRENGTH = 0.50F, MOON = 0.10F;
    /** What is left of them below the clouds in the mouth, besides what those clouds take. */
    private static final float BELOW = 0.42F;
    /** How far away they show, and the depth over which they fade. */
    private static final float FURTHEST = 300.0F, FALLOFF = 150.0F;
    /** They never lean further than this many blocks per block of height, however low the sun; and how far at noon. */
    private static final float STEEPEST = 0.34F, NOON_X = 0.10F, NOON_Z = 0.20F;
    /** Where the light leaves the highest clouds, how far below that the dense ones in the mouth are, and how deep it can get. */
    private static final int TOP = (int) RiftCloudHandler.TOP_CLOUD_Y - 2, MOUTH = TOP - (int) RiftCloudHandler.RIFT_CLOUD_Y, SEA = TOP - FungiteBay.WATER_Y;
    /** Seen from above they show up to this height. */
    private static final double HIGHEST = TOP + 200.0;

    /** The map: cells along each side, blocks per cell. It wraps around, so nothing moves with the camera. */
    private static final int CELLS = 192, CELL = 4, FILL = 3072, KEEP = 384;
    /** Goes through the map in an order that shows no lines. */
    private static final int STRIDE = 13763;
    private static final int STEP = 4;
    private static final float DEEPEST = 408.0F;
    private static final int INFO_SIZE = new Std140SizeCalculator().putVec4().putVec4().putVec4().putVec4().get();

    /** Adds light like {@link BlendFunction#ADDITIVE}, but the less the brighter it is already: sky and clouds stay what they are. */
    private static final BlendFunction SCREEN = new BlendFunction(SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_COLOR, SourceFactor.ZERO, DestFactor.ONE);

    private static @Nullable RenderPipeline shafts, light;
    private static @Nullable TextureTarget half;
    private static @Nullable MappableRingBuffer info;
    private static @Nullable DynamicTexture gaps;
    private static @Nullable ClientLevel seen;
    private static final BlockPos.MutableBlockPos POS = new BlockPos.MutableBlockPos();
    private static int cursor, lastX, lastZ, missing;
    private static boolean fresh = true;

    private CloudRays() {
    }

    @SubscribeEvent
    public static void onRegisterPipelines(RegisterRenderPipelinesEvent event) {
        shafts = builder("cloud_rays").withSampler("GapSampler").build();
        event.registerPipeline(shafts);
        light = builder("cloud_rays_light").withColorTargetState(new ColorTargetState(SCREEN)).withSampler("RaysSampler").build();
        event.registerPipeline(light);
    }

    private static RenderPipeline.Builder builder(String name) {
        return RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET, RenderPipelines.GLOBALS_SNIPPET)
                .withLocation(Alterna.id("pipeline/" + name))
                .withVertexShader(Alterna.id("core/rift_fog"))
                .withFragmentShader(Alterna.id("core/" + name))
                .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
                .withUniform("CloudRaysInfo", UniformType.UNIFORM_BUFFER)
                .withSampler("DepthSampler")
                .withCull(false);
    }

    private static boolean reach(ClientLevel level, Vec3 cam) {
        return Config.CLOUD_RAYS.get() && level.dimension() == Level.OVERWORLD && cam.y < HIGHEST && cam.y > FungiteBay.WATER_Y
                && Minecraft.getInstance().options.getCloudStatus() != CloudStatus.OFF && !RiftSea.cameraInside();
    }

    /** How far the light leans per block, towards the sun, or the moon at night. */
    private static float leanX(Camera camera, float partial) {
        float angle = camera.attributeProbe().getValue(EnvironmentAttributes.SUN_ANGLE, partial) * Mth.DEG_TO_RAD;
        if (Mth.cos(angle) < 0.0F) angle += Mth.PI;
        return Mth.clamp(-Mth.sin(angle) / Math.max(Mth.cos(angle), 0.05F), -STEEPEST, STEEPEST) + NOON_X;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) return;
        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 cam = camera.position();
        if (!reach(level, cam)) {
            // the map stays good for a short look into the sea
            if (level != seen) fresh = true;
            return;
        }
        if (gaps == null) gaps = new DynamicTexture(() -> "Rift Cloud Gaps", CELLS, CELLS, true);
        NativeImage map = gaps.getPixels();
        int cx = Mth.floor(cam.x / CELL), cz = Mth.floor(cam.z / CELL);
        if (fresh || level != seen || Math.abs(cx - lastX) > 12 || Math.abs(cz - lastZ) > 12) {
            map.fillRect(0, 0, CELLS, CELLS, 0xFF000000);
            missing = CELLS * CELLS;
            fresh = false;
        }
        seen = level;
        lastX = cx;
        lastZ = cz;
        float lean = leanX(camera, 1.0F);
        long time = level.getGameTime();
        for (int n = missing > 0 ? FILL : KEEP; n > 0; n--) {
            cursor = (cursor + STRIDE) % (CELLS * CELLS);
            int u = cursor % CELLS, v = cursor / CELLS;
            int x = cx - CELLS / 2 + Math.floorMod(u - (cx - CELLS / 2), CELLS), z = cz - CELLS / 2 + Math.floorMod(v - (cz - CELLS / 2), CELLS);
            map.setPixel(u, v, lookUp(level, x * CELL + CELL / 2, z * CELL + CELL / 2, lean, time));
        }
        missing -= FILL;
        gaps.upload();
    }

    /** In red how much light comes through the highest clouds here, in green how far down it gets, in blue what the clouds in the mouth let through. */
    private static int lookUp(ClientLevel level, int x, int z, float lean, long time) {
        if (!RiftCloudGenerator.nearMouth(level, POS, x, z)) return 0xFF000000;
        double through = RiftCloudHandler.lightThrough(x, z, time, false);
        if (through < 0.02) return 0xFF000000;
        float sky = level.getBrightness(LightLayer.SKY, POS.set(x, TOP, z)) / 15.0F;
        int red = (int) Math.round(through * sky * sky * 255.0);
        if (red < 3) return 0xFF000000;
        int down = 0;
        for (; down < SEA; down += STEP) {
            POS.set(Mth.floor(x - lean * down), TOP - down, Mth.floor(z - NOON_Z * down));
            if (level.getBlockState(POS).canOcclude()) break;
        }
        int green = Math.min(Math.round((down >= SEA ? DEEPEST : down) / DEEPEST * 255.0F), 255);
        // where the same light gets to the clouds in the mouth
        int blue = (int) Math.round(RiftCloudHandler.lightThrough(x - lean * MOUTH, z - NOON_Z * MOUTH, time, true) * 255.0);
        return 0xFF000000 | red << 16 | green << 8 | blue;
    }

    @SubscribeEvent(priority = EventPriority.LOW) // after the clouds; the shader dims what is behind the dense ones
    public static void onAfterLevel(RenderLevelStageEvent.AfterLevel event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || level != seen || fresh || gaps == null || shafts == null || light == null) return;
        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 cam = camera.position();
        if (!reach(level, cam)) return;
        if (camera.entity() instanceof LivingEntity viewer && (viewer.hasEffect(MobEffects.BLINDNESS) || viewer.hasEffect(MobEffects.DARKNESS))) return;

        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float day = Mth.clamp((camera.attributeProbe().getValue(EnvironmentAttributes.SKY_LIGHT_FACTOR, partial) - 0.24F) / 0.76F, 0.0F, 1.0F);
        float strength = STRENGTH * Mth.lerp(day, MOON, 1.0F) * (float) Mth.clamp((HIGHEST - cam.y) / 60.0, 0.0, 1.0);
        float lean = leanX(camera, partial), low = day * Math.min(Math.abs(lean - NOON_X) / STEEPEST, 1.0F);
        int width = CELLS * CELL;
        if (info == null) info = new MappableRingBuffer(() -> "Cloud Rays Info", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_MAP_WRITE, INFO_SIZE);
        info.rotate();
        try (GpuBuffer.MappedView view = RenderSystem.getDevice().createCommandEncoder().mapBuffer(info.currentBuffer(), false, true)) {
            Std140Builder.intoBuffer(view.data())
                    // a whole number of maps, so that they go on where these start again
                    .putVec4((float) Mth.positiveModulo(cam.x, width * 8.0), (float) Mth.positiveModulo(cam.z, width * 8.0), (float) (TOP - cam.y), (level.getGameTime() % 72000L + partial) / 20.0F)
                    .putVec4(lean, NOON_Z, FURTHEST, FALLOFF)
                    // golden when the sun is low, bluish by the moon
                    .putVec4(strength * Mth.lerp(day, 0.70F, 1.0F), strength * (Mth.lerp(day, 0.84F, 0.97F) - 0.09F * low), strength * (Mth.lerp(day, 1.0F, 0.90F) - 0.26F * low), 1.0F / width)
                    .putVec4(MOUTH, SEA, DEEPEST, BELOW);
        }
        var transforms = RenderSystem.getDynamicUniforms().writeTransform(new Matrix4f(event.getModelViewMatrix()), new Vector4f(1.0F), new Vector3f(), new Matrix4f());
        RenderTarget main = mc.getMainRenderTarget();
        int w = Math.max((main.width + 1) / 2, 1), h = Math.max((main.height + 1) / 2, 1);
        if (half == null) half = new TextureTarget("Cloud Rays", w, h, false);
        else if (half.width != w || half.height != h) half.resize(w, h);
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Cloud Rays", half.getColorTextureView(), OptionalInt.of(0))) {
            pass.bindTexture("GapSampler", gaps.getTextureView(), RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR));
            draw(pass, shafts, transforms, main);
        }
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Cloud Rays Light", main.getColorTextureView(), OptionalInt.empty())) {
            pass.bindTexture("RaysSampler", half.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            draw(pass, light, transforms, main);
        }
    }

    private static void draw(RenderPass pass, RenderPipeline pipeline, GpuBufferSlice transforms, RenderTarget main) {
        pass.setPipeline(pipeline);
        RenderSystem.bindDefaultUniforms(pass);
        pass.setUniform("DynamicTransforms", transforms);
        pass.setUniform("CloudRaysInfo", info.currentBuffer());
        pass.bindTexture("DepthSampler", main.getDepthTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
        pass.draw(0, 3);
    }
}
