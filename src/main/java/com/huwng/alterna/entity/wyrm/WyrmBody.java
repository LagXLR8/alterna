package com.huwng.alterna.entity.wyrm;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * The long body of a Vinewyrm as a chain of joints from the chest to the tip of the tail, plus neck and
 * head. The server uses it for the hitboxes and the client for drawing; both work it out from the same few
 * synced values, so nothing about it goes over the network.
 *
 * On a vine every joint has its own place on the surface and is dragged along by the one before it, with
 * the tail winding round the vine. When it reaches out, the whole chain slides forward along the line it
 * was lying on, so it never stretches. Off the vine it simply trails behind.
 */
public final class WyrmBody {
    /** Chest, waist, hips and eight tail joints. */
    public static final int JOINTS = 11;
    public static final int WAIST = 1, HIPS = 2, TAIL = 3;
    /** Distance to the joint before. */
    private static final double[] LINK = {0.0, 0.92, 0.86, 0.76, 0.72, 0.72, 0.70, 0.68, 0.66, 0.62, 0.58};
    /** Middle of the body above the surface. */
    private static final double[] LIFT = {0.44, 0.43, 0.40, 0.34, 0.31, 0.28, 0.25, 0.22, 0.19, 0.16, 0.13};
    private static final double[] BEHIND = new double[JOINTS];

    static {
        for (int i = 1; i < JOINTS; i++) BEHIND[i] = BEHIND[i - 1] + LINK[i];
    }

    /** Chest to the start of the neck, and length of the neck. */
    private static final double SHOULDER = 0.45, NECK = 0.95;
    /** Head joint to where the jaws close. */
    public static final double JAWS = 1.35;
    /** From the chest to the jaws when stretched out. */
    public static final double FRONT = SHOULDER + NECK + JAWS;

    public final Vec3[] pos = fill(), posO = fill(), up = fill(), upO = fill();
    /** Start of the neck, middle of it, head joint. */
    public final Vec3[] neck = {Vec3.ZERO, Vec3.ZERO, Vec3.ZERO}, neckO = {Vec3.ZERO, Vec3.ZERO, Vec3.ZERO};
    public Vec3 forward = new Vec3(0, 0, 1), forwardO = this.forward;
    public Vec3 look = this.forward, lookO = this.look;
    /** 0 = neck laid flat, 1 = raised off the vine. */
    private double raise, raiseO, pull;

    private final double[] y = new double[JOINTS], a = new double[JOINTS];
    private boolean placed, onVine;
    /** The line the body was lying on when it began to reach out; null while it is not reaching. */
    private Vec3 @Nullable [] track, trackUp;
    private Vec3 trackForward = Vec3.ZERO;

    private static Vec3[] fill() {
        Vec3[] v = new Vec3[JOINTS];
        java.util.Arrays.fill(v, Vec3.ZERO);
        return v;
    }

    /** What the animal is doing this tick. */
    public static final class Motion {
        /** Middle of the chest. */
        public Vec3 chest = Vec3.ZERO;
        /** Set while it is on a vine. */
        public @Nullable VinePath path;
        /** Place of the chest on that vine, and which way it faces there: 0 = up, positive = towards larger angles. */
        public double y, a, heading;
        /** Off the vine: which way it faces. */
        public Vec3 facing = new Vec3(0, 0, 1);
        public boolean grounded;
        /** Body slid out off the vine towards something. */
        public boolean reaching;
        /** Direction to look in; zero to look ahead. */
        public Vec3 look = Vec3.ZERO;
        /** How far the neck is raised, and drawn back to strike. */
        public double raise, pull;
        public boolean limp;
    }

    public boolean placed() {
        return this.placed;
    }

    public void tick(Level level, Motion m) {
        System.arraycopy(this.pos, 0, this.posO, 0, JOINTS);
        System.arraycopy(this.up, 0, this.upO, 0, JOINTS);
        System.arraycopy(this.neck, 0, this.neckO, 0, 3);
        this.forwardO = this.forward;
        this.lookO = this.look;
        this.raiseO = this.raise;
        boolean fresh = !this.placed || this.pos[0].distanceToSqr(m.chest) > 36.0;
        if (fresh) this.placed = false;

        if (m.path != null && m.reaching && this.placed) {
            if (this.track == null) this.startTrack();
            this.slide(m);
        } else {
            this.track = null;
            if (m.path != null) this.lie(m, m.path);
            else this.trail(level, m);
        }
        this.placed = true;
        this.bendNeck(m, fresh);
        if (fresh) {
            System.arraycopy(this.pos, 0, this.posO, 0, JOINTS);
            System.arraycopy(this.up, 0, this.upO, 0, JOINTS);
            System.arraycopy(this.neck, 0, this.neckO, 0, 3);
            this.forwardO = this.forward;
            this.lookO = this.look;
            this.raiseO = this.raise;
        }
    }

    // ------------------------------------------------------------------ on the vine
    /** Direction on the surface for a heading there. */
    public static Vec3 along(VinePath path, double y, double a, double heading) {
        Vec3 n = path.normal(y, a);
        Vec3 around = new Vec3(-Math.sin(a), 0.0, Math.cos(a));
        around = around.subtract(n.scale(around.dot(n))).normalize();
        Vec3 upward = around.cross(n);
        return upward.scale(Math.cos(heading)).add(around.scale(Math.sin(heading))).normalize();
    }

    private void lie(Motion m, VinePath path) {
        this.y[0] = m.y;
        this.a[0] = m.a;
        if (this.placed && !this.onVine) {
            // coming from the ground: every joint takes the closest place on the vine
            for (int i = 1; i < JOINTS; i++) {
                this.y[i] = path.clampY(this.pos[i].y, 0.2);
                this.a[i] = path.angleOf(this.pos[i]);
            }
        }
        double ahead = m.heading + Math.PI;
        for (int i = 1; i < JOINTS; i++) {
            double r = path.radius(this.y[i - 1], this.a[i - 1]) + LIFT[i], length = LINK[i];
            double du = wrap(this.a[i] - this.a[i - 1]) * r, dv = this.y[i] - this.y[i - 1];
            boolean lost = !this.placed || du * du + dv * dv < 1.0E-4;
            double dir = lost ? ahead : Math.atan2(du, dv);
            if (i >= TAIL) {
                // the tail winds itself round the vine, the end more than the root
                double side = Math.sin(dir) >= 0.0 ? 1.0 : -1.0;
                double wind = side * (Math.PI * 0.5 + 0.3);
                double pull = wrap(wind - dir);
                dir += lost ? pull * 0.5 : Mth.clamp(pull, -0.6, 0.6) * (0.03 + 0.01 * (i - TAIL));
            }
            double most = i < TAIL ? 0.75 : 0.6;
            dir = ahead + Mth.clamp(wrap(dir - ahead), -most, most);
            du = Math.sin(dir) * length;
            dv = Math.cos(dir) * length;
            double ny = path.clampY(this.y[i - 1] + dv, 0.2);
            if (Math.abs(ny - this.y[i - 1] - dv) > 1.0E-3) {
                // end of the vine: whatever does not fit goes sideways
                dv = ny - this.y[i - 1];
                du = Math.copySign(Math.sqrt(Math.max(0.0, length * length - dv * dv)), du);
            }
            double na = this.a[i - 1] + du / r;
            if (!path.open(ny, na)) {
                // rock in the way: lies along it instead
                double free = path.nearestOpen(ny, na);
                du = Mth.clamp(wrap(free - this.a[i - 1]) * r, -length, length);
                dv = Math.copySign(Math.sqrt(length * length - du * du), Math.abs(dv) < 1.0E-3 ? -1.0 : dv);
                ny = path.clampY(this.y[i - 1] + dv, 0.2);
                na = this.a[i - 1] + du / r;
            }
            this.y[i] = ny;
            this.a[i] = na;
            ahead = Math.atan2(du, dv);
        }
        for (int i = 0; i < JOINTS; i++) {
            Vec3 at = i == 0 ? m.chest : path.point(this.y[i], this.a[i], LIFT[i]);
            Vec3 n = path.normal(this.y[i], this.a[i]);
            this.pos[i] = this.placed && i > 0 ? this.pos[i].lerp(at, 0.6) : at;
            this.up[i] = this.placed ? mix(this.up[i], n, 0.35) : n;
        }
        Vec3 f = along(path, m.y, m.a, m.heading);
        this.forward = this.placed ? mix(this.forward, f, 0.5) : f;
        this.onVine = true;
    }

    // ------------------------------------------------------------------ reaching out
    private void startTrack() {
        this.track = this.pos.clone();
        this.trackUp = this.up.clone();
        this.trackForward = this.forward;
    }

    private void slide(Motion m) {
        Vec3[] line = this.track;
        Vec3 out = m.chest.subtract(line[0]);
        double far = out.length();
        Vec3 dir = far > 0.05 ? out.scale(1.0 / far) : this.trackForward;
        double turned = Mth.clamp(far / 0.9, 0.0, 1.0);
        Vec3 straightUp = carryUp(this.trackUp[0], this.trackForward, dir, turned);
        for (int i = 0; i < JOINTS; i++) {
            double left = far - BEHIND[i];
            Vec3 at, n;
            if (left >= 0.0) {
                at = line[0].add(dir.scale(left));
                n = straightUp;
            } else {
                double back = -left;
                int k = 1;
                while (k < JOINTS - 1 && BEHIND[k] < back) k++;
                double t = Mth.clamp((back - BEHIND[k - 1]) / LINK[k], 0.0, 1.0);
                at = line[k - 1].lerp(line[k], t);
                n = mix(this.trackUp[k - 1], this.trackUp[k], t);
                // rounds the corner where it leaves the vine
                double corner = Mth.clamp(1.0 - back / 0.7, 0.0, 1.0) * turned;
                if (corner > 0.0) {
                    at = at.add(this.trackUp[0].scale(0.22 * corner));
                    n = mix(n, straightUp, corner * 0.5);
                }
            }
            this.pos[i] = i == 0 ? m.chest : this.pos[i].lerp(at, 0.8);
            this.up[i] = mix(this.up[i], n, 0.6);
        }
        this.forward = mix(this.forward, mix(this.trackForward, dir, turned), 0.7);
        this.onVine = true;
    }

    /** Turns "up" along with the body, and rolls it upright as it gets clear of the vine. */
    public static Vec3 carryUp(Vec3 up, Vec3 from, Vec3 to, double upright) {
        Vec3 axis = from.cross(to);
        double sin = axis.length(), cos = from.dot(to);
        Vec3 carried = up;
        if (sin > 1.0E-4) {
            axis = axis.scale(1.0 / sin);
            carried = turn(up, axis, Math.atan2(sin, cos));
        }
        carried = carried.subtract(to.scale(carried.dot(to)));
        carried = carried.lengthSqr() < 1.0E-6 ? up : carried.normalize();
        Vec3 level = new Vec3(0, 1, 0).subtract(to.scale(to.y));
        if (level.lengthSqr() < 0.04) return carried;
        level = level.normalize();
        double roll = Math.atan2(carried.cross(level).dot(to), carried.dot(level));
        return turn(carried, to, roll * upright);
    }

    // ------------------------------------------------------------------ off the vine
    private void trail(Level level, Motion m) {
        this.forward = this.placed ? mix(this.forward, m.facing, 0.4) : m.facing;
        this.pos[0] = m.chest;
        Vec3 sky = new Vec3(0, 1, 0);
        Vec3 ahead = this.forward.scale(-1.0);
        for (int i = 1; i < JOINTS; i++) {
            Vec3 d = this.placed ? this.pos[i].subtract(this.pos[i - 1]) : ahead;
            if (!m.grounded) d = d.add(0.0, -0.05, 0.0);
            // no sharper bends than the spine allows
            d = d.lengthSqr() < 1.0E-6 ? ahead : d.normalize();
            double least = i < TAIL ? 0.72 : 0.8;
            double c = d.dot(ahead);
            if (c < least) {
                Vec3 side = d.subtract(ahead.scale(c));
                side = side.lengthSqr() < 1.0E-6 ? ahead.cross(sky).add(1.0E-4, 0, 0).normalize() : side.normalize();
                d = ahead.scale(least).add(side.scale(Math.sqrt(1.0 - least * least)));
            }
            Vec3 p = this.pos[i - 1].add(d.scale(LINK[i]));
            if (m.grounded) {
                double floor = floor(level, p.x, this.pos[i - 1].y + 0.6, p.z);
                double want = Double.isNaN(floor) ? p.y - 0.15 : floor + LIFT[i];
                p = new Vec3(p.x, Mth.lerp(0.5, p.y, want), p.z);
                p = this.pos[i - 1].add(p.subtract(this.pos[i - 1]).normalize().scale(LINK[i]));
            }
            this.pos[i] = p;
            ahead = p.subtract(this.pos[i - 1]).normalize();
        }
        for (int i = 0; i < JOINTS; i++) this.up[i] = this.placed ? mix(this.up[i], sky, 0.25) : sky;
        this.onVine = false;
    }

    /** Top of the ground under a point, or NaN within three blocks. */
    static double floor(Level level, double x, double from, double z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 4; i++) {
            p.set(Mth.floor(x), Mth.floor(from) - i, Mth.floor(z));
            VoxelShape s = level.getBlockState(p).getCollisionShape(level, p);
            if (s.isEmpty()) continue;
            double top = p.getY() + s.max(net.minecraft.core.Direction.Axis.Y);
            if (top <= from + 0.5) return top;
        }
        return Double.NaN;
    }

    // ------------------------------------------------------------------ neck and head
    private void bendNeck(Motion m, boolean fresh) {
        Vec3 f = this.forward, n = this.up[0];
        n = n.subtract(f.scale(n.dot(f)));
        n = n.lengthSqr() < 1.0E-6 ? this.up[0] : n.normalize();
        double k = fresh ? 1.0 : 0.25;
        this.raise += (m.raise - this.raise) * k;
        this.pull += (m.pull - this.pull) * (fresh ? 1.0 : 0.45);
        Vec3 want = m.look.lengthSqr() < 0.01 ? f.add(n.scale(0.08)).normalize() : m.look.normalize();
        // it cannot look into the vine or straight back through itself
        double down = want.dot(n);
        double low = m.reaching || m.limp ? -0.9 : -0.35 - 0.4 * this.raise;
        if (down < low) want = want.add(n.scale(low - down)).normalize();
        double back = want.dot(f);
        if (back < -0.3) {
            want = want.add(f.scale(-0.3 - back)).add(n.scale(0.4)).normalize();
        }
        this.look = fresh ? want : mix(this.look, want, m.reaching ? 0.6 : 0.3);

        Vec3 base = this.pos[0].add(f.scale(SHOULDER)).add(n.scale(0.06));
        Vec3 dir = f.scale(1.0 - 0.65 * this.raise).add(n.scale(0.2 + 1.0 * this.raise)).add(this.look.scale(0.55));
        if (m.reaching) dir = f.add(this.look.scale(1.2)).add(n.scale(0.1));
        if (m.limp) dir = f.scale(0.4).add(0.0, -1.0, 0.0);
        dir = dir.normalize();
        // drawn back like a spring before a strike
        double length = NECK * (1.0 - 0.38 * this.pull);
        Vec3 head = base.add(dir.scale(length)).subtract(this.look.scale(0.35 * this.pull)).add(n.scale(0.25 * this.pull));
        Vec3 knee = base.add(f.scale(0.3)).add(n.scale(0.12 + 0.3 * this.raise + 0.25 * this.pull));
        Vec3 mid = base.scale(0.25).add(knee.scale(0.5)).add(head.scale(0.25));
        double s = fresh ? 1.0 : m.reaching ? 0.75 : 0.5;
        // moves with the chest, and eases only relative to it
        Vec3 moved = fresh ? Vec3.ZERO : this.pos[0].subtract(this.posO[0]);
        this.neck[0] = this.neck[0].add(moved).lerp(base, s);
        this.neck[1] = this.neck[1].add(moved).lerp(mid, s);
        this.neck[2] = this.neck[2].add(moved).lerp(head, s);
    }

    public double raise() {
        return this.raise;
    }

    public double raiseO() {
        return this.raiseO;
    }

    /** How far the chest has been slid off the vine. */
    public double away() {
        return this.track == null ? 0.0 : this.pos[0].distanceTo(this.track[0]);
    }

    /** Where the jaws close. */
    public Vec3 jaws() {
        return this.neck[2].add(this.look.scale(JAWS));
    }

    /** The throat, under the neck. */
    public Vec3 throat() {
        return this.neck[1].lerp(this.neck[2], 0.5).subtract(this.up[0].scale(0.2));
    }

    // ------------------------------------------------------------------ small maths
    static double wrap(double a) {
        a %= Math.PI * 2.0;
        if (a >= Math.PI) a -= Math.PI * 2.0;
        if (a < -Math.PI) a += Math.PI * 2.0;
        return a;
    }

    /** Between two directions; never collapses when they are opposite. */
    public static Vec3 mix(Vec3 a, Vec3 b, double t) {
        Vec3 v = a.lerp(b, t);
        if (v.lengthSqr() < 0.02) {
            Vec3 side = a.cross(new Vec3(0.31, 0.87, 0.37)).normalize();
            v = v.add(side.scale(0.3));
        }
        return v.normalize();
    }

    private static Vec3 turn(Vec3 v, Vec3 axis, double angle) {
        double c = Math.cos(angle), s = Math.sin(angle);
        return v.scale(c).add(axis.cross(v).scale(s)).add(axis.scale(axis.dot(v) * (1.0 - c)));
    }
}
