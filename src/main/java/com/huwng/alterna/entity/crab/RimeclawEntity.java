package com.huwng.alterna.entity.crab;

import com.huwng.alterna.entity.BodyPart;
import com.huwng.alterna.sound.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Rimeclaw: a giant of the lightless caves. It crouches on the bottom with one claw, long as a crocodile's jaws, laid open
 * in front of it. Two glowing orbs on the claw pass for eyes. The soft polyps on its back are where it can be hurt.
 */
public class RimeclawEntity extends CrabEntity implements Enemy {
    private static final double WAKES_AT = 15.0;
    private int bored;

    public RimeclawEntity(EntityType<? extends RimeclawEntity> type, Level level) {
        super(type, level, CrabShapes.RIMECLAW);
        this.xpReward = 40;
    }

    private static final EntityDimensions UPRIGHT = EntityDimensions.scalable(2.6F, 4.0F), LOW = EntityDimensions.scalable(2.6F, 2.15F);
    private static final Young YOUNG = new Young(CrabShapes.RIMECLAW_BABY, EntityDimensions.scalable(1.1F, 1.1F).withEyeHeight(0.8F));

    @Override
    protected Young young() {
        return YOUNG;
    }

    @Override
    protected boolean guardsYoung() {
        return true;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 160.0).add(Attributes.ARMOR, 10.0).add(Attributes.ATTACK_DAMAGE, 13.0).add(Attributes.MOVEMENT_SPEED, 0.21)
                .add(Attributes.FOLLOW_RANGE, 34.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1.0).add(Attributes.STEP_HEIGHT, 2.1);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new Hunt(this, 1.15));
        this.goalSelector.addGoal(5, new RandomStrollGoal(this, 0.6, 160) {
            @Override
            public boolean canUse() {
                return !RimeclawEntity.this.isHidden() && super.canUse();
            }
        });
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                (e, level) -> this.isHidden() ? this.distanceToSqr(e) < WAKES_AT * WAKES_AT * (e.isCrouching() ? 0.3 : 1.0) : true));
    }

    /** A little lower than its back, so that it does not shove whoever stands up there. */
    @Override
    protected EntityDimensions getDefaultDimensions(net.minecraft.world.entity.Pose pose) {
        return this.isBaby() ? super.getDefaultDimensions(pose) : this.isHidden() ? LOW : UPRIGHT;
    }

    @Override
    protected BodyPart[] makeParts() {
        return new BodyPart[]{new BodyPart(this, 3.5F, 1.7F).deck(), new BodyPart(this, 2.0F, 1.6F), new BodyPart(this, 1.7F, 1.4F)};
    }

    @Override
    protected void moveParts(BodyPart[] parts, float yaw) {
        double low = 1.9 * this.tucked();
        parts[0].follow(yaw, -0.1, 2.45 - low);
        parts[1].follow(yaw, 3.3, 0.9 - low * 0.4);
        parts[2].follow(yaw - 14.0F, 4.6, 0.6 - low * 0.3);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        LivingEntity t = alive(this.getTarget());
        if (this.isHidden()) {
            if (t != null) {
                this.setHidden(false);
                this.start(WAKE);
                this.sound(ModSounds.RIMECLAW_WAKE.get(), 3.0F, 1.0F);
            }
            return;
        }
        this.bored = t == null && this.act() == NONE ? this.bored + 1 : 0;
        if (this.bored > 500 && this.onGround()) {
            this.setHidden(true);
            this.bored = 0;
        }
    }

    public void lieInWait() {
        this.setHidden(true);
    }

    @Override
    protected int choose(LivingEntity target, double gap) {
        if (Math.abs(target.getY() - this.getY()) > 6.0) return NONE;
        if (gap < 0.8 || target.getY() > this.getY() + 2.5 && gap < 2.5) return SLAM;
        return gap < 4.2 ? this.random.nextInt(4) == 0 && gap < 3.0 ? SLAM : PINCH : NONE;
    }

    @Override
    protected int strikeAt(int act) {
        return act == PINCH ? 14 : act == SLAM ? 20 : 10;
    }

    @Override
    protected int length(int act) {
        return act == PINCH ? 30 : act == SLAM ? 42 : 34;
    }

    @Override
    protected boolean start(int act) {
        if (!super.start(act)) return false;
        if (act == PINCH || act == SLAM) this.sound(ModSounds.RIMECLAW_OPEN.get(), 2.0F, act == SLAM ? 0.8F : 1.0F);
        return true;
    }

    @Override
    protected void strike(ServerLevel level, int act) {
        if (act == PINCH) {
            this.sound(ModSounds.RIMECLAW_SNAP.get(), 2.6F, 1.0F);
            if (this.sweep(level, 5.0, 0.55, 1.0F, -0.55, 0.05)) {
                LivingEntity t = this.getTarget();
                if (t != null && gap(this, t) < 5.5) t.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 2), this);
            }
        } else if (act == SLAM) {
            this.sound(ModSounds.RIMECLAW_SLAM.get(), 3.0F, 1.0F);
            this.sweep(level, 4.0, -1.0, 0.75F, 1.1, 0.45);
            this.dust(level, 2.6, 120);
        } else this.dust(level, 2.0, 70);
    }

    /** From above the polyps lie open. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        Vec3 at = source.getSourcePosition();
        boolean polyps = at != null && at.y > this.getY() + (this.isHidden() ? 2.3 : 4.0) && Math.hypot(at.x - this.getX(), at.z - this.getZ()) < 5.5;
        if (!super.hurtServer(level, source, polyps ? damage * 1.6F : damage)) return false;
        if (polyps) {
            level.sendParticles(ParticleTypes.GLOW, this.getX(), this.getY() + (this.isHidden() ? 2.4 : 4.4), this.getZ(), 26, 1.2, 0.3, 1.2, 0.1);
            this.sound(ModSounds.RIMECLAW_POLYP.get(), 2.0F, 1.0F);
        }
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {}

    @Override
    public boolean canAttack(LivingEntity target) {
        return !(target instanceof CrabEntity) && !(target instanceof ScuttlerEntity) && super.canAttack(target);
    }

    @Override
    protected void stepped() {
        this.level().playLocalSound(this.getX(), this.getY(), this.getZ(), ModSounds.RIMECLAW_STEP.get(), this.getSoundSource(), this.isBaby() ? 0.15F : 1.1F, (this.isBaby() ? 1.5F : 0.9F) + this.random.nextFloat() * 0.2F, false);
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return this.isHidden() ? null : ModSounds.RIMECLAW_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.RIMECLAW_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.RIMECLAW_DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 2.2F;
    }
}
