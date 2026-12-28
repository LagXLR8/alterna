package com.huwng.alterna.entity.worm;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * The centre line of a Glimmergut, as a function of the distance back from its neck. Hitboxes (both
 * sides) and the drawn body (client) both come from this one curve, so what you see is what you hit.
 */
public final class WormSpine {
    private static final int STEPS = 24;

    private final Vec3 mouth;
    private final Vec3 out;
    private final Vec3 neck;
    private final Vec3 look;
    private final double outside;
    private final Vec3[] points;
    private final double[] lengths;
    // lying on the ground, out of its burrow
    private final boolean loose;
    private final Vec3 side;
    private final double time;

    private WormSpine(Vec3 mouth, Vec3 out, Vec3 neck, Vec3 look, Vec3[] points, double[] lengths, boolean loose, Vec3 side, double time) {
        this.mouth = mouth;
        this.out = out;
        this.neck = neck;
        this.look = look;
        this.points = points;
        this.lengths = lengths;
        this.outside = lengths == null ? 0.0 : lengths[STEPS];
        this.loose = loose;
        this.side = side;
        this.time = time;
    }

    /**
     * @param mouth middle of the burrow opening
     * @param out   direction the burrow faces
     * @param neck  neck position relative to {@code mouth}
     * @param bow   sideways bow of the free part, for swaying
     */
    public static WormSpine burrowed(Vec3 mouth, Vec3 out, Vec3 neck, Vec3 bow) {
        double ahead = neck.dot(out);
        Vec3 end = mouth.add(neck);
        if (ahead <= 0.05) return new WormSpine(mouth, out, end, out, null, null, false, Vec3.ZERO, 0.0);
        double d = neck.length();
        // it leaves the hole straight, then curls over towards wherever the head is
        Vec3 look = neck.subtract(out.scale(Math.min(0.45, d * 0.4)));
        look = look.lengthSqr() < 1.0E-4 ? out : look.normalize();
        look = look.add(out.scale(0.8 * Math.max(0.0, 1.0 - d))).normalize();
        double k = Mth.clamp(d * 0.42, 0.12, 1.7);
        Vec3 c1 = mouth.add(out.scale(k)).add(bow);
        Vec3 c2 = end.subtract(look.scale(k * 0.8)).add(bow.scale(-0.7));
        Vec3[] pts = new Vec3[STEPS + 1];
        double[] len = new double[STEPS + 1];
        for (int i = 0; i <= STEPS; i++) {
            double t = i / (double) STEPS, u = 1.0 - t;
            pts[i] = end.scale(u * u * u).add(c2.scale(3 * u * u * t)).add(c1.scale(3 * u * t * t)).add(mouth.scale(t * t * t));
            len[i] = i == 0 ? 0.0 : len[i - 1] + pts[i].distanceTo(pts[i - 1]);
        }
        Vec3 facing = pts[0].subtract(pts[1]);
        return new WormSpine(mouth, out, end, facing.lengthSqr() < 1.0E-8 ? look : facing.normalize(), pts, len, false, Vec3.ZERO, 0.0);
    }

    /** Dug out: it lies on the ground around {@code base} and thrashes. */
    public static WormSpine loose(Vec3 base, Vec3 forward, double time) {
        Vec3 side = new Vec3(-forward.z, 0.0, forward.x);
        return new WormSpine(base, forward, base, forward, null, null, true, side, time);
    }

    /** Point {@code s} blocks behind the neck. */
    public Vec3 at(double s) {
        if (this.loose) {
            double wave = Math.sin(s * 2.1 - this.time * 0.55) * Math.min(0.45, 0.12 + s * 0.12);
            double hop = Math.abs(Math.sin(s * 1.3 - this.time * 0.4)) * 0.22;
            return this.mouth.add(this.out.scale(1.4 - s)).add(this.side.scale(wave)).add(0.0, hop, 0.0);
        }
        if (this.points == null) {
            // still inside: straight down the tunnel, easing onto its axis
            double ahead = this.neck.subtract(this.mouth).dot(this.out);
            Vec3 axis = this.mouth.add(this.out.scale(ahead - s));
            Vec3 off = this.neck.subtract(this.mouth.add(this.out.scale(ahead)));
            return axis.add(off.scale(Math.max(0.0, 1.0 - s)));
        }
        if (s <= 0.0) return this.points[0].add(this.look.scale(-s));
        if (s >= this.outside) return this.mouth.subtract(this.out.scale(s - this.outside));
        int i = 1;
        while (i < STEPS && this.lengths[i] < s) i++;
        double span = this.lengths[i] - this.lengths[i - 1];
        double f = span < 1.0E-9 ? 0.0 : (s - this.lengths[i - 1]) / span;
        return this.points[i - 1].lerp(this.points[i], f);
    }

    /** Which way the head points. */
    public Vec3 look() {
        return this.loose ? this.at(0.0).subtract(this.at(0.2)).normalize() : this.look;
    }

    /** Length of body that is out of the burrow. */
    public double outside() {
        return this.loose ? 1.0E9 : this.outside;
    }
}
