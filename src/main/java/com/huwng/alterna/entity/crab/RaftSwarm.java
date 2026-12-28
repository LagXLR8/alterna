package com.huwng.alterna.entity.crab;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The crabs of one Scuttleraft as the client sees them. {@link RaftShape} says where each of them
 * belongs; here every crab makes its own way there, so a change of shape runs through the raft like it
 * does through a shoal, a blow knocks a dent into it, and what is broken off drifts away.
 */
public final class RaftSwarm {
    public static final int COUNT = RaftShape.COUNT;
    /** Ticks a crab that lost its hold stays visible. */
    private static final int ADRIFT = 46;

    public final double[] x = new double[COUNT], y = new double[COUNT], z = new double[COUNT];
    public final double[] xo = new double[COUNT], yo = new double[COUNT], zo = new double[COUNT];
    /** up (0-2) and forward (3-5), now and a tick ago. */
    public final float[] dir = new float[COUNT * 6], dirO = new float[COUNT * 6];
    public final float[] size = new float[COUNT], sizeO = new float[COUNT], legs = new float[COUNT], legsO = new float[COUNT], flash = new float[COUNT];
    public final int[] light = new int[COUNT];
    private final double[] vx = new double[COUNT], vy = new double[COUNT], vz = new double[COUNT];
    private final int[] turnAt = new int[COUNT], adrift = new int[COUNT];
    private final RaftShape.Form[] form = new RaftShape.Form[COUNT];
    private final double[] o = new double[10];
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    private boolean started;
    private RaftShape.Form shown = RaftShape.Form.RAFT;
    private double lastX, lastY, lastZ;
    private int age;

    public boolean ready() {
        return this.started;
    }

    /** A blow: everything near is knocked away from it and lets go for a moment. */
    public void shock(double hx, double hy, double hz, double radius, double strength) {
        if (!this.started) return;
        for (int i = 0; i < COUNT; i++) {
            double dx = this.x[i] - hx, dy = this.y[i] - hy, dz = this.z[i] - hz, d = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (d > radius) continue;
            double push = strength * (1.0 - d / radius) / (d + 0.3);
            this.vx[i] += dx * push;
            this.vy[i] += dy * push;
            this.vz[i] += dz * push;
            this.flash[i] = 6.0F;
        }
    }

    public void tick(Level level, RaftShape shape, RaftShape.Form want, double cx, double cy, double cz, float yaw, int alive, boolean dying) {
        this.age++;
        double sin = Mth.sin(yaw * Mth.DEG_TO_RAD), cos = Mth.cos(yaw * Mth.DEG_TO_RAD);
        double mx = cx - this.lastX, my = cy - this.lastY, mz = cz - this.lastZ;
        this.lastX = cx;
        this.lastY = cy;
        this.lastZ = cz;
        if (!this.started || mx * mx + my * my + mz * mz > 64.0) {
            this.started = true;
            this.shown = want;
            for (int i = 0; i < COUNT; i++) {
                this.form[i] = want;
                this.turnAt[i] = 0;
                this.adrift[i] = RaftShape.rank(i) >= alive ? ADRIFT : 0;
                shape.place(i, want, this.o);
                this.x[i] = this.xo[i] = cx + this.o[0] * cos - this.o[2] * sin;
                this.y[i] = this.yo[i] = cy + this.o[1];
                this.z[i] = this.zo[i] = cz + this.o[0] * sin + this.o[2] * cos;
                this.vx[i] = this.vy[i] = this.vz[i] = 0;
                this.size[i] = this.sizeO[i] = this.adrift[i] > 0 ? 0.0F : (float) this.o[9];
                this.legs[i] = this.legsO[i] = (float) (RaftShape.lot(i) * 8.0);
                this.aim(i, cos, sin, 1.0F, 0.0F);
                this.light[i] = -1;
            }
            System.arraycopy(this.dir, 0, this.dirO, 0, this.dir.length);
            mx = my = mz = 0;
        }
        if (want != this.shown) {
            this.shown = want;
            int spread = switch (want) {
                case RAFT -> 18;
                case STREAM -> 12;
                case NET -> 9;
                case BALL -> 10;
                case CLOUD -> 4;
            };
            for (int i = 0; i < COUNT; i++) this.turnAt[i] = this.age + (int) (RaftShape.lot(COUNT - 1 - i) * spread);
        }
        System.arraycopy(this.x, 0, this.xo, 0, COUNT);
        System.arraycopy(this.y, 0, this.yo, 0, COUNT);
        System.arraycopy(this.z, 0, this.zo, 0, COUNT);
        System.arraycopy(this.dir, 0, this.dirO, 0, this.dir.length);
        System.arraycopy(this.size, 0, this.sizeO, 0, COUNT);
        System.arraycopy(this.legs, 0, this.legsO, 0, COUNT);
        for (int i = 0; i < COUNT; i++) {
            if (this.flash[i] > 0.0F) this.flash[i]--;
            if ((i + this.age) % 6 == 0) this.light[i] = -1; // looked up again when drawn
            if (dying || RaftShape.rank(i) >= alive) {
                if (this.adrift[i] < ADRIFT) this.drift(level, i);
                continue;
            }
            if (this.adrift[i] > 0) {
                // a new one climbs on from below
                this.adrift[i] = 0;
                double a = RaftShape.lot(i) * Math.PI * 2;
                this.x[i] = this.xo[i] = cx + Math.sin(a) * 7;
                this.y[i] = this.yo[i] = cy - 6;
                this.z[i] = this.zo[i] = cz + Math.cos(a) * 7;
                this.vx[i] = this.vy[i] = this.vz[i] = 0;
            }
            if (this.age >= this.turnAt[i]) this.form[i] = want;
            RaftShape.Form f = this.form[i];
            shape.place(i, f, this.o);
            double tx = cx + this.o[0] * cos - this.o[2] * sin, ty = cy + this.o[1], tz = cz + this.o[0] * sin + this.o[2] * cos;
            // what does not fit crawls over the rock instead
            if ((i + this.age & 1) == 0 || f == RaftShape.Form.RAFT) {
                for (int k = 0; k < 4 && this.solid(level, tx, ty, tz); k++) ty = Math.floor(ty) + 1.12;
            }
            boolean hand = f == RaftShape.Form.RAFT && shape.reach > 0.05 && i >= RaftShape.DECK
                    && (i < RaftShape.DECK + RaftShape.CORE || shape.reaching((i - RaftShape.DECK - RaftShape.CORE) % RaftShape.ARMS));
            double carry = f == RaftShape.Form.STREAM ? 0.75 : 0.9;
            this.x[i] += mx * carry;
            this.y[i] += my * carry;
            this.z[i] += mz * carry;
            double dx = tx - this.x[i], dy = ty - this.y[i], dz = tz - this.z[i];
            double pull = hand ? 0.42 : f == RaftShape.Form.NET ? 0.2 : f == RaftShape.Form.CLOUD ? 0.07 : 0.13, keep = hand ? 0.5 : 0.66;
            double nx = this.vx[i] * keep + dx * pull, ny = this.vy[i] * keep + dy * pull, nz = this.vz[i] * keep + dz * pull;
            double v = Math.sqrt(nx * nx + ny * ny + nz * nz), max = hand ? 1.9 : f == RaftShape.Form.RAFT ? 0.5 : 0.85;
            if (v > max) {
                nx *= max / v;
                ny *= max / v;
                nz *= max / v;
                v = max;
            }
            this.vx[i] = nx;
            this.vy[i] = ny;
            this.vz[i] = nz;
            this.x[i] += nx;
            this.y[i] += ny;
            this.z[i] += nz;
            this.size[i] += ((float) this.o[9] - this.size[i]) * 0.12F;
            float busy = (float) Mth.clamp((v - 0.05) * 3.0, 0.0, 1.0);
            this.legs[i] += 0.10F + busy * 0.9F;
            this.aim(i, cos, sin, 0.28F, busy > 0.4F && !hand ? busy : 0.0F);
        }
    }

    private boolean solid(Level level, double x, double y, double z) {
        BlockState s = level.getBlockState(this.pos.set(x, y, z));
        return !s.isAir() && s.isCollisionShapeFullBlock(level, this.pos);
    }

    /** Let go: tumbles off, sinks and is gone. */
    private void drift(Level level, int i) {
        if (this.adrift[i]++ == 0) {
            double a = RaftShape.lot(i) * 40.0, s = 0.10 + 0.16 * RaftShape.lot(COUNT - 1 - i);
            this.vx[i] += Math.sin(a) * s;
            this.vy[i] += 0.05;
            this.vz[i] += Math.cos(a) * s;
        }
        this.vx[i] *= 0.93;
        this.vy[i] = this.vy[i] * 0.93 - 0.006;
        this.vz[i] *= 0.93;
        if (this.solid(level, this.x[i], this.y[i] + this.vy[i], this.z[i])) this.vy[i] = 0.0;
        this.x[i] += this.vx[i];
        this.y[i] += this.vy[i];
        this.z[i] += this.vz[i];
        this.legs[i] += 1.1F;
        float left = 1.0F - this.adrift[i] / (float) ADRIFT;
        if (left < 0.35F) this.size[i] *= 0.82F;
        if (this.adrift[i] >= ADRIFT) this.size[i] = 0.0F;
        // rolls over slowly
        int d = i * 6;
        float t = 0.05F;
        float ux = this.dir[d], uy = this.dir[d + 1], uz = this.dir[d + 2], fx = this.dir[d + 3], fy = this.dir[d + 4], fz = this.dir[d + 5];
        this.dir[d] = ux + fx * t;
        this.dir[d + 1] = uy + fy * t;
        this.dir[d + 2] = uz + fz * t;
        this.dir[d + 3] = fx - ux * t;
        this.dir[d + 4] = fy - uy * t;
        this.dir[d + 5] = fz - uz * t;
    }

    /** Turns crab i towards the pose in {@link #o}, or along its own way if it is in a hurry. */
    private void aim(int i, double cos, double sin, float t, float hurry) {
        double ux = this.o[3] * cos - this.o[5] * sin, uy = this.o[4], uz = this.o[3] * sin + this.o[5] * cos;
        double fx = this.o[6] * cos - this.o[8] * sin, fy = this.o[7], fz = this.o[6] * sin + this.o[8] * cos;
        double n = 1.0 / Math.sqrt(ux * ux + uy * uy + uz * uz + 1.0E-9);
        ux *= n;
        uy *= n;
        uz *= n;
        if (hurry > 0.0F) {
            fx = Mth.lerp(hurry, fx, this.vx[i] * 3.0);
            fy = Mth.lerp(hurry, fy, this.vy[i] * 3.0);
            fz = Mth.lerp(hurry, fz, this.vz[i] * 3.0);
        }
        n = 1.0 / Math.sqrt(fx * fx + fy * fy + fz * fz + 1.0E-9);
        int d = i * 6;
        this.dir[d] += ((float) ux - this.dir[d]) * t;
        this.dir[d + 1] += ((float) uy - this.dir[d + 1]) * t;
        this.dir[d + 2] += ((float) uz - this.dir[d + 2]) * t;
        this.dir[d + 3] += ((float) (fx * n) - this.dir[d + 3]) * t;
        this.dir[d + 4] += ((float) (fy * n) - this.dir[d + 4]) * t;
        this.dir[d + 5] += ((float) (fz * n) - this.dir[d + 5]) * t;
    }
}
