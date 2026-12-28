package com.huwng.alterna.client.climb;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.climb.Climb;
import com.huwng.alterna.climb.ClimbState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** Arms and axes: one's own as the eyes see them, stuck where the picks are, and the pose of everyone else. */
@EventBusSubscriber(modid = Alterna.MODID, value = Dist.CLIENT)
public final class ClimberHands {
    /**
     * For the arms of a player model, in its own space: x to its left, y down, z back.
     *
     * @param left where the left arm points, null if it is free
     * @param step which foot is up, -1..1
     */
    public record Pose(@Nullable Vector3f left, @Nullable Vector3f right, float step) {
    }

    public static final ContextKey<Pose> POSE = new ContextKey<>(Alterna.id("climbing"));

    /** In the model of the axe, in blocks: where the hand is, and from there to the tip of the pick. */
    private static final Vector3f GRIP = new Vector3f(8.0F, 3.0F, 8.0F).div(16.0F), TIP = new Vector3f(0.0F, 6.6F, -10.6F).div(16.0F);
    private static final float SIZE = 0.8F;

    /** An axe in front of the eyes: the hand, which way its head is up, which way the pick points. */
    private static final class Held {
        final Vector3f at = new Vector3f(), up = new Vector3f(0.0F, 1.0F, 0.0F), ahead = new Vector3f(0.0F, 0.0F, -1.0F);
        double time = -1.0;
    }

    private static final Held LEFT = new Held(), RIGHT = new Held();

    private ClimberHands() {
    }

    @SubscribeEvent
    static void registerArms(RegisterRenderStateModifiersEvent event) {
        event.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
            @Override
            public <T extends Avatar & ClientAvatarEntity> void accept(T avatar, AvatarRenderState state) {
                state.setRenderData(POSE, avatar instanceof Player player ? pose(player, state) : null);
            }
        });
    }

    private static @Nullable Pose pose(Player player, AvatarRenderState state) {
        ClimbState climb = ClimbState.of(player);
        Optional<ClimbState.Hold> left = climb.left(), right = climb.right();
        if (player == Minecraft.getInstance().player) {
            left = Climber.LEFT.set ? Optional.of(new ClimbState.Hold(Climber.LEFT.at, Climber.LEFT.face)) : Optional.empty();
            right = Climber.RIGHT.set ? Optional.of(new ClimbState.Hold(Climber.RIGHT.at, Climber.RIGHT.face)) : Optional.empty();
        }
        if (left.isEmpty() && right.isEmpty()) return null;
        return new Pose(left.map(hold -> towards(hold, state, 1.0F)).orElse(null), right.map(hold -> towards(hold, state, -1.0F)).orElse(null), Mth.sin((float) state.y * 3.2F));
    }

    private static Vector3f towards(ClimbState.Hold hold, AvatarRenderState state, float side) {
        float yaw = state.bodyRot * Mth.DEG_TO_RAD, cos = Mth.cos(yaw), sin = Mth.sin(yaw);
        float x = (float) (hold.at().x - state.x), y = (float) (hold.at().y - state.y), z = (float) (hold.at().z - state.z);
        // left is (cos, sin), forward is (-sin, cos)
        float l = x * cos + z * sin - side * 0.31F, f = -x * sin + z * cos;
        // the head of the axe is above the fist
        return new Vector3f(l, -(y - 1.32F - 0.3F), -f).normalize();
    }

    private static float ease(float t) {
        return t * t * (3.0F - 2.0F * t);
    }

    @SubscribeEvent
    static void onHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;
        HumanoidArm arm = event.getHand() == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        if (!Climb.armed(player, arm) || player.isScoping()) return;
        event.setCanceled(true);
        if (player.isInvisible()) return;
        float partial = event.getPartialTick(), side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        Climber.Pick pick = Climber.pick(arm);
        Held held = arm == HumanoidArm.RIGHT ? RIGHT : LEFT;
        Quaternionf view = mc.gameRenderer.getMainCamera().rotation().conjugate(new Quaternionf());
        // hands are drawn with a lens of their own
        float lens = (float) (Math.tan(Math.toRadians(35.0)) / Math.tan(Math.toRadians(mc.gameRenderer.getMainCamera().getFov() * 0.5)));
        Vector3f at = new Vector3f(side * 0.46F, -0.50F - 0.6F * event.getEquipProgress(), -0.80F), up = new Vector3f(side * -0.10F, 0.95F, -0.22F), ahead = new Vector3f(side * -0.12F, -0.22F, -0.96F);
        float follow = 0.45F, swing = pick.swing < 0 ? -1.0F : pick.swing + partial;
        Vec3 goal = pick.set ? pick.at : swing >= Climber.HITS - 1.4F && swing < Climber.HITS + 2.0F ? pick.aim : null;
        if (Climber.mantling() && pick.set) goal = pick.at;
        if (goal != null) {
            Vector3f tip = goal.subtract(player.getEyePosition(partial)).toVector3f().rotate(view);
            tip.mul(lens, lens, 1.0F);
            // so close to the wall an axe would fill the view: the same place, drawn from further back
            float far = tip.length();
            if (far > 1.0E-3F && far < 1.45F) tip.mul((1.05F + 0.276F * far) / far);
            Vec3 in = pick.face.getUnitVec3().scale(-1.0), high = new Vec3(0.0, 1.0, 0.0);
            if (!pick.set) in = player.getViewVector(partial);
            if (Math.abs(in.y) > 0.9) high = Vec3.directionFromRotation(0.0F, player.getYRot()).scale(in.y > 0.0 ? -1.0 : 1.0);
            // the shaft hangs from the pick towards the shoulder
            Vec3 right = Vec3.directionFromRotation(0.0F, player.getYRot() + 90.0F), lean = high.add(in.scale(-0.30)).add(right.scale(side * -0.42));
            in = in.add(right.scale(side * -0.34));
            ahead.set(in.toVector3f()).rotate(view);
            up.set(lean.toVector3f()).rotate(view);
            at.set(tip).sub(frame(up, ahead).transform(new Vector3f(TIP).mul(SIZE)));
            follow = pick.set ? 0.9F : 1.6F;
        } else if (swing >= 0.0F) {
            // back over the shoulder, or on the way back from a blow
            float cock = swing < Climber.HITS ? ease(Math.min(1.0F, swing / (Climber.HITS - 1.4F))) : 0.0F;
            at.add(side * 0.02F, 0.52F * cock, 0.12F * cock);
            up.lerp(new Vector3f(side * 0.10F, 0.80F, 0.60F), cock);
            ahead.lerp(new Vector3f(side * -0.05F, 0.60F, -0.80F), cock);
            follow = 0.9F;
        } else if (Climber.hanging()) {
            // the free hand is kept high
            at.add(0.0F, 0.16F, 0.02F);
        }
        if (pick.set && Climber.strain() > 0.0F) {
            float t = player.tickCount + partial, shake = Climber.strain() * 0.012F;
            at.add(shake * Mth.sin(t * 2.3F + side), shake * Mth.sin(t * 2.9F), 0.0F);
        }
        double now = player.tickCount + (double) partial, dt = now - held.time;
        float share = held.time < 0.0 || dt < 0.0 || dt > 10.0 ? 1.0F : 1.0F - (float) Math.exp(-dt * follow * 1.6);
        held.time = now;
        held.at.lerp(at, share);
        held.up.lerp(up, share);
        held.ahead.lerp(ahead, share);

        Matrix3f frame = frame(held.up, held.ahead);
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(held.at.x, held.at.y, held.at.z);
        pose.mulPose(new Quaternionf().setFromNormalized(frame));
        pose.scale(SIZE, SIZE, SIZE);
        pose.translate(-GRIP.x, -GRIP.y, -GRIP.z);
        ClimbModels.submit(pose, event.getSubmitNodeCollector(), ClimbModels.AXE, event.getPackedLight());
        pose.popPose();

        // the arm comes from below and holds on to the grip
        Vector3f shoulder = new Vector3f(side * 0.52F, -0.98F, 0.10F), along = new Vector3f(held.at).sub(shoulder).normalize();
        AvatarRenderer<AbstractClientPlayer> renderer = mc.getEntityRenderDispatcher().getPlayerRenderer(player);
        Identifier skin = player.getSkin().body().texturePath();
        pose.pushPose();
        pose.translate(held.at.x - along.x * 0.60F, held.at.y - along.y * 0.60F, held.at.z - along.z * 0.60F);
        pose.mulPose(new Quaternionf().rotationTo(new Vector3f(0.0F, 1.0F, 0.0F), along));
        pose.mulPose(Axis.YP.rotationDegrees(180.0F));
        pose.translate(side * 5.0F / 16.0F, -2.0F / 16.0F, 0.0F);
        if (side > 0.0F) renderer.renderRightHand(pose, event.getSubmitNodeCollector(), event.getPackedLight(), skin, player.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE), player);
        else renderer.renderLeftHand(pose, event.getSubmitNodeCollector(), event.getPackedLight(), skin, player.isModelPartShown(PlayerModelPart.LEFT_SLEEVE), player);
        pose.popPose();
    }

    /** Model space to the view: y goes up along the shaft, minus z along the pick. */
    private static Matrix3f frame(Vector3f up, Vector3f ahead) {
        Vector3f z = new Vector3f(ahead).normalize().negate(), x = new Vector3f(up).cross(z).normalize(), y = new Vector3f(z).cross(x).normalize();
        return new Matrix3f(x, y, z);
    }
}
