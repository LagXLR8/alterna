package com.huwng.alterna.client.climb;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.climb.Climb;
import com.huwng.alterna.climb.FlagBlock;
import com.huwng.alterna.climb.FlagBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.jspecify.annotations.Nullable;

/** The cloth of a flag: a few stiff pieces hinged together, stretched out by a strong wind and hanging in folds without one. */
@EventBusSubscriber(modid = Alterna.MODID, value = Dist.CLIENT)
final class FlagRenderer implements BlockEntityRenderer<FlagBlockEntity, FlagRenderer.State> {
    /** Of the cloth, in blocks, and the height of its upper edge. */
    private static final float LONG = 28.0F / 16.0F, HIGH = 1.0F, TOP = 45.0F / 16.0F;
    private static final int STRIPS = 7;

    static final class State extends BlockEntityRenderState {
        DyeColor color = DyeColor.RED;
        float force, ripple, x, z;
    }

    @SubscribeEvent
    static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(Climb.FLAG_ENTITY.get(), context -> new FlagRenderer());
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(FlagBlockEntity flag, State state, float partial, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay cracks) {
        BlockEntityRenderState.extractBase(flag, state, cracks);
        state.color = flag.getBlockState().getValue(FlagBlock.COLOR);
        state.force = Mth.clamp(Mth.lerp(partial, flag.forceO, flag.force), 0.0F, 1.0F);
        state.ripple = Mth.lerp(partial, flag.rippleO, flag.ripple);
        // the cloth hangs two blocks above the foot, where it is often brighter
        if (flag.getLevel() != null) state.lightCoords = LevelRenderer.getLightCoords(flag.getLevel(), flag.getBlockPos().above(2));
        Vec3 wind = flag.downwind(partial);
        state.x = (float) wind.x;
        state.z = (float) wind.z;
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        collector.submitCustomGeometry(pose, RenderTypes.entityCutoutCull(Alterna.id("textures/entity/flag/" + state.color.getSerializedName() + ".png")), (last, out) -> {
            // the hinges: upper end, x y z
            float[][] at = new float[STRIPS + 1][];
            for (int i = 0; i <= STRIPS; i++) at[i] = edge(state, i / (float) STRIPS);
            for (int i = 0; i < STRIPS; i++) {
                float u0 = i / (float) STRIPS, u1 = (i + 1) / (float) STRIPS;
                float[] a = at[i], b = at[i + 1];
                // one shade for each piece: which way it is turned makes it show, whatever the light does
                float x = b[0] - a[0], z = b[2] - a[2], slope = (z * state.x - x * state.z) / Math.max(Mth.sqrt(x * x + z * z), 1.0E-4F);
                int shade = (int) (255.0F * Mth.clamp(0.92F + 0.28F * slope, 0.68F, 1.0F));
                corner(state, last, out, a, 0.0F, u0, shade);
                corner(state, last, out, a, HIGH, u0, shade);
                corner(state, last, out, b, HIGH, u1, shade);
                corner(state, last, out, b, 0.0F, u1, shade);
                // the other side apart: the game would light it as if it faced down
                corner(state, last, out, b, 0.0F, u1, shade);
                corner(state, last, out, b, HIGH, u1, shade);
                corner(state, last, out, a, HIGH, u0, shade);
                corner(state, last, out, a, 0.0F, u0, shade);
            }
        });
    }

    /** Upper end of the hinge at t of the length of the cloth. */
    private static float[] edge(State state, float t) {
        float f = state.force, slack = (1.0F - f) * (1.0F - f), loose = Math.min(1.0F, t * 2.5F);
        float out = 1.0F / 16.0F + LONG * t * Mth.lerp(slack, 0.95F, 0.42F), down = LONG * slack * 0.85F * (float) Math.pow(t, 1.35);
        float side = loose * ((0.06F + 0.17F * t) * Mth.sin(state.ripple - t * 8.5F) * (0.35F + 0.65F * f) + 0.075F * slack * Mth.sin(t * 15.0F));
        return new float[]{out * state.x - side * state.z, TOP - down, out * state.z + side * state.x};
    }

    private static void corner(State state, PoseStack.Pose last, VertexConsumer out, float[] at, float below, float u, int shade) {
        out.addVertex(last, 0.5F + at[0], at[1] - below, 0.5F + at[2]).setColor(shade, shade, shade, 255).setUv(u, below == 0.0F ? 0.0F : 1.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(state.lightCoords).setNormal(last, 0.0F, 1.0F, 0.0F);
    }

    @Override
    public AABB getRenderBoundingBox(FlagBlockEntity flag) {
        return new AABB(flag.getBlockPos()).inflate(1.6, 0.0, 1.6).expandTowards(0.0, 2.0, 0.0);
    }

    @Override
    public int getViewDistance() {
        return 192;
    }
}
