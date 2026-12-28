package com.huwng.alterna.client.glow;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.block.ColossalKelpBlock;
import com.huwng.alterna.block.GiantClamBlock;
import com.huwng.alterna.block.ModBlocks;
import com.huwng.alterna.client.water.RiftSea;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import org.jspecify.annotations.Nullable;

/**
 * Bloom around glowing blocks. A real screen-space bloom pass is not reachable from a mod on this renderer,
 * so each of them gets the same look per light: two camera-facing, additively blended soft halos, a tight
 * bright core and a wide faint spill, which breathe slowly. The blocks near the camera are looked up from
 * the chunks a few sections at a time, so they need no block entities, and all halos go out as one mesh.
 */
@EventBusSubscriber(modid = Alterna.MODID, value = Dist.CLIENT)
public final class GlowField {
    private static final Identifier HALO = Alterna.id("textures/misc/bloom_halo.png");

    /** entity/eyes shader (full-bright, fogged), but additive blending: light only ever gets added. */
    private static final RenderPipeline PIPELINE = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
            .withLocation(Alterna.id("pipeline/bloom_halo"))
            .withVertexShader("core/entity")
            .withFragmentShader("core/entity")
            .withShaderDefine("EMISSIVE")
            .withShaderDefine("NO_OVERLAY")
            .withShaderDefine("NO_CARDINAL_LIGHTING")
            .withSampler("Sampler0")
            .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
            .withCull(false)
            .withVertexFormat(DefaultVertexFormat.ENTITY, VertexFormat.Mode.QUADS)
            .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
            .build();

    public static final RenderType HALO_TYPE = RenderType.create("alterna_bloom_halo",
            RenderSetup.builder(PIPELINE).withTexture("Sampler0", HALO).createRenderSetup());

    /** Colour and size of a halo, and how far above the middle of the block it sits. */
    private record Glow(int color, float core, float spill, float strength, float up, Predicate<BlockState> lit) {}

    private static @Nullable Map<Block, Integer> indices;
    private static Glow[] glows = {};

    /** Sections around the camera that are looked at, on each side. */
    private static final int REACH = 3, SIDE = REACH * 2 + 1, SECTIONS = SIDE * SIDE * SIDE, SECTIONS_PER_TICK = 30;
    private static final int LAVA = 0xFF6A1C;
    private static final float FURTHEST = 46.0F;
    private static final int MOST = 1400;
    /** Per section: place in the section, and above it the number of the glow. */
    private static final Long2ObjectMap<int[]> FOUND = new Long2ObjectOpenHashMap<>();
    private static @Nullable ClientLevel seen;
    private static int cursor;
    private static final IntArrayList SCRATCH = new IntArrayList();

    private GlowField() {}

    private static void setUp() {
        indices = new IdentityHashMap<>();
        Predicate<BlockState> always = s -> true;
        add(ModBlocks.GLIMMER_CORAL.get(), new Glow(0x4CC8FF, 1.25F, 3.4F, 1.15F, -0.1F, always));
        Glow bulbs = new Glow(0xFFC45C, 1.9F, 4.0F, 1.0F, 0.0F, s -> s.getValue(ColossalKelpBlock.FRUIT));
        add(ModBlocks.COLOSSAL_KELP.get(), bulbs);
        add(ModBlocks.GOLDEN_COLOSSAL_KELP.get(), bulbs);
        add(ModBlocks.KELP_FRUIT.get(), new Glow(0xFFC45C, 1.35F, 2.9F, 1.0F, 0.0F, always));
        Glow pods = new Glow(0xFFB45A, 0.9F, 2.0F, 0.75F, 0.0F, s -> s.getValue(CaveVines.BERRIES));
        add(ModBlocks.SUNKEN_VINES.get(), pods);
        add(ModBlocks.GREEN_SUNKEN_VINES.get(), pods);
        add(ModBlocks.GIANT_CLAM.get(), new Glow(0x6C9CFF, 0.9F, 1.9F, 0.7F, 0.2F, s -> s.getValue(GiantClamBlock.OPEN)));
        add(ModBlocks.ATOMIC_EGG.get(), new Glow(0xFFD9A8, 1.0F, 2.6F, 0.9F, -0.25F, always));
        add(ModBlocks.ABYSS_LAVA.get(), new Glow(LAVA, 2.2F, 5.2F, 0.62F, 0.6F, always));
        add(ModBlocks.SMOKER_VENT.get(), new Glow(0xFF7A2A, 1.1F, 2.4F, 0.8F, 0.6F, always));
    }

    private static void add(Block block, Glow glow) {
        indices.put(block, glows.length);
        glows = java.util.Arrays.copyOf(glows, glows.length + 1);
        glows[glows.length - 1] = glow;
    }

    private static int glowOf(BlockState state) {
        Integer i = indices.get(state.getBlock());
        return i == null || !glows[i].lit.test(state) ? -1 : i;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level != seen) {
            FOUND.clear();
            seen = level;
        }
        if (level == null || mc.player == null) return;
        if (indices == null) setUp();
        SectionPos middle = SectionPos.of(mc.gameRenderer.getMainCamera().position());
        for (int n = 0; n < SECTIONS_PER_TICK; n++) {
            cursor = (cursor + 1) % SECTIONS;
            if (cursor == 0) {
                FOUND.keySet().removeIf((long key) -> Math.abs(SectionPos.x(key) - middle.x()) > REACH || Math.abs(SectionPos.y(key) - middle.y()) > REACH
                        || Math.abs(SectionPos.z(key) - middle.z()) > REACH);
            }
            int x = middle.x() + cursor % SIDE - REACH, y = middle.y() + cursor / SIDE % SIDE - REACH, z = middle.z() + cursor / (SIDE * SIDE) - REACH;
            int[] found = look(level, x, y, z);
            if (found == null) FOUND.remove(SectionPos.asLong(x, y, z));
            else FOUND.put(SectionPos.asLong(x, y, z), found);
        }
    }

    /** Lava comes in lakes: only a few spots of its surface get a halo. */
    private static boolean lavaGlows(ClientLevel level, int x, int y, int z) {
        return (Mth.getSeed(x, y, z) >>> 20 & 15) == 0 && level.getBlockState(new net.minecraft.core.BlockPos(x, y + 1, z)).getFluidState().is(net.minecraft.tags.FluidTags.WATER);
    }

    private static int @Nullable [] look(ClientLevel level, int x, int y, int z) {
        if (y < level.getMinSectionY() || y > level.getMaxSectionY()) return null;
        LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
        if (chunk == null) return null;
        LevelChunkSection section = chunk.getSection(chunk.getSectionIndexFromSectionY(y));
        if (section.hasOnlyAir() || !section.maybeHas(s -> glowOf(s) >= 0)) return null;
        SCRATCH.clear();
        for (int i = 0; i < 4096; i++) {
            int glow = glowOf(section.getBlockState(i & 15, i >> 8, i >> 4 & 15));
            if (glow < 0 || glows[glow].color == LAVA && !lavaGlows(level, SectionPos.sectionToBlockCoord(x, i & 15), SectionPos.sectionToBlockCoord(y, i >> 8), SectionPos.sectionToBlockCoord(z, i >> 4 & 15))) continue;
            SCRATCH.add(glow << 12 | i);
        }
        return SCRATCH.isEmpty() ? null : SCRATCH.toIntArray();
    }

    @SubscribeEvent
    public static void onSubmit(SubmitCustomGeometryEvent event) {
        ClientLevel level = seen;
        if (level == null || FOUND.isEmpty()) return;
        CameraRenderState camera = event.getLevelRenderState().cameraRenderState;
        Vec3 cam = camera.pos;
        float view = RiftSea.cameraInside() ? Math.min(FURTHEST, RiftSea.viewDistance(cam.y) * 1.25F) : FURTHEST;
        float time = level.getGameTime() % 24000L + Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        FloatArrayList quads = new FloatArrayList();
        for (Long2ObjectMap.Entry<int[]> e : FOUND.long2ObjectEntrySet()) {
            double bx = SectionPos.sectionToBlockCoord(SectionPos.x(e.getLongKey())) + 0.5 - cam.x, by = SectionPos.sectionToBlockCoord(SectionPos.y(e.getLongKey())) + 0.5 - cam.y,
                    bz = SectionPos.sectionToBlockCoord(SectionPos.z(e.getLongKey())) + 0.5 - cam.z;
            for (int packed : e.getValue()) {
                Glow glow = glows[packed >> 12];
                float x = (float) (bx + (packed & 15)), y = (float) (by + (packed >> 8 & 15)) + glow.up, z = (float) (bz + (packed >> 4 & 15));
                float far = Mth.sqrt(x * x + y * y + z * z);
                if (far > view || quads.size() >= MOST * 8) continue;
                // pulled towards the eye, so that it washes over the block itself like bloom does
                float pull = 1.0F - Math.min(0.75F, far * 0.5F) / Math.max(far, 1.0E-4F), fade = 1.0F - far / view;
                float phase = ((packed * 0x9E3779B9 ^ (int) e.getLongKey() * 0x85157AF5) >>> 20) / 4096.0F * Mth.TWO_PI;
                float pulse = 0.8F + 0.2F * Mth.sin(time * 0.045F + phase), alpha = glow.strength * pulse * Math.min(1.0F, fade * 2.2F);
                quads.add(x * pull);
                quads.add(y * pull);
                quads.add(z * pull);
                quads.add(glow.spill * (0.9F + 0.1F * pulse));
                quads.add(glow.core * (0.92F + 0.08F * pulse));
                quads.add(0.20F * alpha);
                quads.add(0.42F * alpha);
                quads.add(Float.intBitsToFloat(glow.color));
            }
        }
        if (quads.isEmpty()) return;
        PoseStack poseStack = event.getPoseStack();
        float[] q = quads.elements();
        int size = quads.size();
        org.joml.Vector3f right = new org.joml.Vector3f(1.0F, 0.0F, 0.0F).rotate(camera.orientation), up = new org.joml.Vector3f(0.0F, 1.0F, 0.0F).rotate(camera.orientation);
        event.getSubmitNodeCollector().submitCustomGeometry(poseStack, HALO_TYPE, (pose, buf) -> {
            for (int i = 0; i < size; i += 8) {
                int color = Float.floatToRawIntBits(q[i + 7]);
                halo(pose, buf, q[i], q[i + 1], q[i + 2], right, up, q[i + 3], q[i + 5], color);
                halo(pose, buf, q[i], q[i + 1], q[i + 2], right, up, q[i + 4], q[i + 6], color);
            }
        });
    }

    private static void halo(PoseStack.Pose pose, VertexConsumer buf, float x, float y, float z, org.joml.Vector3f right, org.joml.Vector3f up, float r, float alpha, int rgb) {
        int color = Mth.clamp((int) (alpha * 255.0F), 0, 255) << 24 | rgb;
        for (int k = 0; k < 4; k++) {
            float a = k == 0 || k == 3 ? -r : r, b = k < 2 ? -r : r;
            buf.addVertex(pose, x + right.x * a + up.x * b, y + right.y * a + up.y * b, z + right.z * a + up.z * b).setColor(color)
                    .setUv(a < 0 ? 0.0F : 1.0F, b < 0 ? 1.0F : 0.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(15728880).setNormal(pose, 0.0F, 0.0F, 1.0F);
        }
    }

    /** One halo for a renderer whose pose is at the middle of the light. */
    public static void single(PoseStack.Pose pose, VertexConsumer buf, CameraRenderState camera, float x, float y, float z, float r, float alpha, int rgb) {
        org.joml.Vector3f right = new org.joml.Vector3f(1.0F, 0.0F, 0.0F).rotate(camera.orientation), up = new org.joml.Vector3f(0.0F, 1.0F, 0.0F).rotate(camera.orientation);
        halo(pose, buf, x, y, z, right, up, r, alpha, rgb);
    }
}
