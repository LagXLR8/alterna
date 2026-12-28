package com.huwng.alterna.client.climb;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.climb.Climb;
import com.huwng.alterna.climb.IceScrewEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.core.Direction;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.standalone.SimpleUnbakedStandaloneModel;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import org.joml.Vector3f;
import org.joml.Vector3fc;

@EventBusSubscriber(modid = Alterna.MODID, value = Dist.CLIENT)
final class ClimbModels {
    static final StandaloneModelKey<QuadCollection> AXE = new StandaloneModelKey<>(() -> "alterna:ice axe"), SCREW = new StandaloneModelKey<>(() -> "alterna:ice screw");

    @SubscribeEvent
    static void onModels(ModelEvent.RegisterStandalone event) {
        event.register(AXE, SimpleUnbakedStandaloneModel.quadCollection(Alterna.id("item/ice_axe_in_hand")));
        event.register(SCREW, SimpleUnbakedStandaloneModel.quadCollection(Alterna.id("block/ice_screw_placed")));
    }

    @SubscribeEvent
    static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Climb.SCREW.get(), Screws::new);
    }

    /** Drawn like a creature, not like an item: Iris 1.11 stops the game over items in the world. */
    static void submit(PoseStack pose, SubmitNodeCollector collector, StandaloneModelKey<QuadCollection> key, int light) {
        QuadCollection model = Minecraft.getInstance().getModelManager().getStandaloneModel(key);
        List<BakedQuad> quads = model == null ? List.of() : model.getAll();
        if (quads.isEmpty()) return;
        collector.submitCustomGeometry(pose, RenderTypes.entityCutoutCull(quads.getFirst().materialInfo().sprite().atlasLocation()), (last, out) -> {
            for (BakedQuad quad : quads) {
                Vector3f normal = last.transformNormal(quad.direction().getUnitVec3f(), new Vector3f());
                // flat parts would be black from one side
                normal.mul(0.5F).add(0.0F, 0.8F, 0.0F).normalize();
                for (int i = 0; i < 4; i++) {
                    Vector3fc at = quad.position(i);
                    long uv = quad.packedUV(i);
                    out.addVertex(last, at.x(), at.y(), at.z()).setColor(-1).setUv(UVPair.unpackU(uv), UVPair.unpackV(uv)).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(normal.x, normal.y, normal.z);
                }
            }
        });
    }

    static final class State extends EntityRenderState {
        Direction face = Direction.NORTH;
    }

    static final class Screws extends EntityRenderer<IceScrewEntity, State> {
        Screws(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public State createRenderState() {
            return new State();
        }

        @Override
        public void extractRenderState(IceScrewEntity entity, State state, float partial) {
            super.extractRenderState(entity, state, partial);
            state.face = entity.face();
        }

        @Override
        public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
            pose.pushPose();
            if (state.face.getAxis().isVertical()) pose.mulPose(Axis.XP.rotationDegrees(state.face == Direction.UP ? 90.0F : -90.0F));
            else pose.mulPose(Axis.YP.rotationDegrees(180.0F - state.face.toYRot()));
            pose.scale(0.62F, 0.62F, 0.62F);
            // the surface is at the south side of the model
            pose.translate(-0.5F, -0.5F, -1.0F);
            ClimbModels.submit(pose, collector, SCREW, state.lightCoords);
            pose.popPose();
            super.submit(state, pose, collector, camera);
        }
    }

    private ClimbModels() {
    }
}
