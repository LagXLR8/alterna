package com.huwng.alterna.entity;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** Reefback AI: it only does anything while awake. */
final class ReefbackGoals {
    private ReefbackGoals() {}

    /**
     * Fighting whatever provoked it: heave off riders, stomp when things are close around its legs,
     * slap with the front limb on the target's side when it is in front, otherwise lumber after it.
     */
    static final class AttackGoal extends Goal {
        private final ReefbackEntity mob;
        private int repath;

        AttackGoal(ReefbackEntity mob) {
            this.mob = mob;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return this.mob.isAwake() && (this.mob.getTarget() != null || this.mob.attack != 0);
        }

        @Override
        public boolean canContinueToUse() {
            return this.canUse();
        }

        @Override
        public void stop() {
            this.mob.getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = this.mob.getTarget();
            if (this.mob.attack != 0) {
                this.mob.getNavigation().stop();
                if (target != null) this.mob.getLookControl().setLookAt(target, 6.0F, 20.0F);
                return;
            }
            if (target == null) return;
            this.mob.getLookControl().setLookAt(target, 10.0F, 20.0F);
            Vec3 to = target.position().subtract(this.mob.position());
            double d = Math.sqrt(to.x * to.x + to.z * to.z);
            float yawTo = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F;
            float angle = Mth.wrapDegrees(yawTo - this.mob.yBodyRot);

            if (this.mob.buckCooldown == 0 && this.mob.riderTicks > 15) {
                this.mob.startAttack(3, 0);
                return;
            }
            boolean onBack = this.mob.isOnBack(target);
            if (!onBack && d < 6.5 && this.mob.stompCooldown == 0 && target.getY() < this.mob.getY() + 2.5) {
                this.mob.startAttack(1, 0);
                return;
            }
            if (!onBack && d > 3.5 && d < 9.5 && Math.abs(angle) < 45.0F && this.mob.slapCooldown == 0) {
                // the limb on the target's side (+1 = its left; a positive angle means the target is on its right)
                this.mob.startAttack(2, angle > 0 ? -1 : 1);
                return;
            }
            if (--this.repath <= 0) {
                this.repath = 10;
                if (d > 4.5) this.mob.getNavigation().moveTo(target, 1.25);
                else this.mob.getNavigation().stop();
            }
            // close in but facing the wrong way: swing round (the legs limit how fast)
            if (this.mob.getNavigation().isDone() && Math.abs(angle) > 10.0F) {
                this.mob.setYRot(this.mob.getYRot() + Mth.clamp(angle, -4.0F, 4.0F));
            }
        }
    }

    /** Slow wandering while awake and calm. */
    static final class WanderGoal extends RandomStrollGoal {
        private final ReefbackEntity reef;

        WanderGoal(ReefbackEntity mob) {
            super(mob, 0.7, 140);
            this.reef = mob;
        }

        @Override
        public boolean canUse() {
            return this.reef.isAwake() && this.reef.getTarget() == null && this.reef.calmTicks < this.reef.calmLimit && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return this.reef.isAwake() && this.reef.getTarget() == null && super.canContinueToUse();
        }
    }

    /** Looks at nearby players while awake. */
    static final class LookGoal extends Goal {
        private final ReefbackEntity mob;
        private Player look;
        private int time;

        LookGoal(ReefbackEntity mob) {
            this.mob = mob;
            this.setFlags(EnumSet.of(Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!this.mob.isAwake() || this.mob.getTarget() != null || this.mob.getRandom().nextFloat() > 0.02F) return false;
            this.look = this.mob.level().getNearestPlayer(this.mob, 16.0);
            return this.look != null;
        }

        @Override
        public void start() {
            this.time = 60 + this.mob.getRandom().nextInt(60);
        }

        @Override
        public boolean canContinueToUse() {
            return this.mob.isAwake() && this.look != null && this.look.isAlive() && this.time > 0;
        }

        @Override
        public void tick() {
            this.time--;
            this.mob.getLookControl().setLookAt(this.look, 6.0F, 20.0F);
        }
    }
}
