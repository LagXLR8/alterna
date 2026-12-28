package com.huwng.alterna.entity.crab;

import com.huwng.alterna.entity.Footed;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Where the walking legs of a crab stand. Client only. Each foot stays where it was set down until the body has moved too
 * far from it, then it is lifted over to its new place, never two neighbours at once.
 */
public final class CrabGait implements Footed.Feet {
    private final Vec3[] rest;
    private final Vec3[] now, old, from, to;
    /** 0..1 through a step, 1 = standing. */
    private final float[] step;
    private final double stride, lift;
    private boolean placed, grounded;
    /** The feet stand on water as they do on the ground. */
    boolean onWater;

    CrabGait(CrabShape shape) {
        int n = shape.feet().length;
        this.rest = shape.feet();
        this.now = new Vec3[n];
        this.old = new Vec3[n];
        this.from = new Vec3[n];
        this.to = new Vec3[n];
        this.step = new float[n];
        double reach = 0.0;
        for (Vec3 r : this.rest) reach = Math.max(reach, r.horizontalDistance());
        this.stride = reach * 0.30;
        this.lift = reach * 0.16;
    }

    /** @param yaw where the crab faces, degrees  @param spread 1 = as drawn, less = feet drawn in */
    void tick(Entity crab, float yaw, double spread) {
        double a = yaw * Mth.DEG_TO_RAD, sin = Math.sin(a), cos = Math.cos(a);
        Vec3 moved = new Vec3(crab.getX() - crab.xo, 0.0, crab.getZ() - crab.zo);
        double speed = moved.horizontalDistance();
        int n = this.rest.length;
        for (int i = 0; i < n; i++) {
            // x of a shape is to the crab's right, z ahead
            Vec3 r = this.rest[i].scale(spread);
            double x = crab.getX() - cos * r.x - sin * r.z, z = crab.getZ() - sin * r.x + cos * r.z;
            if (!this.placed || this.now[i].distanceToSqr(x, crab.getY(), z) > Mth.square(this.stride * 5.0)) {
                this.now[i] = this.from[i] = this.to[i] = this.ground(crab, x, z);
                this.old[i] = this.now[i];
                this.step[i] = 1.0F;
                continue;
            }
            this.old[i] = this.now[i];
            // aim a little ahead of where the foot belongs, so that it lands in the middle of its stride
            Vec3 lead = speed < 1.0E-4 ? Vec3.ZERO : moved.scale(Math.min(this.stride * 0.6 / speed, 9.0));
            if (this.step[i] >= 1.0F) {
                double off = Math.hypot(this.now[i].x - x, this.now[i].z - z);
                boolean settle = speed < 0.004 && off > this.stride * 0.22;
                boolean free = this.standing(i - 2) && this.standing(i + 2) && this.standing(i ^ 1);
                if ((off > this.stride || settle || Math.abs(this.now[i].y - crab.getY()) > this.lift * 9.0) && (free || off > this.stride * 2.2)) {
                    this.from[i] = this.now[i];
                    this.step[i] = 0.0F;
                }
            }
            if (this.step[i] < 1.0F) {
                this.to[i] = this.ground(crab, x + lead.x, z + lead.z);
                this.step[i] = Math.min(1.0F, this.step[i] + (float) Mth.clamp(0.13 + speed / this.stride * 1.5, 0.13, 0.5));
                float t = this.step[i], k = t * t * (3.0F - 2.0F * t);
                this.now[i] = this.from[i].lerp(this.to[i], k).add(0.0, Math.sin(Math.PI * t) * this.lift, 0.0);
            } else if (!crab.onGround()) {
                // off the ground the legs hang and trail
                this.now[i] = this.now[i].lerp(new Vec3(x, crab.getY() - this.lift, z), 0.35);
            }
        }
        this.placed = true;
        this.grounded = crab.onGround();
    }

    private boolean standing(int i) {
        return i < 0 || i >= this.step.length || this.step[i] >= 0.55F;
    }

    private Vec3 ground(Entity crab, double x, double z) {
        double up = 1.6 + this.lift, down = 1.6 + this.lift * 2.0;
        BlockHitResult hit = crab.level().clip(new ClipContext(new Vec3(x, crab.getY() + up, z), new Vec3(x, crab.getY() - down, z), ClipContext.Block.COLLIDER, this.onWater ? ClipContext.Fluid.WATER : ClipContext.Fluid.NONE, crab));
        // inside a wall: stand on the floor the body stands on
        return new Vec3(x, hit.getType() == HitResult.Type.MISS ? crab.getY() - down * 0.5 : hit.isInside() ? crab.getY() : hit.getLocation().y, z);
    }

    /** Any foot that came down this tick, for the sound of it. */
    boolean landed() {
        for (int i = 0; i < this.step.length; i++) if (this.step[i] == 1.0F && this.old[i] != this.now[i] && this.old[i].distanceToSqr(this.now[i]) > 1.0E-6) return true;
        return false;
    }

    @Override
    public int legs() {
        return this.rest.length;
    }

    @Override
    public Vec3 foot(int i) {
        return this.now[i];
    }

    @Override
    public boolean stands(int i) {
        return this.grounded && this.step[i] >= 1.0F;
    }

    /** The points of the legs, thicker on a bigger crab. */
    @Override
    public double width() {
        return 0.09 + this.stride * 0.30;
    }

    public Vec3 foot(int i, float partial) {
        return this.placed ? this.old[i].lerp(this.now[i], partial) : Vec3.ZERO;
    }

    public boolean ready() {
        return this.placed;
    }
}
