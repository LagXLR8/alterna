package com.huwng.alterna.client.climb;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.block.frost.Tumble;
import com.huwng.alterna.climb.Climb;
import com.huwng.alterna.climb.ClimbHooks;
import com.huwng.alterna.climb.ClimbPayload;
import com.huwng.alterna.climb.ClimbServer;
import com.huwng.alterna.climb.ClimbState;
import com.huwng.alterna.climb.IceGrip;
import com.huwng.alterna.climb.IceScrewEntity;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

/** Oneself on the ice: two picks, two arms that get tired, and a body that hangs below them. */
@EventBusSubscriber(modid = Alterna.MODID, value = Dist.CLIENT)
public final class Climber {
    /** Ticks from the start of a swing until it hits, and until the next one can start. */
    static final int HITS = 4, SWING = 9;
    /** Shoulders above the feet; the least and the most they can be below the picks; how far from the wall one hangs. */
    private static final double SHOULDER = 1.35, NEAR = 0.32, FAR = 2.1, OFF = 0.66;
    /** Share of the strength of an arm that goes in a tick, with the whole weight on both arms and the feet on the wall. About a minute. */
    private static final float WEIGHT = 1.0F / (20 * 62);
    private static final int SCREW_TICKS = 34;

    public static final KeyMapping SCREW = new KeyMapping("key.alterna.ice_screw", InputConstants.KEY_G, KeyMapping.Category.GAMEPLAY);

    static final class Pick {
        final HumanoidArm arm;
        boolean down, wanted, set;
        Vec3 at = Vec3.ZERO;
        Direction face = Direction.NORTH;
        IceGrip grip = IceGrip.FIRM;
        /** How far it is in at this place already. */
        float depth;
        /** 0 fresh .. 1 cannot hold on. */
        float tired;
        /** Ticks since the swing began; -1: none. */
        int swing = -1;
        int rest;
        @Nullable Vec3 aim;

        Pick(HumanoidArm arm) {
            this.arm = arm;
        }

        boolean left() {
            return this.arm == HumanoidArm.LEFT;
        }
    }

    static final Pick LEFT = new Pick(HumanoidArm.LEFT), RIGHT = new Pick(HumanoidArm.RIGHT);
    static final Pick[] PICKS = {LEFT, RIGHT};

    /** How far the shoulders are below the picks. */
    private static double pull = 1.2;
    private static boolean braced;
    private static @Nullable Vec3 ledge;
    private static float paid, sent;
    private static boolean taut;
    private static List<Integer> known = List.of();
    private static int turning, breath;
    private static float kick, kicked;
    private static @Nullable LocalPlayer self;

    static {
        ClimbHooks.instead = Climber::climb;
        ClimbHooks.after = Climber::rope;
    }

    private Climber() {
    }

    static Pick pick(HumanoidArm arm) {
        return arm == HumanoidArm.LEFT ? LEFT : RIGHT;
    }

    static boolean hanging() {
        return LEFT.set || RIGHT.set;
    }

    static boolean braced() {
        return braced;
    }

    /** How strained one is, 0..1. */
    static float strain() {
        float worst = Math.max(LEFT.set ? LEFT.tired : 0.0F, RIGHT.set ? RIGHT.tired : 0.0F);
        return Mth.clamp((worst - 0.55F) / 0.45F, 0.0F, 1.0F);
    }

    static int turning() {
        return turning;
    }

    @SubscribeEvent
    static void onKeys(RegisterKeyMappingsEvent event) {
        event.register(SCREW);
    }

    private static void send(byte action, Pick pick, Vec3 at, Direction face, float amount) {
        ClientPacketDistributor.sendToServer(new ClimbPayload(action, pick.left(), at, face, amount));
    }

    private static Vec3 waist(Player player) {
        return player.position().add(0.0, player.getBbHeight() * 0.55, 0.0);
    }

    private static @Nullable BlockHitResult aim(LocalPlayer player) {
        Vec3 eye = player.getEyePosition();
        BlockHitResult hit = player.level().clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(Climb.REACH)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.BLOCK ? hit : null;
    }

    private static @Nullable IceGrip grip(LocalPlayer player, Vec3 at, Direction face) {
        return IceGrip.of(player.level().getBlockState(BlockPos.containing(at.subtract(face.getUnitVec3().scale(0.05)))));
    }

    private static boolean able(LocalPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.isPassenger() && !player.getAbilities().flying && !player.isSleeping() && !player.isFallFlying() && !Tumble.is(player)
                && (Climb.armed(player, HumanoidArm.LEFT) || Climb.armed(player, HumanoidArm.RIGHT));
    }

    /** Whether the mouse is for the axes now. */
    private static boolean engaged(LocalPlayer player) {
        if (!able(player)) return false;
        if (hanging() || LEFT.wanted || RIGHT.wanted) return true;
        if (Minecraft.getInstance().hitResult instanceof EntityHitResult) return false;
        BlockHitResult hit = aim(player);
        return hit != null && grip(player, hit.getLocation(), hit.getDirection()) != null;
    }

    @SubscribeEvent
    static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || event.isPickBlock() || !engaged(player)) return;
        event.setCanceled(true);
        event.setSwingHand(false);
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player != self) {
            for (Pick pick : PICKS) {
                pick.set = pick.wanted = false;
                pick.swing = -1;
                pick.tired = 0.0F;
            }
            ledge = null;
            self = player;
        }
        if (player == null || mc.level == null || mc.isPaused()) return;
        boolean free = mc.screen == null && mc.mouseHandler.isMouseGrabbed() || mc.screen == null && mc.getOverlay() == null, able = able(player);
        boolean both = Climb.armed(player, HumanoidArm.LEFT) && Climb.armed(player, HumanoidArm.RIGHT), attack = free && mc.options.keyAttack.isDown(), use = free && mc.options.keyUse.isDown();
        boolean engaged = able && engaged(player);
        for (Pick pick : PICKS) {
            boolean down = Climb.armed(player, pick.arm) && (both ? pick.left() ? attack : use : attack || use);
            if (down && !pick.down) pick.wanted = engaged;
            pick.down = down;
            if (!down || !able) pick.wanted = false;
            tick(player, pick);
        }
        screw(mc, player, free);
        kicked = kick;
        kick *= 0.6F;
        float strain = strain();
        if (strain > 0.15F && --breath <= 0) {
            breath = (int) (46 - 20 * strain);
            player.playSound(Climb.BREATH.get(), 0.25F + 0.5F * strain, 0.94F + 0.12F * player.getRandom().nextFloat());
        }
    }

    // ---- one arm

    private static void tick(LocalPlayer player, Pick pick) {
        if (pick.rest > 0) pick.rest--;
        if (pick.set) {
            IceGrip grip = grip(player, pick.at, pick.face);
            if (grip == null || !pick.wanted || shoulder(player).distanceTo(pick.at) > FAR + 0.75) {
                free(player, pick, grip == null ? 0.0F : 1.0F);
                return;
            }
            pick.grip = grip;
            boolean loaded = !player.onGround() && !(taut && !player.onGround() && pull > 1.0);
            if (!loaded) {
                pick.tired = Math.max(0.0F, pick.tired - 0.006F);
                return;
            }
            boolean alone = !LEFT.set || !RIGHT.set;
            float cost = WEIGHT * (alone ? 1.9F : 1.0F) * (braced ? 1.0F : 1.9F) * (player.input.keyPresses.forward() && pull > NEAR + 0.05 ? 1.7F : 1.0F) * (1.0F + 1.3F * ClimbWeather.storm(player));
            pick.tired += player.hasInfiniteMaterials() ? cost * 0.25F : cost;
            if (grip.creep > 0.0F) {
                Vec3 lower = pick.at.add(0.0, -grip.creep * (alone ? 1.4 : 0.8), 0.0);
                if (pick.face.getAxis().isHorizontal() && grip(player, lower, pick.face) != null) pick.at = lower;
            }
            boolean breaks = grip == IceGrip.BRITTLE && alone && player.getRandom().nextFloat() < 0.0035F;
            if (pick.tired >= 1.0F || breaks) {
                free(player, pick, 1.0F);
                pick.wanted = false;
                pick.rest = breaks ? 6 : 24;
                pick.tired = Math.min(pick.tired, 0.9F);
                kick = -2.5F;
            }
            return;
        }
        pick.tired = Math.max(0.0F, pick.tired - (player.onGround() ? 0.012F : taut ? 0.006F : 0.0011F));
        if (pick.swing < 0) {
            if (!pick.wanted || pick.rest > 0) return;
            pick.swing = 0;
        }
        pick.aim = spot(player, pick) instanceof BlockHitResult hit ? hit.getLocation() : null;
        if (++pick.swing == HITS) strike(player, pick);
        if (pick.swing >= SWING) pick.swing = -1;
    }

    /** Where this arm would hit: a little to its own side of where one looks. */
    private static @Nullable BlockHitResult spot(LocalPlayer player, Pick pick) {
        BlockHitResult hit = aim(player);
        if (hit == null) return null;
        float yaw = player.getYRot() * Mth.DEG_TO_RAD;
        double way = pick.left() ? 0.15 : -0.15;
        Vec3 out = hit.getDirection().getUnitVec3(), side = new Vec3(Mth.cos(yaw) * way, 0.0, Mth.sin(yaw) * way);
        side = side.subtract(out.scale(side.dot(out)));
        Vec3 over = hit.getLocation().add(side).add(out.scale(0.2));
        BlockHitResult beside = player.level().clip(new ClipContext(over, over.subtract(out.scale(0.5)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        boolean good = beside.getType() == HitResult.Type.BLOCK && !beside.isInside() && beside.getDirection() == hit.getDirection() && grip(player, beside.getLocation(), beside.getDirection()) != null;
        return good ? beside : hit;
    }

    private static void strike(LocalPlayer player, Pick pick) {
        BlockHitResult hit = spot(player, pick);
        if (hit == null || shoulder(player).distanceTo(hit.getLocation()) > FAR + 0.6) {
            pick.depth = 0.0F;
            return;
        }
        IceGrip grip = grip(player, hit.getLocation(), hit.getDirection());
        float strength = 1.0F - 0.4F * pick.tired;
        send(ClimbPayload.BLOW, pick, hit.getLocation(), hit.getDirection(), strength);
        kick = grip == IceGrip.SOFT ? 0.5F : 1.4F;
        if (grip == null) return;
        pick.tired = Math.min(0.99F, pick.tired + (player.hasInfiniteMaterials() ? 0.004F : 0.013F) * grip.effort);
        boolean same = hit.getLocation().distanceToSqr(pick.at) < 0.16 && pick.face == hit.getDirection();
        pick.depth = same ? pick.depth + strength : strength;
        if (!same) {
            pick.at = hit.getLocation();
            pick.face = hit.getDirection();
        }
        if (pick.depth < grip.depth * 0.95F) {
            ClimbTraces.scar(player.level(), hit.getLocation(), hit.getDirection());
            return;
        }
        pick.at = hit.getLocation();
        pick.grip = grip;
        pick.set = true;
        pick.depth = 0.0F;
        pick.swing = -1;
        settle(player);
        send(ClimbPayload.HOLD, pick, pick.at, pick.face, 1.0F);
    }

    private static void free(LocalPlayer player, Pick pick, float noise) {
        pick.set = false;
        pick.rest = Math.max(pick.rest, 2);
        ClimbTraces.scar(player.level(), pick.at, pick.face);
        send(ClimbPayload.FREE, pick, pick.at, pick.face, noise);
        settle(player);
    }

    // ---- the body

    private static Vec3 shoulder(Player player) {
        return player.position().add(0.0, SHOULDER, 0.0);
    }

    /** What one hangs from: between the picks, nearer to the higher one. */
    private static Vec3 centre() {
        if (!LEFT.set) return RIGHT.at;
        if (!RIGHT.set) return LEFT.at;
        return LEFT.at.lerp(RIGHT.at, LEFT.at.y > RIGHT.at.y ? 0.35 : 0.65);
    }

    /** The picks have changed: go on from where one is. */
    private static void settle(LocalPlayer player) {
        if (hanging()) pull = Mth.clamp(centre().y - shoulder(player).y, NEAR, FAR);
    }

    /** Which way is out from the wall, level. */
    private static Vec3 out(LocalPlayer player) {
        Vec3 out = Vec3.ZERO;
        for (Pick pick : PICKS) if (pick.set) out = out.add(pick.face.getUnitVec3());
        if (out.horizontalDistanceSqr() > 0.1) return new Vec3(out.x, 0.0, out.z).normalize();
        for (Pick pick : PICKS) if (pick.set && pick.face == Direction.DOWN) return Vec3.ZERO;
        float yaw = player.getYRot() * Mth.DEG_TO_RAD;
        return new Vec3(Mth.sin(yaw), 0.0, -Mth.cos(yaw));
    }

    private static boolean climb(Player who) {
        if (who != self || !(who instanceof LocalPlayer player)) return false;
        if (!able(player)) {
            for (Pick pick : PICKS) if (pick.set) free(player, pick, 0.0F);
            ledge = null;
            return false;
        }
        if (ledge != null) return mantle(player);
        if (!hanging()) return false;
        var keys = player.input.keyPresses;
        Vec3 out = out(player), centre = centre(), vel = player.getDeltaMovement();
        braced = out != Vec3.ZERO && wall(player, out);
        if (keys.jump()) {
            // off the wall
            for (Pick pick : PICKS) {
                if (pick.set) free(player, pick, 1.0F);
                pick.wanted = false;
            }
            player.setDeltaMovement(out.x * 0.32, 0.34, out.z * 0.32);
            return false;
        }
        float strong = 1.0F - 0.55F * strain();
        if (keys.forward()) pull = Math.max(NEAR, pull - 0.064 * strong * (braced ? 1.0 : 0.65));
        if (keys.backward()) pull = Math.min(FAR - 0.25, pull + 0.07);
        if (keys.forward() && pull < 0.75 && out != Vec3.ZERO && findLedge(player, out)) return mantle(player);
        double way = (keys.left() ? 1.0 : 0.0) - (keys.right() ? 1.0 : 0.0);
        float yaw = player.getYRot() * Mth.DEG_TO_RAD;
        Vec3 side = new Vec3(Mth.cos(yaw), 0.0, Mth.sin(yaw)).scale(way * 0.55);
        if (out != Vec3.ZERO) side = side.subtract(out.scale(side.dot(out)));
        Vec3 to = centre.add(side).add(out.scale(OFF)).add(0.0, -pull - SHOULDER, 0.0).subtract(player.position());
        // feet on the wall: firm. In the air: a pendulum
        double firm = braced ? 0.15 : 0.028, damp = braced ? 0.58 : 0.94;
        vel = new Vec3(vel.x * damp + to.x * firm, vel.y * 0.55 + to.y * 0.2, vel.z * damp + to.z * firm);
        double speed = vel.length();
        if (speed > 0.42) vel = vel.scale(0.42 / speed);
        player.setSprinting(false);
        player.setDeltaMovement(vel);
        player.move(MoverType.SELF, vel);
        player.resetFallDistance();
        float face = out == Vec3.ZERO ? player.getYRot() : (float) (Mth.atan2(out.x, -out.z) * Mth.RAD_TO_DEG);
        player.yBodyRot = Mth.rotLerp(0.3F, player.yBodyRot, face);
        return true;
    }

    /** Whether there is something for the feet. */
    private static boolean wall(LocalPlayer player, Vec3 out) {
        for (double y : new double[] {0.15, 0.7}) {
            Vec3 from = player.position().add(0.0, y, 0.0);
            if (player.level().clip(new ClipContext(from, from.subtract(out.scale(1.15)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.BLOCK) return true;
        }
        return false;
    }

    private static boolean findLedge(LocalPlayer player, Vec3 out) {
        AABB box = player.getBoundingBox();
        for (double up = 0.2; up <= 2.4; up += 0.1) {
            if (!player.level().noCollision(player, box.move(0.0, up, 0.0))) return false;
            AABB there = box.move(-out.x * 0.72, up, -out.z * 0.72);
            if (!player.level().noCollision(player, there)) continue;
            if (player.level().noCollision(player, there.move(0.0, -0.2, 0.0))) return false;
            ledge = player.position().add(-out.x * 0.72, up, -out.z * 0.72);
            return true;
        }
        return false;
    }

    /** Over the edge: up first, then in. */
    private static boolean mantle(LocalPlayer player) {
        Vec3 to = ledge.subtract(player.position());
        boolean up = to.y > 0.05;
        Vec3 step = up ? new Vec3(to.x * 0.02, Math.min(to.y, 0.115), to.z * 0.02) : new Vec3(Mth.clamp(to.x, -0.16, 0.16), Math.max(to.y, -0.1), Mth.clamp(to.z, -0.16, 0.16));
        Vec3 before = player.position();
        player.setDeltaMovement(step);
        player.move(MoverType.SELF, step);
        player.resetFallDistance();
        boolean there = to.horizontalDistanceSqr() < 0.02 && !up, stuck = player.position().distanceToSqr(before) < 1.0E-4;
        if (there || stuck || to.lengthSqr() > 12.0) {
            ledge = null;
            for (Pick pick : PICKS) {
                if (pick.set) free(player, pick, 0.6F);
                pick.wanted = false;
            }
            player.setDeltaMovement(Vec3.ZERO);
        }
        return true;
    }

    static boolean mantling() {
        return ledge != null;
    }

    // ---- the rope

    private static void rope(Player who) {
        if (who != self || !(who instanceof LocalPlayer player)) return;
        ClimbState state = ClimbState.of(player);
        if (!state.anchors().equals(known)) {
            known = state.anchors();
            paid = sent = state.paid();
            taut = false;
        }
        if (known.isEmpty() || player.getAbilities().flying || player.isSpectator()) {
            taut = false;
            return;
        }
        Entity end = player.level().getEntity(known.getLast());
        Vec3 to = ClimbServer.anchor(end, 1.0F);
        if (to == null) return;
        // what is left after the way through the other screws
        double used = 0.0;
        Vec3 last = null;
        for (int id : known) {
            Vec3 at = ClimbServer.anchor(player.level().getEntity(id), 1.0F);
            if (at != null && last != null) used += at.distanceTo(last);
            if (at != null) last = at;
        }
        float most = (float) Math.max(3.0, Climb.ROPE - used);
        Vec3 line = to.subtract(waist(player));
        double far = line.length();
        boolean held = hanging() || player.onGround() || ledge != null || player.isInWater() && !taut;
        if (held) {
            if (far > paid) paid = (float) Math.min(far, most);
            else if (far < paid - 0.5) paid = (float) Math.max(far + 0.5, paid - 0.09);
        } else if (taut) {
            if (player.input.keyPresses.shift()) paid = Math.min(most, paid + 0.13F);
            else if (player.input.keyPresses.jump()) paid = Math.max(0.6F, paid - 0.055F);
        }
        double over = far - paid;
        if (over > 0.0 && far > 1.0E-3) {
            Vec3 in = line.scale(1.0 / far), vel = player.getDeltaMovement();
            double away = -vel.dot(in);
            if (!taut && !held && away > 0.28) {
                ClientPacketDistributor.sendToServer(new ClimbPayload(ClimbPayload.CAUGHT, false, player.position(), Direction.UP, (float) away));
                kick = (float) Math.min(6.0, away * 5.0);
            }
            // it gives a little, then holds
            double give = Mth.clamp(over / (0.05 * paid + 0.35), 0.0, 1.0);
            vel = vel.add(in.scale(Math.max(0.0, away) * (0.25 + 0.75 * give) + over * 0.09));
            if (!held) vel = vel.multiply(0.985, 1.0, 0.985);
            player.setDeltaMovement(vel);
            if (over > 0.05 * paid + 0.35) player.move(MoverType.SELF, in.scale(over - 0.05 * paid - 0.35));
            taut = !held;
            player.resetFallDistance();
        } else if (over < -0.6 || held) taut = false;
        if (Math.abs(paid - sent) > 0.5F || player.tickCount % 20 == 0 && paid != sent) {
            sent = paid;
            ClientPacketDistributor.sendToServer(new ClimbPayload(ClimbPayload.ROPE, false, player.position(), Direction.UP, paid));
        }
    }

    static boolean taut() {
        return taut;
    }

    static float paid() {
        return paid;
    }

    // ---- ice screws with a key, so that the axes can stay in the hands

    private static boolean done;

    private static void screw(Minecraft mc, LocalPlayer player, boolean free) {
        while (SCREW.consumeClick()) {
            if (!free || !(mc.hitResult instanceof EntityHitResult hit) || !(hit.getEntity() instanceof IceScrewEntity screw)) continue;
            send(ClimbPayload.CLIP, LEFT, screw.position(), Direction.UP, screw.getId());
            done = true;
        }
        if (!free || !SCREW.isDown()) {
            turning = 0;
            done = false;
            return;
        }
        BlockHitResult hit = done || player.isSpectator() || !Climb.has(player, Climb.ICE_SCREW.get()) ? null : aim(player);
        if (hit == null || grip(player, hit.getLocation(), hit.getDirection()) == null) {
            turning = 0;
            return;
        }
        if (turning++ % 9 == 0) send(ClimbPayload.TURN, LEFT, hit.getLocation(), hit.getDirection(), 0.0F);
        kick = Math.max(kick, 0.25F);
        if (turning < SCREW_TICKS) return;
        send(ClimbPayload.SCREW, LEFT, hit.getLocation(), hit.getDirection(), 0.0F);
        done = true;
        turning = 0;
    }

    // ---- what one feels of it

    @SubscribeEvent
    static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || event.getCamera().entity() != player || event.getCamera().isDetached()) return;
        float partial = (float) event.getPartialTick(), jolt = Mth.lerp(partial, kicked, kick), strain = strain();
        if (jolt != 0.0F) event.setPitch(event.getPitch() + jolt * 0.9F);
        if (strain <= 0.0F) return;
        float t = player.tickCount + partial;
        event.setPitch(event.getPitch() + strain * strain * 0.55F * Mth.sin(t * 1.9F) * Mth.sin(t * 0.37F));
        event.setRoll(event.getRoll() + strain * strain * 0.7F * Mth.sin(t * 1.55F + 1.0F));
    }
}
