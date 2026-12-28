package com.huwng.alterna.entity.wyrm;

import com.huwng.alterna.entity.Footed;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Where a Vinewyrm's four feet are. Each one grips a real block face and stays there while the body moves
 * on, until it is left too far behind and steps ahead; diagonal pairs take turns. Only for drawing, so only
 * the client runs it.
 */
public final class WyrmLegs implements Footed.Feet {
    /** Right front, left front, right hind, left hind. */
    public static final int LEGS = 4;
    private static final double LONGEST = 1.3;

    public final Vec3[] foot = new Vec3[LEGS], footO = new Vec3[LEGS], grip = new Vec3[LEGS], gripO = new Vec3[LEGS];
    private final Vec3[] planted = new Vec3[LEGS], from = new Vec3[LEGS], to = new Vec3[LEGS];
    private final double[] step = {1, 1, 1, 1};
    private boolean ready;

    /** Hip in world space. */
    public static Vec3 hip(WyrmBody b, int leg, float partial) {
        int joint = leg < 2 ? 0 : WyrmBody.HIPS;
        Vec3 up = b.upO[joint].lerp(b.up[joint], partial), f = forward(b, joint, partial);
        return b.posO[joint].lerp(b.pos[joint], partial).add(left(up, f).scale(side(leg) * 0.33)).add(up.scale(-0.06)).add(f.scale(leg < 2 ? 0.16 : -0.05));
    }

    public static double side(int leg) {
        return (leg & 1) == 0 ? -1.0 : 1.0;
    }

    public static Vec3 left(Vec3 up, Vec3 forward) {
        return up.cross(forward).normalize();
    }

    public static Vec3 forward(WyrmBody b, int joint, float partial) {
        Vec3 here = b.posO[joint].lerp(b.pos[joint], partial);
        if (joint == 0) {
            Vec3 f = b.forwardO.lerp(b.forward, partial);
            return f.add(here.subtract(b.posO[1].lerp(b.pos[1], partial)).normalize()).normalize();
        }
        Vec3 ahead = b.posO[joint - 1].lerp(b.pos[joint - 1], partial);
        if (joint == WyrmBody.JOINTS - 1) return ahead.subtract(here).normalize();
        return ahead.subtract(b.posO[joint + 1].lerp(b.pos[joint + 1], partial)).normalize();
    }

    /** @param away how far the chest has been slid off the vine */
    public void tick(Level level, Entity owner, WyrmBody b, @Nullable VinePath path, boolean standing, double away) {
        double speed = b.pos[0].distanceTo(b.posO[0]);
        for (int i = 0; i < LEGS; i++) {
            boolean front = i < 2;
            int joint = front ? 0 : WyrmBody.HIPS;
            Vec3 at = b.pos[joint], up = b.up[joint], f = forward(b, joint, 1.0F), left = left(up, f);
            double s = side(i);
            Vec3 hip = hip(b, i, 1.0F);
            boolean holds = standing && away < (front ? 0.35 : 1.3);
            Vec3 reach = null, normal = up;
            if (holds) {
                Vec3 ideal = at.add(left.scale(s * 0.76)).add(f.scale((front ? 0.42 : -0.12) + Math.min(0.35, speed * 2.5)));
                Vec3 start = ideal.add(up.scale(0.55)), in;
                if (path != null && path.covers(ideal.y)) {
                    Vec3 axis = path.centre(ideal.y).subtract(start);
                    in = axis.normalize().scale(1.0).add(up.scale(-0.8)).normalize();
                } else in = new Vec3(0, -1, 0);
                BlockHitResult hit = level.clip(new ClipContext(start, start.add(in.scale(2.1)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
                if (hit.getType() != HitResult.Type.MISS && hit.getLocation().distanceTo(hip) < LONGEST) {
                    reach = hit.getLocation();
                    normal = new Vec3(hit.getDirection().getStepX(), hit.getDirection().getStepY(), hit.getDirection().getStepZ());
                }
            }
            if (!this.ready) {
                this.foot[i] = reach != null ? reach : hip.add(left.scale(s * 0.4)).add(up.scale(-0.5));
                this.planted[i] = reach;
                this.grip[i] = normal;
            }
            this.footO[i] = this.foot[i];
            this.gripO[i] = this.grip[i];

            if (this.step[i] < 1.0 && this.to[i] != null) {
                if (reach != null) this.to[i] = this.to[i].lerp(reach, 0.5);
                this.step[i] = Math.min(1.0, this.step[i] + 0.24 + speed * 1.6);
                double t = this.step[i];
                this.foot[i] = this.from[i].lerp(this.to[i], t * t * (3.0 - 2.0 * t)).add(up.scale(Math.sin(Math.PI * t) * 0.26));
                if (t >= 1.0) this.planted[i] = this.to[i];
            } else if (this.planted[i] != null && holds) {
                double stretch = this.planted[i].distanceTo(hip);
                double off = reach == null ? 0.0 : this.planted[i].distanceTo(reach);
                int other = i ^ 1, across = i ^ 2;
                boolean turn = this.step[other] >= 1.0 && this.step[across] >= 1.0;
                if (reach != null && (off > 0.42 && turn || stretch > LONGEST)) {
                    this.from[i] = this.foot[i];
                    this.to[i] = reach;
                    this.step[i] = 0.0;
                } else if (stretch > LONGEST + 0.15) this.planted[i] = null;
                this.foot[i] = this.foot[i].lerp(this.planted[i] == null ? this.foot[i] : this.planted[i], 0.7);
            } else {
                // nothing to hold on to
                this.planted[i] = null;
                Vec3 hang = away > 0.35 && front ? hip.add(f.scale(0.75)).add(left.scale(s * 0.42)).add(up.scale(-0.35))
                        : hip.add(left.scale(s * 0.45)).add(up.scale(-0.62)).add(f.scale(front ? 0.15 : -0.45));
                Vec3 moved = b.pos[joint].subtract(b.posO[joint]);
                this.foot[i] = this.foot[i].add(moved).lerp(hang, 0.45);
                if (reach != null && holds) {
                    this.from[i] = this.foot[i];
                    this.to[i] = reach;
                    this.step[i] = 0.0;
                }
            }
            this.grip[i] = WyrmBody.mix(this.grip[i], normal, 0.3);
        }
        if (!this.ready) {
            for (int i = 0; i < LEGS; i++) {
                this.footO[i] = this.foot[i];
                this.gripO[i] = this.grip[i];
            }
            this.ready = true;
        }
    }

    public boolean ready() {
        return this.ready;
    }

    @Override
    public int legs() {
        return LEGS;
    }

    @Override
    public Vec3 foot(int i) {
        return this.foot[i];
    }

    @Override
    public boolean stands(int i) {
        return this.planted[i] != null && this.step[i] >= 1.0;
    }

    @Override
    public double width() {
        return 0.32;
    }
}
