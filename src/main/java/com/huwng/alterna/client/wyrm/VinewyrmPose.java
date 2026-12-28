package com.huwng.alterna.client.wyrm;

import com.huwng.alterna.entity.wyrm.VinewyrmEntity;
import com.huwng.alterna.entity.wyrm.WyrmBody;
import com.huwng.alterna.entity.wyrm.WyrmLegs;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Place and direction of every loose piece of the Vinewyrm model, relative to the entity, for one frame. */
public final class VinewyrmPose {
    public static final int NECK = WyrmBody.JOINTS, SAC = NECK + 2, HEAD = SAC + 1, UPPER = HEAD + 1, LOWER = UPPER + WyrmLegs.LEGS, FOOT = LOWER + WyrmLegs.LEGS;
    public static final int PIECES = FOOT + WyrmLegs.LEGS;
    /** Hip to knee, knee to ankle. */
    private static final double THIGH = 0.66, SHIN = 0.70;

    public final Vec3[] at = new Vec3[PIECES], forward = new Vec3[PIECES], up = new Vec3[PIECES];

    public VinewyrmPose() {
        for (int i = 0; i < PIECES; i++) {
            this.at[i] = Vec3.ZERO;
            this.forward[i] = new Vec3(0, 0, 1);
            this.up[i] = new Vec3(0, 1, 0);
        }
    }

    private void put(int piece, Vec3 at, Vec3 forward, Vec3 up) {
        Vec3 f = forward.lengthSqr() < 1.0E-8 ? new Vec3(0, 0, 1) : forward.normalize();
        Vec3 u = up.subtract(f.scale(up.dot(f)));
        if (u.lengthSqr() < 1.0E-6) u = Math.abs(f.y) < 0.9 ? new Vec3(0, 1, 0).subtract(f.scale(f.y)) : new Vec3(1, 0, 0).subtract(f.scale(f.x));
        this.at[piece] = at;
        this.forward[piece] = f;
        this.up[piece] = u.normalize();
    }

    public void extract(VinewyrmEntity wyrm, float partial, Vec3 origin) {
        WyrmBody b = wyrm.body();
        for (int i = 0; i < WyrmBody.JOINTS; i++) {
            Vec3 p = b.posO[i].lerp(b.pos[i], partial).subtract(origin);
            this.put(i, p, WyrmLegs.forward(b, i, partial), b.upO[i].lerp(b.up[i], partial));
        }
        Vec3 base = b.neckO[0].lerp(b.neck[0], partial).subtract(origin), mid = b.neckO[1].lerp(b.neck[1], partial).subtract(origin),
                head = b.neckO[2].lerp(b.neck[2], partial).subtract(origin);
        Vec3 look = b.lookO.lerp(b.look, partial).normalize(), f = b.forwardO.lerp(b.forward, partial).normalize();
        Vec3 up0 = this.up[0];
        // a raised head is held level, a lowered one lies the way the body does
        double raised = Mth.lerp(partial, b.raiseO(), b.raise());
        double level = Mth.clamp((1.0 - look.y * look.y) * 2.0 - 0.3, 0.0, 1.0) * Mth.clamp(raised * 1.7 - 0.35, 0.0, 1.0);
        Vec3 headUp = WyrmBody.carryUp(up0, f, look, level);
        Vec3 neckUp = WyrmBody.mix(up0, headUp, 0.5);
        this.put(NECK, base.lerp(mid, 0.5), mid.subtract(base), WyrmBody.mix(up0, neckUp, 0.5));
        this.put(NECK + 1, mid.lerp(head, 0.5), head.subtract(mid), neckUp);
        Vec3 throatForward = head.subtract(base);
        Vec3 throatUp = neckUp.subtract(throatForward.normalize().scale(neckUp.dot(throatForward.normalize()))).normalize();
        this.put(SAC, mid.lerp(head, 0.35).subtract(throatUp.scale(0.2)), throatForward, throatUp);
        this.put(HEAD, head, look, headUp);

        WyrmLegs legs = wyrm.legs();
        if (!legs.ready()) return;
        for (int i = 0; i < WyrmLegs.LEGS; i++) {
            int joint = i < 2 ? 0 : WyrmBody.HIPS;
            Vec3 bodyUp = this.up[joint], bodyForward = this.forward[joint], out = WyrmLegs.left(bodyUp, bodyForward).scale(WyrmLegs.side(i));
            Vec3 hip = WyrmLegs.hip(b, i, partial).subtract(origin);
            Vec3 grip = legs.gripO[i].lerp(legs.grip[i], partial).normalize();
            Vec3 foot = legs.footO[i].lerp(legs.foot[i], partial).subtract(origin).add(grip.scale(0.1));
            Vec3 d = foot.subtract(hip);
            double far = Mth.clamp(d.length(), 0.2, THIGH + SHIN - 0.01);
            Vec3 dir = d.normalize();
            double along = (THIGH * THIGH - SHIN * SHIN + far * far) / (2.0 * far);
            double lift = Math.sqrt(Math.max(0.0, THIGH * THIGH - along * along));
            Vec3 pole = out.scale(0.75).add(bodyUp.scale(0.8)).add(bodyForward.scale(i < 2 ? -0.3 : 0.25));
            pole = pole.subtract(dir.scale(pole.dot(dir))).normalize();
            Vec3 knee = hip.add(dir.scale(along)).add(pole.scale(lift));
            this.put(UPPER + i, hip, knee.subtract(hip), pole);
            this.put(LOWER + i, knee, foot.subtract(knee), pole);
            this.put(FOOT + i, foot, bodyForward.add(out.scale(0.55)), grip);
        }
    }
}
