package com.huwng.alterna.entity.wild;

import com.huwng.alterna.entity.crab.CrabEntity;
import com.huwng.alterna.entity.crab.CrabShapes;
import com.huwng.alterna.sound.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Lobster: walks forwards, flees backwards, with a flick of its tail. Brown, sometimes red, very seldom blue. */
public class LobsterEntity extends CrabEntity {
    /** The tail beats once. */
    public static final int FLICK = SHOVE;
    private static final EntityDataAccessor<Byte> DATA_COAT = SynchedEntityData.defineId(LobsterEntity.class, EntityDataSerializers.BYTE);
    private int calm;

    public LobsterEntity(EntityType<? extends LobsterEntity> type, Level level) {
        super(type, level, CrabShapes.LOBSTER);
        this.xpReward = 1;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 8.0).add(Attributes.ARMOR, 3.0).add(Attributes.ATTACK_DAMAGE, 1.0).add(Attributes.MOVEMENT_SPEED, 0.17)
                .add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1.0).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COAT, (byte) 0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.5));
        this.goalSelector.addGoal(5, new RandomStrollGoal(this, 0.9, 60));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    protected boolean walksSideways() {
        return false;
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData group) {
        float f = this.random.nextFloat();
        this.entityData.set(DATA_COAT, (byte) (f < 0.04F ? 2 : f < 0.34F ? 1 : 0));
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    /** 0 brown, 1 red, 2 blue. */
    public int coat() {
        return Mth.clamp(this.entityData.get(DATA_COAT), 0, 2);
    }

    private void flick(@Nullable Vec3 from) {
        if (!this.isInWater() || !this.start(FLICK)) return;
        this.calm = 50;
        if (from != null) {
            float yaw = (float) (Mth.atan2(from.z - this.getZ(), from.x - this.getX()) * Mth.RAD_TO_DEG) - 90.0F;
            this.setYRot(yaw);
            this.yBodyRot = this.yHeadRot = yaw;
        }
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (this.calm > 0) this.calm--;
        else if (this.tickCount % 4 == 0) {
            Player p = level.getNearestPlayer(this, 3.2);
            if (p != null && !p.isCreative() && !p.isCrouching() && p.getKnownMovement().lengthSqr() > 0.012) this.flick(p.position());
        }
    }

    @Override
    protected void strike(ServerLevel level, int act) {
        Vec3 back = Vec3.directionFromRotation(0.0F, this.getYRot()).scale(-0.95);
        this.setDeltaMovement(back.x, 0.34, back.z);
        level.sendParticles(ParticleTypes.BUBBLE, this.getX(), this.getY() + 0.3, this.getZ(), 14, 0.3, 0.15, 0.3, 0.1);
        this.sound(ModSounds.LOBSTER_FLICK.get(), 0.8F, 1.2F);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (!super.hurtServer(level, source, damage)) return false;
        this.flick(source.getSourcePosition());
        return true;
    }

    @Override
    protected int choose(LivingEntity target, double gap) {
        return NONE;
    }

    @Override
    protected int strikeAt(int act) {
        return 2;
    }

    @Override
    protected int length(int act) {
        return 12;
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return ModSounds.LOBSTER_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.LOBSTER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.LOBSTER_DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.6F;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("Coat", this.coat());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.entityData.set(DATA_COAT, (byte) Mth.clamp(input.getIntOr("Coat", 0), 0, 2));
    }
}
