package com.huwng.alterna.client.crab;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.client.scanner.ScanGlow;
import com.huwng.alterna.client.water.RiftSea;
import com.huwng.alterna.entity.crab.RaftShape;
import com.huwng.alterna.entity.crab.RaftSwarm;
import com.huwng.alterna.entity.crab.ScuttleraftEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Draws every crab of a Scuttleraft where {@link RaftSwarm} has it. */
public class ScuttleraftRenderer extends EntityRenderer<ScuttleraftEntity, ScuttleraftRenderState> {
    public static final Identifier TEXTURE = Alterna.id("textures/entity/scuttler/scuttler.png");
    /** Legs are single sheets seen from both sides, so nothing is culled. */
    public static final RenderType SOLID = RenderTypes.entityCutout(TEXTURE);
    public static final RenderType GLOW = RenderTypes.eyes(Alterna.id("textures/entity/scuttler/scuttler_glow.png"));
    private static final int COUNT = RaftShape.COUNT, STRIDE = ScuttleraftRenderState.STRIDE;

    private final CrabMesh.Stamp stamp = new CrabMesh.Stamp();
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

    public ScuttleraftRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ScuttleraftRenderState createRenderState() {
        return new ScuttleraftRenderState();
    }

    @Override
    public boolean shouldRender(ScuttleraftEntity entity, Frustum frustum, double camX, double camY, double camZ) {
        return entity.distanceToSqr(camX, camY, camZ) < 112.0 * 112.0 && frustum.isVisible(this.getBoundingBoxForCulling(entity));
    }

    @Override
    protected AABB getBoundingBoxForCulling(ScuttleraftEntity entity) {
        return entity.getBoundingBox().inflate(14.0, 13.0, 14.0);
    }

    @Override
    public void extractRenderState(ScuttleraftEntity raft, ScuttleraftRenderState state, float partialTick) {
        super.extractRenderState(raft, state, partialTick);
        RaftSwarm s = raft.swarm();
        state.count = 0;
        if (s == null || !s.ready()) return;
        state.awake = raft.awake(partialTick);
        state.scan = ScanGlow.strength(raft, partialTick);
        // asleep it keeps its dark undersides turned out: a shadow under the water
        float dark = Mth.lerp(Math.min(1.0F, state.awake * 1.8F), 0.5F, 1.0F);
        boolean flat = raft.phase().form == RaftShape.Form.RAFT;
        Vec3 origin = raft.getPosition(partialTick), cam = Minecraft.getInstance().gameRenderer.getMainCamera().position();
        // what the murky water hides anyway need not be drawn
        double sight = RiftSea.cameraInside() ? RiftSea.viewDistance(cam.y) + 3.0 : 112.0;
        int n = 0;
        for (int i = 0; i < COUNT; i++) {
            float size = Mth.lerp(partialTick, s.sizeO[i], s.size[i]);
            if (size < 0.05F) continue;
            double x = Mth.lerp(partialTick, s.xo[i], s.x[i]), y = Mth.lerp(partialTick, s.yo[i], s.y[i]), z = Mth.lerp(partialTick, s.zo[i], s.z[i]);
            double far = Math.sqrt(cam.distanceToSqr(x, y, z));
            if (far > sight || far < 0.45) continue;
            if (s.light[i] < 0) {
                // a crab half inside a rock would come out black
                boolean buried = raft.level().getBlockState(this.pos.set(x, y + 0.2, z)).canOcclude();
                s.light[i] = buried ? state.lightCoords : LevelRenderer.getLightCoords(raft.level(), this.pos);
            }
            int o = n * STRIDE;
            float[] c = state.crab;
            c[o] = (float) (x - origin.x);
            c[o + 1] = (float) (y - origin.y);
            c[o + 2] = (float) (z - origin.z);
            for (int k = 0; k < 6; k++) c[o + 3 + k] = Mth.lerp(partialTick, s.dirO[i * 6 + k], s.dir[i * 6 + k]);
            // small right before the eyes, so that whoever is caught in the middle can still see something
            c[o + 9] = size * Mth.clamp((float) far / 2.0F, 0.25F, 1.0F);
            c[o + 10] = Mth.lerp(partialTick, s.legsO[i], s.legs[i]);
            c[o + 11] = ((i >= RaftShape.DECK && i < RaftShape.DECK + RaftShape.CORE && flat ? 0.5F : 0.86F) + 0.14F * (float) RaftShape.lot(i)) * dark;
            // they do not all wake at the same moment, and now and then one blinks
            c[o + 12] = (raft.tickCount + i * 13) % 110 < 4 ? 0.0F : Mth.clamp(state.awake * 1.7F - (float) RaftShape.lot(i) * 0.7F, 0.0F, 1.0F);
            state.index[n] = i;
            state.light[n] = s.light[i];
            state.flash[n] = s.flash[i] > 0.0F;
            state.legs[n] = far < 40.0;
            n++;
        }
        state.count = n;
    }

    @Override
    public void submit(ScuttleraftRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.count > 0 && !state.isInvisible) {
            collector.submitCustomGeometry(poseStack, SOLID, (pose, buffer) -> this.solid(state, pose, buffer));
            if (state.awake > 0.02F) collector.submitCustomGeometry(poseStack, GLOW, (pose, buffer) -> this.eyes(state, pose, buffer));
            if (state.scan > 0.0F) {
                int color = ScanGlow.color(state.scan);
                collector.order(1).submitCustomGeometry(poseStack, ScanGlow.type(state.ageInTicks), (pose, buffer) -> {
                    for (int k = 0; k < state.count; k++) {
                        this.place(state, k, pose);
                        this.stamp.put(buffer, CrabMesh.BODY, 0, color, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                    }
                });
            }
        }
        super.submit(state, poseStack, collector, camera);
    }

    private void place(ScuttleraftRenderState state, int k, PoseStack.Pose pose) {
        float[] c = state.crab;
        int o = k * STRIDE;
        this.stamp.set(pose, c[o], c[o + 1], c[o + 2], c[o + 3], c[o + 4], c[o + 5], c[o + 6], c[o + 7], c[o + 8], c[o + 9]);
    }

    private void solid(ScuttleraftRenderState state, PoseStack.Pose pose, VertexConsumer out) {
        for (int k = 0; k < state.count; k++) {
            int i = state.index[k], variant = i * 7 % 4, light = state.light[k];
            this.place(state, k, pose);
            int c = (int) (state.crab[k * STRIDE + 11] * 255.0F), color = ARGB.color(255, c, c, c), overlay = OverlayTexture.pack(0.0F, state.flash[k]);
            this.stamp.put(out, CrabMesh.BODY, variant, color, light, overlay);
            this.stamp.put(out, CrabMesh.EYES, variant, color, light, overlay);
            this.stamp.put(out, CrabMesh.claws((i & 1) == 0, i % 5 == 0 ? 0.25F : 0.0F), variant, color, light, overlay);
            if (state.legs[k]) this.stamp.put(out, CrabMesh.legs(state.crab[k * STRIDE + 10]), variant, color, light, overlay);
        }
    }

    private void eyes(ScuttleraftRenderState state, PoseStack.Pose pose, VertexConsumer out) {
        for (int k = 0; k < state.count; k++) {
            float lit = state.crab[k * STRIDE + 12];
            if (lit <= 0.02F) continue;
            this.place(state, k, pose);
            // the glow layer blends by alpha
            this.stamp.put(out, CrabMesh.EYES, 0, ARGB.color((int) (lit * 255.0F), 255, 255, 255), LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }
    }
}
