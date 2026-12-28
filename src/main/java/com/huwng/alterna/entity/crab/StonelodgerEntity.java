package com.huwng.alterna.entity.crab;

import com.huwng.alterna.entity.BodyPart;
import com.huwng.alterna.sound.ModSounds;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import org.jspecify.annotations.Nullable;

/**
 * Stonelodger: a long-legged hermit crab living in a hollow boulder. Dug in, only the boulder shows. Whoever comes too close
 * sees it get up. While it is dug in, blows only ring on the stone, but they do wake it.
 */
public class StonelodgerEntity extends CrabEntity implements Enemy {
    private static final EntityDimensions BOULDER = EntityDimensions.scalable(1.7F, 1.6F).withEyeHeight(0.8F);
    private static final EntityDimensions PEBBLE = EntityDimensions.scalable(0.75F, 0.7F).withEyeHeight(0.35F);
    private int bored;
    /** The young: ticks it stays in its stone, and ticks until it dares to hide again. */
    private int shut, dares;

    public StonelodgerEntity(EntityType<? extends StonelodgerEntity> type, Level level) {
        super(type, level, CrabShapes.STONELODGER);
        this.xpReward = 10;
    }

    private static final Young YOUNG = new Young(CrabShapes.STONELODGER_BABY, EntityDimensions.scalable(0.8F, 1.05F).withEyeHeight(0.5F));

    @Override
    protected Young young() {
        return YOUNG;
    }

    @Override
    protected boolean guardsYoung() {
        return true;
    }

    @Override
    protected boolean youngHide() {
        return true;
    }

    @Override
    protected BodyPart[] makeParts() {
        return new BodyPart[]{new BodyPart(this, 1.75F, 1.7F).deck()};
    }

    @Override
    protected void moveParts(BodyPart[] parts, float yaw) {
        double in = this.tucked();
        parts[0].follow(yaw, -1.05 * (1.0 - in), 2.05 * (1.0 - in));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 44.0).add(Attributes.ARMOR, 8.0).add(Attributes.ATTACK_DAMAGE, 7.0).add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 22.0).add(Attributes.KNOCKBACK_RESISTANCE, 0.8).add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1.0).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new Hunt(this, 1.2));
        this.goalSelector.addGoal(5, new RandomStrollGoal(this, 0.7, 60) {
            @Override
            public boolean canUse() {
                return !StonelodgerEntity.this.isHidden() && super.canUse();
            }
        });
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 5, true, false, (e, level) -> this.distanceToSqr(e) < (this.isHidden() ? 3.6 * 3.6 : 16.0 * 16.0)));
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return this.isHidden() ? this.isBaby() ? PEBBLE : BOULDER : super.getDefaultDimensions(pose);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (this.isBaby()) {
            this.youngStep(level);
            return;
        }
        LivingEntity t = alive(this.getTarget());
        if (this.isHidden()) {
            this.yBodyRot = this.yHeadRot = this.getYRot();
            if (t != null) {
                this.setHidden(false);
                this.start(WAKE);
                this.sound(ModSounds.STONELODGER_WAKE.get(), 1.8F, 1.0F);
            }
            return;
        }
        this.bored = t == null && this.act() == NONE ? this.bored + 1 : 0;
        if (this.bored > 240 && this.onGround()) {
            this.setHidden(true);
            this.dust(level, 0.8, 40);
            this.sound(ModSounds.STONELODGER_DIG.get(), 1.2F, 1.0F);
            this.bored = 0;
        }
    }

    /** The young do not fight: when somebody comes close, when they are hurt, and when a grown one beside them digs in, they pop into their stone. */
    private void youngStep(ServerLevel level) {
        if (this.dares > 0) this.dares--;
        if (this.isHidden()) {
            this.yBodyRot = this.yHeadRot = this.getYRot();
            if (this.shut > 0) this.shut--;
            else if (!this.isUneasy(level)) {
                this.setHidden(false);
                this.dares = 30;
                this.sound(ModSounds.STONELODGER_WAKE.get(), 0.5F, 1.7F);
            } else this.shut = 20;
        } else if (this.dares <= 0 && this.onGround() && this.tickCount % 5 == 0 && this.isUneasy(level)) this.popIn(40);
    }

    private void popIn(int ticks) {
        if (!this.isHidden()) {
            this.breakOff();
            this.setHidden(true);
            this.sound(ModSounds.STONELODGER_RING.get(), 0.6F, 1.5F);
        }
        this.shut = Math.max(this.shut, ticks);
    }

    private boolean isUneasy(ServerLevel level) {
        Player near = level.getNearestPlayer(this.getX(), this.getY(), this.getZ(), 4.5, e -> e instanceof Player p && !p.isSpectator() && !p.isCrouching() && !p.getMainHandItem().is(FOOD) && !p.getOffhandItem().is(FOOD));
        return near != null || !level.getEntitiesOfClass(StonelodgerEntity.class, this.getBoundingBox().inflate(8.0, 4.0, 8.0), c -> !c.isBaby() && c.isHidden()).isEmpty();
    }

    /** At home beside the lava. */
    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return !this.isHidden() && super.isPushable();
    }

    @Override
    protected int choose(LivingEntity target, double gap) {
        return Math.abs(target.getY() - this.getY()) < 4.0 && gap < 1.9 ? this.random.nextInt(3) == 0 ? SHOVE : PINCH : NONE;
    }

    @Override
    protected int strikeAt(int act) {
        return act == PINCH ? 11 : act == SHOVE ? 7 : 6;
    }

    @Override
    protected int length(int act) {
        return act == PINCH ? 24 : act == SHOVE ? 18 : 22;
    }

    @Override
    protected void strike(ServerLevel level, int act) {
        if (act == WAKE) {
            this.dust(level, 1.0, 60);
            this.sweep(level, 1.6, -1.0, 0.4F, 0.7, 0.35);
        } else if (act == PINCH) {
            this.sound(ModSounds.STONELODGER_SNAP.get(), 1.4F, 1.0F);
            this.sweep(level, 2.5, 0.4, 1.0F, 0.2, 0.1);
        } else {
            this.sound(ModSounds.CRAB_SHOVE.get(), 1.3F, 0.9F);
            this.sweep(level, 2.0, 0.3, 0.6F, 0.9, 0.3);
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (this.isHidden() && !source.is(DamageTypeTags.BYPASSES_ARMOR)) {
            if (source.getEntity() instanceof LivingEntity e && this.canAttack(e)) this.setTarget(e);
            this.sound(ModSounds.STONELODGER_RING.get(), 1.2F, 1.0F);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()), this.getX(), this.getY() + 1.0, this.getZ(), 14, 0.6, 0.5, 0.6, 0.1);
            damage *= 0.15F;
        }
        boolean hurt = super.hurtServer(level, source, damage);
        if (hurt && this.isBaby() && this.isAlive()) this.popIn(100);
        return hurt;
    }

    @Override
    protected void stepped() {
        this.level().playLocalSound(this.getX(), this.getY(), this.getZ(), ModSounds.STONELODGER_STEP.get(), this.getSoundSource(), this.isBaby() ? 0.15F : 0.45F, (this.isBaby() ? 1.5F : 0.9F) + this.random.nextFloat() * 0.2F, false);
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return this.isHidden() ? null : ModSounds.STONELODGER_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.STONELODGER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.STONELODGER_DEATH.get();
    }
}
