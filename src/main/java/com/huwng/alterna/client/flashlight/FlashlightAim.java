package com.huwng.alterna.client.flashlight;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.network.FlashlightAimPayload;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec2;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/**
 * While the key is held the mouse turns the flashlight, or the laser pointer, instead of the head. Let go, and the hand comes
 * back to where the eyes look. Kept as degrees off the line of sight, to the right and down.
 */
@EventBusSubscriber(modid = Alterna.MODID, value = Dist.CLIENT)
public final class FlashlightAim implements IClientItemExtensions {
    public static final KeyMapping KEY = new KeyMapping("key.alterna.aim_flashlight", InputConstants.KEY_LALT, KeyMapping.Category.GAMEPLAY);
    /** For the arm of a player model: the same two angles. */
    public static final ContextKey<Vec2> AIM = new ContextKey<>(Alterna.id("flashlight_aim"));

    /** How fast the hand comes back, and how fast others are seen to follow what the server says. In seconds. */
    private static final float BACK = 0.09F, OTHERS = 0.06F;
    /** From the lens back to where the hand holds the tube, in blocks. */
    private static final float GRIP = 0.40F;

    private static final class Turned {
        float yaw, pitch, toYaw, toPitch;
    }

    private static final Int2ObjectMap<Turned> ALL = new Int2ObjectOpenHashMap<>();
    private static long lastFrame;
    private static FlashlightAimPayload sent = new FlashlightAimPayload(0, (byte) 0, (byte) 0);

    @SubscribeEvent
    static void registerKey(RegisterKeyMappingsEvent event) {
        event.register(KEY);
    }

    @SubscribeEvent
    static void registerHand(RegisterClientExtensionsEvent event) {
        event.registerItem(new FlashlightAim(), com.huwng.alterna.item.ModItems.FLASHLIGHT.get(), com.huwng.alterna.site.Site.LASER_POINTER.get());
    }

    @SubscribeEvent
    static void registerArm(RegisterRenderStateModifiersEvent event) {
        event.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
            @Override
            public <T extends Avatar & ClientAvatarEntity> void accept(T avatar, AvatarRenderState state) {
                state.setRenderData(AIM, of(avatar));
            }
        });
    }

    private static boolean holdsLit(LocalPlayer player) {
        return FlashlightAimPayload.points(player.getMainHandItem()) || FlashlightAimPayload.points(player.getOffhandItem());
    }

    /** The mouse was moved this far. Returns true if that went into the flashlight. */
    public static boolean turn(double x, double y) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || !KEY.isDown() || !holdsLit(player)) return false;
        Turned turned = ALL.computeIfAbsent(player.getId(), id -> new Turned());
        // as many degrees as the head would have turned
        turned.yaw = Mth.clamp(turned.yaw + (float) x * 0.15F, -FlashlightAimPayload.WIDEST, FlashlightAimPayload.WIDEST);
        float pitch = turned.pitch + (float) y * 0.15F;
        // and no further than straight up or down
        turned.pitch = Mth.clamp(Mth.clamp(pitch, -90.0F - player.getXRot(), 90.0F - player.getXRot()), -FlashlightAimPayload.STEEPEST, FlashlightAimPayload.STEEPEST);
        return true;
    }

    /** Null while it points where its holder looks. */
    public static @Nullable Vec2 of(Entity entity) {
        Turned turned = ALL.get(entity.getId());
        return turned == null ? null : new Vec2(turned.yaw, turned.pitch);
    }

    /** Turns a direction in the world by these angles, the way a head turns. */
    public static Vector3f turned(Vector3fc from, Vec2 aim) {
        float pitch = Mth.clamp((float) -Math.asin(Mth.clamp(from.y(), -1.0F, 1.0F)) + aim.y * Mth.DEG_TO_RAD, -Mth.HALF_PI, Mth.HALF_PI);
        float yaw = (float) Math.atan2(-from.x(), from.z()) + aim.x * Mth.DEG_TO_RAD;
        return new Vector3f(-Mth.sin(yaw) * Mth.cos(pitch), -Mth.sin(pitch), Mth.cos(yaw) * Mth.cos(pitch));
    }

    /** The same turn as seen by the holder: x to the right, y up, z backwards. */
    public static Quaternionf inHand(float headPitch, Vec2 aim) {
        Vector3f there = turned(turned(new Vector3f(0.0F, 0.0F, 1.0F), new Vec2(0.0F, headPitch)), aim);
        // undo the head: yaw 0 looks along positive z with x to the left
        Vector3f seen = new Vector3f(-there.x, there.y, -there.z).rotateX(headPitch * Mth.DEG_TO_RAD);
        return new Quaternionf().rotationTo(new Vector3f(0.0F, 0.0F, -1.0F), seen);
    }

    /** Turns a point of the tube in first person round the hand that holds it. */
    public static Vector3f aroundGrip(Vector3f point, Vector3fc lens, Quaternionf turn) {
        Vector3f grip = new Vector3f(lens).add(0.0F, 0.0F, GRIP);
        return turn.transform(point.sub(grip)).add(grip);
    }

    @Override
    public boolean applyForgeHandTransform(PoseStack poseStack, LocalPlayer player, HumanoidArm arm, ItemStack stack, float partialTick, float equip, float swing) {
        Vec2 aim = of(player);
        if (aim != null && FlashlightAimPayload.points(stack)) {
            boolean left = arm == HumanoidArm.LEFT;
            Vector3f grip = Flashlights.lensInHand(player, stack, left, true, new Vector3f()).add(left ? -0.56F : 0.56F, -0.52F, -0.72F + GRIP);
            poseStack.translate(grip.x, grip.y, grip.z);
            poseStack.mulPose(inHand(player.getViewXRot(partialTick), aim));
            poseStack.translate(-grip.x, -grip.y, -grip.z);
        }
        return false; // the rest is as for every other item
    }

    public static void onReceived(FlashlightAimPayload payload) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || payload.entity() == player.getId()) return;
        Turned turned = ALL.computeIfAbsent(payload.entity(), id -> new Turned());
        turned.toYaw = payload.yaw();
        turned.toPitch = payload.pitch();
    }

    @SubscribeEvent
    static void onFrame(RenderFrameEvent.Pre event) {
        long now = Util.getNanos();
        float seconds = Math.min((now - lastFrame) / 1.0E9F, 0.25F);
        lastFrame = now;
        if (ALL.isEmpty()) return;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            ALL.clear();
            return;
        }
        ALL.int2ObjectEntrySet().removeIf(entry -> {
            Turned turned = entry.getValue();
            boolean own = entry.getIntKey() == player.getId();
            if (own && KEY.isDown() && holdsLit(player)) return false;
            float step = 1.0F - (float) Math.exp(-seconds / (own ? BACK : OTHERS));
            turned.yaw += (turned.toYaw - turned.yaw) * step;
            turned.pitch += (turned.toPitch - turned.pitch) * step;
            return turned.toYaw == 0.0F && turned.toPitch == 0.0F && Math.abs(turned.yaw) + Math.abs(turned.pitch) < 0.05F;
        });
    }

    @SubscribeEvent
    static void onClientTick(ClientTickEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        Vec2 aim = of(player);
        FlashlightAimPayload now = FlashlightAimPayload.of(player.getId(), aim == null ? Vec2.ZERO : aim);
        if (now.yaw() == sent.yaw() && now.pitch() == sent.pitch()) return;
        ClientPacketDistributor.sendToServer(now);
        sent = now;
    }
}
