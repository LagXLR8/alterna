package com.huwng.alterna.entity.fly;

import com.huwng.alterna.entity.ModEntities;
import com.huwng.alterna.sound.ModSounds;
import com.huwng.alterna.worldgen.RimstoneGrove;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Atomic Dragonfly: a big red mother with a clear, glowing sac of eggs on her back. She minds her own business. Hurt her while
 * the sac is full and the brood hatches at once and goes for whoever did it, while she gets out of reach.
 */
public class AtomicDragonflyEntity extends DragonflyEntity {
    private static final EntityDataAccessor<Integer> DATA_EGGS = SynchedEntityData.defineId(AtomicDragonflyEntity.class, EntityDataSerializers.INT);
    public static final int FULL = 10;
    /** Ticks for one egg to grow back. */
    private static final int LAY_TIME = 260;
    private int lay;
    private int flee;
    private @Nullable Vec3 from;

    public AtomicDragonflyEntity(EntityType<? extends AtomicDragonflyEntity> type, Level level) {
        super(type, level);
        this.xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 40.0).add(Attributes.ARMOR, 4.0).add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.FOLLOW_RANGE, 32.0).add(Attributes.KNOCKBACK_RESISTANCE, 0.3);
    }

    public static boolean canSpawn(EntityType<AtomicDragonflyEntity> type, LevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        return level.getBlockState(pos).isAir() && level.getBlockState(pos.above()).isAir() && level.getBiome(pos).is(RimstoneGrove.BIOME) && nearWater(level, pos);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_EGGS, FULL);
    }

    public int eggs() {
        return this.entityData.get(DATA_EGGS);
    }

    @Override
    protected double thrust() {
        return this.flee > 0 ? 0.10 : 0.075;
    }

    @Override
    protected double reach() {
        return 12.0;
    }

    @Override
    public float wingSpeed() {
        return 1.9F;
    }

    @Override
    protected @Nullable Vec3 urgent() {
        if (this.flee <= 0 || this.from == null || this.spot != null) return null;
        Vec3 away = this.position().subtract(this.from).multiply(1.0, 0.0, 1.0);
        away = away.lengthSqr() < 0.01 ? new Vec3(1.0, 0.0, 0.0) : away.normalize();
        for (int i = 0; i < 8; i++) {
            Vec3 to = this.position().add(away.yRot((this.random.nextFloat() - 0.5F) * (0.8F + i * 0.4F)).scale(8.0));
            // up at first, then level: she must not climb out of the grove
            int deep = this.above((ServerLevel) this.level(), BlockPos.containing(to));
            to = to.add(0.0, Math.clamp(7 - deep, -3, 3), 0.0);
            if (this.open(this.level(), to)) return to;
        }
        return null;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (this.flee > 0) this.flee--;
        if (this.eggs() < FULL && this.flee == 0 && ++this.lay >= LAY_TIME) {
            this.lay = 0;
            this.entityData.set(DATA_EGGS, this.eggs() + 1);
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        boolean hurt = super.hurtServer(level, source, damage);
        if (!hurt) return false;
        this.flee = 100;
        if (!this.hasHome()) this.setHomeTo(this.blockPosition(), 24);
        this.setPerched(false);
        this.arrive();
        this.wait = 0;
        LivingEntity by = source.getEntity() instanceof LivingEntity e ? e : null;
        this.from = by == null ? this.position() : by.position();
        if (by != null && !(by instanceof DragonflyEntity) && this.eggs() >= 4 && this.canAttack(by)) this.hatch(level, by);
        return true;
    }

    private void hatch(ServerLevel level, LivingEntity at) {
        int brood = Math.min(6, this.eggs() / 2);
        this.entityData.set(DATA_EGGS, 0);
        this.lay = -400;
        this.playSound(ModSounds.ATOMIC_DRAGONFLY_HATCH.get(), 2.0F, 1.0F);
        level.sendParticles(ParticleTypes.GLOW, this.getX(), this.getY() + 1.2, this.getZ(), 30, 0.5, 0.4, 0.5, 0.1);
        for (int i = 0; i < brood; i++) {
            RiftDarterEntity d = ModEntities.RIFT_DARTER.get().create(level, EntitySpawnReason.MOB_SUMMONED);
            if (d == null) continue;
            double a = Math.PI * 2 * i / brood;
            d.snapTo(this.getX() + Math.cos(a) * 0.5, this.getY() + 1.0, this.getZ() + Math.sin(a) * 0.5, this.random.nextFloat() * 360.0F, 0.0F);
            d.setDeltaMovement(Math.cos(a) * 0.35, 0.25, Math.sin(a) * 0.35);
            level.addFreshEntity(d);
            d.sendAfter(at);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide()) return;
        this.eggAnim.to(this.eggs() / (float) FULL, 0.12F);
        if (this.eggs() > 3 && this.random.nextInt(14) == 0) this.level().addParticle(ParticleTypes.GLOW, this.getRandomX(0.6), this.getY() + 1.0 + this.random.nextDouble() * 0.5, this.getRandomZ(0.6), 0.0, 0.0, 0.0);
    }

    @Override
    public boolean removeWhenFarAway(double distSqr) {
        return false;
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return this.isPerched() ? null : ModSounds.ATOMIC_DRAGONFLY_AMBIENT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 110;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.DRAGONFLY_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.DRAGONFLY_DEATH.get();
    }

    @Override
    public float getVoicePitch() {
        return 0.65F + this.random.nextFloat() * 0.1F;
    }

    @Override
    protected float getSoundVolume() {
        return 1.3F;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("eggs", this.eggs());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.entityData.set(DATA_EGGS, input.getIntOr("eggs", FULL));
    }
}
