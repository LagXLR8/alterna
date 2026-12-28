package com.huwng.alterna.entity.crab;

import com.huwng.alterna.entity.BodyPart;
import com.huwng.alterna.sound.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** Stiltcrab: a small body high up on eight long legs, wandering over the sea floor and picking at it. Harmless; one can swim right through between its legs. */
public class StiltcrabEntity extends CrabEntity {
    public StiltcrabEntity(EntityType<? extends StiltcrabEntity> type, Level level) {
        super(type, level, CrabShapes.STILTCRAB);
        this.xpReward = 5;
    }

    private static final Young YOUNG = new Young(CrabShapes.STILTCRAB_BABY, EntityDimensions.scalable(0.75F, 1.3F).withEyeHeight(1.0F));

    @Override
    protected Young young() {
        return YOUNG;
    }

    @Override
    protected boolean breeds() {
        return true;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes().add(Attributes.TEMPT_RANGE, 10.0).add(Attributes.MAX_HEALTH, 34.0).add(Attributes.ARMOR, 4.0).add(Attributes.ATTACK_DAMAGE, 3.0).add(Attributes.MOVEMENT_SPEED, 0.19)
                .add(Attributes.FOLLOW_RANGE, 20.0).add(Attributes.KNOCKBACK_RESISTANCE, 0.7).add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1.0).add(Attributes.STEP_HEIGHT, 2.1);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.7));
        this.goalSelector.addGoal(5, new RandomStrollGoal(this, 0.85, 70));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10.0F));
    }

    @Override
    protected BodyPart[] makeParts() {
        return new BodyPart[]{new BodyPart(this, 1.9F, 1.2F)};
    }

    @Override
    protected void moveParts(BodyPart[] parts, float yaw) {
        parts[0].follow(yaw, 0.0, 3.3);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected int choose(LivingEntity target, double gap) {
        return NONE;
    }

    @Override
    protected int strikeAt(int act) {
        return 8;
    }

    @Override
    protected int length(int act) {
        return 18;
    }

    @Override
    protected void strike(ServerLevel level, int act) {
        this.sound(ModSounds.STILTCRAB_SNAP.get(), 1.0F, 1.0F);
        this.sweep(level, 2.4, -1.0, 1.0F, 0.4, 0.15);
    }

    /** One warning nip at whoever hurt it, then it makes off. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (!super.hurtServer(level, source, damage)) return false;
        if (this.isAlive() && source.getEntity() instanceof LivingEntity e && gap(this, e) < 2.6 && this.random.nextInt(3) == 0) {
            this.faceTo(e, 180.0F);
            this.start(PINCH);
        }
        return true;
    }

    @Override
    protected void stepped() {
        this.level().playLocalSound(this.getX(), this.getY(), this.getZ(), ModSounds.STILTCRAB_STEP.get(), this.getSoundSource(), this.isBaby() ? 0.15F : 0.35F, (this.isBaby() ? 1.5F : 0.9F) + this.random.nextFloat() * 0.2F, false);
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return ModSounds.STILTCRAB_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.STILTCRAB_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.STILTCRAB_DEATH.get();
    }
}
