package com.huwng.alterna.site.physics;

import com.huwng.alterna.Alterna;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.joml.Vector3d;

/** All the loose boxes of a level. Those that lie still cost next to nothing. */
@EventBusSubscriber(modid = Alterna.MODID)
public final class PhysicsSpace {
    private static final Map<Level, PhysicsSpace> SPACES = new WeakHashMap<>();
    /** How often a box that lies still looks whether the blocks round it are still the same, in ticks. */
    private static final int LOOK = 4;
    private static final double PUSHING = 0.105, SHOVE = 0.055;

    private final Set<PhysicalEntity> members = new LinkedHashSet<>();

    public static PhysicsSpace of(ServerLevel level) {
        return SPACES.computeIfAbsent(level, unused -> new PhysicsSpace());
    }

    void add(PhysicalEntity entity) {
        this.members.add(entity);
    }

    void remove(PhysicalEntity entity) {
        if (this.members.remove(entity)) this.wake(entity);
    }

    void wake(PhysicalEntity entity) {
        List<RigidBox> resting = new ArrayList<>();
        for (PhysicalEntity other : this.members) if (other != entity && other.box().asleep) resting.add(other.box());
        RigidSolver.wake(entity.box(), resting);
    }

    /** For blocks that move without becoming another block. */
    public static void stir(ServerLevel level, AABB area) {
        PhysicsSpace space = SPACES.get(level);
        if (space == null || space.members.isEmpty()) return;
        for (PhysicalEntity entity : space.members) if (entity.box().asleep && entity.getBoundingBox().intersects(area)) entity.box().wake();
    }

    @SubscribeEvent
    static void onTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        PhysicsSpace space = SPACES.get(level);
        if (space != null && !space.members.isEmpty()) space.tick(level);
    }

    private void tick(ServerLevel level) {
        long now = level.getGameTime();
        List<PhysicalEntity> awake = new ArrayList<>();
        List<RigidBox> resting = new ArrayList<>();
        List<PhysicalEntity> stirred = null;
        for (PhysicalEntity entity : this.members) {
            // in a chunk that stands still
            if (entity.isRemoved() || entity.ticked < now - 1) continue;
            RigidBox box = entity.box();
            entity.steer(level);
            if (box.asleep && (entity.getId() + now) % LOOK == 0) {
                int around = surroundings(level, entity.getBoundingBox().inflate(0.05));
                if (around != entity.surroundings) {
                    boolean first = entity.surroundings == 0;
                    entity.surroundings = around;
                    if (!first) {
                        if (stirred == null) stirred = new ArrayList<>();
                        stirred.add(entity);
                    }
                }
            }
        }
        if (stirred != null) stirred.forEach(this::wake);
        for (ServerPlayer player : level.players()) this.walkInto(player);
        for (PhysicalEntity entity : this.members) {
            if (entity.isRemoved() || entity.ticked < now - 1) continue;
            if (entity.box().asleep) resting.add(entity.box());
            else awake.add(entity);
        }
        if (awake.isEmpty()) return;

        List<RigidSolver.Moving> moving = new ArrayList<>(awake.size());
        for (PhysicalEntity entity : awake) {
            RigidBox box = entity.box();
            entity.surroundings = 0;
            Vector3d reach = box.reach(), speed = box.velocity;
            double extra = 0.06 + box.spin.length() * 0.3;
            AABB area = new AABB(box.pos.x - reach.x, box.pos.y - reach.y, box.pos.z - reach.z, box.pos.x + reach.x, box.pos.y + reach.y, box.pos.z + reach.z)
                    .inflate(extra).expandTowards(speed.x, speed.y - 0.05, speed.z);
            List<AABB> solid = new ArrayList<>();
            for (VoxelShape shape : level.getBlockCollisions(entity, area)) for (AABB part : shape.toAabbs()) if (part.intersects(area)) solid.add(part);
            List<RigidBox> walls = new ArrayList<>();
            for (AABB part : merged(solid)) walls.add(RigidBox.wall(part.minX, part.minY, part.minZ, part.maxX, part.maxY, part.maxZ));
            for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, area, l -> l.isAlive() && !l.isSpectator() && l != entity.carrier())) {
                AABB body = living.getBoundingBox();
                // whoever stands on it does not press it into the ground with every step
                if (body.minY > box.pos.y + reach.y - 0.12 && speed.y < 0.1) continue;
                RigidBox wall = RigidBox.wall(body.minX, body.minY, body.minZ, body.maxX, body.maxY, body.maxZ);
                Vec3 walks = living.getKnownMovement();
                wall.velocity.set(Mth.clamp(walks.x, -0.4, 0.4), living.onGround() ? 0.0 : Mth.clamp(walks.y, -0.4, 0.4), Mth.clamp(walks.z, -0.4, 0.4));
                wall.friction = 0.2;
                double before = new Vector3d(speed).sub(wall.velocity).length();
                if (before > 0.35 && body.intersects(area.deflate(extra))) entity.onKnockInto(level, living, before);
                walls.add(wall);
            }
            this.soak(level, box);
            moving.add(new RigidSolver.Moving(box, walls));
        }
        RigidSolver.tick(moving, resting);
        for (PhysicalEntity entity : awake) {
            entity.follow();
            entity.sinceKnock++;
            RigidBox box = entity.box();
            if (box.knock > 0.09 && entity.sinceKnock > 3) {
                entity.sinceKnock = 0;
                entity.onKnock(level, box.knock);
            }
        }
    }

    private void soak(ServerLevel level, RigidBox box) {
        double bottom = box.pos.y - box.reach().y, height = box.reach().y * 2.0, surface = Double.NEGATIVE_INFINITY;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int y = Mth.floor(bottom); y <= Mth.floor(bottom + height); y++) {
            at.set(Mth.floor(box.pos.x), y, Mth.floor(box.pos.z));
            FluidState fluid = level.getFluidState(at);
            if (fluid.is(FluidTags.WATER) || fluid.is(FluidTags.LAVA)) surface = y + fluid.getHeight(level, at);
        }
        double under = Mth.clamp((surface - bottom) / height, 0.0, 1.0);
        box.lift = under * box.buoyancy;
        box.drag = under * 0.12;
    }

    /** Someone who walks against a box shoves it along. */
    private void walkInto(ServerPlayer player) {
        if (player.isSpectator()) return;
        Input input = player.getLastClientInput();
        double ahead = (input.forward() ? 1.0 : 0.0) - (input.backward() ? 1.0 : 0.0), left = (input.left() ? 1.0 : 0.0) - (input.right() ? 1.0 : 0.0);
        if (ahead == 0.0 && left == 0.0) return;
        double yaw = player.getYRot() * Mth.DEG_TO_RAD, sin = Math.sin(yaw), cos = Math.cos(yaw);
        Vec3 way = new Vec3(left * cos - ahead * sin, 0.0, ahead * cos + left * sin).normalize();
        AABB body = player.getBoundingBox();
        // walking about on boxes: the next one is a step, not something to push
        if (standsOnOne(player)) return;
        AABB front = body.deflate(0.05, 0.02, 0.05).expandTowards(way.scale(0.16));
        for (PhysicalEntity entity : player.level().getEntitiesOfClass(PhysicalEntity.class, front)) {
            if (entity.carrier() != null) continue;
            RigidBox box = entity.box();
            // standing on it is not walking against it
            if (box.pos.y + box.reach().y < body.minY + 0.05) continue;
            double pace = player.isShiftKeyDown() ? PUSHING * 0.35 : PUSHING, going = box.velocity.x * way.x + box.velocity.z * way.z;
            if (going >= pace) continue;
            double strength = Math.min(SHOVE, (pace - going) / box.inverseMass);
            double x = Mth.clamp(box.pos.x, body.minX, body.maxX), z = Mth.clamp(box.pos.z, body.minZ, body.maxZ);
            entity.impulse(new Vec3(x, Math.max(box.pos.y, body.minY), z), way.scale(strength));
        }
    }

    /** Whether it is boxes that keep someone up. */
    public static boolean standsOnOne(Entity entity) {
        AABB body = entity.getBoundingBox();
        for (PhysicalEntity under : entity.level().getEntitiesOfClass(PhysicalEntity.class, new AABB(body.minX, body.minY - 0.08, body.minZ, body.maxX, body.minY + 0.02, body.maxZ))) {
            if (under.carrier() != entity && under.getBoundingBox().maxY < body.minY + 0.1) return true;
        }
        return false;
    }

    private static int surroundings(ServerLevel level, AABB area) {
        int hash = 1;
        for (BlockPos pos : BlockPos.betweenClosed(area)) hash = hash * 31 + System.identityHashCode(level.getBlockState(pos));
        return hash == 0 ? 1 : hash;
    }

    /** Joins blocks that lie flush, so that nothing trips over the seams between them. */
    static List<AABB> merged(List<AABB> boxes) {
        for (int axis = 0; axis < 3; axis++) {
            for (int i = 0; i < boxes.size(); i++) {
                AABB a = boxes.get(i);
                for (int k = 0; k < boxes.size(); k++) {
                    if (k == i) continue;
                    AABB b = boxes.get(k);
                    boolean flush = switch (axis) {
                        case 0 -> same(a.minY, b.minY) && same(a.maxY, b.maxY) && same(a.minZ, b.minZ) && same(a.maxZ, b.maxZ) && a.minX <= b.maxX + 1.0E-5 && b.minX <= a.maxX + 1.0E-5;
                        case 1 -> same(a.minX, b.minX) && same(a.maxX, b.maxX) && same(a.minY, b.minY) && same(a.maxY, b.maxY) && a.minZ <= b.maxZ + 1.0E-5 && b.minZ <= a.maxZ + 1.0E-5;
                        default -> same(a.minX, b.minX) && same(a.maxX, b.maxX) && same(a.minZ, b.minZ) && same(a.maxZ, b.maxZ) && a.minY <= b.maxY + 1.0E-5 && b.minY <= a.maxY + 1.0E-5;
                    };
                    if (!flush) continue;
                    a = a.minmax(b);
                    boxes.set(i, a);
                    boxes.remove(k);
                    if (k < i) i--;
                    k = -1;
                }
            }
        }
        return boxes;
    }

    private static boolean same(double a, double b) {
        return Math.abs(a - b) < 1.0E-5;
    }
}
