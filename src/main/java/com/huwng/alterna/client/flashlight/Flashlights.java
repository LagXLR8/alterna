package com.huwng.alterna.client.flashlight;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.item.FlashlightItem;
import com.huwng.alterna.mixin.client.FlashlightCameraAccessor;
import com.huwng.alterna.mixin.client.FlashlightItemStateAccessor;
import com.huwng.alterna.mixin.client.FlashlightLayerAccessor;
import com.mojang.blaze3d.vertex.PoseStack;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** Finds the lit flashlights round the camera each frame, and works out where they shine from and what they hit. */
@EventBusSubscriber(modid = Alterna.MODID, value = Dist.CLIENT)
public final class Flashlights {
    static final int MAX = 4;
    private static final double SEEN_FROM = 72.0;
    private static final int MAX_HIDDEN_CASTERS = 24;
    /** How fast the filament heats up and cools down, how fast the hand follows the eye, and so on. In seconds. */
    private static final float HEAT = 0.045F, COOL = 0.09F, HAND = 0.045F, EYE = 0.25F, SOAK = 0.12F, SPOT = 0.07F;

    /** Survives from frame to frame, one per holder, for everything that follows with a delay. */
    private static final class Held {
        final Flashlight light = new Flashlight();
        final Vector3f aim = new Vector3f();
        /** Where the lens sits in the hand, see {@link #lensInHand}. */
        final Vector3f lens = new Vector3f();
        HumanoidArm arm = HumanoidArm.RIGHT;
        boolean fresh = true, seen;
    }

    /** Middle of the lens in the item model, in blocks. */
    private static final Vector3f LENS = new Vector3f(8.0F, 2.4F, 8.0F).div(16.0F);

    private static final Int2ObjectMap<Held> HELD = new Int2ObjectOpenHashMap<>();
    private static final List<Flashlight> SHINING = new ArrayList<>();
    private static final List<EntityRenderState> HIDDEN_CASTERS = new ArrayList<>();
    private static @Nullable ClientLevel level;
    private static long lastFrame;

    private Flashlights() {
    }

    static List<Flashlight> shining() {
        return SHINING;
    }

    /** Entities out of the camera's sight whose shadow may still fall into it. */
    static List<EntityRenderState> hiddenCasters() {
        return HIDDEN_CASTERS;
    }

    private static final ItemStackRenderState MODEL = new ItemStackRenderState();

    /**
     * Where the lens is, relative to the hand, going by the "display" part of the item model. Whoever
     * changes there how the flashlight is held moves the light along with it.
     */
    public static Vector3f lensInHand(LivingEntity entity, ItemStack stack, boolean leftHand, boolean own, Vector3f lens) {
        ItemDisplayContext context = own
                ? leftHand ? ItemDisplayContext.FIRST_PERSON_LEFT_HAND : ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
                : leftHand ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
        Minecraft.getInstance().getItemModelResolver().updateForLiving(MODEL, stack, context, entity);
        PoseStack.Pose pose = new PoseStack().last();
        if (!MODEL.isEmpty()) {
            ItemStackRenderState.LayerRenderState layer = ((FlashlightItemStateAccessor) MODEL).alterna$layers()[0];
            ((FlashlightLayerAccessor) layer).alterna$transform().apply(leftHand, pose);
        }
        pose.pose().transformPosition(LENS.get(lens));
        MODEL.clear();
        return lens;
    }

    private static @Nullable HumanoidArm litArm(LivingEntity entity) {
        if (FlashlightItem.isLit(entity.getMainHandItem())) return entity.getMainArm();
        if (FlashlightItem.isLit(entity.getOffhandItem())) return entity.getMainArm().getOpposite();
        return null;
    }

    @SubscribeEvent
    public static void onExtract(ExtractLevelRenderStateEvent event) {
        SHINING.clear();
        HIDDEN_CASTERS.clear();
        if (event.getLevel() != level) {
            level = event.getLevel();
            HELD.clear();
        }
        long now = Util.getNanos();
        float seconds = Math.min((now - lastFrame) / 1.0e9F, 0.25F);
        lastFrame = now;

        Camera camera = event.getCamera();
        Vec3 eye = camera.position();
        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof ItemEntity item) {
                boolean lit = FlashlightItem.isLit(item.getItem());
                Held held = HELD.get(entity.getId());
                if (!lit && held == null || entity.distanceToSqr(eye) > SEEN_FROM * SEEN_FROM) continue;
                if (held == null) HELD.put(entity.getId(), held = new Held());
                held.seen = true;
                updateDropped(held, item, lit, event.getDeltaTracker().getGameTimeDeltaPartialTick(!level.tickRateManager().isEntityFrozen(entity)), seconds);
                if (held.light.glow > 0.004F) SHINING.add(held.light);
                continue;
            }
            if (!(entity instanceof LivingEntity living) || living.isSpectator()) continue;
            HumanoidArm arm = litArm(living);
            Held held = HELD.get(entity.getId());
            if (arm == null && held == null || entity.distanceToSqr(eye) > SEEN_FROM * SEEN_FROM) continue;
            if (held == null) HELD.put(entity.getId(), held = new Held());
            held.seen = true;
            if (arm != null) {
                held.arm = arm;
                lensInHand(living, living.getItemHeldByArm(arm), arm == HumanoidArm.LEFT, camera.entity() == living && !camera.isDetached(), held.lens);
            }
            float partial = event.getDeltaTracker().getGameTimeDeltaPartialTick(!level.tickRateManager().isEntityFrozen(entity));
            update(held, living, arm != null, camera, partial, seconds);
            if (held.light.glow > 0.004F) SHINING.add(held.light);
        }
        HELD.values().removeIf(held -> {
            boolean gone = !held.seen || held.light.glow <= 0.004F;
            held.seen = false;
            return gone;
        });
        com.huwng.alterna.client.site.SiteLights.collect(event);
        GlowLights.choose(level, eye);
        if (SHINING.isEmpty()) return;
        if (SHINING.size() > MAX) {
            SHINING.sort(Comparator.comparingDouble(light -> eye.distanceToSqr(light.x, light.y, light.z)));
            SHINING.subList(MAX, SHINING.size()).clear();
        }
        findHiddenCasters(event, eye);
    }

    public static float hudFov(Camera camera) {
        return ((FlashlightCameraAccessor) camera).alterna$hudFov();
    }

    /** The brightest lamp in view, 0..1. */
    static float brightest() {
        float glow = 0.0F;
        for (Flashlight light : SHINING) glow = Math.max(glow, light.glow);
        return glow;
    }

    /** Roughly how brightly something small would light up here, 0..1; shadows are left out. */
    public static float beamAt(double x, double y, double z) {
        float most = 0.0F;
        for (Flashlight light : SHINING) {
            float dx = (float) (x - light.x), dy = (float) (y - light.y), dz = (float) (z - light.z);
            float along = light.direction.dot(dx, dy, dz), dist2 = dx * dx + dy * dy + dz * dz;
            if (along <= 0.0F || dist2 > Flashlight.RANGE * Flashlight.RANGE) continue;
            float off = (float) Math.sqrt(Math.max(dist2 - along * along, 0.0F)) / (along * Flashlight.SPREAD);
            most = Math.max(most, Mth.clamp((1.0F - off) * 3.0F, 0.0F, 1.0F) * light.glow * Math.min(1.0F, 60.0F / (1.0F + dist2 * 0.3F)));
        }
        return most;
    }

    private static float follow(float seconds, float delay) {
        return 1.0F - (float) Math.exp(-seconds / delay);
    }

    private static void update(Held held, LivingEntity entity, boolean lit, Camera camera, float partial, float seconds) {
        Flashlight light = held.light;
        light.glow += ((lit ? 1.0F : 0.0F) - light.glow) * follow(seconds, lit ? HEAT : COOL);

        Vec3 feet = entity.getPosition(partial);
        light.holder = entity.getId();
        light.holderX = feet.x;
        light.holderY = feet.y;
        light.holderZ = feet.z;

        boolean own = camera.entity() == entity && !camera.isDetached();
        float left = held.arm == HumanoidArm.LEFT ? 1.0F : -1.0F;
        Vector3f look = own ? new Vector3f(camera.forwardVector()) : entity.getViewVector(partial).toVector3f();
        // held away from the line of sight, see FlashlightAim
        Vec2 aside = FlashlightAim.of(entity);
        if (aside != null && !own) look = FlashlightAim.turned(look, aside);

        // the hand lags a little behind the eye, but never so much that aiming suffers
        if (held.fresh) held.aim.set(look);
        else {
            held.aim.lerp(look, follow(seconds, HAND)).normalize();
            float behind = held.aim.angle(look);
            if (behind > 0.09F) held.aim.lerp(look, 1.0F - 0.09F / behind).normalize();
        }

        Vector3f sideways = own ? new Vector3f(camera.leftVector()) : new Vector3f(held.aim).cross(0.0F, 1.0F, 0.0F).negate();
        if (sideways.lengthSquared() < 1.0e-4F) {
            float yaw = entity.getViewYRot(partial) * Mth.DEG_TO_RAD;
            sideways.set(Mth.cos(yaw), 0.0F, Mth.sin(yaw));
        }
        // square to the beam
        sideways.sub(new Vector3f(held.aim).mul(sideways.dot(held.aim))).normalize();
        Vector3f up = new Vector3f(held.aim).cross(sideways);

        Vec3 from = entity.getEyePosition(partial);
        Vector3f reach = new Vector3f();
        if (own) {
            from = camera.position();
            // ItemInHandRenderer.applyItemArmTransform. The hand has a field of view of its own, so to be
            // seen in the same place in the world the lens has to be further out, or closer in.
            float wider = (float) (Math.tan(camera.getFov() * Mth.DEG_TO_RAD * 0.5F) / Math.tan(hudFov(camera) * Mth.DEG_TO_RAD * 0.5F));
            Vector3f lens = new Vector3f(held.lens).add(-left * 0.56F, -0.52F, -0.72F);
            if (aside != null) FlashlightAim.aroundGrip(lens, new Vector3f(lens), FlashlightAim.inHand(camera.xRot(), aside));
            reach.fma(-lens.x * wider, sideways).fma(lens.y * wider, up).fma(-lens.z, held.aim);
        } else {
            // the shoulder of a player, or of whoever else picked one up, and from there along the
            // stretched arm to the hand: ItemInHandLayer.submitArmWithItem
            float size = entity.getScale() * (entity.isBaby() ? 0.5F : 1.0F) * 0.9375F;
            float body = Mth.rotLerp(partial, entity.yBodyRotO, entity.yBodyRot) * Mth.DEG_TO_RAD;
            reach.set(left * Mth.cos(body) * 5.0F / 16.0F, -0.35F, left * Mth.sin(body) * 5.0F / 16.0F)
                    .fma(left / 16.0F - held.lens.x, sideways).fma(held.lens.y + 2.0F / 16.0F, up).fma(10.0F / 16.0F - held.lens.z, held.aim).mul(size);
        }
        Vec3 bulb = from.add(reach.x, reach.y, reach.z);
        BlockHitResult wall = level.clip(new ClipContext(from, bulb, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity));
        if (wall.getType() != HitResult.Type.MISS) {
            double room = Math.max(from.distanceTo(wall.getLocation()) - 0.12, 0.0) / Math.max(from.distanceTo(bulb), 1.0e-4);
            bulb = from.lerp(bulb, room);
        }

        // hand and eye look at the same place a bit ahead; walking and breathing never quite stop shaking it
        float walked = entity.walkAnimation.position(partial) * 0.6662F, pace = Math.min(entity.walkAnimation.speed(partial), 1.0F);
        float time = entity.tickCount + partial;
        float swayX = Mth.sin(walked) * pace * 0.012F + Mth.sin(time * 0.071F) * 0.0022F + Mth.sin(time * 0.173F) * 0.0011F;
        float swayY = Mth.abs(Mth.cos(walked)) * pace * 0.011F + Mth.sin(time * 0.089F + 1.0F) * 0.0024F;
        Vector3f target = new Vector3f(own && aside != null ? FlashlightAim.turned(held.aim, aside) : held.aim).mul(own ? 14.0F : 40.0F)
                .add((float) (from.x - bulb.x), (float) (from.y - bulb.y), (float) (from.z - bulb.z)).normalize();
        target.fma(swayX, sideways).fma(swayY, up).normalize();
        point(held, bulb, target, sideways.negate(), entity, own, seconds);
    }

    /** Dropped, it shines from wherever its lens has rolled to. */
    private static void updateDropped(Held held, ItemEntity item, boolean lit, float partial, float seconds) {
        Flashlight light = held.light;
        // it was on already when it left the hand
        light.glow = held.fresh && lit ? 1.0F : light.glow + ((lit ? 1.0F : 0.0F) - light.glow) * follow(seconds, lit ? HEAT : COOL);
        Vec3 feet = item.getPosition(partial);
        light.holder = item.getId();
        light.holderX = feet.x;
        light.holderY = feet.y;
        light.holderZ = feet.z;

        DroppedFlashlight tube = DroppedFlashlights.of(item);
        Quaternionf turn = tube.rotation(partial);
        Vector3f direction = turn.transform(new Vector3f(0.0F, -1.0F, 0.0F)), side = turn.transform(new Vector3f(1.0F, 0.0F, 0.0F));
        Vec3 middle = tube.position(partial), bulb = middle.add(new Vec3(direction).scale(0.5F - LENS.y));
        BlockHitResult wall = level.clip(new ClipContext(middle, bulb, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, item));
        if (wall.getType() != HitResult.Type.MISS) bulb = middle.lerp(wall.getLocation(), 0.8);
        point(held, bulb, direction, side, item, false, seconds);
    }

    private static void point(Held held, Vec3 bulb, Vector3f direction, Vector3f side, Entity entity, boolean own, float seconds) {
        Flashlight light = held.light;
        light.x = bulb.x;
        light.y = bulb.y;
        light.z = bulb.z;
        boolean under = level.getFluidState(BlockPos.containing(bulb)).is(FluidTags.WATER);
        light.wet += ((under ? 1.0F : 0.0F) - light.wet) * (held.fresh ? 1.0F : follow(seconds, SOAK));
        light.direction.set(direction);
        light.side.set(side);
        light.side.sub(new Vector3f(direction).mul(light.side.dot(direction))).normalize();

        shine(light, entity, own, held.fresh, seconds);
        held.fresh = false;
    }

    /** Seven rays tell what the beam falls on: how far away it is and which colour it throws back. */
    private static void shine(Flashlight light, Entity entity, boolean own, boolean fresh, float seconds) {
        Vec3 bulb = new Vec3(light.x, light.y, light.z);
        Vector3f up = new Vector3f(light.side).cross(light.direction);
        double weight = 0.0, bx = 0.0, by = 0.0, bz = 0.0, centre = Flashlight.RANGE;
        Vector3f normal = new Vector3f(), color = new Vector3f();
        float spot = 0.0F;
        for (int ray = 0; ray < 7; ray++) {
            Vector3f dir = new Vector3f(light.direction);
            if (ray > 0) {
                float angle = ray * Mth.TWO_PI / 6.0F;
                dir.fma(Mth.cos(angle) * Flashlight.SPREAD * 0.4F, light.side).fma(Mth.sin(angle) * Flashlight.SPREAD * 0.4F, up).normalize();
            }
            Vec3 end = bulb.add(dir.x * Flashlight.RANGE, dir.y * Flashlight.RANGE, dir.z * Flashlight.RANGE);
            BlockHitResult hit = level.clip(new ClipContext(bulb, end, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, entity));
            if (hit.getType() == HitResult.Type.MISS) continue;
            float dist = (float) bulb.distanceTo(hit.getLocation());
            if (ray == 0) centre = dist;
            float edge = dist / Flashlight.RANGE;
            edge = 1.0F - edge * edge * edge * edge;
            // the whole beam lands on the wall however far away it is, less what the shader fades out
            float power = (ray == 0 ? 0.4F : 0.1F) * edge * edge * dist * dist / (1.0F + dist * dist * 0.022F);
            Vec3 at = hit.getLocation();
            Vector3f out = hit.getDirection().getUnitVec3f().get(new Vector3f());
            int map = level.getBlockState(hit.getBlockPos()).getMapColor(level, hit.getBlockPos()).col;
            float r = (map >> 16 & 255) / 255.0F, g = (map >> 8 & 255) / 255.0F, b = (map & 255) / 255.0F;
            color.add(r * r * power, g * g * power, b * b * power);
            normal.fma(power, out);
            bx += (at.x + out.x * 0.25) * power;
            by += (at.y + out.y * 0.25) * power;
            bz += (at.z + out.z * 0.25) * power;
            spot += dist * 0.22F * power;
            weight += power;
        }
        float exposure = own ? Mth.clamp((float) Math.pow(centre / 9.0, 0.5), 0.42F, 1.0F) : 1.0F;
        float adapt = fresh ? 1.0F : follow(seconds, EYE), move = fresh ? 1.0F : follow(seconds, SPOT);
        light.exposure += (exposure - light.exposure) * adapt;
        color.mul(0.085F);
        if (weight > 1.0e-3) {
            // coming from nowhere it starts at the wall, not somewhere in between
            if (light.bounceColor.lengthSquared() < 1.0e-6F) move = 1.0F;
            light.bounceX += (bx / weight - light.bounceX) * move;
            light.bounceY += (by / weight - light.bounceY) * move;
            light.bounceZ += (bz / weight - light.bounceZ) * move;
            light.bounceRadius += ((float) (spot / weight) - light.bounceRadius) * move;
            if (normal.lengthSquared() > 1.0e-6F) light.bounceNormal.lerp(normal.normalize(), move);
        }
        light.bounceColor.lerp(color, fresh ? 1.0F : follow(seconds, SPOT));
    }

    private static void findHiddenCasters(ExtractLevelRenderStateEvent event, Vec3 eye) {
        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        Camera camera = event.getCamera();
        for (Entity entity : level.entitiesForRendering()) {
            if (HIDDEN_CASTERS.size() >= MAX_HIDDEN_CASTERS) return;
            if (entity.isInvisible() || entity.isSpectator()) continue;
            boolean self = entity == camera.entity() && !camera.isDetached();
            if (!self && dispatcher.shouldRender(entity, event.getFrustum(), eye.x, eye.y, eye.z)) continue;
            AABB box = entity.getBoundingBox();
            Vec3 middle = box.getCenter();
            double radius = box.getSize() * 0.9;
            for (Flashlight light : SHINING) {
                if (light.holder == entity.getId() || !light.reaches(middle.x, middle.y, middle.z, radius)) continue;
                float partial = event.getDeltaTracker().getGameTimeDeltaPartialTick(!level.tickRateManager().isEntityFrozen(entity));
                HIDDEN_CASTERS.add(dispatcher.extractEntity(entity, partial));
                break;
            }
        }
    }
}
