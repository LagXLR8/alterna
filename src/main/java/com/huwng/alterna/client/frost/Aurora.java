package com.huwng.alterna.client.frost;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.block.frost.Blizzard;
import com.huwng.alterna.block.frost.StormCave;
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
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4fStack;
import org.jspecify.annotations.Nullable;

/**
 * Curtains of light: in the night sky over cold land, and under the roof of the ice cave whenever the storm drops.
 * They are made of upright slats, each of one brightness, so that they look at home among the blocks.
 */
@EventBusSubscriber(modid = Alterna.MODID, value = Dist.CLIENT)
public final class Aurora {
    /** How bright at the most, in the sky and in the cave. */
    private static final float SKY = 1.0F, CAVE = 0.9F;
    /** The lower edge of the curtains in the cave and how tall they are; the roof is at about -28. */
    private static final float CAVE_LOW = -76.0F, CAVE_TALL = 40.0F;

    private static final RenderPipeline PIPELINE = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
            .withLocation(Alterna.id("pipeline/aurora"))
            .withVertexShader("core/position_tex_color")
            .withFragmentShader("core/position_tex_color")
            .withSampler("Sampler0")
            .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
            .withCull(false)
            .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
            .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
            .build();
    private static final RenderType TYPE = RenderType.create("alterna_aurora",
            RenderSetup.builder(PIPELINE).withTexture("Sampler0", Alterna.id("textures/environment/aurora.png")).createRenderSetup());

    private static @Nullable ByteBufferBuilder memory;
    private static float sky, skyBefore, cave, caveBefore;

    private Aurora() {
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        skyBefore = sky;
        caveBefore = cave;
        if (level == null || mc.player == null) {
            sky = skyBefore = cave = caveBefore = 0.0F;
            return;
        }
        Vec3 cam = mc.gameRenderer.getMainCamera().position();
        BlockPos pos = BlockPos.containing(cam);
        boolean in = Blizzard.inside(level, pos);
        float calm = Blizzard.calm(level.getGameTime());
        cave += ((in && StormCave.of(mc.player).exists() ? calm * calm : 0.0F) - cave) * 0.04F;
        float want = 0.0F;
        if (!in && level.dimension() == Level.OVERWORLD && cam.y > -40.0) {
            float night = night(level.getOverworldClockTime());
            if (night > 0.0F && level.getBiome(pos).value().coldEnoughToSnow(pos, level.getSeaLevel())) want = night * (1.0F - level.getRainLevel(1.0F)) * (float) Mth.clamp((cam.y + 40.0) / 60.0, 0.0, 1.0);
        }
        sky += (want - sky) * 0.03F;
    }

    /** 1 at night, some nights brighter than others. */
    private static float night(long clock) {
        long time = Math.floorMod(clock, 24000L), day = Math.floorDiv(clock, 24000L);
        float dark = Mth.clamp(Math.min(time - 13000L, 23000L - time) / 1500.0F, 0.0F, 1.0F);
        return dark * (0.7F + 0.3F * hash((int) day * 31 + 7));
    }

    private static float hash(int n) {
        n = (n << 13) ^ n;
        return ((n * (n * n * 15731 + 789221) + 1376312589) & 0x7fffffff) / 2147483647.0F;
    }

    @SubscribeEvent
    static void onAfterLevel(RenderLevelStageEvent.AfterLevel event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false), above = Mth.lerp(partial, skyBefore, sky) * SKY, under = Mth.lerp(partial, caveBefore, cave) * CAVE;
        if (above < 0.01F && under < 0.01F) return;
        if (memory == null) memory = new ByteBufferBuilder(1 << 16);
        BufferBuilder builder = new BufferBuilder(memory, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        float time = (mc.level.getGameTime() % 240000L + partial) / 20.0F;
        Vec3 cam = mc.gameRenderer.getMainCamera().position();
        if (above >= 0.01F) {
            // hung round whoever looks, like the stars
            for (int i = 0; i < 4; i++) {
                float far = -190.0F + 95.0F * i;
                curtain(builder, i, time, above, 120, 5.0F, 105.0F + 9.0F * (i & 1), 78.0F, Vec3.ZERO, 0.0F, 1.0F, 0.0F, -300.0F, far, 1000.0F);
            }
        }
        StormCave place = StormCave.of(mc.player);
        if (under >= 0.01F && place.exists()) {
            Vec3 mouth = new Vec3(place.x() - cam.x, 0.0, place.z() - cam.z);
            for (int i = 0; i < 3; i++) curtain(builder, i + 7, time, under, 120, 3.2F, (float) (CAVE_LOW - cam.y) + 2.0F * i, CAVE_TALL - 5.0F, mouth, place.dx(), place.dz(), 1.0F, 40.0F, -75.0F + 75.0F * i, 170.0F);
        }
        MeshData mesh = builder.build();
        if (mesh == null) return;
        Matrix4fStack view = RenderSystem.getModelViewStack();
        view.pushMatrix();
        view.set(event.getModelViewMatrix());
        TYPE.draw(mesh);
        view.popMatrix();
    }

    /**
     * One curtain of slats. It runs along the direction (dx, dz) from the given start and winds to both sides of a line
     * that far aside.
     */
    private static void curtain(BufferBuilder out, int number, float time, float strength, int slats, float wide, float low, float tall, Vec3 origin, float dx, float dz, float inCave, float start, float aside, float fog) {
        if (inCave == 0.0F) {
            dx = 1.0F;
            dz = 0.0F;
        }
        float phase = number * 2.4F, size = inCave == 0.0F ? 1.0F : 0.6F;
        float beforeX = 0.0F, beforeZ = 0.0F, beforeLow = 0.0F;
        for (int i = 0; i <= slats; i++) {
            float along = start + i * wide, s = i * 0.11F + phase;
            float side = aside + size * (34.0F * Mth.sin(s * 0.55F + time * 0.021F) + 13.0F * Mth.sin(s * 1.7F - time * 0.043F) + 4.0F * Mth.sin(s * 4.1F + time * 0.11F));
            float x = (float) origin.x + dx * along - dz * side, z = (float) origin.z + dz * along + dx * side, foot = low + size * (7.0F * Mth.sin(s * 0.8F - time * 0.03F) + 2.5F * Mth.sin(s * 2.9F + time * 0.07F));
            if (i > 0) {
                // broad waves of light run along it, and every slat flickers a little by itself
                float own = hash(i * 73 + number * 911), glow = 0.5F + 0.5F * Mth.sin(s * 0.9F - time * 0.16F);
                glow = 0.22F + 0.78F * glow * glow * (0.62F + 0.38F * Mth.sin(s * 3.3F + time * 0.29F));
                glow *= 0.72F + 0.28F * Mth.sin(own * 40.0F + time * (0.5F + own));
                float ends = Math.min(1.0F, Math.min(i, slats - i) / 18.0F), away = Mth.sqrt(x * x + z * z + foot * foot);
                float alpha = Math.max(0.0F, glow) * ends * strength * (inCave == 0.0F ? 1.0F : (float) Math.exp(-away / fog));
                int a = (int) (Mth.clamp(alpha, 0.0F, 1.0F) * 255.0F);
                if (a > 1) {
                    float height = tall * (0.62F + 0.38F * own) * (0.8F + 0.2F * Mth.sin(s * 1.3F + time * 0.05F)), u = (number & 1) * 0.5F + 0.25F;
                    int color = a << 24 | 0xFFFFFF;
                    out.addVertex(beforeX, beforeLow, beforeZ).setUv(u, 1.0F).setColor(color);
                    out.addVertex(x, beforeLow, z).setUv(u, 1.0F).setColor(color);
                    out.addVertex(x, beforeLow + height, z).setUv(u, 0.0F).setColor(color);
                    out.addVertex(beforeX, beforeLow + height, beforeZ).setUv(u, 0.0F).setColor(color);
                }
            }
            beforeX = x;
            beforeZ = z;
            // the lower edge goes in steps
            beforeLow = Math.round(foot / 1.5F) * 1.5F;
        }
    }
}
