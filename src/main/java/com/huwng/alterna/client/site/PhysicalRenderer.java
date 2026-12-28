package com.huwng.alterna.client.site;

import com.huwng.alterna.site.crate.CrateEntity;
import com.huwng.alterna.site.crate.CrateKind;
import com.huwng.alterna.site.glow.GlowCubeEntity;
import com.huwng.alterna.site.physics.PhysicalEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** Boxes and glow cubes, turned the way physics left them. */
abstract class PhysicalRenderer<T extends PhysicalEntity, S extends PhysicalRenderer.State> extends EntityRenderer<T, S> {
    static class State extends EntityRenderState {
        final Quaternionf turn = new Quaternionf();
        Vec3 size = Vec3.ZERO;
        boolean pointedAt;
    }

    PhysicalRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void extractRenderState(T entity, S state, float partial) {
        super.extractRenderState(entity, state, partial);
        state.turn.set(entity.turn(partial));
        state.size = entity.size();
        Minecraft mc = Minecraft.getInstance();
        state.pointedAt = !mc.options.hideGui && mc.hitResult instanceof EntityHitResult hit && hit.getEntity() == entity && entity.carrier() == null;
    }

    /** The label by the crosshair says it already. */
    @Override
    protected boolean shouldShowName(T entity, double distance) {
        return false;
    }

    @Override
    public void submit(S state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        pose.mulPose(state.turn);
        pose.pushPose();
        this.submitModel(state, pose, collector);
        pose.popPose();
        if (state.pointedAt) {
            float x = (float) state.size.x * 0.5F + 0.002F, y = (float) state.size.y * 0.5F + 0.002F, z = (float) state.size.z * 0.5F + 0.002F;
            collector.submitCustomGeometry(pose, RenderTypes.lines(), (last, out) -> {
                for (int i = 0; i < 12; i++) {
                    int axis = i / 4;
                    float a = (i & 1) == 0 ? -1.0F : 1.0F, b = (i & 2) == 0 ? -1.0F : 1.0F;
                    for (int end = -1; end <= 1; end += 2) {
                        float px = axis == 0 ? end : a, py = axis == 1 ? end : axis == 0 ? a : b, pz = axis == 2 ? end : b;
                        out.addVertex(last, px * x, py * y, pz * z).setColor(0x66000000).setNormal(last, axis == 0 ? 1.0F : 0.0F, axis == 1 ? 1.0F : 0.0F, axis == 2 ? 1.0F : 0.0F)
                                .setLineWidth(Minecraft.getInstance().getWindow().getAppropriateLineWidth());
                    }
                }
            });
        }
        pose.popPose();
        super.submit(state, pose, collector, camera);
    }

    abstract void submitModel(S state, PoseStack pose, SubmitNodeCollector collector);

    static final class Crates extends PhysicalRenderer<CrateEntity, Crates.CrateState> {
        static final class CrateState extends State {
            CrateKind kind = CrateKind.CARDBOARD;
            float lid;
        }

        Crates(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public CrateState createRenderState() {
            return new CrateState();
        }

        @Override
        public void extractRenderState(CrateEntity crate, CrateState state, float partial) {
            super.extractRenderState(crate, state, partial);
            state.kind = crate.kind();
            state.lid = crate.lid(partial);
            // in the hands of whoever carries it, not where the server has got to with it
            CarrySway.Place place = CarrySway.of(crate, partial);
            if (place == null) return;
            state.x = place.at().x;
            state.y = place.at().y;
            state.z = place.at().z;
            state.turn.set(place.turn());
        }

        @Override
        void submitModel(CrateState state, PoseStack pose, SubmitNodeCollector collector) {
            float height = (float) state.size.y;
            pose.translate(-0.5F, -height * 0.5F, -0.5F);
            ModelParts.submit(pose, collector, ModelParts.quads(state.kind.id + "_than"), state.lightCoords, -1);
            if (state.lid > 0.0F) {
                float open = 1.0F - (1.0F - state.lid) * (1.0F - state.lid), y = height - state.kind.lid(), z = 0.5F - (float) state.size.z * 0.5F;
                pose.translate(0.0F, y, z);
                pose.mulPose(Axis.XP.rotationDegrees(-82.0F * open));
                pose.translate(0.0F, -y, -z);
            }
            ModelParts.submit(pose, collector, ModelParts.quads(state.kind.id + "_nap"), state.lightCoords, -1);
        }
    }

    static final class Cubes extends PhysicalRenderer<GlowCubeEntity, Cubes.CubeState> {
        static final class CubeState extends State {
            DyeColor color = DyeColor.WHITE;
        }

        Cubes(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public CubeState createRenderState() {
            return new CubeState();
        }

        @Override
        public void extractRenderState(GlowCubeEntity cube, CubeState state, float partial) {
            super.extractRenderState(cube, state, partial);
            state.color = cube.color();
        }

        @Override
        void submitModel(CubeState state, PoseStack pose, SubmitNodeCollector collector) {
            pose.translate(-0.5F, -0.5F, -0.5F);
            ModelParts.submit(pose, collector, ModelParts.quads(state.color.getName()), 15728880, -1);
        }
    }
}
