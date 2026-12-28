package com.huwng.alterna.entity.fish;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Keeps a fish cruising: it always has a destination 6-20 blocks away (biased to keep heading
 * roughly the same way), picks the next one before arriving, and never idles in place. Gives long,
 * flowing paths instead of the vanilla "dart, stop, dart" pattern.
 */
public class BayCruiseGoal extends Goal {
    private final PathfinderMob mob;
    private final double speed;
    private final int minDist, maxDist;
    private final int maxDepthChange;
    private int repick;

    public BayCruiseGoal(PathfinderMob mob, double speed, int minDist, int maxDist, int maxDepthChange) {
        this.mob = mob;
        this.speed = speed;
        this.minDist = minDist;
        this.maxDist = maxDist;
        this.maxDepthChange = maxDepthChange;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return this.mob.isInWater() && !this.mob.isVehicle() && this.mob.getTarget() == null
                && !(this.mob instanceof net.minecraft.world.entity.animal.fish.AbstractSchoolingFish s && s.isFollower());
    }

    @Override
    public boolean canContinueToUse() {
        return this.canUse();
    }

    @Override
    public void start() {
        this.pick();
    }

    @Override
    public void tick() {
        if (--this.repick <= 0 || this.mob.getNavigation().isDone()
                || this.mob.getNavigation().getTargetPos() != null
                && this.mob.getNavigation().getTargetPos().distSqr(this.mob.blockPosition()) < 9) {
            this.pick();
        }
    }

    private void pick() {
        this.repick = 80 + this.mob.getRandom().nextInt(80);
        Vec3 fwd = Vec3.directionFromRotation(0.0F, this.mob.getYRot());
        for (int i = 0; i < 12; i++) {
            double ang = (this.mob.getRandom().nextDouble() - 0.5) * (i < 6 ? Math.PI * 0.8 : Math.PI * 2);
            double cos = Math.cos(ang), sin = Math.sin(ang);
            double dx = fwd.x * cos - fwd.z * sin, dz = fwd.x * sin + fwd.z * cos;
            double dist = this.minDist + this.mob.getRandom().nextDouble() * (this.maxDist - this.minDist);
            int dy = this.mob.getRandom().nextInt(this.maxDepthChange * 2 + 1) - this.maxDepthChange;
            // fish of the upper water stay out of the dark, and swim back up if they got there
            double height = this.mob.getY() + dy;
            if (height < BayFish.DEEPEST + 6) height = Math.min(BayFish.DEEPEST + 6, this.mob.getY() + this.maxDepthChange);
            BlockPos p = BlockPos.containing(this.mob.getX() + dx * dist, height, this.mob.getZ() + dz * dist);
            if (this.mob.level().getFluidState(p).is(FluidTags.WATER) && this.mob.level().getFluidState(p.above()).is(FluidTags.WATER)) {
                this.mob.getNavigation().moveTo(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, this.speed);
                return;
            }
        }
    }
}
