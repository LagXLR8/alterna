package com.huwng.alterna.client.site;

import com.huwng.alterna.client.flashlight.DroppedFlashlights;
import com.huwng.alterna.client.flashlight.FlashlightAim;
import com.huwng.alterna.client.flashlight.Flashlights;
import com.huwng.alterna.client.flashlight.GlowLights;
import com.huwng.alterna.client.water.RiftSea;
import com.huwng.alterna.site.laser.LaserPointerItem;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.BeaconBeamBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.common.Tags;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * Follows the beam of every laser pointer that is on: straight ahead, partly back from glass, and at the
 * surface of water partly back and partly on, bent. Every game works that out for itself from where the
 * players look, so nothing has to be sent.
 */
public final class LaserBeams {
    private static final double SEEN_FROM = 80.0, REACH = 120.0;
    private static final int MOST_PIECES = 26;
    private static final float FAINTEST = 0.035F, WATER = 1.333F;

    /** One straight piece. */
    private record Piece(Vec3 from, Vec3 to, int color, float strength, boolean wet) {
    }

    /** Where it ends on something, or goes through glass. */
    private record Spot(Vec3 at, Vec3 normal, int color, float strength, float size) {
    }

    private record Ray(Vec3 from, Vec3 way, int color, float strength, boolean wet, boolean inGlass) {
    }

    private static final List<Piece> PIECES = new ArrayList<>();
    private static final List<Spot> SPOTS = new ArrayList<>();
    private static final Vector3f LENS = new Vector3f();

    private LaserBeams() {
    }

    static void trace(ExtractLevelRenderStateEvent event) {
        PIECES.clear();
        SPOTS.clear();
        ClientLevel level = event.getLevel();
        Camera camera = event.getCamera();
        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof ItemEntity item && LaserPointerItem.isOn(item.getItem()) && item.distanceToSqr(camera.position()) < SEEN_FROM * SEEN_FROM) {
                // dropped, it goes on shining from wherever it has rolled to
                float partial = event.getDeltaTracker().getGameTimeDeltaPartialTick(!level.tickRateManager().isEntityFrozen(entity));
                Vec3 middle = DroppedFlashlights.middle(item, partial), ahead = DroppedFlashlights.ahead(item, partial), lens = middle.add(ahead.scale(5.6 / 16.0));
                BlockHitResult wall = level.clip(new ClipContext(middle, lens, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, item));
                if (wall.getType() != HitResult.Type.MISS) lens = middle.lerp(wall.getLocation(), 0.8);
                follow(level, item, lens, ahead, LaserPointerItem.color(item.getItem()), partial);
                continue;
            }
            if (!(entity instanceof LivingEntity living) || living.isSpectator() || living.distanceToSqr(camera.position()) > SEEN_FROM * SEEN_FROM) continue;
            HumanoidArm arm = LaserPointerItem.isOn(living.getMainHandItem()) ? living.getMainArm() : LaserPointerItem.isOn(living.getOffhandItem()) ? living.getMainArm().getOpposite() : null;
            if (arm == null) continue;
            float partial = event.getDeltaTracker().getGameTimeDeltaPartialTick(!level.tickRateManager().isEntityFrozen(entity));
            boolean own = camera.entity() == living && !camera.isDetached();
            Vec3 eye = own ? camera.position() : living.getEyePosition(partial), look = own ? new Vec3(camera.forwardVector()) : living.getViewVector(partial);
            // pointed elsewhere with the hand, see FlashlightAim
            Vec2 aside = FlashlightAim.of(living);
            Vec3 way = aside == null ? look : new Vec3(FlashlightAim.turned(look.toVector3f(), aside));
            Vec3 lens = lens(living, arm, own, camera, eye, own ? look : way, aside, partial);
            look = way;
            // it points at what the eye looks at, not past it
            HitResult seen = level.clip(new ClipContext(eye, eye.add(look.scale(REACH)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, living));
            Vec3 target = eye.add(look.scale(Math.max(seen.getLocation().distanceTo(eye), 2.5)));
            BlockHitResult wall = level.clip(new ClipContext(eye, lens, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, living));
            if (wall.getType() != HitResult.Type.MISS) lens = eye.lerp(wall.getLocation(), 0.8);
            follow(level, living, lens, target.subtract(lens).normalize(), LaserPointerItem.color(living.getItemHeldByArm(arm)), partial);
        }
        int number = 0;
        for (Spot spot : SPOTS) {
            if (number >= 8) break;
            // a bright dot lights up what is right round it
            if (spot.strength > 0.2F) GlowLights.add(-1000 - number++, spot.at.add(spot.normal.scale(0.18)), spot.color, 0.5F * spot.strength, 2.4F, false);
        }
    }

    /** Where the front end of something held out like the pointer is. */
    public static Vec3 lens(LivingEntity entity, HumanoidArm arm, Camera camera, float partial) {
        boolean own = camera.entity() == entity && !camera.isDetached();
        return own ? lens(entity, arm, true, camera, camera.position(), new Vec3(camera.forwardVector()), null, partial)
                : lens(entity, arm, false, camera, entity.getEyePosition(partial), entity.getViewVector(partial), null, partial);
    }

    /** Where the front end is; held like the flashlight, which has the same shape. */
    private static Vec3 lens(LivingEntity entity, HumanoidArm arm, boolean own, Camera camera, Vec3 eye, Vec3 look, @Nullable Vec2 aside, float partial) {
        boolean leftHand = arm == HumanoidArm.LEFT;
        float left = leftHand ? 1.0F : -1.0F;
        Flashlights.lensInHand(entity, entity.getItemHeldByArm(arm), leftHand, own, LENS);
        Vector3f ahead = look.toVector3f(), sideways = own ? new Vector3f(camera.leftVector()) : new Vector3f(ahead).cross(0.0F, 1.0F, 0.0F).negate();
        if (sideways.lengthSquared() < 1.0E-4F) {
            float yaw = entity.getViewYRot(partial) * Mth.DEG_TO_RAD;
            sideways.set(Mth.cos(yaw), 0.0F, Mth.sin(yaw));
        }
        sideways.fma(-sideways.dot(ahead), ahead).normalize();
        Vector3f up = new Vector3f(ahead).cross(sideways), reach = new Vector3f();
        if (own) {
            float wider = (float) (Math.tan(camera.getFov() * Mth.DEG_TO_RAD * 0.5F) / Math.tan(Flashlights.hudFov(camera) * Mth.DEG_TO_RAD * 0.5F));
            Vector3f lens = new Vector3f(LENS).add(-left * 0.56F, -0.52F, -0.72F);
            if (aside != null) FlashlightAim.aroundGrip(lens, new Vector3f(lens), FlashlightAim.inHand(camera.xRot(), aside));
            reach.fma(-lens.x * wider, sideways).fma(lens.y * wider, up).fma(-lens.z, ahead);
        } else {
            float size = entity.getScale() * (entity.isBaby() ? 0.5F : 1.0F) * 0.9375F, body = Mth.rotLerp(partial, entity.yBodyRotO, entity.yBodyRot) * Mth.DEG_TO_RAD;
            reach.set(left * Mth.cos(body) * 5.0F / 16.0F, -0.35F, left * Mth.sin(body) * 5.0F / 16.0F)
                    .fma(left / 16.0F - LENS.x, sideways).fma(LENS.y + 2.0F / 16.0F, up).fma(10.0F / 16.0F - LENS.z, ahead).mul(size);
        }
        return eye.add(reach.x, reach.y, reach.z);
    }

    private static boolean isGlass(BlockState state) {
        return state.is(Tags.Blocks.GLASS_BLOCKS) || state.is(Tags.Blocks.GLASS_PANES) || state.is(BlockTags.ICE) && !state.canOcclude();
    }

    private static void follow(ClientLevel level, Entity holder, Vec3 lens, Vec3 way, int color, float partial) {
        ArrayDeque<Ray> rays = new ArrayDeque<>();
        rays.add(new Ray(lens, way, color, 1.0F, level.getFluidState(BlockPos.containing(lens)).is(FluidTags.WATER), false));
        int most = PIECES.size() + MOST_PIECES;
        boolean first = true;
        while (!rays.isEmpty() && PIECES.size() < most) {
            Ray ray = rays.poll();
            double reach = REACH * Math.sqrt(ray.strength) * (ray.wet ? 0.4 : 1.0);
            Vec3 end = ray.from.add(ray.way.scale(reach));
            BlockHitResult hit = level.clip(new ClipContext(ray.from, end, ClipContext.Block.OUTLINE, ray.wet ? ClipContext.Fluid.NONE : ClipContext.Fluid.WATER, holder));
            Vec3 stop = hit.getLocation();
            Vec3 surface = ray.wet ? outOfWater(level, ray.from, stop) : null;
            if (surface != null) stop = surface;
            Entity own = first ? holder : null;
            EntityHitResult body = ProjectileUtil.getEntityHitResult(level, holder, ray.from, stop, new AABB(ray.from, stop).inflate(1.0),
                    entity -> EntitySelector.CAN_BE_PICKED.test(entity) && entity != own, 0.0F);
            first = false;
            if (body != null) {
                stop = body.getLocation();
                PIECES.add(new Piece(ray.from, stop, ray.color, ray.strength, ray.wet));
                spot(stop, ray.way.scale(-1.0), ray, lens, 1.0F);
                continue;
            }
            PIECES.add(new Piece(ray.from, stop, ray.color, ray.strength, ray.wet));
            if (surface != null) {
                split(level, rays, ray, stop, new Vec3(0.0, -1.0, 0.0), WATER, partial);
                continue;
            }
            if (hit.getType() == HitResult.Type.MISS) continue;
            Vec3 normal = Vec3.atLowerCornerOf(hit.getDirection().getUnitVec3i());
            BlockPos pos = hit.getBlockPos();
            BlockState state = level.getBlockState(pos);
            VoxelShape shape = state.getShape(level, pos);
            boolean solid = !shape.isEmpty() && shape.bounds().move(pos).inflate(1.0E-4).contains(stop);
            if (!ray.wet && level.getFluidState(pos).is(FluidTags.WATER) && (!solid || state.liquid())) {
                split(level, rays, ray, stop, normal, 1.0F / WATER, partial);
                continue;
            }
            if (!isGlass(state)) {
                spot(stop, normal, ray, lens, 1.0F);
                continue;
            }
            if (!ray.inGlass) {
                // some of it comes back, more the flatter it hits
                double straight = Math.abs(ray.way.dot(normal));
                float back = (float) (0.22 + 0.7 * Math.pow(1.0 - straight, 4.0));
                add(rays, new Ray(stop.add(normal.scale(0.002)), mirrored(ray.way, normal), ray.color, ray.strength * back, ray.wet, false));
                spot(stop, normal, ray, lens, 0.35F);
            }
            // out on the other side
            Vec3 beyond = ray.from.add(ray.way.scale(ray.from.distanceTo(stop) + 2.0));
            BlockHitResult exit = shape.clip(beyond, stop, pos);
            Vec3 out = (exit == null ? stop.add(ray.way.scale(1.0)) : exit.getLocation()).add(ray.way.scale(0.002));
            int tinted = state.getBlock() instanceof BeaconBeamBlock dyed ? through(ray.color, dyed.getColor().getTextureDiffuseColor()) : ray.color;
            float left = ray.strength * (ray.inGlass ? 0.96F : 0.72F) * (tinted == ray.color ? 1.0F : 0.85F);
            add(rays, new Ray(out, ray.way, tinted, left, level.getFluidState(BlockPos.containing(out)).is(FluidTags.WATER), isGlass(level.getBlockState(BlockPos.containing(out)))));
        }
    }

    private static void add(ArrayDeque<Ray> rays, Ray ray) {
        if (ray.strength >= FAINTEST) rays.add(ray);
    }

    /** At the surface of water, seen from the side with that normal. */
    private static void split(ClientLevel level, ArrayDeque<Ray> rays, Ray ray, Vec3 at, Vec3 normal, float ratio, float partial) {
        Vec3 flat = normal;
        if (Math.abs(normal.y) > 0.5) {
            // the surface is never quite still
            float time = level.getGameTime() % 24000L + partial;
            double x = at.x * 2.1 + time * 0.11, z = at.z * 1.8 - time * 0.09;
            normal = new Vec3((Math.sin(x) + 0.6 * Math.sin(z * 1.7 + time * 0.07)) * 0.014, normal.y, (Math.cos(z) + 0.6 * Math.sin(x * 1.3)) * 0.014).normalize();
        }
        double straight = -ray.way.dot(normal), bent = 1.0 - ratio * ratio * (1.0 - straight * straight);
        float back = bent <= 0.0 ? 0.95F : (float) (0.16 + 0.8 * Math.pow(1.0 - Math.min(straight, 1.0), 5.0));
        add(rays, new Ray(at.add(flat.scale(0.003)), mirrored(ray.way, normal), ray.color, ray.strength * back, ray.wet, false));
        if (bent <= 0.0) return;
        Vec3 on = ray.way.scale(ratio).add(normal.scale(ratio * straight - Math.sqrt(bent))).normalize();
        add(rays, new Ray(at.subtract(flat.scale(0.003)), on, ray.color, ray.strength * (1.0F - back), !ray.wet, false));
    }

    private static Vec3 mirrored(Vec3 way, Vec3 normal) {
        return way.subtract(normal.scale(2.0 * way.dot(normal))).normalize();
    }

    /** Where a line from under water comes out at the top, if it does. */
    private static @Nullable Vec3 outOfWater(ClientLevel level, Vec3 from, Vec3 to) {
        Vec3 all = to.subtract(from);
        if (all.y <= 0.01) return null;
        double length = all.length();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        double before = 0.0;
        for (double way = 0.25; way < length; way += 0.25) {
            Vec3 here = from.add(all.scale(way / length));
            at.set(Mth.floor(here.x), Mth.floor(here.y), Mth.floor(here.z));
            var fluid = level.getFluidState(at);
            if (fluid.is(FluidTags.WATER) && here.y < at.getY() + fluid.getHeight(level, at)) {
                before = way;
                continue;
            }
            if (!level.getBlockState(at).isAir() && !fluid.is(FluidTags.WATER)) return null;
            for (int i = 0; i < 8; i++) {
                double middle = (before + way) * 0.5;
                Vec3 there = from.add(all.scale(middle / length));
                at.set(Mth.floor(there.x), Mth.floor(there.y), Mth.floor(there.z));
                fluid = level.getFluidState(at);
                if (fluid.is(FluidTags.WATER) && there.y < at.getY() + fluid.getHeight(level, at)) before = middle;
                else way = middle;
            }
            return from.add(all.scale(way / length));
        }
        return null;
    }

    private static int through(int color, int glass) {
        int r = (color >> 16 & 255) * Math.max(glass >> 16 & 255, 30) / 255, g = (color >> 8 & 255) * Math.max(glass >> 8 & 255, 30) / 255, b = (color & 255) * Math.max(glass & 255, 30) / 255;
        return r << 16 | g << 8 | b;
    }

    private static void spot(Vec3 at, Vec3 normal, Ray ray, Vec3 lens, float share) {
        SPOTS.add(new Spot(at, normal, ray.color, ray.strength * share, 0.028F + (float) at.distanceTo(lens) * 0.0011F));
    }

    static void glow(Camera camera) {
        if (PIECES.isEmpty()) return;
        Vec3 eye = camera.position();
        boolean under = camera.getFluidInCamera() == FogType.WATER;
        // silt makes the beam show, and swallows it further on
        float murk = under ? RiftSea.cameraInside() ? 0.030F + 0.035F * RiftSea.murk(eye.y) : 0.035F : 0.006F;
        float time = System.nanoTime() / 1.0E9F % 1000.0F;
        Vector3f right = new Vector3f(camera.leftVector()).negate(), up = new Vector3f(camera.upVector());
        for (Piece piece : PIECES) {
            double length = piece.from.distanceTo(piece.to);
            int parts = Mth.clamp((int) Math.ceil(length / 1.5), 1, 48);
            Vector3f before = null;
            float dustBefore = 0.0F;
            for (int i = 0; i <= parts; i++) {
                Vec3 at = piece.from.lerp(piece.to, (double) i / parts).subtract(eye);
                Vector3f here = at.toVector3f();
                float along = (float) (length * i / parts);
                // dust drifting through it
                float dust = 0.72F + 0.28F * Mth.sin(along * 1.9F + time * 0.9F) * Mth.sin(along * 0.73F - time * 0.5F);
                dust *= (float) Math.exp(-here.length() * murk) * piece.strength * (piece.wet ? 0.75F : 0.42F);
                if (before != null) {
                    Halo.streak(before, here, 0.012F, 0xFFFFFF, dustBefore * 0.5F, dust * 0.5F);
                    Halo.streak(before, here, 0.03F, piece.color, dustBefore, dust);
                    Halo.streak(before, here, 0.11F, piece.color, dustBefore * 0.28F, dust * 0.28F);
                }
                before = here;
                dustBefore = dust;
            }
        }
        for (Spot spot : SPOTS) {
            Vec3 at = spot.at.subtract(eye);
            float away = (float) at.length(), seen = (float) Math.exp(-away * murk) * Mth.sqrt(spot.strength), size = Math.max(spot.size, away * 0.0022F);
            Vec3 on = at.add(spot.normal.scale(0.004 + away * 0.0008));
            Direction.Axis axis = Direction.getApproximateNearest(spot.normal).getAxis();
            Vector3f n = spot.normal.toVector3f(), u = new Vector3f(axis == Direction.Axis.X ? 0.0F : 1.0F, axis == Direction.Axis.X ? 1.0F : 0.0F, 0.0F).cross(n).normalize(), v = new Vector3f(n).cross(u);
            float x = (float) on.x, y = (float) on.y, z = (float) on.z;
            // flat on the surface: a white hot middle in a ring of its colour
            Halo.spot(x, y, z, new Vector3f(u).mul(size * 3.4F), new Vector3f(v).mul(size * 3.4F), spot.color, seen);
            Halo.spot(x, y, z, new Vector3f(u).mul(size * 3.0F), new Vector3f(v).mul(size * 3.0F), spot.color, seen);
            Halo.spot(x, y, z, new Vector3f(u).mul(size * 1.6F), new Vector3f(v).mul(size * 1.6F), 0xFFFFFF, seen);
            // and what spills into the eye
            Vec3 near = at.scale(1.0 - Math.min(0.12 / Math.max(away, 0.2), 0.4));
            Halo.spot((float) near.x, (float) near.y, (float) near.z, new Vector3f(right).mul(size * 9.0F), new Vector3f(up).mul(size * 9.0F), spot.color, 0.35F * seen);
        }
    }
}
