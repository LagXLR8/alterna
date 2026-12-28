package com.huwng.alterna.site.physics;

import java.util.ArrayList;
import java.util.List;
import org.joml.Matrix3d;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/** A solid box: where it is, how it is turned, and how it moves. Lengths in blocks, time in ticks. */
public final class RigidBox {
    public final Vector3d pos = new Vector3d(), velocity = new Vector3d(), spin = new Vector3d();
    public final Quaterniond turn = new Quaterniond();
    /** Half of each side. */
    public final double halfX, halfY, halfZ;
    /** 0 for whatever nothing can move. */
    public double inverseMass;
    public double friction = 0.6, bounce = 0.1;
    /** The hardest knock of the last step, as the speed it hit with. */
    public double knock;
    public boolean asleep, touching;
    /** Not pulled down while it is carried, and never falls asleep. */
    public boolean carried;
    /** Share of the weight that water takes off, and how much it slows things. */
    public double lift, drag;
    /** More than one floats. */
    public double buoyancy = 0.8;
    int calm;
    RigidBox group = this;
    final Vector3d calmPos = new Vector3d();
    final Quaterniond calmTurn = new Quaterniond();
    /** What it touched in the last step. */
    final List<Contact> before = new ArrayList<>(4);

    final Matrix3d axes = new Matrix3d(), inverseInertia = new Matrix3d();
    final Vector3d reach = new Vector3d();
    private double inertiaX, inertiaY, inertiaZ;

    public RigidBox(double halfX, double halfY, double halfZ, double mass) {
        this.halfX = halfX;
        this.halfY = halfY;
        this.halfZ = halfZ;
        this.setMass(mass);
        this.refresh();
    }

    public static RigidBox wall(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        RigidBox box = new RigidBox((maxX - minX) * 0.5, (maxY - minY) * 0.5, (maxZ - minZ) * 0.5, 0.0);
        box.pos.set((minX + maxX) * 0.5, (minY + maxY) * 0.5, (minZ + maxZ) * 0.5);
        return box;
    }

    public void setMass(double mass) {
        if (mass <= 0.0) {
            this.inverseMass = this.inertiaX = this.inertiaY = this.inertiaZ = 0.0;
            return;
        }
        this.inverseMass = 1.0 / mass;
        double x = this.halfX * this.halfX, y = this.halfY * this.halfY, z = this.halfZ * this.halfZ;
        this.inertiaX = 3.0 / (mass * (y + z));
        this.inertiaY = 3.0 / (mass * (x + z));
        this.inertiaZ = 3.0 / (mass * (x + y));
    }

    /** To be called whenever the box was turned. */
    public void refresh() {
        this.turn.get(this.axes);
        Matrix3d a = this.axes;
        this.reach.set(Math.abs(a.m00) * this.halfX + Math.abs(a.m10) * this.halfY + Math.abs(a.m20) * this.halfZ,
                Math.abs(a.m01) * this.halfX + Math.abs(a.m11) * this.halfY + Math.abs(a.m21) * this.halfZ,
                Math.abs(a.m02) * this.halfX + Math.abs(a.m12) * this.halfY + Math.abs(a.m22) * this.halfZ);
        if (this.inverseMass == 0.0) return;
        // axes * diagonal * transposed axes
        double ix = this.inertiaX, iy = this.inertiaY, iz = this.inertiaZ;
        this.inverseInertia.m00 = a.m00 * a.m00 * ix + a.m10 * a.m10 * iy + a.m20 * a.m20 * iz;
        this.inverseInertia.m11 = a.m01 * a.m01 * ix + a.m11 * a.m11 * iy + a.m21 * a.m21 * iz;
        this.inverseInertia.m22 = a.m02 * a.m02 * ix + a.m12 * a.m12 * iy + a.m22 * a.m22 * iz;
        this.inverseInertia.m01 = this.inverseInertia.m10 = a.m00 * a.m01 * ix + a.m10 * a.m11 * iy + a.m20 * a.m21 * iz;
        this.inverseInertia.m02 = this.inverseInertia.m20 = a.m00 * a.m02 * ix + a.m10 * a.m12 * iy + a.m20 * a.m22 * iz;
        this.inverseInertia.m12 = this.inverseInertia.m21 = a.m01 * a.m02 * ix + a.m11 * a.m12 * iy + a.m21 * a.m22 * iz;
    }

    /** Half the size of the upright box round it. */
    public Vector3d reach() {
        return this.reach;
    }

    double half(int axis) {
        return axis == 0 ? this.halfX : axis == 1 ? this.halfY : this.halfZ;
    }

    Vector3d axis(int axis, Vector3d into) {
        return this.axes.getColumn(axis, into);
    }

    public void wake() {
        this.asleep = false;
        this.calm = 0;
    }

    /** A push of this strength at a point, which may turn it as well. */
    public void push(double x, double y, double z, Vector3d impulse) {
        if (this.inverseMass == 0.0) return;
        this.wake();
        this.velocity.fma(this.inverseMass, impulse);
        Vector3d twist = new Vector3d(x, y, z).sub(this.pos).cross(impulse);
        this.spin.add(this.inverseInertia.transform(twist));
    }

    boolean near(RigidBox other, double margin) {
        return Math.abs(this.pos.x - other.pos.x) < this.reach.x + other.reach.x + margin
                && Math.abs(this.pos.y - other.pos.y) < this.reach.y + other.reach.y + margin
                && Math.abs(this.pos.z - other.pos.z) < this.reach.z + other.reach.z + margin;
    }

    void move(double time) {
        this.pos.fma(time, this.velocity);
        double angle = this.spin.length();
        if (angle > 1.0E-7) {
            this.turn.premul(new Quaterniond().rotationAxis(angle * time, this.spin.x / angle, this.spin.y / angle, this.spin.z / angle)).normalize();
            this.refresh();
        }
    }
}
