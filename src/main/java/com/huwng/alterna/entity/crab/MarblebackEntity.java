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
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import org.jspecify.annotations.Nullable;

/**
 * Marbleback: slow, broad, in a shell like polished stone. It minds its own business. Attacked, it raises both claws like
 * shields, and what comes from in front hardly gets through; it is open while it strikes, and from behind.
 */
public class MarblebackEntity extends CrabEntity {
    private int parried, angry;

    public MarblebackEntity(EntityType<? extends MarblebackEntity> type, Level level) {
        super(type, level, CrabShapes.MARBLEBACK);
        this.xpReward = 8;
    }

    private static final Young YOUNG = new Young(CrabShapes.MARBLEBACK_BABY, EntityDimensions.scalable(0.95F, 0.8F).withEyeHeight(0.6F));

    @Override
    protected Young young() {
        return YOUNG;
    }

    @Override
    protected boolean guardsYoung() {
        return true;
    }

    @Override
    protected boolean breeds() {
        return true;
    }

    @Override
    protected BodyPart[] makeParts() {
        return new BodyPart[]{new BodyPart(this, 2.4F, 0.6F).deck()};
    }

    @Override
    protected void moveParts(BodyPart[] parts, float yaw) {
        parts[0].follow(yaw, -0.15, 1.82);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes().add(Attributes.TEMPT_RANGE, 10.0).add(Attributes.MAX_HEALTH, 60.0).add(Attributes.ARMOR, 12.0).add(Attributes.ATTACK_DAMAGE, 8.0).add(Attributes.MOVEMENT_SPEED, 0.17)
                .add(Attributes.FOLLOW_RANGE, 20.0).add(Attributes.KNOCKBACK_RESISTANCE, 0.9).add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1.0).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new Hunt(this, 1.25));
        this.goalSelector.addGoal(5, new RandomStrollGoal(this, 0.8, 90));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (this.getTarget() == null) this.angry = 0;
        else if (++this.angry > 700) this.setTarget(null);
    }

    @Override
    protected int choose(LivingEntity target, double gap) {
        if (Math.abs(target.getY() - this.getY()) > 2.6) return NONE;
        if (this.parried >= 3 && gap < 2.2) {
            this.parried = 0;
            return SHOVE;
        }
        return gap < 1.7 ? PINCH : NONE;
    }

    @Override
    protected int strikeAt(int act) {
        return act == PINCH ? 13 : 9;
    }

    @Override
    protected int length(int act) {
        return act == PINCH ? 30 : 24;
    }

    @Override
    protected int pause() {
        return 26;
    }

    @Override
    protected void strike(ServerLevel level, int act) {
        if (act == PINCH) {
            this.sound(ModSounds.MARBLEBACK_SNAP.get(), 1.6F, 1.0F);
            this.sweep(level, 2.2, 0.35, 1.0F, 0.1, 0.05);
        } else {
            this.sound(ModSounds.CRAB_SHOVE.get(), 1.6F, 0.75F);
            this.sweep(level, 2.6, 0.1, 0.5F, 1.35, 0.4);
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (this.isAggressive() && this.act() == NONE && !source.is(DamageTypeTags.BYPASSES_ARMOR) && this.fromAhead(source, 0.3)) {
            damage *= 0.2F;
            this.parried++;
            this.sound(ModSounds.MARBLEBACK_PARRY.get(), 1.4F, 1.0F);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CALCITE.defaultBlockState()), this.getX() + this.getLookAngle().x * 1.6, this.getY() + 0.9,
                    this.getZ() + this.getLookAngle().z * 1.6, 12, 0.5, 0.3, 0.5, 0.08);
        }
        return super.hurtServer(level, source, damage);
    }

    @Override
    protected void stepped() {
        this.level().playLocalSound(this.getX(), this.getY(), this.getZ(), ModSounds.MARBLEBACK_STEP.get(), this.getSoundSource(), this.isBaby() ? 0.15F : 0.5F, (this.isBaby() ? 1.5F : 0.9F) + this.random.nextFloat() * 0.2F, false);
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return ModSounds.MARBLEBACK_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.MARBLEBACK_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.MARBLEBACK_DEATH.get();
    }
}
