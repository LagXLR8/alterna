package com.huwng.alterna.client.crab;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * The geometry of one small crab, worked out once and then stamped out as often as needed: one box for the
 * body, two for the eyes, one for each claw, and six flat legs folded at the knee. Pixels, x left, y up,
 * z forward, standing on y = 0. Vanilla's model parts would be far too slow for a few hundred of them.
 */
public final class CrabMesh {
    public static final int LEG_FRAMES = 16, CLAW_FRAMES = 5;
    private static final float TEX_W = 128.0F, TEX_H = 64.0F;
    /** Each of the four colour variants has its own 64 x 32 piece of the texture. */
    private static final int TILE_W = 64, TILE_H = 32;

    /** Per quad: 4 x (position, uv), then the normal. */
    private static final int STRIDE = 23;

    public static final float[] BODY, EYES;
    private static final float[][] LEGS = new float[LEG_FRAMES][];
    private static final float[][][] CLAWS = new float[2][CLAW_FRAMES][];

    static {
        Builder b = new Builder();
        b.box(-5.5F, 1.5F, -4.0F, 5.5F, 6.5F, 4.0F, 0, 0, 0, 0, 0, 0, 0, 0, 11, 5, 8);
        BODY = b.take();
        b.box(-3.6F, 5.6F, 3.2F, -1.6F, 8.6F, 5.2F, 0, 0, 0, 0, 0, 0, 18, 13, 2, 3, 2);
        b.box(1.6F, 5.6F, 3.2F, 3.6F, 8.6F, 5.2F, 0, 0, 0, 0, 0, 0, 18, 13, 2, 3, 2);
        EYES = b.take();
        for (int big = 0; big < 2; big++) {
            for (int f = 0; f < CLAW_FRAMES; f++) {
                float snap = f / (float) (CLAW_FRAMES - 1);
                for (int s = -1; s <= 1; s += 2) {
                    boolean heavy = s > 0 == (big == 1);
                    float w = heavy ? 4 : 3, h = heavy ? 5 : 4, l = heavy ? 8 : 6, y = heavy ? 0.8F : 1.4F, x = s * 6.6F, out = snap * 2.2F;
                    // folded in front of the face, thrown forward to pinch
                    float yaw = Mth.lerp(snap, heavy ? 0.95F : 0.85F, 0.12F);
                    b.box(x - w / 2, y + snap * 1.4F, 2.4F + out, x + w / 2, y + h + snap * 1.4F, 2.4F + out + l, 0.06F - snap * 0.2F, -s * yaw, x, 3.0F, 3.4F, 0,
                            heavy ? 38 : 0, heavy ? 0 : 13, (int) w, (int) h, (int) l);
                }
                CLAWS[big][f] = b.take();
            }
        }
        for (int f = 0; f < LEG_FRAMES; f++) {
            for (int s = -1; s <= 1; s += 2) {
                for (int k = 0; k < 3; k++) {
                    double at = Math.PI * 2 * f / LEG_FRAMES + (k % 2 == 0 ? 0 : Math.PI) + (s > 0 ? 0 : Math.PI);
                    double lift = Math.max(0.0, Math.cos(at)) * 1.3, reach = Math.sin(at) * 1.1;
                    double a = (1 - k) * -0.5 - 0.12 + Math.sin(at) * 0.10;
                    double hx = s * 5.0, hy = 3.0, hz = new double[]{-3.0, -0.4, 2.2}[k];
                    double kx = hx + s * (4.6 + reach * 0.4) * Math.cos(a), ky = hy + 3.0 + lift * 0.8, kz = hz + 4.6 * Math.sin(a);
                    double fx = kx + s * (3.4 + reach) * Math.cos(a), fy = ky - 6.6 + lift * 0.4, fz = kz + 3.4 * Math.sin(a) - 0.4;
                    b.strip(hx, hy, hz, kx, ky, kz, 0.0, 0.75, 1.0, 26, 13, 6);
                    b.strip(kx, ky, kz, fx, fy, fz, -s * 0.8, -0.15, 1.0, 28, 13, 7);
                }
            }
            LEGS[f] = b.take();
        }
    }

    private CrabMesh() {
    }

    public static float[] legs(float phase) {
        return LEGS[Math.floorMod((int) (phase * 2.0F), LEG_FRAMES)];
    }

    /** @param heavyLeft which claw is the big one; @param snap 0 folded, 1 thrown forward */
    public static float[] claws(boolean heavyLeft, float snap) {
        return CLAWS[heavyLeft ? 1 : 0][Mth.clamp(Math.round(snap * (CLAW_FRAMES - 1)), 0, CLAW_FRAMES - 1)];
    }

    /** A crab's place in the world, ready to stamp pieces of it. */
    public static final class Stamp {
        private float xx, xy, xz, yx, yy, yz, zx, zy, zz, ox, oy, oz;
        private float nxx, nxy, nxz, nyx, nyy, nyz, nzx, nzy, nzz;

        /** @param u up, @param f forward (made square to up) */
        public void set(PoseStack.Pose pose, double px, double py, double pz, float ux, float uy, float uz, float fx, float fy, float fz, float scale) {
            float n = Mth.invSqrt(ux * ux + uy * uy + uz * uz + 1.0E-8F);
            ux *= n;
            uy *= n;
            uz *= n;
            float d = fx * ux + fy * uy + fz * uz;
            fx -= ux * d;
            fy -= uy * d;
            fz -= uz * d;
            float l = fx * fx + fy * fy + fz * fz;
            if (l < 1.0E-5F) {
                fx = uy;
                fy = uz;
                fz = ux;
                d = fx * ux + fy * uy + fz * uz;
                fx -= ux * d;
                fy -= uy * d;
                fz -= uz * d;
                l = fx * fx + fy * fy + fz * fz + 1.0E-8F;
            }
            n = Mth.invSqrt(l);
            fx *= n;
            fy *= n;
            fz *= n;
            float rx = uy * fz - uz * fy, ry = uz * fx - ux * fz, rz = ux * fy - uy * fx;
            Matrix4f m = pose.pose();
            Matrix3f k = pose.normal();
            float s = scale / 16.0F;
            this.xx = (m.m00() * rx + m.m10() * ry + m.m20() * rz) * s;
            this.xy = (m.m01() * rx + m.m11() * ry + m.m21() * rz) * s;
            this.xz = (m.m02() * rx + m.m12() * ry + m.m22() * rz) * s;
            this.yx = (m.m00() * ux + m.m10() * uy + m.m20() * uz) * s;
            this.yy = (m.m01() * ux + m.m11() * uy + m.m21() * uz) * s;
            this.yz = (m.m02() * ux + m.m12() * uy + m.m22() * uz) * s;
            this.zx = (m.m00() * fx + m.m10() * fy + m.m20() * fz) * s;
            this.zy = (m.m01() * fx + m.m11() * fy + m.m21() * fz) * s;
            this.zz = (m.m02() * fx + m.m12() * fy + m.m22() * fz) * s;
            float x = (float) px, y = (float) py, z = (float) pz;
            this.ox = m.m00() * x + m.m10() * y + m.m20() * z + m.m30();
            this.oy = m.m01() * x + m.m11() * y + m.m21() * z + m.m31();
            this.oz = m.m02() * x + m.m12() * y + m.m22() * z + m.m32();
            this.nxx = k.m00() * rx + k.m10() * ry + k.m20() * rz;
            this.nxy = k.m01() * rx + k.m11() * ry + k.m21() * rz;
            this.nxz = k.m02() * rx + k.m12() * ry + k.m22() * rz;
            this.nyx = k.m00() * ux + k.m10() * uy + k.m20() * uz;
            this.nyy = k.m01() * ux + k.m11() * uy + k.m21() * uz;
            this.nyz = k.m02() * ux + k.m12() * uy + k.m22() * uz;
            this.nzx = k.m00() * fx + k.m10() * fy + k.m20() * fz;
            this.nzy = k.m01() * fx + k.m11() * fy + k.m21() * fz;
            this.nzz = k.m02() * fx + k.m12() * fy + k.m22() * fz;
        }

        public void put(VertexConsumer out, float[] mesh, int variant, int color, int light, int overlay) {
            float du = (variant & 1) * TILE_W, dv = (variant >> 1) * TILE_H;
            for (int q = 0; q < mesh.length; q += STRIDE) {
                float a = mesh[q + 20], b = mesh[q + 21], c = mesh[q + 22];
                float nx = this.nxx * a + this.nyx * b + this.nzx * c, ny = this.nxy * a + this.nyy * b + this.nzy * c, nz = this.nxz * a + this.nyz * b + this.nzz * c;
                for (int v = q; v < q + 20; v += 5) {
                    float x = mesh[v], y = mesh[v + 1], z = mesh[v + 2];
                    out.addVertex(this.ox + this.xx * x + this.yx * y + this.zx * z, this.oy + this.xy * x + this.yy * y + this.zy * z, this.oz + this.xz * x + this.yz * y + this.zz * z,
                            color, (mesh[v + 3] + du) / TEX_W, (mesh[v + 4] + dv) / TEX_H, overlay, light, nx, ny, nz);
                }
            }
        }
    }

    private static final class Builder {
        private final List<float[]> quads = new ArrayList<>();
        private float cp, sp, cy, sy, px, py, pz;

        float[] take() {
            float[] all = new float[this.quads.size() * STRIDE];
            for (int i = 0; i < this.quads.size(); i++) System.arraycopy(this.quads.get(i), 0, all, i * STRIDE, STRIDE);
            this.quads.clear();
            return all;
        }

        private void vertex(float[] q, int i, float x, float y, float z, float u, float v) {
            x -= this.px;
            y -= this.py;
            z -= this.pz;
            float y1 = y * this.cp - z * this.sp, z1 = y * this.sp + z * this.cp;
            q[i * 5] = this.px + x * this.cy + z1 * this.sy;
            q[i * 5 + 1] = this.py + y1;
            q[i * 5 + 2] = this.pz - x * this.sy + z1 * this.cy;
            q[i * 5 + 3] = u;
            q[i * 5 + 4] = v;
        }

        /** Four corners, counter-clockwise seen from outside. */
        private void add(float... c) {
            float[] q = new float[STRIDE];
            for (int i = 0; i < 4; i++) this.vertex(q, i, c[i * 5], c[i * 5 + 1], c[i * 5 + 2], c[i * 5 + 3], c[i * 5 + 4]);
            float ax = q[5] - q[0], ay = q[6] - q[1], az = q[7] - q[2], bx = q[15] - q[0], by = q[16] - q[1], bz = q[17] - q[2];
            float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx, n = Mth.invSqrt(nx * nx + ny * ny + nz * nz);
            q[20] = nx * n;
            q[21] = ny * n;
            q[22] = nz * n;
            this.quads.add(q);
        }

        /** Usual mob layout at (u, v), turned about the pivot by pitch and then yaw. */
        void box(float x0, float y0, float z0, float x1, float y1, float z1, float pitch, float yaw, float px, float py, float pz, int unused, int u, int v, int w, int h, int d) {
            this.cp = Mth.cos(pitch);
            this.sp = Mth.sin(pitch);
            this.cy = Mth.cos(yaw);
            this.sy = Mth.sin(yaw);
            this.px = px;
            this.py = py;
            this.pz = pz;
            int s = v + d, e = v + d + h, f = u + d, l = u + d + w, k = u + 2 * d + w, r = u + 2 * d + 2 * w;
            this.add(x0, y0, z1, f, e, x1, y0, z1, l, e, x1, y1, z1, l, s, x0, y1, z1, f, s);       // front
            this.add(x1, y0, z0, k, e, x0, y0, z0, r, e, x0, y1, z0, r, s, x1, y1, z0, k, s);       // back
            this.add(x1, y0, z1, l, e, x1, y0, z0, k, e, x1, y1, z0, k, s, x1, y1, z1, l, s);       // left
            this.add(x0, y0, z0, u, e, x0, y0, z1, f, e, x0, y1, z1, f, s, x0, y1, z0, u, s);       // right
            this.add(x0, y1, z1, f, s, x1, y1, z1, l, s, x1, y1, z0, l, v, x0, y1, z0, f, v);       // top
            this.add(x0, y0, z0, l, v, x1, y0, z0, l + w, v, x1, y0, z1, l + w, s, x0, y0, z1, l, s); // bottom
        }

        /** A flat ribbon two pixels wide from one joint to the next. */
        void strip(double ax, double ay, double az, double bx, double by, double bz, double sx, double sy, double sz, int u, int v, int rows) {
            double dx = bx - ax, dy = by - ay, dz = bz - az, k = (sx * dx + sy * dy + sz * dz) / (dx * dx + dy * dy + dz * dz);
            sx -= dx * k;
            sy -= dy * k;
            sz -= dz * k;
            double n = 1.0 / Math.sqrt(sx * sx + sy * sy + sz * sz);
            sx *= n;
            sy *= n;
            sz *= n;
            this.cp = this.cy = 1.0F;
            this.sp = this.sy = this.px = this.py = this.pz = 0.0F;
            float[] c = {(float) (bx + sx), (float) (by + sy), (float) (bz + sz), u, v + rows, (float) (bx - sx), (float) (by - sy), (float) (bz - sz), u + 2, v + rows,
                    (float) (ax - sx), (float) (ay - sy), (float) (az - sz), u + 2, v, (float) (ax + sx), (float) (ay + sy), (float) (az + sz), u, v};
            // the lit side faces up and out
            float[] q = new float[]{c[0] - c[15], c[1] - c[16], c[2] - c[17], c[5] - c[0], c[6] - c[1], c[7] - c[2]};
            float ny = q[2] * q[3] - q[0] * q[5];
            if (ny > 0.0F) this.add(c);
            else this.add(c[15], c[16], c[17], c[18], c[19], c[10], c[11], c[12], c[13], c[14], c[5], c[6], c[7], c[8], c[9], c[0], c[1], c[2], c[3], c[4]);
        }
    }
}
