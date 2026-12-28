package com.huwng.alterna.entity.crab;

import com.huwng.alterna.sound.ModSounds;
import java.util.EnumSet;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Scuttler: one of the crabs a Scuttleraft is made of, on its own. Runs sideways, swims, climbs, pinches.
 * One that was broken off a raft goes looking for it again once things have calmed down, and climbs back on.
 */
public class ScuttlerEntity extends Monster {
    public static final int VARIANTS = 4;
    private static final EntityDataAccessor<Byte> VARIANT = SynchedEntityData.defineId(ScuttlerEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> BODY_SIZE = SynchedEntityData.defineId(ScuttlerEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> CLIMBING = SynchedEntityData.defineId(ScuttlerEntity.class, EntityDataSerializers.BOOLEAN);

    private @Nullable UUID raft;
    private int alone;

    // ---- client, for drawing
    private float legs, legsO, sideways, sidewaysO, snap, snapO;

    public ScuttlerEntity(EntityType<? extends ScuttlerEntity> type, Level level) {
        super(type, level);
        this.xpReward = 2;
        this.setPathfindingMalus(PathType.WATER, 0.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 7.0).add(Attributes.ATTACK_DAMAGE, 2.0).add(Attributes.ARMOR, 3.0)
                .add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.FOLLOW_RANGE, 24.0).add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1.0).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(VARIANT, (byte) 0);
        builder.define(BODY_SIZE, 1.0F);
        builder.define(CLIMBING, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.15, true));
        this.goalSelector.addGoal(2, new BackToRaft());
        this.goalSelector.addGoal(5, new RandomStrollGoal(this, 0.8, 50));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, ScuttleraftEntity.class));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new AmphibiousPathNavigation(this, level);
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData group) {
        this.dress();
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    private void dress() {
        this.entityData.set(VARIANT, (byte) this.random.nextInt(VARIANTS));
        this.entityData.set(BODY_SIZE, 0.95F + this.random.nextFloat() * 0.45F);
    }

    /** Comes loose from a raft, angry at whoever did that. */
    void breakOff(ScuttleraftEntity from, @Nullable LivingEntity foe) {
        this.dress();
        this.raft = from.isDeadOrDying() ? null : from.getUUID();
        if (foe != null) this.setTarget(foe);
    }

    public int variant() {
        return Mth.clamp(this.entityData.get(VARIANT), 0, VARIANTS - 1);
    }

    public float bodySize() {
        return this.entityData.get(BODY_SIZE);
    }

    // ------------------------------------------------------------------ moving
    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            double dx = this.getX() - this.xo, dy = this.getY() - this.yo, dz = this.getZ() - this.zo;
            float speed = (float) Math.min(1.0, Math.sqrt(dx * dx + dy * dy + dz * dz) * 5.0);
            this.legsO = this.legs;
            this.legs += speed * 1.9F + (this.isInWater() && !this.onGround() ? 0.45F : 0.0F);
            // crabs run sideways, but turn to face what they are pinching
            this.sidewaysO = this.sideways;
            this.sideways += ((speed > 0.15F && this.attackAnim == 0.0F && !this.swinging ? 1.0F : 0.0F) - this.sideways) * 0.25F;
            this.snapO = this.snap;
            this.snap += ((this.swinging ? 1.0F : 0.0F) - this.snap) * 0.5F;
        } else this.entityData.set(CLIMBING, this.horizontalCollision && !this.isInWater());
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        LivingEntity target = this.getTarget();
        boolean swim = this.isInWater() && target != null && target.isAlive() && this.distanceToSqr(target) < 24.0 * 24.0;
        if (swim) {
            // no path needed in open water
            Vec3 to = target.getBoundingBox().getCenter().subtract(this.position());
            this.swimAlong(to.normalize(), to.lengthSqr() < 1.0 ? 0.05 : 0.23);
        }
        this.setNoGravity(swim);
        // walls are no obstacle: when no path leads up, straight at it and climb
        if (!swim && target != null && target.isAlive() && this.getNavigation().isDone() && target.getY() > this.getY() + 0.8) {
            double dx = target.getX() - this.getX(), dz = target.getZ() - this.getZ();
            if (dx * dx + dz * dz < 64.0) this.getMoveControl().setWantedPosition(target.getX(), target.getY(), target.getZ(), 1.0);
        }
    }

    private void swimAlong(Vec3 way, double speed) {
        this.setDeltaMovement(this.getDeltaMovement().lerp(way.scale(speed), 0.14));
        this.setYRot(Mth.approachDegrees(this.getYRot(), (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F, 20.0F));
        this.yBodyRot = this.getYRot();
    }

    @Override
    public boolean onClimbable() {
        return this.entityData.get(CLIMBING);
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    /** Swims back to the raft it came from and climbs on. */
    private class BackToRaft extends Goal {
        private @Nullable ScuttleraftEntity home;

        BackToRaft() {
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            ScuttlerEntity crab = ScuttlerEntity.this;
            if (crab.raft == null || crab.getTarget() != null) {
                crab.alone = 0;
                return false;
            }
            if (++crab.alone < 60 || !(crab.level() instanceof ServerLevel level)) return false;
            Entity e = level.getEntity(crab.raft);
            if (!(e instanceof ScuttleraftEntity r) || !r.isAlive()) {
                crab.raft = null;
                return false;
            }
            this.home = r;
            return crab.isInWater() && r.distanceToSqr(crab) < 60.0 * 60.0;
        }

        @Override
        public boolean canContinueToUse() {
            return this.home != null && this.home.isAlive() && ScuttlerEntity.this.getTarget() == null && ScuttlerEntity.this.isInWater();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            Vec3 to = this.home.centre().subtract(ScuttlerEntity.this.position());
            ScuttlerEntity.this.swimAlong(to.normalize(), 0.26);
            if (to.lengthSqr() < 12.0) {
                this.home.takeBack(ScuttlerEntity.this);
                ScuttlerEntity.this.discard();
            }
        }
    }

    // ------------------------------------------------------------------ drawing
    public float legs(float partialTick) {
        return Mth.lerp(partialTick, this.legsO, this.legs);
    }

    /** 0 = facing ahead, 1 = running sideways. */
    public float sideways(float partialTick) {
        return Mth.lerp(partialTick, this.sidewaysO, this.sideways);
    }

    public float snap(float partialTick) {
        return Mth.lerp(partialTick, this.snapO, this.snap);
    }

    // ------------------------------------------------------------------ saving
    @Override
    public void addAdditionalSaveData(ValueOutput tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Variant", this.variant());
        tag.putFloat("BodySize", this.bodySize());
        tag.storeNullable("Raft", UUIDUtil.CODEC, this.raft);
    }

    @Override
    public void readAdditionalSaveData(ValueInput tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(VARIANT, (byte) Mth.clamp(tag.getIntOr("Variant", 0), 0, VARIANTS - 1));
        this.entityData.set(BODY_SIZE, Mth.clamp(tag.getFloatOr("BodySize", 1.0F), 0.5F, 2.0F));
        this.raft = tag.read("Raft", UUIDUtil.CODEC).orElse(null);
    }

    // ------------------------------------------------------------------ sounds
    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return ModSounds.SCUTTLER_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.SCUTTLER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.SCUTTLER_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(ModSounds.SCUTTLER_STEP.get(), 0.35F, 0.9F + this.random.nextFloat() * 0.2F);
    }
}
