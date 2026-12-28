package com.huwng.alterna.client.frost;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.block.frost.ModFrost;
import com.huwng.alterna.block.frost.SnowBoulder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** A ball made of three boxes that rolls as fast as it moves. */
@EventBusSubscriber(modid = Alterna.MODID, value = Dist.CLIENT)
final class SnowBoulderRenderer extends EntityRenderer<SnowBoulder, SnowBoulderRenderer.State> {
    private static final RenderType TYPE = RenderTypes.entitySolid(Alterna.id("textures/entity/snow_boulder.png"));
    /** Half the long and the short sides, of a ball that is 1 across. */
    private static final float LONG = 0.5F, SHORT = 0.375F;

    static final class State extends EntityRenderState {
        final Quaternionf turn = new Quaternionf();
        float size;
    }

    private static final class Roll {
        final Quaternionf turn = new Quaternionf();
        Vec3 at;
    }

    private final Map<SnowBoulder, Roll> rolls = new WeakHashMap<>();

    private SnowBoulderRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @SubscribeEvent
    static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModFrost.SNOW_BOULDER.get(), SnowBoulderRenderer::new);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(SnowBoulder ball, State state, float partial) {
        super.extractRenderState(ball, state, partial);
        state.size = ball.size();
        state.shadowRadius = state.size * 0.45F;
        Roll roll = this.rolls.computeIfAbsent(ball, b -> new Roll());
        Vec3 at = ball.getPosition(partial);
        if (roll.at != null) {
            double x = at.x - roll.at.x, z = at.z - roll.at.z, far = Math.hypot(x, z);
            if (far > 1.0E-5 && far < 4) roll.turn.premul(new Quaternionf().rotationAxis((float) (far / (state.size * 0.5)), (float) (z / far), 0.0F, (float) (-x / far))).normalize();
        }
        roll.at = at;
        state.turn.set(roll.turn);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        pose.translate(0.0F, state.size * 0.47F, 0.0F);
        pose.mulPose(state.turn);
        pose.scale(state.size, state.size, state.size);
        collector.submitCustomGeometry(pose, TYPE, (last, out) -> {
            for (int box = 0; box < 3; box++) for (Direction side : Direction.values()) face(last, out, state, box, side);
        });
        pose.popPose();
        super.submit(state, pose, collector, camera);
    }

    private static void face(PoseStack.Pose last, VertexConsumer out, State state, int box, Direction side) {
        Vector3f normal = side.getUnitVec3f().get(new Vector3f()), u = side.getAxis() == Direction.Axis.Y ? new Vector3f(1.0F, 0.0F, 0.0F) : new Vector3f(0.0F, 1.0F, 0.0F).cross(normal), v = normal.cross(u, new Vector3f());
        float n = half(box, normal), a = half(box, u), b = half(box, v);
        // snow is bright from every side: the shade of the faces is only half as deep as that of other things
        Vector3f shade = last.transformNormal(normal, new Vector3f()).mul(0.55F).add(0.0F, 0.6F, 0.0F).normalize();
        for (int i = 0; i < 4; i++) {
            float s = i == 1 || i == 2 ? 1.0F : -1.0F, t = i > 1 ? 1.0F : -1.0F;
            out.addVertex(last, normal.x * n + u.x * a * s + v.x * b * t, normal.y * n + u.y * a * s + v.y * b * t, normal.z * n + u.z * a * s + v.z * b * t).setColor(-1)
                    .setUv(0.5F + a * s, 0.5F - b * t).setOverlay(OverlayTexture.NO_OVERLAY).setLight(state.lightCoords).setNormal(shade.x, shade.y, shade.z);
        }
    }

    private static float half(int box, Vector3f axis) {
        int which = Math.abs(axis.x) > 0.5F ? 0 : Math.abs(axis.y) > 0.5F ? 1 : 2;
        return which == box ? LONG : SHORT;
    }
}
