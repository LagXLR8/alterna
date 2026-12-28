package com.huwng.alterna.entity.fish;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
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
 * Lanternmaw: 3.5-block golden anglerfish. Lies still near the bottom with its glowing lure dangling;
 * anything that swims within reach gets a sudden lunge and snap of the jaws.
 */
public class LanternmawEntity extends AbstractFish implements SwimAnim.Holder {
    private static final EntityDataAccessor<Integer> SNAP = SynchedEntityData.defineId(LanternmawEntity.class, EntityDataSerializers.INT);
    private final SwimAnim swimAnim = new SwimAnim();
    private int snapCooldown;

    public LanternmawEntity(EntityType<? extends LanternmawEntity> type, Level level) {
        super(type, level);
        this.moveControl = new BaySwimMoveControl(this, 4.5F, 12.0F, 0.07F);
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
        return AbstractFish.createAttributes().add(Attributes.MAX_HEALTH, 30.0).add(Attributes.MOVEMENT_SPEED, 0.8)
                .add(Attributes.ATTACK_DAMAGE, 7.0).add(Attributes.KNOCKBACK_RESISTANCE, 0.6);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SNAP, 0);
    }

    /** Ticks left of the jaw-snap animation (0 = mouth closed, lure out). */
    public int getSnap() {
        return this.entityData.get(SNAP);
    }

    @Override
    protected void registerGoals() {
        // an ambush hunter: drifts slowly along the bottom between ambush spots, never flees
        this.goalSelector.addGoal(5, new BayCruiseGoal(this, 0.8, 5, 12, 1));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide() || !(this.level() instanceof ServerLevel sl)) return;
        if (this.getSnap() > 0) this.entityData.set(SNAP, this.getSnap() - 1);
        if (this.snapCooldown > 0) { this.snapCooldown--; return; }
        // hover in place, sinking gently
        if (this.isInWater()) this.setDeltaMovement(this.getDeltaMovement().multiply(0.985, 0.95, 0.985));
        LivingEntity prey = null;
        double best = 4.0 * 4.0;
        for (LivingEntity e : this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(4.0),
                e -> e != this && e.isAlive() && !(e instanceof LanternmawEntity)
                        && !(e instanceof Player p && (p.isCreative() || p.isSpectator())))) {
            double d = this.distanceToSqr(e);
            if (d < best) { best = d; prey = e; }
        }
        if (prey != null) {
            Vec3 dir = prey.position().subtract(this.position()).normalize();
            this.setYRot((float) (Math.atan2(-dir.x, dir.z) * 180.0 / Math.PI));
            this.yBodyRot = this.getYRot();
            this.setDeltaMovement(dir.scale(0.9));
            this.entityData.set(SNAP, 10);
            this.playSound(com.huwng.alterna.sound.ModSounds.LANTERNMAW_SNAP.get(), 1.2F, 0.9F + this.random.nextFloat() * 0.2F);
            if (this.distanceToSqr(prey) < 3.5 * 3.5) this.doHurtTarget(sl, prey);
            this.snapCooldown = 40;
        }
    }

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
        return 1;
    }

    @Override protected SoundEvent getAmbientSound() { return com.huwng.alterna.sound.ModSounds.LANTERNMAW_AMBIENT.get(); }
    @Override protected SoundEvent getDeathSound() { return com.huwng.alterna.sound.ModSounds.LANTERNMAW_DEATH.get(); }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return com.huwng.alterna.sound.ModSounds.LANTERNMAW_HURT.get(); }
    @Override protected SoundEvent getFlopSound() { return com.huwng.alterna.sound.ModSounds.BAY_FISH_HEAVY_FLOP.get(); }
    @Override protected float getSoundVolume() { return 0.8F; }
    @Override public int getAmbientSoundInterval() { return 240; }
}
