package com.huwng.alterna.entity.spider;

import com.huwng.alterna.block.ModBlocks;
import com.huwng.alterna.block.SilkVeilBlock;
import com.huwng.alterna.block.SpiderCocoonBlock;
import com.huwng.alterna.entity.BodyPart;
import com.huwng.alterna.sound.ModSounds;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.event.EventHooks;
import org.jspecify.annotations.Nullable;

/**
 * Silkback: the big spider that keeps a den in the walls of the crack, carrying a coat of silk on its back. It spits silk to
 * hold its prey, pounces, lays cocoons, and wakes the ripe ones when it is losing. Whoever walks on its silk is felt from far
 * away; sneaking is not. Fire goes through the silk like nothing.
 */
public class SilkbackEntity extends SilkSpider {
    public static final double FEELS = 26.0;
    private static final int COCOONS = 7;

    private final BodyPart head, abdomen;
    private final PartEntity<?>[] parts;
    private int spitRest = 40, leapRest = 80, layRest;
    private boolean called;

    public SilkbackEntity(EntityType<? extends SilkbackEntity> type, Level level) {
        super(type, level);
        this.xpReward = 20;
        this.layRest = 1200 + this.random.nextInt(2400);
        this.head = new BodyPart(this, 1.2F, 1.0F);
        this.abdomen = new BodyPart(this, 1.8F, 1.7F);
        this.parts = new PartEntity<?>[]{this.head, this.abdomen};
        // part ids must directly follow the parent id so the client can match them up
        this.setId(ENTITY_COUNTER.getAndAdd(this.parts.length + 1) + 1);
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        if (this.parts != null) for (int i = 0; i < this.parts.length; i++) this.parts[i].setId(id + i + 1);
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public PartEntity<?>[] getParts() {
        return this.parts;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 80.0).add(Attributes.ARMOR, 4.0).add(Attributes.ATTACK_DAMAGE, 7.0).add(Attributes.ATTACK_KNOCKBACK, 0.6)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.7).add(Attributes.MOVEMENT_SPEED, 0.29).add(Attributes.FOLLOW_RANGE, 32.0).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.SAFE_FALL_DISTANCE, 24.0);
    }

    @Override
    public float size() {
        return 1.0F;
    }

    @Override
    protected float turnSpeed() {
        return 12.0F;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new Hunt());
        this.goalSelector.addGoal(2, new Lay());
        this.goalSelector.addGoal(3, new MoveTowardsRestrictionGoal(this, 0.9));
        this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.7, 0.002F));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, SilkSpider.class).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, (e, level) -> this.distanceToSqr(e) < 14.0 * 14.0));
    }

    /** Someone is walking on the silk. */
    public static void feel(ServerLevel level, LivingEntity walker) {
        if (walker instanceof SilkSpider) return;
        for (SilkbackEntity s : level.getEntitiesOfClass(SilkbackEntity.class, walker.getBoundingBox().inflate(FEELS))) {
            if (s.getTarget() == null && walker instanceof Player && s.canAttack(walker)) {
                s.setTarget(walker);
                s.playSound(ModSounds.SILKBACK_ALERT.get(), 1.6F, 1.0F);
            }
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        this.head.follow(this.yBodyRot, 1.35, 0.55);
        this.abdomen.follow(this.yBodyRot, -1.6, 0.45);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (this.spitRest > 0) this.spitRest--;
        if (this.leapRest > 0) this.leapRest--;
        if (this.layRest > 0 && this.getTarget() == null) this.layRest--;
        if (!this.called && this.getTarget() != null && this.getHealth() < this.getMaxHealth() * 0.5F) {
            this.called = true;
            this.playSound(ModSounds.SILKBACK_CALL.get(), 2.0F, 1.0F);
            int woken = 0;
            for (BlockPos p : BlockPos.withinManhattan(this.blockPosition(), 16, 6, 16)) {
                BlockState s = level.getBlockState(p);
                if (!s.is(ModBlocks.SPIDER_COCOON.get()) || SpiderCocoonBlock.stage(s) != 2) continue;
                SpiderCocoonBlock.hatch(level, p.immutable(), s, this.getTarget());
                if (++woken >= 4) break;
            }
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return super.hurtServer(level, source, source.is(DamageTypeTags.IS_FIRE) ? damage * 1.75F : damage);
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        level.broadcastEntityEvent(this, EVENT_BITE);
        this.playSound(ModSounds.SILKBACK_BITE.get(), 1.2F, 0.9F + this.random.nextFloat() * 0.2F);
        if (!super.doHurtTarget(level, target)) return false;
        if (target instanceof LivingEntity e) e.addEffect(new MobEffectInstance(MobEffects.POISON, 100), this);
        return true;
    }

    private void spit(ServerLevel level, LivingEntity target) {
        SilkShotEntity shot = new SilkShotEntity(level, this);
        double yaw = this.yBodyRot * Mth.DEG_TO_RAD;
        shot.setPos(this.getX() - Math.sin(yaw) * 1.9, this.getY() + 1.7, this.getZ() + Math.cos(yaw) * 1.9);
        double dist = shot.distanceTo(target);
        Vec3 aim = target.getEyePosition().add(target.getDeltaMovement().multiply(dist * 0.45, 0.0, dist * 0.45)).subtract(shot.position());
        shot.shoot(aim.x, aim.y - 0.4 + dist * dist * 0.0075, aim.z, 1.45F, 2.0F);
        level.addFreshEntity(shot);
        this.playSound(ModSounds.SILKBACK_SPIT.get(), 1.5F, 0.9F + this.random.nextFloat() * 0.2F);
    }

    /** Closes in and bites; from further off it spits silk or crouches and pounces. */
    private final class Hunt extends Goal {
        private int path, bite, time;
        private boolean struck;

        Hunt() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = SilkbackEntity.this.getTarget();
            return t != null && t.isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            this.path = this.time = 0;
            SilkbackEntity.this.setAggressive(true);
        }

        @Override
        public void stop() {
            SilkbackEntity.this.setAct(IDLE);
            SilkbackEntity.this.setAggressive(false);
            SilkbackEntity.this.getNavigation().stop();
        }

        @Override
        public void tick() {
            SilkbackEntity me = SilkbackEntity.this;
            LivingEntity t = me.getTarget();
            if (t == null || !(me.level() instanceof ServerLevel level)) return;
            me.getLookControl().setLookAt(t, 30.0F, 30.0F);
            if (this.bite > 0) this.bite--;
            double dist = me.distanceTo(t);
            boolean sees = me.getSensing().hasLineOfSight(t);
            this.time++;
            switch (me.act()) {
                case SPIT -> {
                    this.face(t);
                    if (this.time == 15) me.spit(level, t);
                    if (this.time >= 22) this.rest();
                }
                case CROUCH -> {
                    this.face(t);
                    if (this.time < 13) return;
                    Vec3 d = t.position().add(t.getDeltaMovement().scale(6.0)).subtract(me.position());
                    double flat = Math.max(0.5, d.horizontalDistance()), v = Math.min(1.35, 0.28 + flat * 0.12);
                    me.setDeltaMovement(d.x / flat * v, 0.42 + Math.clamp(d.y * 0.1, 0.0, 0.5), d.z / flat * v);
                    me.setOnGround(false);
                    me.playSound(ModSounds.SILKBACK_LEAP.get(), 1.5F, 1.0F);
                    me.setAct(LEAP);
                    this.time = 0;
                    this.struck = false;
                }
                case LEAP -> {
                    if (!this.struck && me.getBoundingBox().inflate(0.7, 0.4, 0.7).intersects(t.getBoundingBox())) {
                        this.struck = true;
                        level.broadcastEntityEvent(me, EVENT_BITE);
                        if (t.hurtServer(level, me.damageSources().mobAttack(me), (float) me.getAttributeValue(Attributes.ATTACK_DAMAGE) * 1.4F)) {
                            Vec3 push = t.position().subtract(me.position()).multiply(1.0, 0.0, 1.0).normalize();
                            t.push(push.x * 0.7, 0.3, push.z * 0.7);
                            t.hurtMarked = true;
                        }
                    }
                    if (this.time > 3 && me.onGround() || this.time > 40) this.rest();
                }
                default -> {
                    if (sees && me.onGround() && dist > 5.0 && dist < 18.0 && me.spitRest == 0) {
                        this.begin(SPIT);
                        me.spitRest = 110 + me.getRandom().nextInt(60);
                        me.playSound(ModSounds.SILKBACK_ALERT.get(), 1.2F, 1.2F);
                        return;
                    }
                    if (sees && me.onGround() && dist > 4.0 && dist < 10.0 && me.leapRest == 0) {
                        this.begin(CROUCH);
                        me.leapRest = 130 + me.getRandom().nextInt(70);
                        return;
                    }
                    if (--this.path <= 0) {
                        this.path = 6 + me.getRandom().nextInt(6);
                        me.getNavigation().moveTo(t, 1.15);
                    }
                    if (this.bite == 0 && sees && me.getBoundingBox().inflate(1.1, 0.5, 1.1).intersects(t.getBoundingBox())) {
                        this.bite = 24;
                        me.doHurtTarget(level, t);
                    }
                }
            }
        }

        private void begin(int act) {
            this.time = 0;
            SilkbackEntity.this.getNavigation().stop();
            SilkbackEntity.this.setAct(act);
        }

        private void rest() {
            this.time = this.path = 0;
            SilkbackEntity.this.setAct(IDLE);
        }

        private void face(LivingEntity t) {
            SilkbackEntity me = SilkbackEntity.this;
            float to = (float) (Mth.atan2(t.getZ() - me.getZ(), t.getX() - me.getX()) * Mth.RAD_TO_DEG) - 90.0F;
            me.setYRot(Mth.approachDegrees(me.getYRot(), to, 10.0F));
            me.yBodyRot = me.getYRot();
        }
    }

    /** When nothing is going on it sets down another cocoon and spins silk around it. */
    private final class Lay extends Goal {
        private @Nullable BlockPos at;
        private int time;

        Lay() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            SilkbackEntity me = SilkbackEntity.this;
            if (me.layRest > 0 || me.getTarget() != null || !me.onGround() || !(me.level() instanceof ServerLevel level) || !EventHooks.canEntityGrief(level, me)) return false;
            me.layRest = 600;
            long there = BlockPos.betweenClosedStream(new AABB(me.blockPosition()).inflate(12.0, 5.0, 12.0)).filter(p -> level.getBlockState(p).is(ModBlocks.SPIDER_COCOON.get())).count();
            if (there >= COCOONS) return false;
            double yaw = me.yBodyRot * Mth.DEG_TO_RAD;
            BlockPos p = BlockPos.containing(me.getX() + Math.sin(yaw) * 2.6, me.getY() + 0.5, me.getZ() - Math.cos(yaw) * 2.6);
            if (!level.getBlockState(p).canBeReplaced() || !level.getFluidState(p).isEmpty() || !level.getBlockState(p.below()).isFaceSturdy(level, p.below(), net.minecraft.core.Direction.UP)) return false;
            this.at = p;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return this.at != null && this.time < 60 && SilkbackEntity.this.getTarget() == null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            this.time = 0;
            SilkbackEntity.this.getNavigation().stop();
            SilkbackEntity.this.setAct(LAY);
        }

        @Override
        public void stop() {
            this.at = null;
            SilkbackEntity.this.setAct(IDLE);
        }

        @Override
        public void tick() {
            SilkbackEntity me = SilkbackEntity.this;
            if (++this.time != 45 || this.at == null || !(me.level() instanceof ServerLevel level) || !level.getBlockState(this.at).canBeReplaced()) return;
            level.setBlockAndUpdate(this.at, ModBlocks.SPIDER_COCOON.get().defaultBlockState());
            for (BlockPos p : BlockPos.betweenClosed(this.at.offset(-2, -1, -2), this.at.offset(2, 1, 2))) if (me.getRandom().nextInt(2) == 0) SilkVeilBlock.cover(level, p, me.getRandom());
            level.playSound(null, this.at, ModSounds.SILK_SPLAT.get(), me.getSoundSource(), 1.0F, 0.7F);
            me.layRest = 4000 + me.getRandom().nextInt(4000);
        }
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return !this.hasHome();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.SILKBACK_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.SILKBACK_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.SILKBACK_DEATH.get();
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("lay_rest", this.layRest);
        output.putBoolean("called", this.called);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.layRest = input.getIntOr("lay_rest", this.layRest);
        this.called = input.getBooleanOr("called", false);
    }
}
