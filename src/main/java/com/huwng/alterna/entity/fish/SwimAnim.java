package com.huwng.alterna.entity.fish;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * Client-side swim animation state kept on the entity, so the swim cycle advances smoothly instead
 * of being recomputed from the instantaneous speed each frame (which made the old models twitch).
 * <ul>
 *   <li>phase: swim-cycle angle; its rate eases toward the current speed.</li>
 *   <li>bend: how hard the fish is turning (degrees/tick, smoothed); models curve the body with it.</li>
 *   <li>pitch: body pitch, eased toward the entity's XRot / vertical motion.</li>
 * </ul>
 */
public final class SwimAnim {
    public float phase, phaseO;
    public float bend, bendO;
    public float pitch, pitchO;
    private float rate = 0.3F;
    private float lastYaw = Float.NaN;

    /** Call every client tick. */
    public void tick(LivingEntity e) {
        this.phaseO = this.phase;
        this.bendO = this.bend;
        this.pitchO = this.pitch;
        double speed = e.getDeltaMovement().length();
        float targetRate = e.isInWater() ? 0.18F + (float) Math.min(1.2, speed * 9.0) : 0.9F;
        this.rate += (targetRate - this.rate) * 0.12F;
        this.phase += this.rate;

        float yaw = e.yBodyRot;
        if (Float.isNaN(this.lastYaw)) this.lastYaw = yaw;
        float turn = Mth.wrapDegrees(yaw - this.lastYaw);
        this.lastYaw = yaw;
        this.bend += (Mth.clamp(turn, -15.0F, 15.0F) - this.bend) * 0.15F;

        float targetPitch;
        if (e.isInWater()) {
            targetPitch = e.getXRot() != 0.0F ? e.getXRot() : Mth.clamp((float) -e.getDeltaMovement().y * 250.0F, -40.0F, 40.0F);
        } else {
            targetPitch = 0.0F;
        }
        this.pitch += (targetPitch - this.pitch) * 0.15F;
    }

    public float phase(float pt) { return Mth.lerp(pt, this.phaseO, this.phase); }
    public float bend(float pt) { return Mth.lerp(pt, this.bendO, this.bend); }
    public float pitch(float pt) { return Mth.lerp(pt, this.pitchO, this.pitch); }

    /** Implemented by every Fungite Bay fish. */
    public interface Holder {
        SwimAnim swimAnim();
    }
}
