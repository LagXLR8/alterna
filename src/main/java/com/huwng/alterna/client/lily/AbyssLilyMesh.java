package com.huwng.alterna.client.lily;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Builds the Abyss Lily by hand out of flat strips and sheets strung along curves: the stalk, the coils on it, the
 * arms of the crown with their feathers, and the roots around the heart. Only the heart is a solid box. One pixel is 1/16 of a block.
 */
public final class AbyssLilyMesh {
    static final int RINGS = 15;
    private static final int ARMS = 9, ARM_JOINTS = 8;
    /** Takes the warm cast of block light off the body. */
    private static final int PALE = 0xFFC4E6FF;
    private static final float PX = 1.0F / 16.0F, TEX = 64.0F;
    private static final double BACK = 0.003;

    private final PoseStack.Pose pose;
    private final VertexConsumer out;
    private final AbyssLilyRenderState s;
    private final boolean glow;
    private final int overlay;
    private int light, color = -1;

    private AbyssLilyMesh(PoseStack.Pose pose, VertexConsumer out, AbyssLilyRenderState s, boolean glow) {
        this.pose = pose;
        this.out = out;
        this.s = s;
        this.glow = glow;
        this.overlay = OverlayTexture.pack(0.0F, s.hurt > 0.0F);
    }

    /** The whole animal. With {@code glow} only what shines, for the pass on top. */
    static void draw(PoseStack.Pose pose, VertexConsumer out, AbyssLilyRenderState s, boolean glow, int color) {
        AbyssLilyMesh m = new AbyssLilyMesh(pose, out, s, glow);
        m.color = !glow && color == -1 ? PALE : color;
        m.all();
    }

    private void lit(float amount) {
        this.light = this.glow ? 15728880 : LightCoordsUtil.lightCoordsWithEmission(this.s.ambient, Mth.clamp((int) (amount * (1.0F - this.s.dying)), 0, 15));
        if (this.glow) { // this layer blends by alpha
            int c = Mth.clamp((int) (255 * amount / 15.0F * (1.0F - this.s.dying)), 0, 255);
            this.color = c << 24 | 0xFFFFFF;
        }
    }

    private static Vec3 around(double turn, double flat, double up) {
        return new Vec3(Math.cos(turn) * flat, up, Math.sin(turn) * flat);
    }

    private void all() {
        AbyssLilyRenderState s = this.s;
        float k = s.scale;
        Vec3[] p = s.stalk;
        // the stalk: two strips through each other
        for (int i = 0; i < RINGS; i++) {
            float t = i / (float) RINGS, w0 = (8.0F - 2.6F * t) * k * PX, w1 = (8.0F - 2.6F * (t + 1.0F / RINGS)) * k * PX;
            this.lit(12.0F + 3.0F * t);
            Vec3 x = new Vec3(0.7071, 0.0, 0.7071), z = new Vec3(0.7071, 0.0, -0.7071);
            this.strip(p[i], p[i + 1], x, w0, w1, 0, i % 2 * 8, 8, 8);
            this.strip(p[i], p[i + 1], z, w0, w1, 8, i % 2 * 8, 8, 8);
        }
        this.coils();
        this.roots();
        this.crown();
    }

    /** Tendrils rolled up at their ends, each one flat picture, in rings of three along the stalk. */
    private void coils() {
        AbyssLilyRenderState s = this.s;
        for (int ring = 3; ring < RINGS - 1; ring += 2) {
            float t = ring / (float) RINGS;
            Vec3 root = s.stalk[ring];
            for (int k = 0; k < 3; k++) {
                double turn = k * 2.094 + ring * 1.1 + s.seed + 0.10 * Math.sin(s.time * 0.03 + ring), size = (17.0 - 5.0 * t) * PX * s.scale * (1.0 - 0.18 * s.stir);
                double up = 0.10 + 0.16 * Math.sin(s.time * 0.05 + ring + k * 2) + 0.5 * s.stir + 0.15 * (1.0F - s.open);
                this.lit(14.0F);
                Vec3 out = around(turn, Math.cos(up), Math.sin(up)).scale(size), rise = around(turn, -Math.sin(up), Math.cos(up)).scale(size);
                Vec3 low = root.subtract(rise.scale(0.28));
                this.sheet(low, low.add(rise), out, 16, 0, 16, 16);
            }
        }
    }

    /** Roots arching from the stalk to the ground, and the red heart hanging in between. */
    private void roots() {
        AbyssLilyRenderState s = this.s;
        float k = s.scale;
        Vec3 top = s.stalk[1].lerp(s.stalk[2], 0.4);
        if (!this.glow) {
            for (int r = 0; r < 7; r++) {
                double turn = r * 0.898 + s.seed * 0.7, far = (0.85 + 0.35 * Math.abs(Math.sin(r * 2.3 + s.seed))) * k;
                this.lit(7.0F);
                Vec3 at = top;
                for (int i = 1; i <= 5; i++) {
                    double u = i / 5.0;
                    Vec3 next = around(turn + 0.35 * Math.sin(u * 3.0 + r), far * Math.sin(u * Math.PI * 0.5), top.y * (1.0 - Math.pow(u, 1.9)) + 0.02);
                    // on edge while it comes down, lying flat where it reaches the ground
                    Vec3 wide = around(turn + 1.571, 1.0, 0.0);
                    this.strip(at, next, wide, (5.4F - 2.4F * (float) u) * k * PX, (5.0F - 2.4F * (float) u) * k * PX, 32, 0, 6, 8);
                    this.strip(at, next, around(turn, 0.75, 0.66), (4.4F - 2.4F * (float) u) * k * PX, (4.0F - 2.4F * (float) u) * k * PX, 32, 0, 6, 8);
                    at = next;
                }
                // a runner along the ground
                Vec3 end = at.add(around(turn + 0.5, 0.55 * k, 0.0));
                this.strip(at.add(0.0, 0.01 + 0.004 * r, 0.0), end.add(0.0, 0.01 + 0.004 * r, 0.0), around(turn + 2.071, 1.0, 0.0), 2.6F * k * PX, 1.4F * k * PX, 32, 0, 6, 8);
            }
        }
        double beat = Math.pow(Math.max(0.0, Math.sin(s.time * (0.09 + 0.14 * s.stir))), 6.0);
        this.lit(this.glow ? (float) (10.0 + 5.0 * beat) : 15.0F);
        int tint = this.color;
        if (tint == PALE) this.color = -1;
        double half = (0.24 + 0.035 * beat) * k, middle = 0.52 * k;
        this.bar(new Vec3(0.0, middle - half, 0.0), new Vec3(0.0, middle + half, 0.0), (float) half * 2.0F, (float) half * 2.0F, 0, 16, 8, 8);
        this.color = tint;
    }

    private void crown() {
        AbyssLilyRenderState s = this.s;
        float k = s.scale, open = s.open;
        Vec3 base = s.stalk[RINGS], axis = base.subtract(s.stalk[RINGS - 2]).normalize();
        this.lit(13.0F);
        // the arms lean with the top of the stalk
        Vec3 side = Math.abs(axis.y) > 0.99 ? new Vec3(1, 0, 0) : axis.cross(new Vec3(0, 1, 0)).normalize(), other = side.cross(axis);
        for (int i = 0; i < 3; i++) { // the cup they grow from
            double turn = i * 1.047;
            this.strip(base.subtract(axis.scale(0.16 * k)), base.add(axis.scale(0.52 * k)), side.scale(Math.cos(turn)).add(other.scale(Math.sin(turn))), 12.0F * k * PX, 12.0F * k * PX, 16, 16, 12, 11);
        }
        for (int arm = 0; arm < ARMS; arm++) {
            double turn = arm * Math.PI * 2.0 / ARMS + s.seed;
            Vec3 outward = side.scale(Math.cos(turn)).add(other.scale(Math.sin(turn)));
            double breath = 0.10 * Math.sin(s.time * 0.028 + arm * 0.9);
            // angle above the horizon, along the arm: open ones rise, spread and hang over; shut ones close to a bud
            double angle = Mth.lerp(open, 0.75, 0.95 + breath), bend = Mth.lerp(open, -0.02, -0.235 - 0.03 * Math.sin(s.time * 0.022 + arm)), step = 0.40 * k;
            Vec3 at = base.add(axis.scale(0.2 * k)).add(outward.scale(0.14 * k));
            for (int i = 0; i < ARM_JOINTS; i++) {
                double inward = open < 0.6F ? (0.6 - open) * (i < 3 ? 0.35 : 0.62) : 0.0;
                angle += bend + inward;
                Vec3 along = outward.scale(Math.cos(angle)).add(axis.scale(Math.sin(angle))), next = at.add(along.scale(step));
                float u = i / (float) ARM_JOINTS, w = (2.0F - 1.1F * u) * k * PX;
                this.lit(14.0F + 1.0F * u);
                this.strip(at, next, along.cross(outward.cross(axis)).normalize(), w * 1.5F, w * 1.35F, 38, 0, 3, 6);
                // feathers on both sides of the arm, hanging a little
                Vec3 across = along.cross(outward.cross(axis)).normalize(), wide = outward.cross(axis).normalize();
                float reach = (float) ((4.6 * Math.sin(Math.PI * Math.min(1.0, u * 0.9 + 0.16)) + 0.8) * k * PX * (0.45 + 0.55 * open));
                for (int q = -1; q <= 1; q += 2) {
                    Vec3 tip = wide.scale(q * reach).subtract(across.scale(reach * 0.35 * q * q));
                    Vec3 off = across.scale(i % 2 * 2.0 * BACK);
                    this.sheet(at.add(off), next.add(off), tip, 44, i % 2 * 6, 10, 6);
                }
                at = next;
            }
            this.lit(15.0F);
            Vec3 along = outward.scale(Math.cos(angle)).add(axis.scale(Math.sin(angle)));
            Vec3 wide = outward.cross(axis).normalize();
            this.strip(at.subtract(along.scale(0.06 * k)), at.add(along.scale(0.30 * k)), wide, 5.0F * k * PX, 5.0F * k * PX, 56, 0, 6, 6);
            this.strip(at.subtract(along.scale(0.06 * k)), at.add(along.scale(0.30 * k)), along.cross(wide).normalize(), 5.0F * k * PX, 5.0F * k * PX, 56, 0, 6, 6);
        }
    }

    // ------------------------------------------------------------------ pieces

    /** A box between two points, w0 and w1 wide at its ends. Its sides show the u, v, w, h piece of the texture. */
    private void bar(Vec3 a, Vec3 b, float w0, float w1, int u, int v, int w, int h) {
        Vec3 f = b.subtract(a);
        if (f.lengthSqr() < 1.0E-8) return;
        f = f.normalize();
        Vec3 x = f.cross(Math.abs(f.y) > 0.98 ? new Vec3(0, 0, 1) : new Vec3(0, 1, 0)).normalize(), y = x.cross(f);
        Vec3 ax = x.scale(w0 * 0.5), ay = y.scale(w0 * 0.5), bx = x.scale(w1 * 0.5), by = y.scale(w1 * 0.5);
        Vec3[] lo = {a.subtract(ax).subtract(ay), a.add(ax).subtract(ay), a.add(ax).add(ay), a.subtract(ax).add(ay)};
        Vec3[] hi = {b.subtract(bx).subtract(by), b.add(bx).subtract(by), b.add(bx).add(by), b.subtract(bx).add(by)};
        Vec3[] normal = {y.scale(-1), x, y, x.scale(-1)};
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) & 3;
            this.quad(lo[i], lo[j], hi[j], hi[i], normal[i], u, v, w, h);
        }
        this.quad(hi[0], hi[1], hi[2], hi[3], f, u, v, w, Math.min(w, h));
        this.quad(lo[3], lo[2], lo[1], lo[0], f.scale(-1), u, v, w, Math.min(w, h));
    }

    /** A flat strip from a to b, as wide as w0 and w1 along {@code wide}, seen from both sides. */
    private void strip(Vec3 a, Vec3 b, Vec3 wide, float w0, float w1, int u, int v, int w, int h) {
        Vec3 n = wide.cross(b.subtract(a)).normalize(), p = wide.scale(w0 * 0.5), q = wide.scale(w1 * 0.5);
        this.quad(a.subtract(p), a.add(p), b.add(q), b.subtract(q), n, u, v, w, h);
        // a hair behind the front, or the two flicker through each other
        a = a.subtract(n.scale(BACK));
        b = b.subtract(n.scale(BACK));
        this.quad(b.subtract(q), b.add(q), a.add(p), a.subtract(p), n.scale(-1), u, v, w, -h);
    }

    /** A thin sheet from the edge a-b out to the side, seen from both sides. */
    private void sheet(Vec3 a, Vec3 b, Vec3 out, int u, int v, int w, int h) {
        Vec3 n = out.cross(b.subtract(a)).normalize();
        this.quad(a, a.add(out), b.add(out), b, n, u, v, w, h);
        a = a.subtract(n.scale(BACK));
        b = b.subtract(n.scale(BACK));
        this.quad(b, b.add(out), a.add(out), a, n.scale(-1), u, v, w, -h);
    }

    private void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, Vec3 n, int u, int v, int w, int h) {
        float u0 = u / TEX, u1 = (u + w) / TEX, v0 = (h < 0 ? v : v + h) / TEX, v1 = (h < 0 ? v - h : v) / TEX;
        this.vertex(a, u0, v0, n);
        this.vertex(b, u1, v0, n);
        this.vertex(c, u1, v1, n);
        this.vertex(d, u0, v1, n);
    }

    private void vertex(Vec3 p, float u, float v, Vec3 n) {
        this.out.addVertex(this.pose, (float) p.x, (float) p.y, (float) p.z).setColor(this.color).setUv(u, v).setOverlay(this.glow ? OverlayTexture.NO_OVERLAY : this.overlay)
                .setLight(this.light).setNormal(this.pose, (float) n.x, (float) n.y, (float) n.z);
    }
}
