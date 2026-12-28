package com.huwng.alterna.site.physics;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import org.joml.Vector3d;

/** Moves boxes on by one tick. Knows nothing of the game. */
public final class RigidSolver {
    public static final double GRAVITY = 0.04;
    private static final int FIRM = 10, LOOSE = 4;
    /** Not moved or turned further than this for {@link #CALM} ticks, a box goes to sleep; it costs nothing then. */
    private static final double NEAR = 0.012, STRAIGHT = 0.9999;
    private static final double SLOW = 0.004, SLOW_SPIN = 0.010;
    private static final int CALM = 20;
    /** A box that lies still is woken by whatever moves faster than this. */
    private static final double ROUSES = 0.03;

    /** A moving box and everything solid that it could run into this tick. */
    public record Moving(RigidBox box, List<RigidBox> walls) {
    }

    private RigidSolver() {
    }

    public static void tick(List<Moving> moving, List<RigidBox> resting) {
        if (moving.isEmpty()) return;
        double fastest = 0.0;
        for (Moving one : moving) {
            RigidBox box = one.box;
            box.knock = 0.0;
            box.touching = false;
            double size = Math.min(box.halfX, Math.min(box.halfY, box.halfZ));
            fastest = Math.max(fastest, (box.velocity.length() + box.spin.length() * box.reach.length() * 0.5) / size);
        }
        int steps = Math.clamp((int) Math.ceil(fastest * 1.6), 4, 14);
        double time = 1.0 / steps;
        List<Contact> contacts = new ArrayList<>();
        for (int step = 0; step < steps; step++) {
            for (Moving one : moving) {
                RigidBox box = one.box;
                if (!box.carried) box.velocity.y -= GRAVITY * (1.0 - box.lift) * time;
                if (box.drag > 0.0) {
                    double keep = 1.0 - box.drag * time;
                    box.velocity.mul(keep);
                    box.spin.mul(keep);
                }
            }
            contacts.clear();
            for (int i = 0; i < moving.size(); i++) {
                RigidBox box = moving.get(i).box;
                for (RigidBox wall : moving.get(i).walls) add(contacts, box, wall);
                for (int k = i + 1; k < moving.size(); k++) add(contacts, box, moving.get(k).box);
                for (RigidBox still : resting) {
                    if (!still.asleep || !box.near(still, Contact.MARGIN)) continue;
                    Contact contact = Contact.between(box, still);
                    if (contact == null) continue;
                    // held for the moment, and awake from the next tick on if it was hit hard enough
                    if (box.velocity.lengthSquared() > ROUSES * ROUSES || box.carried) still.calm = -1;
                    contacts.add(contact);
                }
            }
            for (Contact contact : contacts) contact.resume(contact.a.before);
            for (Moving one : moving) one.box.before.clear();
            for (Contact contact : contacts) contact.a.before.add(contact);
            // lower ones first, so that a stack finds its feet from the ground up
            contacts.sort((a, b) -> Double.compare(a.a.pos.y + a.b.pos.y * 0.01, b.a.pos.y + b.b.pos.y * 0.01));
            for (int round = 0; round < FIRM; round++) for (Contact contact : contacts) contact.solve(time, true, (round & 1) == 1);
            for (Moving one : moving) one.box.move(time);
            for (int round = 0; round < LOOSE; round++) for (Contact contact : contacts) contact.solve(time, false, (round & 1) == 1);
            for (Contact contact : contacts) contact.a.touching = contact.b.touching = true;
        }
        for (Moving one : moving) {
            RigidBox box = one.box;
            box.velocity.mul(0.99);
            if (box.touching && box.velocity.lengthSquared() < 9.0 * SLOW * SLOW && box.spin.lengthSquared() < 9.0 * SLOW_SPIN * SLOW_SPIN) {
                // what is left of the shaking is only arithmetic
                box.velocity.mul(0.8);
                box.spin.mul(0.8);
            }
            box.spin.mul(box.touching ? 0.95 : 0.985);
            double turning = box.spin.length();
            if (turning > 1.5) box.spin.mul(1.5 / turning);
            if (!box.touching || box.carried || box.pos.distanceSquared(box.calmPos) > NEAR * NEAR || Math.abs(box.turn.dot(box.calmTurn)) < STRAIGHT) {
                box.calm = 0;
                box.calmPos.set(box.pos);
                box.calmTurn.set(box.turn);
            } else box.calm++;
            box.group = box;
        }
        // boxes that lean on each other fall asleep together or not at all
        for (Contact contact : contacts) {
            if (contact.a.inverseMass == 0.0 || contact.b.inverseMass == 0.0 || contact.a.asleep || contact.b.asleep) continue;
            RigidBox a = leader(contact.a), b = leader(contact.b);
            if (a == b) continue;
            b.group = a;
            a.calm = Math.min(a.calm, b.calm);
        }
        for (Moving one : moving) {
            RigidBox box = one.box;
            if (leader(box).calm <= CALM) continue;
            box.asleep = true;
            box.before.clear();
            box.velocity.zero();
            box.spin.zero();
        }
        for (RigidBox still : resting) if (still.calm < 0) wake(still, resting);
    }

    private static RigidBox leader(RigidBox box) {
        while (box.group != box) box = box.group;
        return box;
    }

    /** Wakes a box, and all that lie against it, and against those. */
    public static void wake(RigidBox first, List<RigidBox> resting) {
        ArrayDeque<RigidBox> next = new ArrayDeque<>();
        first.wake();
        next.add(first);
        while (!next.isEmpty()) {
            RigidBox box = next.poll();
            for (RigidBox other : resting) {
                if (!other.asleep || !box.near(other, 0.03)) continue;
                other.wake();
                next.add(other);
            }
        }
    }

    private static void add(List<Contact> contacts, RigidBox a, RigidBox b) {
        Contact contact = Contact.between(a, b);
        if (contact != null) contacts.add(contact);
    }

    /** Where a ray enters a box, as a share of its length, or -1. */
    public static double clip(Vector3d center, org.joml.Quaterniondc turn, double hx, double hy, double hz, Vector3d from, Vector3d to, Vector3d normal) {
        Vector3d a = new Vector3d(from).sub(center), b = new Vector3d(to).sub(center);
        turn.transformInverse(a);
        turn.transformInverse(b);
        double enter = 0.0, leave = 1.0;
        int hit = -1;
        double sign = 1.0;
        for (int i = 0; i < 3; i++) {
            double start = a.get(i), way = b.get(i) - start, half = i == 0 ? hx : i == 1 ? hy : hz;
            if (Math.abs(way) < 1.0E-9) {
                if (Math.abs(start) > half) return -1.0;
                continue;
            }
            double t0 = (-half - start) / way, t1 = (half - start) / way;
            if (Math.min(t0, t1) > enter) {
                enter = Math.min(t0, t1);
                hit = i;
                sign = way > 0.0 ? -1.0 : 1.0;
            }
            leave = Math.min(leave, Math.max(t0, t1));
            if (enter > leave) return -1.0;
        }
        if (normal != null) {
            normal.set(hit == 0 ? sign : 0.0, hit == 1 || hit < 0 ? sign : 0.0, hit == 2 ? sign : 0.0);
            turn.transform(normal);
        }
        return enter;
    }
}
