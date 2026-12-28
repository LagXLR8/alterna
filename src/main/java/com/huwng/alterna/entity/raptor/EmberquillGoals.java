package com.huwng.alterna.entity.raptor;

import com.huwng.alterna.sound.ModSounds;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

final class EmberquillGoals {
    private EmberquillGoals() {}

    /** Hurt, or the leader is dead: away from whatever is near. */
    static class Flee extends Goal {
        private final EmberquillEntity mob;

        Flee(EmberquillEntity mob) {
            this.mob = mob;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return this.mob.fleeTicks > 0;
        }

        @Override
        public void start() {
            this.mob.setMood(EmberquillEntity.FLEE);
            this.mob.getNavigation().stop();
        }

        @Override
        public void stop() {
            this.mob.setMood(EmberquillEntity.CALM);
            this.mob.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (!this.mob.getNavigation().isDone()) return;
            LivingEntity from = this.mob.getLastHurtByMob();
            if (from == null) from = this.mob.level().getNearestPlayer(this.mob, 32.0);
            Vec3 to = from == null ? DefaultRandomPos.getPos(this.mob, 16, 6) : DefaultRandomPos.getPosAway(this.mob, 18, 7, from.position());
            if (to != null) this.mob.getNavigation().moveTo(to.x, to.y, to.z, 1.55);
        }
    }

    /** Stays near the leader when nothing is going on. */
    static class KeepUp extends Goal {
        private final EmberquillEntity mob;
        private @Nullable EmberquillEntity leader;

        KeepUp(EmberquillEntity mob) {
            this.mob = mob;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (this.mob.isLeader() || this.mob.isTame() || this.mob.getRandom().nextInt(reducedTickDelay(30)) != 0) return false;
            this.leader = this.mob.leader();
            return this.leader != null && this.mob.distanceToSqr(this.leader) > 10 * 10;
        }

        @Override
        public boolean canContinueToUse() {
            return this.leader != null && this.leader.isAlive() && this.mob.getTarget() == null && this.mob.distanceToSqr(this.leader) > 5 * 5 && !this.mob.getNavigation().isDone();
        }

        @Override
        public void start() {
            this.mob.getNavigation().moveTo(this.leader, this.mob.distanceToSqr(this.leader) > 18 * 18 ? 1.3 : 0.95);
        }
    }

    /** Scream, spread out around the prey, crouch, leap, bite, fall back, again. */
    static class Hunt extends Goal {
        private static final int CALL_TIME = 32;
        private final EmberquillEntity mob;
        private int time, pounceWait, biteWait, crouch, air, backOff, repath;
        private boolean landed;

        Hunt(EmberquillEntity mob) {
            this.mob = mob;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return this.mob.getTarget() != null && this.mob.getTarget().isAlive() && !this.mob.isBaby() && !this.mob.isVehicle() && !this.mob.isOrderedToSit();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            this.time = 0;
            this.crouch = this.air = this.backOff = this.repath = 0;
            this.pounceWait = 10 + this.mob.getRandom().nextInt(50);
            this.mob.setMood(EmberquillEntity.CALL);
            this.mob.getNavigation().stop();
            this.mob.playSound(ModSounds.EMBERQUILL_CALL.get(), this.mob.isLeader() ? 3.0F : 1.6F, this.mob.isLeader() ? 0.9F : 1.05F + this.mob.getRandom().nextFloat() * 0.12F);
        }

        @Override
        public void stop() {
            if (this.mob.mood() != EmberquillEntity.FLEE) this.mob.setMood(EmberquillEntity.CALM);
            this.mob.setSprinting(false);
            this.mob.getNavigation().stop();
        }

        @Override
        public void tick() {
            LivingEntity prey = this.mob.getTarget();
            if (prey == null || !(this.mob.level() instanceof ServerLevel level)) return;
            this.time++;
            if (this.pounceWait > 0) this.pounceWait--;
            if (this.biteWait > 0) this.biteWait--;
            this.mob.getLookControl().setLookAt(prey, 30.0F, 30.0F);
            if (this.time < (this.mob.isTame() ? 8 : CALL_TIME)) {
                this.face(prey, 8.0F);
                return;
            }
            double dist = Math.sqrt(this.mob.distanceToSqr(prey));
            if (this.air > 0) {
                this.fly(level, prey);
                return;
            }
            if (this.crouch > 0) {
                this.face(prey, 15.0F);
                if (--this.crouch == 0) this.jump(prey);
                return;
            }
            this.mob.setMood(EmberquillEntity.HUNT);
            if (this.pounceWait == 0 && this.backOff == 0 && dist > 3.0 && dist < 7.0 && this.mob.onGround() && Math.abs(prey.getY() - this.mob.getY()) < 2.5 && this.mob.hasLineOfSight(prey)) {
                this.crouch = 9;
                this.mob.setMood(EmberquillEntity.CROUCH);
                this.mob.getNavigation().stop();
                return;
            }
            if (this.biteWait == 0 && this.mob.isWithinMeleeAttackRange(prey)) {
                this.mob.strike(level, prey, false);
                this.biteWait = 24;
                this.backOff = 20 + this.mob.getRandom().nextInt(25);
                this.repath = 0;
            }
            if (this.backOff > 0) this.backOff--;
            if (--this.repath <= 0) {
                this.repath = 8;
                Vec3 to = this.spot(prey, dist);
                this.mob.getNavigation().moveTo(to.x, to.y, to.z, this.backOff > 0 ? 1.25 : 1.5);
            }
        }

        /** Each one keeps its own side: the leader comes straight on, the others fan out left and right of it. */
        private Vec3 spot(LivingEntity prey, double dist) {
            List<EmberquillEntity> pack = this.mob.pack();
            pack.removeIf(e -> e.getTarget() != prey);
            pack.sort(Comparator.comparing((EmberquillEntity e) -> !e.isLeader()).thenComparingInt(EmberquillEntity::getId));
            int i = Math.max(0, pack.indexOf(this.mob));
            Vec3 from = (pack.isEmpty() ? this.mob : pack.getFirst()).position().subtract(prey.position()).multiply(1.0, 0.0, 1.0);
            from = from.lengthSqr() < 0.01 ? new Vec3(1.0, 0.0, 0.0) : from.normalize();
            double angle = (i + 1) / 2 * (i % 2 == 0 ? -1 : 1) * 0.95;
            // once its turn has come it goes in, otherwise it holds its place in the ring
            double radius = this.backOff > 0 ? 6.5 : this.pounceWait > 0 && dist > 3.0 ? 5.5 : 0.0;
            Vec3 dir = from.yRot((float) angle);
            return prey.position().add(dir.scale(radius));
        }

        private void face(LivingEntity prey, float rate) {
            double dx = prey.getX() - this.mob.getX(), dz = prey.getZ() - this.mob.getZ();
            float yaw = (float) (net.minecraft.util.Mth.atan2(dz, dx) * net.minecraft.util.Mth.RAD_TO_DEG) - 90.0F;
            this.mob.setYRot(net.minecraft.util.Mth.approachDegrees(this.mob.getYRot(), yaw, rate));
            this.mob.yBodyRot = this.mob.getYRot();
        }

        private void jump(LivingEntity prey) {
            Vec3 to = prey.position().add(prey.getDeltaMovement().multiply(4.0, 0.0, 4.0)).subtract(this.mob.position());
            double flat = Math.min(7.0, Math.sqrt(to.x * to.x + to.z * to.z));
            Vec3 dir = new Vec3(to.x, 0.0, to.z).normalize();
            this.mob.setDeltaMovement(dir.x * (0.25 + flat * 0.115), 0.42 + Math.max(0.0, to.y) * 0.1, dir.z * (0.25 + flat * 0.115));
            this.mob.hurtMarked = true;
            this.mob.setOnGround(false);
            this.air = 1;
            this.landed = false;
            this.mob.setMood(EmberquillEntity.LEAP);
            this.mob.playSound(ModSounds.EMBERQUILL_LEAP.get(), 1.8F, 1.0F);
        }

        private void fly(ServerLevel level, LivingEntity prey) {
            this.air++;
            if (!this.landed && this.mob.getBoundingBox().inflate(0.4, 0.2, 0.4).intersects(prey.getBoundingBox())) {
                this.landed = true;
                this.mob.strike(level, prey, true);
                this.mob.setDeltaMovement(this.mob.getDeltaMovement().multiply(0.1, 1.0, 0.1));
            }
            if (this.air > 4 && this.mob.onGround() || this.air > 40 || this.mob.isInWater()) {
                this.air = 0;
                this.pounceWait = 70 + this.mob.getRandom().nextInt(50);
                this.biteWait = 10;
                this.mob.setMood(EmberquillEntity.HUNT);
            }
        }
    }
}
