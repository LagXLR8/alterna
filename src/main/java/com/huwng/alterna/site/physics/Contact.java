package com.huwng.alterna.site.physics;

import java.util.ArrayList;
import java.util.List;
import org.joml.Vector3d;

/** Two boxes that touch: up to eight points, all with the same direction, which leads from the second to the first. */
final class Contact {
    static final class Point {
        final Vector3d armA = new Vector3d(), armB = new Vector3d();
        /** The place on the first box, in its own directions: a point that was there before is known by it. */
        final Vector3d mark = new Vector3d();
        double depth, massNormal, massSide, massAlong, pushed, slidSide, slidAlong, rebound;
    }

    final RigidBox a, b;
    final Vector3d normal = new Vector3d(), side = new Vector3d(), along = new Vector3d();
    final List<Point> points = new ArrayList<>(4);

    private Contact(RigidBox a, RigidBox b) {
        this.a = a;
        this.b = b;
    }

    /** Points that are this close count already: they stop a box before it sinks in, and keep it from rocking. */
    static final double MARGIN = 0.012;
    /** Boxes at rest lie this deep in each other, so that they do not lose touch. */
    private static final double SLOP = 0.002;

    /** Null if they do not touch. */
    static Contact between(RigidBox a, RigidBox b) {
        if (!a.near(b, MARGIN)) return null;
        Vector3d apart = new Vector3d(a.pos).sub(b.pos), axis = new Vector3d(), best = new Vector3d(), other = new Vector3d();
        double least = Double.MAX_VALUE;
        int kind = -1;
        for (int i = 0; i < 6; i++) {
            (i < 3 ? a : b).axis(i % 3, axis);
            double depth = depth(a, b, axis, apart);
            if (depth <= -MARGIN) return null;
            // the side of the thing that stands still wins when it is close: resting boxes stay calm that way
            double weighed = i < 3 ? depth + 0.0008 : depth;
            if (weighed < least) {
                least = weighed;
                kind = i;
                best.set(axis);
            }
        }
        double leastEdge = Double.MAX_VALUE;
        Vector3d edge = new Vector3d();
        int edgeA = 0, edgeB = 0;
        for (int i = 0; i < 3; i++) {
            for (int k = 0; k < 3; k++) {
                a.axis(i, axis);
                b.axis(k, other);
                axis.cross(other);
                double length = axis.length();
                if (length < 1.0E-3) continue;
                axis.div(length);
                double depth = depth(a, b, axis, apart);
                if (depth <= -MARGIN) return null;
                if (depth < leastEdge) {
                    leastEdge = depth;
                    edge.set(axis);
                    edgeA = i;
                    edgeB = k;
                }
            }
        }
        Contact contact = new Contact(a, b);
        if (leastEdge * 1.15 + 0.002 < least) {
            contact.normal.set(edge);
            if (edge.dot(apart) < 0.0) contact.normal.negate();
            contact.edges(edgeA, edgeB, leastEdge);
        } else {
            contact.normal.set(best);
            if (best.dot(apart) < 0.0) contact.normal.negate();
            if (kind < 3) contact.faces(a, b, kind, true);
            else contact.faces(b, a, kind - 3, false);
        }
        if (contact.points.isEmpty()) return null;
        contact.prepare();
        return contact;
    }

    private static double depth(RigidBox a, RigidBox b, Vector3d axis, Vector3d apart) {
        return span(a, axis) + span(b, axis) - Math.abs(apart.dot(axis));
    }

    private static double span(RigidBox box, Vector3d axis) {
        return Math.abs(box.axes.m00 * axis.x + box.axes.m01 * axis.y + box.axes.m02 * axis.z) * box.halfX
                + Math.abs(box.axes.m10 * axis.x + box.axes.m11 * axis.y + box.axes.m12 * axis.z) * box.halfY
                + Math.abs(box.axes.m20 * axis.x + box.axes.m21 * axis.y + box.axes.m22 * axis.z) * box.halfZ;
    }

    private void edges(int edgeA, int edgeB, double depth) {
        // the middle of the two edges that cross
        Vector3d onA = new Vector3d(this.a.pos), onB = new Vector3d(this.b.pos), axis = new Vector3d();
        for (int i = 0; i < 3; i++) {
            if (i != edgeA) {
                this.a.axis(i, axis);
                onA.fma(axis.dot(this.normal) > 0.0 ? -this.a.half(i) : this.a.half(i), axis);
            }
            if (i != edgeB) {
                this.b.axis(i, axis);
                onB.fma(axis.dot(this.normal) > 0.0 ? this.b.half(i) : -this.b.half(i), axis);
            }
        }
        Vector3d dirA = this.a.axis(edgeA, new Vector3d()), dirB = this.b.axis(edgeB, new Vector3d()), between = new Vector3d(onB).sub(onA);
        double cross = dirA.dot(dirB), below = 1.0 - cross * cross;
        double alongA = below < 1.0E-6 ? 0.0 : (between.dot(dirA) - cross * between.dot(dirB)) / below;
        double alongB = below < 1.0E-6 ? 0.0 : (cross * between.dot(dirA) - between.dot(dirB)) / below;
        onA.fma(alongA, dirA);
        onB.fma(alongB, dirB);
        this.add(onA.add(onB).mul(0.5), depth);
    }

    /** One face against another: what is left of the second after cutting off all that hangs over the first. */
    private void faces(RigidBox flat, RigidBox against, int face, boolean flatIsA) {
        Vector3d out = new Vector3d(this.normal);
        if (flatIsA) out.negate();
        Vector3d axis = new Vector3d();
        int turned = 0;
        double most = -1.0;
        for (int i = 0; i < 3; i++) {
            double facing = Math.abs(against.axis(i, axis).dot(out));
            if (facing > most) {
                most = facing;
                turned = i;
            }
        }
        against.axis(turned, axis);
        Vector3d middle = new Vector3d(against.pos).fma(axis.dot(out) > 0.0 ? -against.half(turned) : against.half(turned), axis);
        int u = (turned + 1) % 3, v = (turned + 2) % 3;
        Vector3d across = against.axis(u, new Vector3d()).mul(against.half(u)), down = against.axis(v, new Vector3d()).mul(against.half(v));
        List<Vector3d> shape = new ArrayList<>(8);
        shape.add(new Vector3d(middle).add(across).add(down));
        shape.add(new Vector3d(middle).sub(across).add(down));
        shape.add(new Vector3d(middle).sub(across).sub(down));
        shape.add(new Vector3d(middle).add(across).sub(down));
        for (int i = 1; i < 3 && !shape.isEmpty(); i++) {
            int side = (face + i) % 3;
            flat.axis(side, axis);
            double at = axis.dot(flat.pos), half = flat.half(side);
            shape = cut(shape, axis, at + half);
            shape = cut(shape, new Vector3d(axis).negate(), half - at);
        }
        double level = out.dot(flat.pos) + flat.half(face);
        if (shape.size() > 4) shape = fewer(shape, out);
        for (Vector3d point : shape) {
            double depth = level - out.dot(point);
            if (depth > -MARGIN) this.add(point.fma(depth * 0.5, out), depth);
        }
    }

    private static List<Vector3d> cut(List<Vector3d> shape, Vector3d axis, double limit) {
        List<Vector3d> left = new ArrayList<>(8);
        for (int i = 0; i < shape.size(); i++) {
            Vector3d from = shape.get(i), to = shape.get((i + 1) % shape.size());
            double a = axis.dot(from) - limit, b = axis.dot(to) - limit;
            if (a <= 0.0) left.add(from);
            if (a < 0.0 && b > 0.0 || a > 0.0 && b < 0.0) left.add(new Vector3d(from).lerp(to, a / (a - b)));
        }
        return left;
    }

    /** Four corners hold a box as well as eight. */
    private static List<Vector3d> fewer(List<Vector3d> shape, Vector3d out) {
        Vector3d u = new Vector3d(Math.abs(out.x) > 0.7 ? 0.0 : 1.0, Math.abs(out.x) > 0.7 ? 1.0 : 0.0, 0.0).cross(out).normalize(), v = new Vector3d(out).cross(u);
        List<Vector3d> chosen = new ArrayList<>(4);
        for (int i = 0; i < 4; i++) {
            Vector3d direction = new Vector3d().fma((i & 1) == 0 ? 1.0 : -1.0, u).fma((i & 2) == 0 ? 0.97 : -0.97, v);
            Vector3d furthest = null;
            double most = -Double.MAX_VALUE;
            for (Vector3d point : shape) {
                double far = point.dot(direction);
                if (far > most) {
                    most = far;
                    furthest = point;
                }
            }
            boolean known = false;
            for (Vector3d point : chosen) known |= point == furthest;
            if (!known) chosen.add(furthest);
        }
        return chosen;
    }

    private void add(Vector3d at, double depth) {
        Point point = new Point();
        point.armA.set(at).sub(this.a.pos);
        point.armB.set(at).sub(this.b.pos);
        point.depth = depth;
        this.a.turn.transformInverse(point.armA, point.mark);
        this.points.add(point);
    }

    private void prepare() {
        this.side.set(Math.abs(this.normal.x) > 0.7 ? 0.0 : 1.0, Math.abs(this.normal.x) > 0.7 ? 1.0 : 0.0, 0.0).cross(this.normal).normalize();
        this.along.set(this.normal).cross(this.side);
        double bounce = Math.max(this.a.bounce, this.b.bounce);
        for (Point point : this.points) {
            point.massNormal = 1.0 / this.give(point, this.normal);
            point.massSide = 1.0 / this.give(point, this.side);
            point.massAlong = 1.0 / this.give(point, this.along);
            double into = -this.speed(point, this.normal);
            if (into > 0.05 && point.depth > -0.004) point.rebound = into * bounce;
            if (into > 0.0 && point.depth > 0.0) {
                this.a.knock = Math.max(this.a.knock, into);
                this.b.knock = Math.max(this.b.knock, into);
            }
        }
    }

    private double give(Point point, Vector3d direction) {
        double give = this.a.inverseMass + this.b.inverseMass;
        if (this.a.inverseMass > 0.0) {
            Vector3d twist = new Vector3d(point.armA).cross(direction);
            give += twist.dot(this.a.inverseInertia.transform(new Vector3d(twist)));
        }
        if (this.b.inverseMass > 0.0) {
            Vector3d twist = new Vector3d(point.armB).cross(direction);
            give += twist.dot(this.b.inverseInertia.transform(new Vector3d(twist)));
        }
        return Math.max(give, 1.0E-9);
    }

    private double speed(Point point, Vector3d direction) {
        RigidBox a = this.a, b = this.b;
        double ax = a.velocity.x + a.spin.y * point.armA.z - a.spin.z * point.armA.y, ay = a.velocity.y + a.spin.z * point.armA.x - a.spin.x * point.armA.z,
                az = a.velocity.z + a.spin.x * point.armA.y - a.spin.y * point.armA.x;
        double bx = b.velocity.x + b.spin.y * point.armB.z - b.spin.z * point.armB.y, by = b.velocity.y + b.spin.z * point.armB.x - b.spin.x * point.armB.z,
                bz = b.velocity.z + b.spin.x * point.armB.y - b.spin.y * point.armB.x;
        return (ax - bx) * direction.x + (ay - by) * direction.y + (az - bz) * direction.z;
    }

    private void push(Point point, Vector3d direction, double strength) {
        turn(this.a, point.armA, direction, strength);
        turn(this.b, point.armB, direction, -strength);
    }

    private static void turn(RigidBox box, Vector3d arm, Vector3d d, double strength) {
        if (box.inverseMass == 0.0) return;
        box.velocity.fma(strength * box.inverseMass, d);
        double x = arm.y * d.z - arm.z * d.y, y = arm.z * d.x - arm.x * d.z, z = arm.x * d.y - arm.y * d.x;
        var i = box.inverseInertia;
        box.spin.add((i.m00 * x + i.m10 * y + i.m20 * z) * strength, (i.m01 * x + i.m11 * y + i.m21 * z) * strength, (i.m02 * x + i.m12 * y + i.m22 * z) * strength);
    }

    /** Starts from what held the boxes a moment ago, which is nearly right already. */
    void resume(List<Contact> before) {
        for (Contact old : before) {
            if (old.a != this.a || old.b != this.b && !(this.b.inverseMass == 0.0 && old.b.inverseMass == 0.0 && old.b.pos.equals(this.b.pos))
                    || old.normal.dot(this.normal) < 0.98) continue;
            for (Point point : this.points) {
                for (Point known : old.points) {
                    if (known.mark.distanceSquared(point.mark) > 9.0E-4) continue;
                    point.pushed = known.pushed * 0.9;
                    Vector3d slid = new Vector3d(old.side).mul(known.slidSide).fma(known.slidAlong, old.along);
                    point.slidSide = slid.dot(this.side) * 0.9;
                    point.slidAlong = slid.dot(this.along) * 0.9;
                    this.push(point, this.normal, point.pushed);
                    this.push(point, this.side, point.slidSide);
                    this.push(point, this.along, point.slidAlong);
                    break;
                }
            }
            return;
        }
    }

    /**
     * One round. While firm, boxes that are too deep in each other are also given the speed to get out;
     * the rounds after they moved take that speed off again.
     */
    void solve(double time, boolean firm, boolean backwards) {
        double grip = Math.sqrt(this.a.friction * this.b.friction);
        int count = this.points.size();
        for (int i = 0; i < count; i++) {
            Point point = this.points.get(backwards ? count - 1 - i : i);
            double wanted = point.rebound;
            if (point.depth < 0.0) wanted = firm ? point.depth / time : 0.0;
            else if (firm) wanted = Math.max(wanted, Math.min((point.depth - SLOP) * 0.25 / time, 0.12));
            double before = point.pushed;
            point.pushed = Math.max(before + (wanted - this.speed(point, this.normal)) * point.massNormal, 0.0);
            this.push(point, this.normal, point.pushed - before);
        }
        for (int i = 0; i < count; i++) {
            Point point = this.points.get(backwards ? count - 1 - i : i);
            double most = grip * point.pushed;
            double before = point.slidSide;
            point.slidSide = Math.clamp(before - this.speed(point, this.side) * point.massSide, -most, most);
            this.push(point, this.side, point.slidSide - before);
            before = point.slidAlong;
            point.slidAlong = Math.clamp(before - this.speed(point, this.along) * point.massAlong, -most, most);
            this.push(point, this.along, point.slidAlong - before);
        }
    }
}
