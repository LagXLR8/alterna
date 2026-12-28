package com.huwng.alterna.client.site;

import com.huwng.alterna.Alterna;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * Light that hangs in the air: soft round spots and streaks that only ever add to the picture. All of a
 * frame is collected, relative to the camera, and drawn when the world is finished: shader packs leave
 * it alone there.
 */
@EventBusSubscriber(modid = Alterna.MODID, value = Dist.CLIENT)
final class Halo {
    private static final int MOST = 120_000;
    /** Five numbers for each corner, and its colour. */
    private static final FloatArrayList CORNERS = new FloatArrayList();
    private static final IntArrayList COLORS = new IntArrayList();
    private static @Nullable ByteBufferBuilder memory;

    static final RenderPipeline PIPELINE = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
            .withLocation(Alterna.id("pipeline/site_halo"))
            .withVertexShader("core/position_tex_color")
            .withFragmentShader("core/position_tex_color")
            .withSampler("Sampler0")
            .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
            .withCull(false)
            .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
            .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
            .build();

    static final RenderType TYPE = RenderType.create("alterna_site_halo",
            RenderSetup.builder(PIPELINE).withTexture("Sampler0", Alterna.id("textures/misc/bloom_halo.png")).createRenderSetup());

    private static void corner(float x, float y, float z, float u, float v, int color) {
        if (COLORS.size() >= MOST) return;
        CORNERS.add(x);
        CORNERS.add(y);
        CORNERS.add(z);
        CORNERS.add(u);
        CORNERS.add(v);
        COLORS.add(color);
    }

    @SubscribeEvent
    static void onAfterLevel(RenderLevelStageEvent.AfterLevel event) {
        if (COLORS.isEmpty()) return;
        if (memory == null) memory = new ByteBufferBuilder(1 << 15);
        BufferBuilder builder = new BufferBuilder(memory, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (int i = 0; i < COLORS.size(); i++) {
            int at = i * 5;
            builder.addVertex(CORNERS.getFloat(at), CORNERS.getFloat(at + 1), CORNERS.getFloat(at + 2)).setUv(CORNERS.getFloat(at + 3), CORNERS.getFloat(at + 4)).setColor(COLORS.getInt(i));
        }
        CORNERS.clear();
        COLORS.clear();
        MeshData mesh = builder.build();
        if (mesh == null) return;
        Matrix4fStack view = RenderSystem.getModelViewStack();
        view.pushMatrix();
        view.set(event.getModelViewMatrix());
        TYPE.draw(mesh);
        view.popMatrix();
    }

    private static int faded(int rgb, float strength) {
        return Mth.clamp((int) (strength * 255.0F), 0, 255) << 24 | rgb & 0xFFFFFF;
    }

    /** A spot spread out between two directions. */
    static void spot(float x, float y, float z, Vector3f right, Vector3f up, int rgb, float strength) {
        int color = faded(rgb, strength);
        if (color >>> 24 == 0) return;
        corner(x - right.x - up.x, y - right.y - up.y, z - right.z - up.z, 0.0F, 1.0F, color);
        corner(x + right.x - up.x, y + right.y - up.y, z + right.z - up.z, 1.0F, 1.0F, color);
        corner(x + right.x + up.x, y + right.y + up.y, z + right.z + up.z, 1.0F, 0.0F, color);
        corner(x - right.x + up.x, y - right.y + up.y, z - right.z + up.z, 0.0F, 0.0F, color);
    }

    /** A streak from one place to another, seen from the camera. */
    static void streak(Vector3f a, Vector3f b, float width, int rgb, float strengthA, float strengthB) {
        Vector3f side = new Vector3f(b).sub(a).cross(new Vector3f(a).add(b).mul(0.5F));
        if (side.lengthSquared() < 1.0E-10F) return;
        side.normalize(width);
        // across the middle of the round spot, where it does not change along the streak
        int from = faded(rgb, strengthA), to = faded(rgb, strengthB);
        corner(a.x - side.x, a.y - side.y, a.z - side.z, 0.0F, 0.5F, from);
        corner(a.x + side.x, a.y + side.y, a.z + side.z, 1.0F, 0.5F, from);
        corner(b.x + side.x, b.y + side.y, b.z + side.z, 1.0F, 0.5F, to);
        corner(b.x - side.x, b.y - side.y, b.z - side.z, 0.0F, 0.5F, to);
    }

    /** The same streak with its edges given, so that one can go on exactly where the last one ended. */
    static void band(Vector3f a, Vector3f sideA, Vector3f b, Vector3f sideB, int rgb, float strengthA, float strengthB) {
        int from = faded(rgb, strengthA), to = faded(rgb, strengthB);
        corner(a.x - sideA.x, a.y - sideA.y, a.z - sideA.z, 0.0F, 0.5F, from);
        corner(a.x + sideA.x, a.y + sideA.y, a.z + sideA.z, 1.0F, 0.5F, from);
        corner(b.x + sideB.x, b.y + sideB.y, b.z + sideB.z, 1.0F, 0.5F, to);
        corner(b.x - sideB.x, b.y - sideB.y, b.z - sideB.z, 0.0F, 0.5F, to);
    }

    /** Half a spot, to round off the end of a band. */
    static void end(Vector3f at, Vector3f side, Vector3f on, int rgb, float strength) {
        int color = faded(rgb, strength);
        corner(at.x - side.x, at.y - side.y, at.z - side.z, 0.0F, 0.5F, color);
        corner(at.x + side.x, at.y + side.y, at.z + side.z, 1.0F, 0.5F, color);
        corner(at.x + side.x + on.x, at.y + side.y + on.y, at.z + side.z + on.z, 1.0F, 1.0F, color);
        corner(at.x - side.x + on.x, at.y - side.y + on.y, at.z - side.z + on.z, 0.0F, 1.0F, color);
    }

    private Halo() {
    }
}
