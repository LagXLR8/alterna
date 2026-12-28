package com.huwng.alterna.entity.fish;

import com.huwng.alterna.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.fish.AbstractFish;
import net.minecraft.world.entity.animal.fish.AbstractSchoolingFish;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Starglider: dark-blue, white-spotted fish with a needle snout, long striped wing-fins and a banded
 * fan tail; the spots glow at night. Every so often it shoots out of the water and glides on its wings.
 */
public class StargliderEntity extends AbstractSchoolingFish implements SwimAnim.Holder {
    private static final EntityDataAccessor<Boolean> GLIDING = SynchedEntityData.defineId(StargliderEntity.class, EntityDataSerializers.BOOLEAN);
    private final SwimAnim swimAnim = new SwimAnim();
    private int leapCooldown = 200;
    private int glideSoundIn;

    public StargliderEntity(EntityType<? extends StargliderEntity> type, Level level) {
        super(type, level);
        this.moveControl = new BaySwimMoveControl(this, 11.0F, 40.0F, 0.16F);
        this.lookControl = new FishLookControl(this);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return AbstractFish.createAttributes().add(Attributes.MAX_HEALTH, 5.0).add(Attributes.MOVEMENT_SPEED, 2.1);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.removeAllGoals(g -> g instanceof net.minecraft.world.entity.ai.goal.RandomSwimmingGoal);
        this.goalSelector.addGoal(5, new BayCruiseGoal(this, 1.0, 8, 20, 2));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(GLIDING, false);
    }

    public boolean isGliding() {
        return this.entityData.get(GLIDING);
    }

    @Override
    public SwimAnim swimAnim() {
        return this.swimAnim;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) this.swimAnim.tick(this);
    }

    @Override
    public void aiStep() {
        if (!this.level().isClientSide()) {
            if (this.isInWater()) {
                if (this.isGliding()) this.entityData.set(GLIDING, false);
                if (this.leapCooldown > 0) this.leapCooldown--;
                BlockPos up = this.blockPosition().above();
                boolean nearSurface = this.level().getBlockState(up).isAir() || this.level().getBlockState(up.above()).isAir();
                if (this.leapCooldown == 0 && nearSurface && this.random.nextInt(40) == 0) {
                    Vec3 look = Vec3.directionFromRotation(0, this.getYRot());
                    this.setDeltaMovement(look.x * 0.6, 0.55, look.z * 0.6);
                    this.entityData.set(GLIDING, true);
                    this.leapCooldown = 300 + this.random.nextInt(400);
                    this.playSound(com.huwng.alterna.sound.ModSounds.STARGLIDER_LEAP.get(), 1.0F, 0.9F + this.random.nextFloat() * 0.2F);
                    this.glideSoundIn = 6;
                }
            } else if (this.isGliding()) {
                if (this.glideSoundIn > 0 && --this.glideSoundIn == 0) this.playSound(com.huwng.alterna.sound.ModSounds.STARGLIDER_GLIDE.get(), 0.8F, 1.0F);
                // wings out: sink slowly and keep carrying forward
                Vec3 v = this.getDeltaMovement();
                this.setDeltaMovement(v.x * 1.01, Math.max(v.y, -0.06), v.z * 1.01);
                this.fallDistance = 0;
                if (this.onGround()) this.entityData.set(GLIDING, false);
            }
        }
        super.aiStep();
    }

    @Override
    public ItemStack getBucketItemStack() {
        return new ItemStack(ModItems.STARGLIDER_BUCKET.get());
    }

    @Override protected SoundEvent getAmbientSound() { return com.huwng.alterna.sound.ModSounds.STARGLIDER_AMBIENT.get(); }
    @Override protected SoundEvent getDeathSound() { return com.huwng.alterna.sound.ModSounds.STARGLIDER_DEATH.get(); }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return com.huwng.alterna.sound.ModSounds.STARGLIDER_HURT.get(); }
    @Override protected SoundEvent getFlopSound() { return com.huwng.alterna.sound.ModSounds.BAY_FISH_FLOP.get(); }
}
