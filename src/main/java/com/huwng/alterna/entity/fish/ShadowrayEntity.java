package com.huwng.alterna.entity.fish;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.fish.AbstractFish;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Shadowray: black, white-spotted ray about four blocks across with a whip tail. Glides slowly with
 * rippling wings; peaceful, but whips its tail at whatever bumps into or hits it. Sometimes skims out
 * of the water for a moment.
 */
public class ShadowrayEntity extends AbstractFish implements SwimAnim.Holder {
    private final SwimAnim swimAnim = new SwimAnim();
    private int whipCooldown;
    private int leapCooldown = 400;
    private int flapTimer = 20;

    public ShadowrayEntity(EntityType<? extends ShadowrayEntity> type, Level level) {
        super(type, level);
        this.moveControl = new BaySwimMoveControl(this, 3.5F, 18.0F, 0.06F);
        this.lookControl = new FishLookControl(this);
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

    public static AttributeSupplier.Builder createAttributes() {
        return AbstractFish.createAttributes().add(Attributes.MAX_HEALTH, 24.0).add(Attributes.MOVEMENT_SPEED, 1.5)
                .add(Attributes.ATTACK_DAMAGE, 4.0).add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
    }

    @Override
    protected void registerGoals() {
        // no fleeing / panicking: it just cruises
        this.goalSelector.addGoal(4, new BayCruiseGoal(this, 1.0, 12, 28, 3));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide()) return;
        if (this.whipCooldown > 0) this.whipCooldown--;
        if (this.leapCooldown > 0) this.leapCooldown--;
        if (this.isInWater() && this.leapCooldown == 0 && this.random.nextInt(80) == 0) {
            BlockPos up = this.blockPosition().above();
            if (this.level().getBlockState(up).isAir()) {
                Vec3 look = Vec3.directionFromRotation(0, this.getYRot());
                this.setDeltaMovement(look.x * 0.5, 0.45, look.z * 0.5);
                this.leapCooldown = 800 + this.random.nextInt(800);
            }
        }
        if (this.isInWater() && this.getDeltaMovement().horizontalDistanceSqr() > 4.0E-4 && --this.flapTimer <= 0) {
            this.flapTimer = 45 + this.random.nextInt(30);
            this.playSound(com.huwng.alterna.sound.ModSounds.SHADOWRAY_FLAP.get(), 0.7F, 0.85F + this.random.nextFloat() * 0.3F);
        }
        // anything brushing against it gets whipped
        if (this.whipCooldown == 0) {
            for (LivingEntity e : this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(0.4),
                    e -> e != this && !(e instanceof AbstractFish))) {
                this.whip(e);
                break;
            }
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        boolean hurt = super.hurtServer(level, source, damage);
        if (hurt && source.getEntity() instanceof LivingEntity attacker && this.distanceToSqr(attacker) < 36) {
            this.whip(attacker);
        }
        return hurt;
    }

    private void whip(Entity target) {
        if (!(this.level() instanceof ServerLevel sl) || this.whipCooldown > 0) return;
        this.whipCooldown = 30;
        this.doHurtTarget(sl, target);
        Vec3 push = target.position().subtract(this.position()).normalize().scale(0.8);
        target.push(push.x, 0.25, push.z);
        this.playSound(com.huwng.alterna.sound.ModSounds.SHADOWRAY_WHIP.get(), 1.0F, 0.9F + this.random.nextFloat() * 0.2F);
    }

    /** Too big for a bucket. */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        return InteractionResult.PASS;
    }

    @Override
    public ItemStack getBucketItemStack() {
        return new ItemStack(Items.WATER_BUCKET);
    }

    @Override
    public int getMaxSpawnClusterSize() {
        return 2;
    }

    @Override protected SoundEvent getAmbientSound() { return com.huwng.alterna.sound.ModSounds.SHADOWRAY_AMBIENT.get(); }
    @Override protected SoundEvent getDeathSound() { return com.huwng.alterna.sound.ModSounds.SHADOWRAY_DEATH.get(); }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return com.huwng.alterna.sound.ModSounds.SHADOWRAY_HURT.get(); }
    @Override protected SoundEvent getFlopSound() { return com.huwng.alterna.sound.ModSounds.BAY_FISH_HEAVY_FLOP.get(); }
    @Override protected float getSoundVolume() { return 0.8F; }
    /** No per-block swim splashes: the wing beats are played on their own slow rhythm instead. */
    @Override protected void playSwimSound(float volume) { }
    @Override public int getAmbientSoundInterval() { return 160; }
}
