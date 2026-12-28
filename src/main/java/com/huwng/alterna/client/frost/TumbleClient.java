package com.huwng.alterna.client.frost;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.block.frost.Tumble;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CalculatePlayerTurnEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** Limp bodies: how someone who is thrown about spins, hits the ground and flops down, and what that person sees of it. */
@EventBusSubscriber(modid = Alterna.MODID, value = Dist.CLIENT)
public final class TumbleClient {
    /** Head, right arm, left arm, right leg, left leg. */
    private static final int LIMBS = 5;

    /**
     * For the player model.
     *
     * @param turn  of the whole body around its middle, in the axes of the world
     * @param drop  how far the middle has come down, in blocks
     * @param limbs swing forwards and sideways for each limb
     * @param share how limp it all is, 0..1
     */
    public record Pose(Quaternionf turn, float drop, float[] limbs, float share) {
    }

    public static final ContextKey<Pose> POSE = new ContextKey<>(Alterna.id("tumbling"));

    private static final class Body {
        final Quaternionf turn = new Quaternionf(), turnBefore = new Quaternionf();
        final Vector3f spin = new Vector3f();
        final float[] limbs = new float[LIMBS * 2], limbsBefore = new float[LIMBS * 2], pull = new float[LIMBS * 2];
        Vec3 speed = Vec3.ZERO;
        float lying, lyingBefore, share, shareBefore;
        int round, seen;
    }

    private static final Map<Integer, Body> BODIES = new HashMap<>();
    /** What moves the player when nothing holds them back, put away while they are thrown about. */
    private static @Nullable ClientInput keys;
    private static @Nullable LocalPlayer self;
    private static Vec3 going = Vec3.ZERO;
    private static int ticks;

    private TumbleClient() {
    }

    @SubscribeEvent
    static void onModifiers(RegisterRenderStateModifiersEvent event) {
        event.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
            @Override
            public <T extends Avatar & ClientAvatarEntity> void accept(T avatar, AvatarRenderState state) {
                Body body = BODIES.get(avatar.getId());
                state.setRenderData(POSE, body == null ? null : pose(body, state.partialTick));
            }
        });
    }

    private static Pose pose(Body body, float partial) {
        float[] limbs = new float[LIMBS * 2];
        for (int i = 0; i < limbs.length; i++) limbs[i] = Mth.lerp(partial, body.limbsBefore[i], body.limbs[i]);
        float share = Mth.lerp(partial, body.shareBefore, body.share);
        share = share * share * (3.0F - 2.0F * share);
        return new Pose(new Quaternionf().slerp(body.turnBefore.slerp(body.turn, partial, new Quaternionf()), share), Mth.lerp(partial, body.lyingBefore, body.lying) * 0.72F * share, limbs, share);
    }

    /** Before the player moves: the keys do nothing. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void before(ClientTickEvent.Pre event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != self) {
            keys = null;
            self = player;
        }
        if (player == null) return;
        boolean limp = Tumble.is(player);
        if (limp && keys == null) {
            keys = player.input;
            player.input = new ClientInput();
            player.setSprinting(false);
        } else if (!limp && keys != null) {
            player.input = keys;
            keys = null;
        }
        going = player.getDeltaMovement();
    }

    @SubscribeEvent
    static void after(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) {
            if (mc.level == null) BODIES.clear();
            return;
        }
        ticks++;
        for (AbstractClientPlayer player : mc.level.players()) {
            Tumble tumble = Tumble.of(player);
            Body body = BODIES.get(player.getId());
            if (body == null) {
                if (tumble.round() == 0) continue;
                BODIES.put(player.getId(), body = new Body());
            }
            body.seen = ticks;
            if (tumble.round() != 0 && tumble.round() != body.round) {
                body.round = tumble.round();
                body.spin.set(tumble.x(), tumble.y(), tumble.z());
                body.lying *= 0.4F;
            } else if (tumble.round() == 0) body.round = 0;
            step(player, body);
        }
        BODIES.values().removeIf(body -> body.seen != ticks || body.round == 0 && body.share <= 0.0F);
        LocalPlayer player = mc.player;
        if (player != null && keys != null) bounce(player);
    }

    /** A limp body does not stop dead at a wall or on the ground. */
    private static void bounce(LocalPlayer player) {
        Vec3 now = player.getDeltaMovement();
        double x = Math.abs(going.x) > 0.25 && now.x == 0.0 ? -going.x * 0.4 : now.x, z = Math.abs(going.z) > 0.25 && now.z == 0.0 ? -going.z * 0.4 : now.z;
        double y = going.y < -0.5 && player.onGround() ? Math.min(0.55, -going.y * 0.36) : now.y;
        if (x != now.x || y != now.y || z != now.z) player.setDeltaMovement(x, y, z);
    }

    private static void step(AbstractClientPlayer player, Body body) {
        body.turnBefore.set(body.turn);
        body.lyingBefore = body.lying;
        body.shareBefore = body.share;
        System.arraycopy(body.limbs, 0, body.limbsBefore, 0, body.limbs.length);
        boolean limp = body.round != 0;
        body.share = Mth.clamp(body.share + (limp ? 0.34F : -0.09F), 0.0F, 1.0F);
        Vec3 speed = player.position().subtract(player.xo, player.yo, player.zo), jolt = speed.subtract(body.speed);
        body.speed = speed;
        if (!limp) return;
        var random = player.getRandom();
        boolean ground = player.onGround() || Math.abs(speed.y) < 0.02 && jolt.y > 0.3;
        float hit = (float) jolt.length();
        if (hit > 0.35F) {
            // knocked off its course: another spin
            float wild = Math.min(0.35F, hit * 0.3F);
            body.spin.add((float) random.nextGaussian() * wild, (float) random.nextGaussian() * wild * 0.6F, (float) random.nextGaussian() * wild);
            for (int i = 0; i < body.pull.length; i++) body.pull[i] += (float) random.nextGaussian() * hit * 0.45F;
        }
        if (ground) {
            // rolls on as fast as it slides
            float share = 0.3F;
            body.spin.mul(1.0F - share).add((float) speed.z * 1.5F * share, 0.0F, (float) -speed.x * 1.5F * share);
        } else body.spin.mul(0.992F);
        float rate = body.spin.length();
        if (rate > 0.6F) body.spin.mul(0.6F / rate);
        if (rate > 1.0E-4F) body.turn.premul(new Quaternionf().rotationAxis(Math.min(rate, 0.6F), body.spin.x / rate, body.spin.y / rate, body.spin.z / rate)).normalize();
        body.lying += ((ground ? 1.0F : 0.0F) - body.lying) * (ground ? 0.3F : 0.16F);
        if (ground && rate < 0.22F) {
            // settles flat
            Vector3f up = body.turn.transform(new Vector3f(0.0F, 1.0F, 0.0F)), flat = new Vector3f(up.x, 0.0F, up.z);
            if (flat.lengthSquared() < 0.01F) flat.set((float) speed.x + 0.01F, 0.0F, (float) speed.z + 1.0F);
            Quaternionf down = new Quaternionf().rotationTo(up, flat.normalize());
            body.turn.premul(new Quaternionf().slerp(down, 0.3F)).normalize();
        }
        // the limbs hang on springs and are flung outwards by the spin
        float fling = Math.min(1.35F, rate * 3.6F);
        for (int i = 0; i < LIMBS; i++) {
            float side = i == 0 ? 0.0F : i % 2 == 1 ? 1.0F : -1.0F, most = i == 0 ? 0.35F : i < 3 ? 1.0F : 0.6F;
            float forward = most * fling * Mth.sin(ticks * 0.31F + i * 1.9F), out = side * most * (0.15F + fling);
            swing(body, i * 2, forward, i < 3 ? 2.6F : 1.4F);
            swing(body, i * 2 + 1, out, i == 0 ? 0.5F : i < 3 ? 2.2F : 1.1F);
        }
    }

    private static void swing(Body body, int i, float to, float most) {
        body.pull[i] = body.pull[i] * 0.80F + (to - body.limbs[i]) * 0.13F;
        body.limbs[i] = Mth.clamp(body.limbs[i] + body.pull[i], -most, most);
    }

    // ---- what one sees and can do meanwhile

    private static boolean limp() {
        return keys != null;
    }

    /** The eyes go round with the body, as much as the distortion setting of the game allows. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        Body body = player == null || event.getCamera().entity() != player || !mc.options.getCameraType().isFirstPerson() ? null : BODIES.get(player.getId());
        if (body == null) return;
        Pose pose = pose(body, (float) event.getPartialTick());
        Quaternionf look = new Quaternionf().rotationYXZ(Mth.PI - event.getYaw() * Mth.DEG_TO_RAD, -event.getPitch() * Mth.DEG_TO_RAD, -event.getRoll() * Mth.DEG_TO_RAD);
        look.premul(new Quaternionf().slerp(pose.turn(), mc.options.screenEffectScale().get().floatValue()));
        Vector3f angles = look.getEulerAnglesYXZ(new Vector3f());
        event.setYaw(180.0F - angles.y * Mth.RAD_TO_DEG);
        event.setPitch(-angles.x * Mth.RAD_TO_DEG);
        event.setRoll(-angles.z * Mth.RAD_TO_DEG);
    }

    @SubscribeEvent
    static void onTurn(CalculatePlayerTurnEvent event) {
        // the game makes (0.6 s + 0.2)^3 of it: this is standing still
        if (limp()) event.setMouseSensitivity(-1.0 / 3.0);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        if (!limp()) return;
        event.setCanceled(true);
        event.setSwingHand(false);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void onHand(RenderHandEvent event) {
        if (limp()) event.setCanceled(true);
    }
}
