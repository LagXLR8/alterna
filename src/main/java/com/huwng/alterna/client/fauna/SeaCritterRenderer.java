package com.huwng.alterna.client.fauna;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.block.SeaCritterBlock;
import com.huwng.alterna.block.entity.SeaCritterBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** Starfish that slowly bend and lift their arms, and sea urchins whose spines sway and turn towards whoever comes close. Lengths are in pixels. */
public class SeaCritterRenderer implements BlockEntityRenderer<SeaCritterBlockEntity, SeaCritterRenderer.State> {
    public static class State extends BlockEntityRenderState {
        Direction up = Direction.UP;
        boolean urchin, glows;
        int kind;
        float time, turn;
        /** Urchins: which way the spines lean, in the frame of the block it sits on. */
        final Vector3f lean = new Vector3f();
    }

    private static final RenderType STAR = RenderTypes.entityCutout(Alterna.id("textures/entity/starfish.png")), URCHIN = RenderTypes.entityCutout(Alterna.id("textures/entity/sea_urchin.png"));
    private static final int FULL = 15728880;

    public SeaCritterRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public int getViewDistance() {
        return 48;
    }

    @Override
    public void extractRenderState(SeaCritterBlockEntity it, State s, float partial, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay cracks) {
        BlockEntityRenderer.super.extractRenderState(it, s, partial, camera, cracks);
        BlockState state = it.getBlockState();
        if (!(state.getBlock() instanceof SeaCritterBlock block)) return;
        long seed = Mth.getSeed(it.getBlockPos());
        s.up = state.getValue(SeaCritterBlock.FACING);
        s.urchin = block instanceof SeaCritterBlock.Urchin;
        s.kind = state.getValue(block.kind());
        s.glows = SeaCritterBlock.glows(state);
        s.time = (it.getLevel() == null ? 0L : it.getLevel().getGameTime() % 1728000L) + partial + (seed >>> 8 & 1023L);
        s.turn = (seed >>> 20 & 7L) * Mth.PI / 8.0F;
        s.lean.set(0.0F);
        if (s.urchin) {
            Vec3 to = camera.subtract(Vec3.atCenterOf(it.getBlockPos()));
            double d = to.length();
            float near = (float) Mth.clamp((4.5 - d) / 2.5, 0.0, 1.0);
            if (near > 0.0F) s.up.getRotation().conjugate().transform(s.lean.set((float) (to.x / d), (float) (to.y / d), (float) (to.z / d))).rotateY(-s.turn).mul(near * 0.55F);
        }
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(s.up.getRotation());
        pose.translate(0.0F, -0.5F, 0.0F);
        pose.mulPose(new org.joml.Quaternionf().rotationY(s.turn + (s.urchin ? 0.0F : 0.10F * Mth.sin(s.time * 0.013F))));
        float scale = 1.0F / 16.0F;
        pose.scale(scale, scale, scale);
        out.submitCustomGeometry(pose, s.urchin ? URCHIN : STAR, s.urchin ? (p, buf) -> urchin(p, buf, s) : (p, buf) -> star(p, buf, s));
        pose.popPose();
    }

    // ------------------------------------------------------------------ drawing

    private static final class Pen {
        final PoseStack.Pose pose;
        final VertexConsumer buf;
        final int light;
        final float w, h;
        final Vector3f v = new Vector3f(), n = new Vector3f();
        float u0, v0;

        Pen(PoseStack.Pose pose, VertexConsumer buf, int light, float w, float h) {
            this.pose = pose;
            this.buf = buf;
            this.light = light;
            this.w = w;
            this.h = h;
        }

        void at(Matrix4f m, float x, float y, float z, float u, float v) {
            m.transformPosition(this.v.set(x, y, z));
            this.buf.addVertex(this.pose, this.v.x, this.v.y, this.v.z).setColor(-1).setUv((this.u0 + u) / this.w, (this.v0 + v) / this.h).setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(this.light).setNormal(this.pose, this.n.x, this.n.y, this.n.z);
        }

        void normal(Matrix4f m, float x, float y, float z) {
            m.transformDirection(this.n.set(x, y, z)).normalize();
        }
    }

    /** The five upper sides of a box that lies on the ground, from z0 to z1. Its top is at (u, v) on the texture, the sides at (su, sv) as a strip along z, the end below the top. */
    private static void slab(Pen p, Matrix4f m, float w, float h, float z0, float z1, float u, float v, float su, float sv) {
        float a = w / 2.0F, l = z1 - z0;
        p.normal(m, 0.0F, 1.0F, 0.0F);
        p.at(m, -a, h, z0, u, v);
        p.at(m, -a, h, z1, u, v + l);
        p.at(m, a, h, z1, u + w, v + l);
        p.at(m, a, h, z0, u + w, v);
        p.normal(m, 0.0F, -1.0F, 0.0F);
        p.at(m, a, 0.0F, z0, u + w, v);
        p.at(m, a, 0.0F, z1, u + w, v + l);
        p.at(m, -a, 0.0F, z1, u, v + l);
        p.at(m, -a, 0.0F, z0, u, v);
        for (int side = -1; side <= 1; side += 2) {
            p.normal(m, side, 0.0F, 0.0F);
            p.at(m, a * side, h, z0, su, sv);
            p.at(m, a * side, 0.0F, z0, su + 2.0F, sv);
            p.at(m, a * side, 0.0F, z1, su + 2.0F, sv + l);
            p.at(m, a * side, h, z1, su, sv + l);
            p.normal(m, 0.0F, 0.0F, side);
            float z = side < 0 ? z0 : z1;
            p.at(m, -a, h, z, u, v + l);
            p.at(m, -a, 0.0F, z, u, v + l + 2.0F);
            p.at(m, a, 0.0F, z, u + w, v + l + 2.0F);
            p.at(m, a, h, z, u + w, v + l);
        }
    }

    private static void star(PoseStack.Pose pose, VertexConsumer buf, State s) {
        Pen p = new Pen(pose, buf, s.glows ? FULL : s.lightCoords, 128.0F, 64.0F);
        p.u0 = s.kind % 8 * 16;
        p.v0 = s.kind / 8 * 16;
        Matrix4f m = new Matrix4f();
        for (int i = 0; i < 5; i++) {
            float phase = i * 2.513F, lift = Math.max(0.0F, Mth.sin(s.time * 0.028F + phase)), wag = Mth.sin(s.time * 0.041F + phase * 1.7F);
            // never quite level with its neighbours, or they would flicker where they overlap
            m.rotationY(i * Mth.TWO_PI / 5.0F).translate(0.0F, 0.02F + i * 0.012F, 1.5F).rotateY(0.09F * wag).rotateX(-0.24F * lift);
            slab(p, m, 3.0F, 1.9F, 0.0F, 5.0F, 0.0F, 0.0F, 4.0F, 0.0F);
        }
        slab(p, m.rotationY(Mth.PI / 4.0F).translate(0.0F, 0.005F, 0.0F), 5.0F, 2.05F, -2.5F, 2.5F, 6.0F, 0.0F, 12.0F, 0.0F);
        slab(p, m.rotationY(0.0F).translate(0.0F, 0.01F, 0.0F), 5.0F, 2.1F, -2.5F, 2.5F, 6.0F, 0.0F, 12.0F, 0.0F);
    }

    /** A flat piece with spines on it, 8 wide and 6 long, that leans out by this angle from standing upright. Drawn once; the render type shows both faces. */
    private static void spines(Pen p, Matrix4f m, float lean, float v) {
        m.rotateX(lean);
        p.normal(m, 0.0F, 0.6F, 0.8F);
        p.at(m, -4.0F, 6.0F, 0.0F, 7.0F, v);
        p.at(m, -4.0F, 0.0F, 0.0F, 7.0F, v + 6.0F);
        p.at(m, 4.0F, 0.0F, 0.0F, 15.0F, v + 6.0F);
        p.at(m, 4.0F, 6.0F, 0.0F, 15.0F, v);
    }

    private static void urchin(PoseStack.Pose pose, VertexConsumer buf, State s) {
        Pen p = new Pen(pose, buf, s.glows ? FULL : s.lightCoords, 128.0F, 32.0F);
        p.u0 = s.kind % 8 * 16;
        p.v0 = s.kind / 8 * 16;
        Matrix4f m = new Matrix4f();
        p.normal(m, 0.0F, 1.0F, 0.0F);
        p.at(m, -3.0F, 6.0F, -3.0F, 0.0F, 0.0F);
        p.at(m, -3.0F, 6.0F, 3.0F, 0.0F, 6.0F);
        p.at(m, 3.0F, 6.0F, 3.0F, 6.0F, 6.0F);
        p.at(m, 3.0F, 6.0F, -3.0F, 6.0F, 0.0F);
        for (int i = 0; i < 4; i++) {
            m.rotationY(i * Mth.HALF_PI);
            p.normal(m, 0.0F, 0.0F, 1.0F);
            p.at(m, -3.0F, 6.0F, 3.0F, 0.0F, 6.0F);
            p.at(m, -3.0F, 0.0F, 3.0F, 0.0F, 12.0F);
            p.at(m, 3.0F, 0.0F, 3.0F, 6.0F, 12.0F);
            p.at(m, 3.0F, 6.0F, 3.0F, 6.0F, 6.0F);
            // towards whoever is near they stand up higher
            float a = i * Mth.HALF_PI, to = s.lean.x * Mth.sin(a) + s.lean.z * Mth.cos(a), sway = 0.10F * Mth.sin(s.time * 0.05F + i * 1.9F);
            spines(p, m.rotationY(a).translate(0.0F, 5.9F, 2.9F), 0.62F + sway + to * 0.5F, 0.0F);
            spines(p, m.rotationY(a).translate(0.0F, 1.6F, 2.9F), 1.32F + sway * 0.6F - Math.abs(to) * 0.3F, 6.0F);
            // and one out of every upright edge
            m.rotationY(a + Mth.PI / 4.0F).translate(0.0F, 3.4F, 4.1F).rotateZ(Mth.HALF_PI);
            spines(p, m.rotateX(Mth.HALF_PI + 0.12F * Mth.sin(s.time * 0.043F + i * 2.3F)), 0.0F, 0.0F);
        }
    }
}
