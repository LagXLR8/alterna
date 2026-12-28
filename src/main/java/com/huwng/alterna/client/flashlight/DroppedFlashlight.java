package com.huwng.alterna.client.flashlight;

import com.huwng.alterna.item.ScannerItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3f;

/**
 * A flashlight, laser pointer or scanner that was thrown away, as a solid tube: it tumbles, bounces, knocks against walls and
 * comes to rest lying down. Only what is seen; the item entity stays where the server says, and the
 * tube is held to its neighbourhood. Everybody starts it off the same way, so it looks alike for all.
 */
final class DroppedFlashlight {
    /** The tube in the item model, in pixels from its middle: rings of a height and half a width each. The lens looks down the negative y axis. */
    enum Shape {
        TUBE(-5.55F, 1.1F, 0.0F, 1.1F, 5.55F, 1.1F),
        SCANNER(-6.5F, 1.5F, -5.5F, 2.5F, -2.5F, 2.5F, 1.5F, 1.5F, 6.5F, 1.0F);

        final Vector3f[] corners;
        /** Half of the whole length, the half width that counts for turning, and the widest one, in blocks. */
        final float length, thickness, widest;
        /** One over the moment of inertia of such a box with a mass of one, across the tube and round its axis. */
        final float across, round;

        Shape(float... rings) {
            this.corners = new Vector3f[rings.length * 2];
            float longest = 0.0F, sum = 0.0F, wide = 0.0F;
            for (int i = 0; i < this.corners.length; i++) {
                float height = rings[i / 4 * 2] / 16.0F, half = rings[i / 4 * 2 + 1] / 16.0F;
                this.corners[i] = new Vector3f((i & 1) == 0 ? -half : half, height, (i & 2) == 0 ? -half : half);
                longest = Math.max(longest, Math.abs(height));
                wide = Math.max(wide, half);
                sum += half / this.corners.length;
            }
            this.length = longest;
            this.thickness = sum;
            this.widest = wide;
            this.across = 3.0F / (longest * longest + sum * sum);
            this.round = 3.0F / (2.0F * sum * sum);
        }
    }

    private static final int STEPS = 8;
    private static final float GRAVITY = 0.04F, BOUNCE = 0.45F, GRIP = 0.85F;
    /** How far it may lie from the item before it is drawn back, and before it is simply put there. */
    private static final double SLACK = 0.45, LOST = 3.0;

    private final Shape shape;
    private final Vector3d pos = new Vector3d(), oldPos = new Vector3d();
    private final Quaternionf turn = new Quaternionf(), oldTurn = new Quaternionf();
    private final Vector3f speed = new Vector3f(), spin = new Vector3f();
    private final List<AABB> walls = new ArrayList<>();
    private int still, sinceKnock, nudges = 12;
    private boolean asleep, touching;

    DroppedFlashlight(ItemEntity item) {
        this.shape = item.getItem().getItem() instanceof ScannerItem ? Shape.SCANNER : Shape.TUBE;
        RandomSource random = RandomSource.create(item.getUUID().getLeastSignificantBits());
        Vec3 at = item.position(), moving = item.getDeltaMovement();
        this.pos.set(at.x, at.y + this.shape.widest + 0.01, at.z);
        Vector3f lens;
        if (item.tickCount < 10 && moving.lengthSqr() > 1.0E-3) {
            // out of the hand lens first, and turning over
            this.speed.set((float) moving.x, (float) moving.y, (float) moving.z);
            lens = new Vector3f(this.speed).normalize();
            Vector3f over = new Vector3f(lens.z, 0.0F, -lens.x);
            if (over.lengthSquared() < 1.0E-3F) over.set(1.0F, 0.0F, 0.0F);
            this.spin.set(over.normalize()).mul(0.22F + 0.16F * random.nextFloat());
            this.spin.add((random.nextFloat() - 0.5F) * 0.16F, (random.nextFloat() - 0.5F) * 0.34F, (random.nextFloat() - 0.5F) * 0.16F);
            this.pos.y += 0.1;
        } else {
            float yaw = random.nextFloat() * Mth.TWO_PI;
            lens = new Vector3f(Mth.cos(yaw), 0.0F, Mth.sin(yaw));
        }
        this.turn.rotationTo(new Vector3f(0.0F, -1.0F, 0.0F), lens);
        this.oldPos.set(this.pos);
        this.oldTurn.set(this.turn);
    }

    /** Middle of the tube. */
    Vec3 position(float partial) {
        return new Vec3(Mth.lerp(partial, this.oldPos.x, this.pos.x), Mth.lerp(partial, this.oldPos.y, this.pos.y), Mth.lerp(partial, this.oldPos.z, this.pos.z));
    }

    Quaternionf rotation(float partial) {
        return new Quaternionf(this.oldTurn).slerp(this.turn, partial);
    }

    void tick(ItemEntity item) {
        this.oldPos.set(this.pos);
        this.oldTurn.set(this.turn);
        this.sinceKnock++;
        Level level = item.level();
        Vec3 home = item.position().add(0.0, this.shape.thickness, 0.0);
        double away = home.distanceTo(new Vec3(this.pos.x, this.pos.y, this.pos.z));
        if (away > LOST) {
            this.pos.set(home.x, home.y, home.z);
            this.oldPos.set(this.pos);
            this.speed.zero();
            this.asleep = false;
        }
        boolean wet = level.getFluidState(BlockPos.containing(this.pos.x, this.pos.y, this.pos.z)).is(FluidTags.WATER);
        this.findWalls(level, item);
        if (this.asleep) {
            if (away < SLACK * 2.0 && this.lies()) return;
            this.asleep = false;
            this.still = 0;
        }

        Vector3f pull = new Vector3f((float) (home.x - this.pos.x), (float) (home.y - this.pos.y), (float) (home.z - this.pos.z));
        float slack = (float) (wet ? SLACK * 0.5 : SLACK), taut = pull.length() - slack;
        if (taut > 0.0F) pull.normalize(Math.min(taut * 0.10F, 0.12F));
        else pull.zero();

        float hardest = 0.0F;
        boolean touched = false;
        for (int step = 0; step < STEPS; step++) {
            float dt = 1.0F / STEPS;
            this.speed.y -= (wet ? 0.006F : GRAVITY) * dt;
            this.speed.fma(dt, pull);
            if (wet && !this.touching) {
                // the lens is the heavy end and goes down first
                Vector3f lens = this.lens(this.turn);
                this.spin.fma(0.012F * dt, new Vector3f(lens).cross(0.0F, -1.0F, 0.0F));
            }
            this.pos.add(this.speed.x * dt, this.speed.y * dt, this.speed.z * dt);
            float angle = this.spin.length();
            if (angle > 1.0E-5F) this.turn.premul(new Quaternionf().rotationAxis(angle * dt, this.spin.x / angle, this.spin.y / angle, this.spin.z / angle)).normalize();
            float knock = this.collide();
            touched |= knock >= 0.0F;
            hardest = Math.max(hardest, knock);
        }
        this.speed.mul(wet ? 0.95F : 0.98F);
        this.spin.mul(wet ? 0.93F : touched ? 0.93F : 0.985F);

        if (hardest > 0.07F && this.sinceKnock > 2) {
            this.sinceKnock = 0;
            float loud = Mth.clamp(hardest * 1.6F, 0.08F, 0.7F) * (wet ? 0.35F : 1.0F);
            level.playLocalSound(this.pos.x, this.pos.y, this.pos.z, SoundEvents.LANTERN_HIT, SoundSource.NEUTRAL, loud, (wet ? 0.7F : 1.25F) + 0.25F * level.getRandom().nextFloat(), false);
        }
        boolean calm = touched && this.speed.lengthSquared() < 4.0E-4F && this.spin.lengthSquared() < 9.0E-4F;
        this.touching = touched;
        this.still = calm ? this.still + 1 : 0;
        if (calm && this.nudges > 0 && Math.abs(this.lens(this.turn).y) > 0.5F) {
            // nothing of this shape stays standing for long
            this.nudges--;
            this.spin.add(this.turn.transform(new Vector3f(wet ? 0.12F : 0.2F, 0.0F, 0.05F)));
            this.still = 0;
        } else if (!touched) this.nudges = 12;
        if (this.still > 8) {
            this.asleep = true;
            this.speed.zero();
            this.spin.zero();
        }
    }

    private Vector3f lens(Quaternionf turn) {
        return turn.transform(new Vector3f(0.0F, -1.0F, 0.0F));
    }

    private void findWalls(Level level, ItemEntity item) {
        this.walls.clear();
        double reach = this.shape.length + 0.12 + this.speed.length();
        AABB round = new AABB(this.pos.x - reach, this.pos.y - reach, this.pos.z - reach, this.pos.x + reach, this.pos.y + reach, this.pos.z + reach);
        for (VoxelShape shape : level.getBlockCollisions(item, round)) this.walls.addAll(shape.toAabbs());
    }

    /** Whether something still holds it up. */
    private boolean lies() {
        for (Vector3f corner : this.shape.corners) {
            Vector3f arm = this.turn.transform(new Vector3f(corner));
            if (this.wallAt(this.pos.x + arm.x, this.pos.y + arm.y - 0.02, this.pos.z + arm.z, null) != null) return true;
        }
        return false;
    }

    private AABB wallAt(double x, double y, double z, AABB except) {
        for (AABB wall : this.walls) if (wall != except && wall.contains(x, y, z)) return wall;
        return null;
    }

    /** Pushes every corner out of the blocks. Returns how hard it hit, or less than nothing if it touches none. */
    private float collide() {
        float hardest = -1.0F, deepest = 0.0F;
        Vector3f out = new Vector3f();
        for (Vector3f corner : this.shape.corners) {
            Vector3f arm = this.turn.transform(new Vector3f(corner));
            double x = this.pos.x + arm.x, y = this.pos.y + arm.y, z = this.pos.z + arm.z;
            AABB wall = this.wallAt(x, y, z, null);
            if (wall == null) continue;
            // the nearest way out that does not lead into the next block
            Vector3f normal = null;
            double depth = Double.MAX_VALUE;
            for (int side = 0; side < 6; side++) {
                double d = switch (side) {
                    case 0 -> wall.maxY - y;
                    case 1 -> y - wall.minY;
                    case 2 -> wall.maxX - x;
                    case 3 -> x - wall.minX;
                    case 4 -> wall.maxZ - z;
                    default -> z - wall.minZ;
                };
                if (d >= depth) continue;
                float sign = (side & 1) == 0 ? 1.0F : -1.0F, nx = side / 2 == 1 ? sign : 0.0F, ny = side / 2 == 0 ? sign : 0.0F, nz = side / 2 == 2 ? sign : 0.0F;
                double e = d + 0.002;
                if (this.wallAt(x + nx * e, y + ny * e, z + nz * e, wall) != null) continue;
                depth = d;
                normal = new Vector3f(nx, ny, nz);
            }
            if (normal == null) continue;
            hardest = Math.max(hardest, 0.0F);
            if (depth > deepest) {
                deepest = (float) depth;
                out.set(normal);
            }

            Vector3f moving = new Vector3f(this.spin).cross(arm).add(this.speed);
            float into = -moving.dot(normal);
            if (into <= 0.0F) continue;
            hardest = Math.max(hardest, into);
            float push = (1.0F + (into > 0.05F ? BOUNCE : 0.0F)) * into / this.give(arm, normal);
            this.strike(arm, normal, push);
            Vector3f along = new Vector3f(this.spin).cross(arm).add(this.speed);
            along.fma(-along.dot(normal), normal);
            float slide = along.length();
            if (slide > 1.0E-5F) {
                along.div(slide);
                this.strike(arm, along, -Math.min(GRIP * push, slide / this.give(arm, along)));
            }
        }
        if (deepest > 0.001F) this.pos.add(out.x * (deepest - 0.001F) * 0.6F, out.y * (deepest - 0.001F) * 0.6F, out.z * (deepest - 0.001F) * 0.6F);
        return hardest;
    }

    /** How much speed a push of one at this point gives in its own direction. */
    private float give(Vector3f arm, Vector3f direction) {
        Vector3f twist = new Vector3f(arm).cross(direction);
        return 1.0F + twist.dot(this.easeOfTurning(new Vector3f(twist)));
    }

    private void strike(Vector3f arm, Vector3f direction, float push) {
        this.speed.fma(push, direction);
        this.spin.add(this.easeOfTurning(new Vector3f(arm).cross(direction).mul(push)));
        float fastest = 1.4F, length = this.spin.length();
        if (length > fastest) this.spin.mul(fastest / length);
    }

    private Vector3f easeOfTurning(Vector3f twist) {
        Vector3f axis = this.lens(this.turn);
        float round = twist.dot(axis);
        return twist.mul(this.shape.across).fma(round * (this.shape.round - this.shape.across), axis);
    }
}
