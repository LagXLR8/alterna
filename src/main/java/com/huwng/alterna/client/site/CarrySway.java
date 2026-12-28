package com.huwng.alterna.client.site;

import com.huwng.alterna.site.crate.CrateEntity;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

/**
 * The weight of a box in someone's hands. It hangs on a spring where the hands want it, in the space of whoever carries it:
 * walking steadily does not leave it behind, but setting off, stopping, jumping, landing and turning do for a moment.
 * It never gets far, least of all towards the body.
 */
final class CarrySway {
    private static final Map<CrateEntity, CarrySway> ALL = new WeakHashMap<>();
    /** How far off it may be: towards the body, away from it, and to the other sides. In blocks. */
    private static final double IN = 0.07, OUT = 0.12, ASIDE = 0.26;
    /** How much of a change of speed it takes on. */
    private static final double PUSH = 0.8, JOLT = 0.32;

    private @Nullable Player carrier;
    private double time;
    private Vec3 eye = Vec3.ZERO, going = Vec3.ZERO;
    /** From the eyes. */
    private Vec3 at = Vec3.ZERO, speed = Vec3.ZERO;
    /** How far it still is from being in the hands, just after it was picked up; and once it is let go, from where it really is. */
    private double lift;
    private Vec3 left = Vec3.ZERO;

    private Vec3 shown = Vec3.ZERO;
    private final Quaternionf turn = new Quaternionf();

    private CarrySway() {
    }

    record Place(Vec3 at, Quaternionf turn) {
    }

    /** Where to draw it. Null if just where it is. */
    static @Nullable Place of(CrateEntity crate, float partial) {
        CarrySway sway = ALL.get(crate);
        if (crate.carrier() instanceof Player player) {
            if (sway == null) ALL.put(crate, sway = new CarrySway());
            sway.carry(crate, player, partial);
        } else {
            if (sway == null) return null;
            if (!sway.release(crate, partial)) {
                ALL.remove(crate);
                return null;
            }
        }
        return new Place(sway.shown, new Quaternionf(sway.turn));
    }

    private void carry(CrateEntity crate, Player player, float partial) {
        double now = player.tickCount + (double) partial, dt = (now - this.time) / 20.0;
        // once a frame, however often it is asked for
        if (this.carrier == player && dt == 0.0) return;
        Vec3 eye = player.getEyePosition(partial), hands = crate.heldAt(player, partial).subtract(eye);
        float stride = Math.min(player.walkAnimation.speed(partial), 1.0F), step = player.walkAnimation.position(partial) * 0.6662F;
        if (!player.onGround()) stride *= 0.3F;
        // from one foot to the other, down with each step, and breath while standing
        float yaw = player.getViewYRot(partial);
        double side = Mth.sin(step) * 0.035 * stride, breath = Math.sin(now * 0.09) * 0.008;
        hands = hands.add(-Mth.cos(yaw * Mth.DEG_TO_RAD) * side, breath - Math.abs(Mth.sin(step)) * 0.07 * stride, -Mth.sin(yaw * Mth.DEG_TO_RAD) * side);
        if (this.carrier != player || dt < 0.0 || dt > 0.5 || eye.distanceToSqr(this.eye) > 16.0) {
            Vec3 from = this.carrier == player ? hands : crate.getPosition(partial).subtract(eye);
            this.at = from.distanceToSqr(hands) > 9.0 ? hands : from;
            this.lift = this.at.distanceTo(hands);
            this.speed = Vec3.ZERO;
            this.going = player.getDeltaMovement().scale(20.0);
            this.carrier = player;
        } else {
            Vec3 going = eye.subtract(this.eye).scale(1.0 / dt), more = going.subtract(this.going);
            this.speed = this.speed.subtract(more.x * PUSH, Mth.clamp(more.y, -12.0, 12.0) * JOLT, more.z * PUSH);
            this.going = going;
            // the heavier, the slower
            double pull = 13.5 / (1.0 + 0.18 * crate.kind().mass);
            int steps = Math.max(1, (int) Math.ceil(dt / 0.005));
            double h = dt / steps;
            for (int i = 0; i < steps; i++) {
                this.speed = this.speed.add(hands.subtract(this.at).scale(pull * pull * h)).scale(1.0 / (1.0 + 2.0 * 0.62 * pull * h));
                this.at = this.at.add(this.speed.scale(h));
            }
            this.lift *= Math.exp(-dt / 0.09);
            if (this.lift < 0.01) this.lift = 0.0;
        }
        this.time = now;
        this.eye = eye;
        Vec3 off = this.at.subtract(hands), out = hands.normalize();
        double ahead = off.dot(out);
        Vec3 aside = off.subtract(out.scale(ahead));
        double far = aside.length();
        ahead = soft(ahead, (ahead < 0.0 ? IN : OUT) + this.lift);
        if (far > 1.0E-6) aside = aside.scale(soft(far, ASIDE + this.lift) / far);
        off = aside.add(out.scale(ahead));
        // what builds up beyond that would only make it stick there
        if (this.lift == 0.0 && this.at.distanceTo(hands) > 0.6) this.at = hands.add(this.at.subtract(hands).normalize().scale(0.6));
        this.shown = eye.add(hands).add(off);

        // the hands are low on it, so the top leans the way it is off; and it looks after them in a turn
        double right = -(off.x * Mth.cos(yaw * Mth.DEG_TO_RAD) + off.z * Mth.sin(yaw * Mth.DEG_TO_RAD)), lean = off.horizontalDistance();
        this.turn.identity();
        if (lean > 1.0E-4) this.turn.rotateAxis((float) Math.min(lean * 0.9, 0.3), (float) (off.z / lean), 0.0F, (float) (-off.x / lean));
        this.turn.rotateY((float) Mth.clamp(right * -0.7, -0.3, 0.3));
        this.turn.rotateAxis(Mth.sin(step) * 0.035F * stride, -Mth.sin(yaw * Mth.DEG_TO_RAD), 0.0F, Mth.cos(yaw * Mth.DEG_TO_RAD));
        this.turn.mul(crate.shownHeld(yaw));
    }

    /** From the hands over to where physics has it, without a jump. */
    private boolean release(CrateEntity crate, float partial) {
        double now = crate.tickCount + (double) partial;
        Vec3 real = crate.getPosition(partial);
        if (this.carrier != null) {
            this.carrier = null;
            this.left = this.shown.subtract(real);
            if (this.left.lengthSqr() > 1.0) return false;
            this.lift = 1.0;
        } else {
            double dt = now - this.time;
            if (dt < 0.0) return false;
            this.lift *= Math.exp(-dt / 1.6);
        }
        this.time = now;
        if (this.lift < 0.02) return false;
        this.shown = real.add(this.left.scale(this.lift));
        this.turn.slerp(crate.turn(partial), (float) (1.0 - this.lift));
        return true;
    }

    /** The same while small, and never more than the limit. */
    private static double soft(double value, double limit) {
        return limit * Math.tanh(value / limit);
    }
}
