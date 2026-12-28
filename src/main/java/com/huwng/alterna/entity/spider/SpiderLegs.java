package com.huwng.alterna.entity.spider;

import com.huwng.alterna.entity.Footed;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Where the eight feet stand. A foot stays put in the world until the body has moved too far from it, then it swings over
 * to a new spot; neighbours never swing together. Client only: what is drawn, not what collides.
 */
public final class SpiderLegs implements Footed.Feet {
    /** Where each foot likes to be, in blocks at full size: to the side, ahead. */
    private static final double[][] HOME = {{1.45, 1.75}, {1.95, 0.65}, {1.95, -0.65}, {1.55, -1.75}};
    private static final int SWING = 4;

    private final Vec3[] foot = new Vec3[8], old = new Vec3[8], from = new Vec3[8], to = new Vec3[8];
    private final int[] swing = new int[8];
    private float pitch, pitchO, roll, rollO, size = 1.0F;
    private boolean grounded;

    /** @param size how big the spider is, 1 = a grown Silkback */
    public void tick(SilkSpider spider, float size) {
        Level level = spider.level();
        this.size = size;
        this.grounded = spider.onGround();
        Vec3 pos = spider.position(), v = pos.subtract(spider.xo, spider.yo, spider.zo);
        float yaw = spider.yBodyRot * Mth.DEG_TO_RAD, turn = Mth.wrapDegrees(spider.yBodyRot - spider.yBodyRotO) * Mth.DEG_TO_RAD;
        double sin = Mth.sin(yaw + turn * 2.5F), cos = Mth.cos(yaw + turn * 2.5F);
        boolean fresh = this.foot[0] == null || this.foot[0].distanceToSqr(pos) > 64.0 * size;
        double front = 0.0, back = 0.0, left = 0.0, right = 0.0;
        for (int i = 0; i < 8; i++) {
            double side = (i % 2 == 0 ? -1.0 : 1.0) * HOME[i / 2][0] * size, ahead = HOME[i / 2][1] * size;
            // the model's left is towards (cos, sin), its front towards (-sin, cos)
            double x = pos.x + cos * side - sin * ahead + v.x * 3.0, z = pos.z + sin * side + cos * ahead + v.z * 3.0;
            this.old[i] = this.foot[i];
            if (fresh) {
                this.foot[i] = this.old[i] = new Vec3(x, ground(level, x, pos.y, z, size), z);
                this.swing[i] = 0;
            } else if (this.swing[i] > 0) {
                float t = 1.0F - --this.swing[i] / (float) SWING;
                this.to[i] = new Vec3(x, ground(level, x, pos.y, z, size), z);
                this.foot[i] = this.from[i].lerp(this.to[i], t).add(0.0, Mth.sin(t * Mth.PI) * 0.45 * size, 0.0);
            } else {
                double off = (this.foot[i].x - x) * (this.foot[i].x - x) + (this.foot[i].z - z) * (this.foot[i].z - z);
                double far = 0.55 * size;
                boolean free = this.swing[i ^ 1] == 0 && (i < 2 || this.swing[i - 2] == 0) && (i > 5 || this.swing[i + 2] == 0);
                if (off > far * far && free || off > far * far * 6.0 || Math.abs(this.foot[i].y - pos.y) > 1.6 * size) {
                    this.from[i] = this.foot[i];
                    this.swing[i] = SWING;
                }
            }
            double h = this.foot[i].y - pos.y;
            if (i < 4) front += h; else back += h;
            if (i % 2 == 0) right += h; else left += h;
        }
        this.pitchO = this.pitch;
        this.rollO = this.roll;
        this.pitch += (Mth.clamp((float) ((front - back) / 4.0 / (2.4 * size)), -0.6F, 0.6F) * 0.8F - this.pitch) * 0.2F;
        this.roll += (Mth.clamp((float) ((left - right) / 4.0 / (3.4 * size)), -0.5F, 0.5F) * 0.8F - this.roll) * 0.2F;
    }

    /** The top of whatever a foot can stand on around this height. */
    private static double ground(Level level, double x, double y, double z, float size) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        double high = y + 1.3 * size, low = y - 1.5 * size;
        for (int by = Mth.floor(high); by >= Mth.floor(low) - 1; by--) {
            p.set(Mth.floor(x), by, Mth.floor(z));
            VoxelShape shape = level.getBlockState(p).getCollisionShape(level, p);
            if (shape.isEmpty()) continue;
            double top = by + shape.max(net.minecraft.core.Direction.Axis.Y, Mth.frac(z), Mth.frac(x));
            if (top > low && top <= high) return top;
        }
        return y - 0.25 * size;
    }

    public boolean ready() {
        return this.foot[0] != null && this.old[0] != null;
    }

    /** Even numbers are the right side, front to back. */
    public Vec3 foot(int i, float partial) {
        return this.old[i].lerp(this.foot[i], partial);
    }

    @Override
    public int legs() {
        return 8;
    }

    @Override
    public Vec3 foot(int i) {
        return this.foot[i];
    }

    @Override
    public boolean stands(int i) {
        return this.grounded && this.swing[i] == 0;
    }

    @Override
    public double width() {
        return 0.06 + 0.14 * this.size;
    }

    public float pitch(float partial) {
        return Mth.lerp(partial, this.pitchO, this.pitch);
    }

    public float roll(float partial) {
        return Mth.lerp(partial, this.rollO, this.roll);
    }
}
