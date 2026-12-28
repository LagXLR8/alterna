package com.huwng.alterna.client.worm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Builds the Glimmergut's geometry by hand: the body is one continuous square tube bent along the spine
 * (separate cubes would show their inner faces through the see-through skin), the head is boxes. Every
 * pixel is 1/16 of a block, as on any other mob.
 */
public final class GlimmergutMesh {
    private static final float TEX = 64.0F;
    private static final float PX = 1.0F / 16.0F;
    private static final int FULL_BRIGHT = 15728880;

    private final PoseStack.Pose pose;
    private final VertexConsumer out;
    private final GlimmergutPose p;
    private int color = -1;
    private int light;
    private int overlay = OverlayTexture.NO_OVERLAY;

    // local frame for boxes, in pixels
    private Vec3 o, x, y, z;
    /** Boxes narrow to this share of their width at the front. */
    private float taper = 1.0F;

    private GlimmergutMesh(PoseStack.Pose pose, VertexConsumer out, GlimmergutPose p) {
        this.pose = pose;
        this.out = out;
        this.p = p;
    }

    /** The glow layer blends by alpha. */
    private static int lit(float w) {
        return argb(w, 1.0F, 1.0F, 1.0F);
    }

    private static int argb(float a, float r, float g, float b) {
        return (int) (Mth.clamp(a, 0.0F, 1.0F) * 255.0F) << 24 | (int) (Mth.clamp(r, 0.0F, 1.0F) * 255.0F) << 16
                | (int) (Mth.clamp(g, 0.0F, 1.0F) * 255.0F) << 8 | (int) (Mth.clamp(b, 0.0F, 1.0F) * 255.0F);
    }

    // ------------------------------------------------------------------ passes
    /** What is inside and solid: gut, throat, teeth, feelers. */
    public static void solid(PoseStack.Pose pose, VertexConsumer out, GlimmergutPose p) {
        GlimmergutMesh m = new GlimmergutMesh(pose, out, p);
        m.overlay = OverlayTexture.pack(0.0F, p.hurt > 0.0F);
        m.light = FULL_BRIGHT;
        m.gut(false);
        m.light = p.headLight;
        m.throat(1.0F);
        m.lips(true);
        m.feelers(false);
    }

    /** The see-through skin. */
    public static void skin(PoseStack.Pose pose, VertexConsumer out, GlimmergutPose p) {
        GlimmergutMesh m = new GlimmergutMesh(pose, out, p);
        m.overlay = OverlayTexture.pack(0.0F, p.hurt > 0.0F);
        m.color = argb(p.alpha, 1.0F, 1.0F, 1.0F);
        m.hull();
    }

    /** The scanner's light, over the whole outside. */
    public static void scan(PoseStack.Pose pose, VertexConsumer out, GlimmergutPose p, int color) {
        GlimmergutMesh m = new GlimmergutMesh(pose, out, p);
        m.color = color;
        m.hull();
    }

    private void hull() {
        GlimmergutPose p = this.p;
        for (int i = 0; i + 1 < p.rings; i++) {
            float v0 = p.v[i] % 2.0F * 8.0F, v1 = v0 + (p.v[i + 1] - p.v[i]) * 8.0F;
            this.band(i, p.radius[i], p.radius[i + 1], p.light[i], p.light[i + 1], v0, v1);
        }
        this.light = p.headLight;
        this.headFrame();
        this.box(-5.5F, -5.5F, -2.0F, 5.5F, 5.5F, 4.0F, 0, 16, false);
        this.box(-6.5F, -6.5F, 2.0F, 6.5F, 6.5F, 9.0F, 0, 33, true);
        this.lips(false);
    }

    /** Light on top: gut, throat, tips of the feelers. */
    public static void glow(PoseStack.Pose pose, VertexConsumer out, GlimmergutPose p) {
        GlimmergutMesh m = new GlimmergutMesh(pose, out, p);
        m.light = FULL_BRIGHT;
        m.gut(true);
        float g = p.glow * p.alpha;
        m.color = lit(g);
        m.throat(g);
        m.feelers(true);
    }

    // ------------------------------------------------------------------ body
    private void gut(boolean glow) {
        for (int i = 0; i + 1 < this.p.rings; i++) {
            float a = this.p.gutLight[i] * this.p.alpha, b = this.p.gutLight[i + 1] * this.p.alpha;
            float w = (a + b) * 0.5F;
            this.color = glow ? lit(w) : argb(1.0F, 0.35F + 0.65F * w, 0.35F + 0.65F * w, 0.35F + 0.65F * w);
            float v0 = this.p.v[i] % 2.0F * 8.0F, v1 = v0 + (this.p.v[i + 1] - this.p.v[i]) * 8.0F;
            // it winds about a little inside the body
            Vec3 c0 = this.gutCentre(i), c1 = this.gutCentre(i + 1);
            this.tube(c0, this.p.right[i], this.p.up[i], this.p.gut[i], this.light, c1, this.p.right[i + 1], this.p.up[i + 1], this.p.gut[i + 1], this.light,
                    32, 32, 32, 4, v0, v1);
        }
    }

    private Vec3 gutCentre(int i) {
        float a = this.p.v[i] * 1.9F + this.p.seed;
        double r = 0.055 * this.p.scale * Math.min(1.0F, this.p.v[i]);
        return this.p.at[i].add(this.p.right[i].scale(Mth.sin(a) * r)).add(this.p.up[i].scale(Mth.cos(a * 0.8F) * r));
    }

    private void band(int i, float r0, float r1, int l0, int l1, float v0, float v1) {
        this.tube(this.p.at[i], this.p.right[i], this.p.up[i], r0, l0, this.p.at[i + 1], this.p.right[i + 1], this.p.up[i + 1], r1, l1, 0, 10, 20, 10, v0, v1);
    }

    /** Four walls between two square cross-sections. uTop / uSide / uBelly are texture columns, w their width. */
    private void tube(Vec3 c0, Vec3 x0, Vec3 y0, float r0, int l0, Vec3 c1, Vec3 x1, Vec3 y1, float r1, int l1,
            int uTop, int uSide, int uBelly, int w, float v0, float v1) {
        for (int side = 0; side < 4; side++) {
            int sx0 = side == 0 || side == 3 ? -1 : 1, sy0 = side < 2 ? -1 : 1;
            int sx1 = side < 2 ? 1 : -1, sy1 = side == 1 || side == 2 ? 1 : -1;
            Vec3 a = corner(c0, x0, y0, r0, sx0, sy0), b = corner(c0, x0, y0, r0, sx1, sy1);
            Vec3 c = corner(c1, x1, y1, r1, sx1, sy1), d = corner(c1, x1, y1, r1, sx0, sy0);
            Vec3 n = side == 0 ? y0.scale(-1) : side == 1 ? x0 : side == 2 ? y0 : x0.scale(-1);
            n = n.normalize();
            int u = side == 0 ? uBelly : side == 2 ? uTop : uSide;
            this.quad(a, b, c, d, u, v0, u + w, v0, u + w, v1, u, v1, l0, l0, l1, l1, n);
        }
    }

    private static Vec3 corner(Vec3 c, Vec3 x, Vec3 y, float r, int sx, int sy) {
        return c.add(x.scale(sx * r)).add(y.scale(sy * r));
    }

    // ------------------------------------------------------------------ head
    private void headFrame() {
        double s = PX * this.p.scale;
        this.o = this.p.neck;
        this.x = this.p.headRight.scale(s);
        this.y = this.p.headUp.scale(s);
        this.z = this.p.look.scale(s);
    }

    /** Funnel lined with rings of teeth, down to a glowing gullet. */
    private void throat(float glow) {
        this.headFrame();
        for (int side = 0; side < 4; side++) {
            float c = side == 0 ? 1 : side == 2 ? -1 : 0, s = side == 1 ? 1 : side == 3 ? -1 : 0;
            Vec3 a = this.around(-6.5F, 6.5F, 9.0F, c, s), b = this.around(6.5F, 6.5F, 9.0F, c, s);
            Vec3 d = this.around(2.5F, 2.5F, 1.5F, c, s), e = this.around(-2.5F, 2.5F, 1.5F, c, s);
            Vec3 n = this.around(0, -1, 0.5F, c, s).subtract(this.o).normalize();
            this.quad(a, b, d, e, 40, 33, 53, 33, 49, 41, 44, 41, this.light, this.light, this.light, this.light, n);
        }
        int l = this.light;
        this.light = FULL_BRIGHT;
        this.quad(this.pt(-2.5F, -2.5F, 1.5F), this.pt(2.5F, -2.5F, 1.5F), this.pt(2.5F, 2.5F, 1.5F), this.pt(-2.5F, 2.5F, 1.5F),
                40, 43, 45, 43, 45, 48, 40, 48, FULL_BRIGHT, FULL_BRIGHT, FULL_BRIGHT, FULL_BRIGHT, this.p.look);
        this.light = l;
    }

    /** Point given in the frame of one of the four sides of the head (c, s = cos / sin of its turn). */
    private Vec3 around(float px, float py, float pz, float c, float s) {
        return this.pt(px * c + py * s, py * c - px * s, pz);
    }

    /** Eight lips round the mouth: shut they fold in to a blunt snout, open they flare. Teeth are solid, lips are skin. */
    private void lips(boolean teeth) {
        this.headFrame();
        Vec3 o = this.o, x = this.x, y = this.y, z = this.z;
        for (int i = 0; i < 8; i++) {
            int side = i / 2;
            float c = side == 0 ? 1 : side == 2 ? -1 : 0, s = side == 1 ? 1 : side == 3 ? -1 : 0;
            Vec3 sx = x.scale(c).add(y.scale(-s)), sy = x.scale(s).add(y.scale(c));
            float ripple = 0.06F * Mth.sin(this.p.time * 0.21F + i * 1.9F);
            float open = Mth.clamp(this.p.mouth + ripple, 0.0F, 1.0F);
            float a = Mth.lerp(open, 1.0F, -0.62F);
            float tip = Mth.lerp(open, 0.14F, 0.8F);
            float ca = Mth.cos(a), sa = Mth.sin(a);
            this.o = o.add(sy.scale(5.6)).add(z.scale(8.4));
            this.x = sx;
            this.y = sy.scale(ca).add(z.scale(sa));
            this.z = z.scale(ca).add(sy.scale(-sa));
            float x0 = i % 2 == 0 ? -6.2F : 0.2F;
            if (teeth) {
                if (open < 0.12F) continue;   // tucked away
                this.tooth((x0 + 3.0F) * Mth.lerp(0.75F, 1.0F, tip), 0.8F, 2.6F, 4.5F);
                this.tooth((x0 + 1.1F) * Mth.lerp(0.32F, 1.0F, tip), 0.5F, 1.9F, 1.9F);
                this.tooth((x0 + 4.9F) * Mth.lerp(0.32F, 1.0F, tip), 0.5F, 1.9F, 1.9F);
            } else {
                this.taper = tip;
                this.box(x0, -1.0F, 0.0F, x0 + 6.0F, 1.0F, 6.0F, 38, 0, false);
                this.taper = 1.0F;
            }
        }
    }

    private void tooth(float at, float half, float length, float pz) {
        this.box(at - half, -length, pz - half, at + half, -0.8F, pz + half, 40, 50, false);
    }

    /** Six thin threads round the neck; their glowing tips hang out of the hole and give the worm away. */
    private void feelers(boolean glow) {
        this.headFrame();
        Vec3 o = this.o, x = this.x, y = this.y, z = this.z;
        for (int i = 0; i < 6; i++) {
            double turn = (i + 0.5) * Math.PI / 3.0;
            Vec3 r = x.scale(Math.cos(turn)).add(y.scale(Math.sin(turn)));
            Vec3 t = x.scale(-Math.sin(turn)).add(y.scale(Math.cos(turn)));
            Vec3 at = o.add(r.scale(5.8)).add(z.scale(1.0)), across0 = t, out0 = r;
            // 0 = straight ahead, pi = straight back
            double bend = Mth.lerp(this.p.splay, 0.10F, 1.9F);
            for (int k = 0; k < 6; k++) {
                double wave = Math.sin(this.p.time * 0.12 + i * 1.7 - k * 0.7) * (0.05 + 0.05 * k);
                double a = bend * (0.75 + 0.09 * k) + wave;
                Vec3 dir = z.scale(Math.cos(a)).add(r.scale(Math.sin(a))).add(t.scale(Math.sin(this.p.time * 0.09 + i * 2.3 - k * 0.5) * 0.10 * k));
                Vec3 end = at.add(dir.scale(4.6));
                // a thin square thread; each joint shares its corners with the next one
                Vec3 across1 = t, out1 = dir.normalize().cross(t.normalize()).scale(t.length());
                if (k == 0) {
                    across0 = across1;
                    out0 = out1;
                }
                double w0 = 0.72 - k * 0.075, w1 = w0 - 0.075;
                boolean lit = k >= 3;
                if (glow && lit) {
                    float g = this.p.alpha * 0.35F * (k - 2) * (0.55F + 0.45F * Math.max(this.p.glow, Mth.sin(this.p.time * 0.07F + i)));
                    this.color = lit(g);
                }
                if (!glow || lit) {
                    int l = lit ? FULL_BRIGHT : this.light;
                    float v0 = 16 + k * 4;
                    this.tube(at, across0.scale(w0), out0.scale(w0), 1.0F, l, end, across1.scale(w1), out1.scale(w1), 1.0F, l, 60, 61, 60, 1, v0, v0 + 4);
                }
                across0 = across1;
                out0 = out1;
                at = end;
            }
        }
    }

    // ------------------------------------------------------------------ primitives
    private Vec3 pt(float px, float py, float pz) {
        return this.o.add(this.x.scale(px)).add(this.y.scale(py)).add(this.z.scale(pz));
    }

    /** A box with the usual mob texture layout at (u, v). */
    private void box(float x0, float y0, float z0, float x1, float y1, float z1, int u, int v, boolean openFront) {
        int w = Math.round(x1 - x0), h = Math.round(y1 - y0), d = Math.round(z1 - z0);
        Vec3 a = this.pt(x0, y0, z0), b = this.pt(x1, y0, z0), c = this.pt(x1, y1, z0), e = this.pt(x0, y1, z0);
        float k = this.taper;
        Vec3 f = this.pt(x0 * k, y0, z1), g = this.pt(x1 * k, y0, z1), i = this.pt(x1 * k, y1, z1), j = this.pt(x0 * k, y1, z1);
        Vec3 nx = this.x.normalize(), ny = this.y.normalize(), nz = this.z.normalize();
        int l = this.light;
        this.quad(j, i, c, e, u + d, v + d, u + d + w, v + d, u + d + w, v, u + d, v, l, l, l, l, ny);
        this.quad(f, g, b, a, u + d + w, v + d, u + d + 2 * w, v + d, u + d + 2 * w, v, u + d + w, v, l, l, l, l, ny.scale(-1));
        this.quad(a, e, j, f, u, v + d + h, u, v + d, u + d, v + d, u + d, v + d + h, l, l, l, l, nx.scale(-1));
        this.quad(b, c, i, g, u + 2 * d + w, v + d + h, u + 2 * d + w, v + d, u + d + w, v + d, u + d + w, v + d + h, l, l, l, l, nx);
        if (!openFront) this.quad(f, g, i, j, u + d, v + d + h, u + d + w, v + d + h, u + d + w, v + d, u + d, v + d, l, l, l, l, nz);
        this.quad(a, b, c, e, u + 2 * d + w, v + d + h, u + 2 * d + 2 * w, v + d + h, u + 2 * d + 2 * w, v + d, u + 2 * d + w, v + d, l, l, l, l, nz.scale(-1));
    }

    /** One quad, wound so that it faces along {@code n}. */
    private void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, float ua, float va, float ub, float vb, float uc, float vc, float ud, float vd,
            int la, int lb, int lc, int ld, Vec3 n) {
        boolean flip = c.subtract(a).cross(d.subtract(b)).dot(n) < 0.0;
        if (flip) {
            this.vertex(d, ud, vd, ld, n);
            this.vertex(c, uc, vc, lc, n);
            this.vertex(b, ub, vb, lb, n);
            this.vertex(a, ua, va, la, n);
        } else {
            this.vertex(a, ua, va, la, n);
            this.vertex(b, ub, vb, lb, n);
            this.vertex(c, uc, vc, lc, n);
            this.vertex(d, ud, vd, ld, n);
        }
    }

    private void vertex(Vec3 at, float u, float v, int light, Vec3 n) {
        this.out.addVertex(this.pose, (float) at.x, (float) at.y, (float) at.z).setColor(this.color).setUv(u / TEX, v / TEX)
                .setOverlay(this.overlay).setLight(light).setNormal(this.pose, (float) n.x, (float) n.y, (float) n.z);
    }
}
