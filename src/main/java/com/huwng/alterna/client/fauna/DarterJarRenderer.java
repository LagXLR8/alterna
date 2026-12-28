package com.huwng.alterna.client.fauna;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.block.entity.DarterJarBlockEntity;
import com.huwng.alterna.client.ModModelLayers;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The Rift Darter in a jar: hangs in the air, darts to another place, and now and then sits down on the twig. */
public class DarterJarRenderer implements BlockEntityRenderer<DarterJarBlockEntity, DarterJarRenderer.State> {
    public static class State extends BlockEntityRenderState {
        final DragonflyRenderState fly = new DragonflyRenderState();
        Vec3 at = Vec3.ZERO;
        float yaw;
    }

    private static final RenderType BODY = RenderTypes.entityCutout(Alterna.id("textures/entity/rift_darter/rift_darter.png")),
            WINGS = RenderTypes.entityTranslucent(Alterna.id("textures/entity/rift_darter/rift_darter.png")), GLOW = RenderTypes.eyes(Alterna.id("textures/entity/rift_darter/rift_darter_glow.png"));
    private static final float SIZE = 0.28F;
    /** Ticks it stays at one place, and how many of these it takes to get there. */
    private static final float STAY = 46.0F, DASH = 11.0F;

    private final DragonflyModel body, wings;

    public DarterJarRenderer(BlockEntityRendererProvider.Context context) {
        this.body = DragonflyModel.darter(context.bakeLayer(ModModelLayers.RIFT_DARTER), false);
        this.wings = DragonflyModel.darter(context.bakeLayer(ModModelLayers.RIFT_DARTER), true);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    private static float random(long seed, long n, int what) {
        return (Mth.getSeed((int) (seed ^ n * 7919L), (int) n * 31 + what, (int) (seed >>> 32) + what * 131) >>> 20 & 0xFFF) / 4095.0F;
    }

    /** Every fifth place is the twig; it stays there for two turns. */
    private static boolean sits(long n) {
        return n % 6L >= 4L;
    }

    private static Vec3 place(long seed, long n) {
        if (sits(n)) return new Vec3(0.02, 0.44, 0.02);
        return new Vec3((random(seed, n, 1) - 0.5) * 0.18, 0.30 + random(seed, n, 2) * 0.27, (random(seed, n, 3) - 0.5) * 0.18);
    }

    private static float facing(long seed, long n) {
        return sits(n) ? 45.0F : random(seed, n, 4) * 360.0F;
    }

    @Override
    public void extractRenderState(DarterJarBlockEntity jar, State s, float partial, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay cracks) {
        BlockEntityRenderer.super.extractRenderState(jar, s, partial, camera, cracks);
        long seed = jar.getBlockPos().asLong() * 0x9E3779B97F4A7C15L;
        float time = (jar.getLevel() == null ? 0L : jar.getLevel().getGameTime() % 240000L) + partial + (seed >>> 50 & 255L);
        long n = (long) (time / STAY);
        float t = time - n * STAY, k = Mth.clamp(t / DASH, 0.0F, 1.0F), e = k * k * (3.0F - 2.0F * k);
        float turn = Mth.clamp(t / 7.0F, 0.0F, 1.0F);
        Vec3 from = place(seed, n - 1L), to = place(seed, n);
        s.at = from.lerp(to, e);
        if (!sits(n)) s.at = s.at.add(Math.sin(time * 0.11) * 0.018, Math.sin(time * 0.17) * 0.014, Math.cos(time * 0.09) * 0.018);
        s.yaw = Mth.rotLerp(turn, facing(seed, n - 1L), facing(seed, n));
        DragonflyRenderState f = s.fly;
        f.ageInTicks = time;
        f.perch = sits(n) ? (sits(n - 1L) ? 1.0F : e) : sits(n - 1L) ? 1.0F - Math.min(1.0F, k * 2.5F) : 0.0F;
        f.buzz = time * 2.6F;
        f.pitch = Mth.sin(k * Mth.PI) * 0.35F;
        f.roll = Mth.sin(turn * Mth.PI) * Mth.clamp(Mth.wrapDegrees(facing(seed, n) - facing(seed, n - 1L)) / 180.0F, -1.0F, 1.0F) * 0.6F;
        f.yRot = 22.0F * Mth.sin(time * 0.05F) * Mth.sin(time * 0.013F);
        f.xRot = 8.0F * Mth.sin(time * 0.037F);
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        pose.pushPose();
        pose.translate(0.5 + s.at.x, s.at.y, 0.5 + s.at.z);
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - s.yaw));
        pose.scale(-SIZE, -SIZE, SIZE);
        pose.translate(0.0F, -14.0F / 16.0F, -10.0F / 16.0F);           // turn about its middle, not about its chest
        out.submitModel(this.body, s.fly, pose, BODY, s.lightCoords, OverlayTexture.NO_OVERLAY, 0, null);
        out.order(1).submitModel(this.body, s.fly, pose, GLOW, 15728880, OverlayTexture.NO_OVERLAY, 0, null);
        out.order(2).submitModel(this.wings, s.fly, pose, WINGS, s.lightCoords, OverlayTexture.NO_OVERLAY, 0, null);
        pose.popPose();
    }
}
