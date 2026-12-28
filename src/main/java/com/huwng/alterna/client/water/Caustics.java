package com.huwng.alterna.client.water;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.Config;
import com.huwng.alterna.block.GiantLilyPadBlock;
import com.huwng.alterna.worldgen.FungiteBay;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.SourceFactor;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import java.util.OptionalInt;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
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
 * The net of light on the floor of the rift sea: the waves bundle the daylight, and it dances over
 * whatever stands in the shallows, seen by a diver or from the shore. It comes from the same sun
 * through the same waves as the shafts of {@link LightRays}, and only where that lets light in.
 * What lies under a ledge, a coral or a lily pad gets none; for that a map is kept of how far down
 * the first solid block is in each column around the camera.
 */
@EventBusSubscriber(modid = Alterna.MODID, value = Dist.CLIENT)
public final class Caustics {
    private static final Identifier NET = Alterna.id("textures/misc/caustics.png");
    /** How deep they reach, and from how high above the surface one still sees them. */
    private static final int DEEPEST = 80;
    private static final double HIGHEST = 48.0;
    private static final float FROM_ABOVE = 1.6F;

    /** Blocks along each side of the map. It wraps around, so nothing moves with the camera. */
    private static final int SIZE = 128, HALF = SIZE / 2;
    /** Columns looked at per tick: while the map is new, and later to notice changes. */
    private static final int FILL = 2048, KEEP = 256;
    /** Goes through all the places in the map in an order that shows no lines. */
    private static final int STRIDE = 6121;

    private static @Nullable RenderPipeline pipeline;
    private static @Nullable MappableRingBuffer info;
    private static @Nullable DynamicTexture tops;
    private static @Nullable ClientLevel seen;
    private static final BlockPos.MutableBlockPos POS = new BlockPos.MutableBlockPos();
    private static int centerX, centerZ, cursor, missing, lit;
    private static boolean fresh = true;

    private Caustics() {
    }

    @SubscribeEvent
    public static void onRegisterPipelines(RegisterRenderPipelinesEvent event) {
        pipeline = LightRays.builder("rift_caustics")
                // twice what is there times what comes: 0.5 leaves a pixel as it is
                .withColorTargetState(new ColorTargetState(new BlendFunction(SourceFactor.DST_COLOR, DestFactor.SRC_COLOR, SourceFactor.ZERO, DestFactor.ONE)))
                .withSampler("CausticsSampler")
                .withSampler("TopSampler")
                .build();
        event.registerPipeline(pipeline);
    }

    static boolean reach(Vec3 cam) {
        if (!Config.CAUSTICS.get()) return false;
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || level.dimension() != Level.OVERWORLD) return false;
        return cam.y > RiftSea.SURFACE ? cam.y < RiftSea.SURFACE + HIGHEST : cam.y > RiftSea.SURFACE - DEEPEST && RiftSea.cameraInside();
    }

    // ---- the map

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) return;
        Vec3 cam = mc.gameRenderer.getMainCamera().position();
        if (!reach(cam)) {
            fresh = true;
            return;
        }
        if (tops == null) tops = new DynamicTexture(() -> "Rift Sea Tops", SIZE, SIZE, true);
        NativeImage map = tops.getPixels();
        int x = Mth.floor(cam.x), z = Mth.floor(cam.z);
        boolean changed = false;
        if (fresh || level != seen || Math.abs(x - centerX) > 24 || Math.abs(z - centerZ) > 24) {
            map.fillRect(0, 0, SIZE, SIZE, 0xFF000000);
            missing = SIZE * SIZE;
            lit = 0;
            fresh = false;
            seen = level;
            changed = true;
        } else {
            // what came into the map on the side that the camera moves to
            for (; centerX < x; centerX++) changed |= row(level, map, centerX + HALF, centerZ, true);
            for (; centerX > x; centerX--) changed |= row(level, map, centerX - 1 - HALF, centerZ, true);
            for (; centerZ < z; centerZ++) changed |= row(level, map, centerZ + HALF, centerX, false);
            for (; centerZ > z; centerZ--) changed |= row(level, map, centerZ - 1 - HALF, centerX, false);
        }
        centerX = x;
        centerZ = z;
        for (int n = missing > 0 ? FILL : KEEP; n > 0; n--) {
            cursor = (cursor + STRIDE) % (SIZE * SIZE);
            int u = cursor % SIZE, v = cursor / SIZE;
            changed |= look(level, map, x - HALF + Math.floorMod(u - (x - HALF), SIZE), z - HALF + Math.floorMod(v - (z - HALF), SIZE));
        }
        missing -= FILL;
        if (changed) tops.upload();
    }

    private static boolean row(ClientLevel level, NativeImage map, int at, int center, boolean alongZ) {
        boolean changed = false;
        for (int i = center - HALF; i < center + HALF; i++) changed |= alongZ ? look(level, map, at, i) : look(level, map, i, at);
        return changed;
    }

    private static boolean look(ClientLevel level, NativeImage map, int x, int z) {
        int u = Math.floorMod(x, SIZE), v = Math.floorMod(z, SIZE), color = 0xFF000000 | top(level, x, z) << 16, old = map.getPixel(u, v);
        if (old == color) return false;
        if (old == 0xFF000000) lit++;
        else if (color == 0xFF000000) lit--;
        map.setPixel(u, v, color);
        return true;
    }

    /** How many blocks of water light falls through here before it meets something solid, at most 255; 0 where none comes in. */
    private static int top(ClientLevel level, int x, int z) {
        LevelChunk chunk = level.getChunkSource().getChunk(x >> 4, z >> 4, ChunkStatus.FULL, false);
        if (chunk == null) return 0;
        BlockState surface = chunk.getBlockState(POS.set(x, FungiteBay.WATER_Y, z));
        if (!surface.getFluidState().is(FluidTags.WATER) || surface.canOcclude()) return 0;
        BlockState over = chunk.getBlockState(POS.setY(FungiteBay.WATER_Y + 1));
        if (over.canOcclude() || over.getBlock() instanceof GiantLilyPadBlock) return 0;
        for (int y = FungiteBay.WATER_Y - 1; y >= FungiteBay.WATER_Y - DEEPEST; y--) {
            int index = chunk.getSectionIndex(y);
            if (index < 0) break;
            LevelChunkSection section = chunk.getSection(index);
            if (!section.maybeHas(BlockBehaviour.BlockStateBase::canOcclude)) {
                y &= ~15; // nothing in this one, go on with the next
                continue;
            }
            if (section.getBlockState(x & 15, y & 15, z & 15).canOcclude()) return FungiteBay.WATER_Y - 1 - y;
        }
        return 255;
    }

    // ---- drawing

    @SubscribeEvent(priority = EventPriority.HIGH) // before the water is laid over it
    public static void onAfterOpaque(RenderLevelStageEvent.AfterOpaqueFeatures event) {
        if (!ShaderPacks.active()) draw(event.getModelViewMatrix());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAfterLevel(RenderLevelStageEvent.AfterLevel event) {
        // over the finished picture of a shader pack, and from above that shows the water, not the floor
        if (ShaderPacks.active() && RiftSea.cameraInside()) draw(event.getModelViewMatrix());
    }

    private static void draw(Matrix4fc modelView) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || level != seen || pipeline == null || tops == null || fresh || lit == 0 || !LightRays.ready()) return;
        Camera camera = mc.gameRenderer.getMainCamera();
        if (!reach(camera.position())) return;
        if (info == null) info = LightRays.newInfo("Rift Caustics Info");
        // from above the water lies over them and takes some of that away again
        LightRays.writeInfo(info, level, camera, RiftSea.cameraInside() ? 1.0F : FROM_ABOVE, 0.0F);
        var transforms = RenderSystem.getDynamicUniforms().writeTransform(new Matrix4f(modelView), new Vector4f(1.0F), new Vector3f(), new Matrix4f());
        RenderTarget main = mc.getMainRenderTarget();
        var net = mc.getTextureManager().getTexture(NET).getTextureView();
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Rift Caustics", main.getColorTextureView(), OptionalInt.empty())) {
            pass.setPipeline(pipeline);
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("DynamicTransforms", transforms);
            LightRays.bind(pass, info, main);
            pass.bindTexture("CausticsSampler", net, RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST));
            pass.bindTexture("TopSampler", tops.getTextureView(), RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR));
            pass.draw(0, 3);
        }
    }
}
