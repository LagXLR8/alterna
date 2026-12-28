package com.huwng.alterna.entity.crab;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import org.jspecify.annotations.Nullable;

/** What a crab does when nobody bothers it. */
final class CrabHabits {
    private CrabHabits() {}

    private static @Nullable CrabEntity nearest(CrabEntity me, double within, java.util.function.Predicate<CrabEntity> which) {
        return me.level().getEntitiesOfClass(CrabEntity.class, me.getBoundingBox().inflate(within, within * 0.5, within), c -> c != me && c.getType() == me.getType() && c.isAlive() && which.test(c))
                .stream().min(Comparator.comparingDouble(me::distanceToSqr)).orElse(null);
    }

    /** Looks for seagrass, shells and the like, walks up and picks at it. */
    static final class Graze extends Goal {
        private final CrabEntity me;
        private @Nullable BlockPos food;
        private int hungryIn, time;

        Graze(CrabEntity me) {
            this.me = me;
            this.hungryIn = 60 + me.getRandom().nextInt(500);
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (this.me.isHidden() || this.me.isStoodOn() || this.me.getTarget() != null || this.me.act() != CrabEntity.NONE || --this.hungryIn > 0) return false;
            this.hungryIn = 80 + this.me.getRandom().nextInt(80);
            Optional<BlockPos> near = BlockPos.findClosestMatch(this.me.blockPosition(), 9, 3, p -> this.me.level().getBlockState(p).is(CrabEntity.GRAZED) && this.me.getRandom().nextInt(4) == 0);
            this.food = near.map(BlockPos::immutable).orElse(null);
            return this.food != null;
        }

        @Override
        public void start() {
            this.time = 0;
        }

        @Override
        public boolean canContinueToUse() {
            return this.food != null && this.time < 260 && this.me.getTarget() == null && !this.me.isHidden();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            this.food = null;
            this.me.getNavigation().stop();
            this.hungryIn = 300 + this.me.getRandom().nextInt(900);
        }

        @Override
        public void tick() {
            if (this.food == null) return;
            this.time++;
            if (this.me.act() != CrabEntity.NONE) return;
            double dx = this.food.getX() + 0.5 - this.me.getX(), dz = this.food.getZ() + 0.5 - this.me.getZ(), reach = this.me.getBbWidth() * 0.5 + 1.3;
            if (dx * dx + dz * dz < reach * reach) {
                if (!this.me.startMeal(this.food)) return;
                this.food = null;
            } else if (this.time % 15 == 1) this.me.getNavigation().moveTo(this.food.getX() + 0.5, this.food.getY(), this.food.getZ() + 0.5, 0.85);
        }
    }

    /** A young one keeps near a grown one. */
    static final class Follow extends Goal {
        private final CrabEntity me;
        private @Nullable CrabEntity parent;
        private int repath;

        Follow(CrabEntity me) {
            this.me = me;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!this.me.isBaby() || this.me.isHidden() || this.me.getRandom().nextInt(20) != 0) return false;
            this.parent = nearest(this.me, 20.0, c -> !c.isBaby());
            return this.parent != null && CrabEntity.gap(this.me, this.parent) > 4.0;
        }

        @Override
        public boolean canContinueToUse() {
            return this.me.isBaby() && !this.me.isHidden() && this.parent != null && this.parent.isAlive() && CrabEntity.gap(this.me, this.parent) > 1.6 && this.me.distanceToSqr(this.parent) < 900.0;
        }

        @Override
        public void start() {
            this.repath = 0;
        }

        @Override
        public void stop() {
            this.parent = null;
            this.me.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (--this.repath > 0 || this.parent == null) return;
            this.repath = this.adjustedTickDelay(12);
            this.me.getNavigation().moveTo(this.parent, 1.25);
        }
    }

    /** Fed by hand, two of them find each other. */
    static final class Court extends Goal {
        private final CrabEntity me;
        private @Nullable CrabEntity mate;
        private int together;

        Court(CrabEntity me) {
            this.me = me;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!this.me.isInLove()) return false;
            this.mate = nearest(this.me, 12.0, CrabEntity::isInLove);
            return this.mate != null;
        }

        @Override
        public boolean canContinueToUse() {
            return this.mate != null && this.mate.isAlive() && this.me.isInLove() && this.mate.isInLove();
        }

        @Override
        public void start() {
            this.together = 0;
        }

        @Override
        public void stop() {
            this.mate = null;
            this.me.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (this.mate == null) return;
            this.me.getLookControl().setLookAt(this.mate);
            if (CrabEntity.gap(this.me, this.mate) > 1.2) this.me.getNavigation().moveTo(this.mate, 1.0);
            else if (++this.together > 25 && this.me.getId() < this.mate.getId() && this.me.level() instanceof ServerLevel level) this.me.mate(level, this.mate);
        }
    }
}
