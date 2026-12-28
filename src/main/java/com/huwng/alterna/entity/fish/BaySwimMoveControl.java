package com.huwng.alterna.entity.fish;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;

/**
 * Smooth swimming: the fish banks into turns at a limited, eased turn rate, slows down while turning
 * hard, accelerates/decelerates gradually and pitches toward its target. No instant snaps, no
 * stop-start, which is what made the vanilla fish controller look jerky on large bodies.
 */
public class BaySwimMoveControl extends MoveControl {
    private final float maxTurn;     // degrees per tick
    private final float maxPitch;    // degrees
    private final float accel;       // 0..1 per tick
    private float curSpeed;

    public BaySwimMoveControl(Mob mob, float maxTurn, float maxPitch, float accel) {
        super(mob);
        this.maxTurn = maxTurn;
        this.maxPitch = maxPitch;
        this.accel = accel;
    }

    @Override
    public void tick() {
        if (!this.mob.isInWater()) {
            // out of water the fish just flops; let gravity and AbstractFish handle it
            this.curSpeed = 0.0F;
            this.mob.setSpeed(0.0F);
            this.mob.setZza(0.0F);
            this.mob.setYya(0.0F);
            return;
        }
        float targetSpeed = 0.0F;
        float targetPitch = 0.0F;
        if (this.operation == MoveControl.Operation.MOVE_TO && !this.mob.getNavigation().isDone()) {
            double dx = this.wantedX - this.mob.getX();
            double dy = this.wantedY - this.mob.getY();
            double dz = this.wantedZ - this.mob.getZ();
            double horiz = Math.sqrt(dx * dx + dz * dz);
            if (dx * dx + dy * dy + dz * dz > 1.0E-4) {
                float wantYaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
                float diff = Mth.wrapDegrees(wantYaw - this.mob.getYRot());
                float turn = Mth.clamp(diff * 0.2F, -this.maxTurn, this.maxTurn);
                this.mob.setYRot(this.mob.getYRot() + turn);
                this.mob.yBodyRot = this.mob.getYRot();
                this.mob.yHeadRot = this.mob.getYRot();
                float base = (float) (this.speedModifier * this.mob.getAttributeValue(Attributes.MOVEMENT_SPEED));
                // ease off while turning sharply so the fish arcs instead of spinning on the spot
                targetSpeed = base * (1.0F - 0.6F * Mth.clamp(Math.abs(diff) / 120.0F, 0.0F, 1.0F));
                targetPitch = Mth.clamp(-(float) (Mth.atan2(dy, Math.max(horiz, 0.5)) * (180.0 / Math.PI)), -this.maxPitch, this.maxPitch);
            }
        }
        this.curSpeed += (targetSpeed - this.curSpeed) * this.accel;
        float pitch = this.rotateTowards(this.mob.getXRot(), targetPitch, 2.5F);
        this.mob.setXRot(pitch);
        float rad = pitch * ((float) Math.PI / 180.0F);
        float cos = Mth.cos(rad), sin = Mth.sin(rad);
        this.mob.setSpeed(this.curSpeed);
        this.mob.zza = cos * this.curSpeed;
        this.mob.yya = -sin * this.curSpeed;
    }
}
