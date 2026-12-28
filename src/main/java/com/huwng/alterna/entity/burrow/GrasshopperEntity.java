package com.huwng.alterna.entity.burrow;

import com.huwng.alterna.entity.Ease;
import com.huwng.alterna.entity.ModEntities;
import com.huwng.alterna.sound.ModSounds;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Grasshopper, in two sizes. It never walks: it sits, chirps, and leaps, away from anybody who comes close. The big one is
 * harmless as long as it is left alone; hit it and it kicks before it jumps.
 */
public class GrasshopperEntity extends Animal {
    private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(GrasshopperEntity.class, EntityDataSerializers.INT);
    private static final byte EVENT_LEAP = 70, EVENT_KICK = 71;

    /** Client only. */
    public final Ease airAnim = new Ease(), pitchAnim = new Ease(), kickAnim = new Ease();
    private int leapTicks, kickTicks;

    public GrasshopperEntity(EntityType<? extends GrasshopperEntity> type, Level level) {
        super(type, level);
        this.xpReward = this.giant() ? 2 : 0;
    }

    public static AttributeSupplier.Builder createAttributes(double health, double kick) {
        return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, health).add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.ATTACK_DAMAGE, kick).add(Attributes.ATTACK_KNOCKBACK, 1.2);
    }

    public static boolean canSpawn(EntityType<GrasshopperEntity> type, LevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        BlockState under = level.getBlockState(pos.below());
        return (under.is(BlockTags.DIRT) || under.is(BlockTags.ANIMALS_SPAWNABLE_ON)) && level.getRawBrightness(pos, 0) > 7;
    }

    public final boolean giant() {
        return this.getType() == ModEntities.GIANT_GRASSHOPPER.get();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_VARIANT, 0);
    }

    public int variant() {
        return this.entityData.get(DATA_VARIANT) & 1;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new LeapGoal(this));
    }

    /** Off in this direction, if there is somewhere to land. */
    private boolean leap(float yaw, boolean hard) {
        double along = (this.giant() ? 0.62 : 0.34) * (hard ? 1.35 : 0.7 + this.random.nextDouble() * 0.4), up = (this.giant() ? 0.66 : 0.42) * (hard ? 1.15 : 0.8 + this.random.nextDouble() * 0.3);
        double x = -Mth.sin(yaw * Mth.DEG_TO_RAD), z = Mth.cos(yaw * Mth.DEG_TO_RAD), air = up * 25.0, far = along * (1.0 - Math.pow(0.91, air)) / 0.09;
        if (!this.landing(this.getX() + x * far, this.getZ() + z * far)) return false;
        this.setYRot(yaw);
        this.yBodyRot = this.yHeadRot = yaw;
        this.setDeltaMovement(x * along, up, z * along);
        this.needsSync = true;
        this.level().broadcastEntityEvent(this, EVENT_LEAP);
        this.playSound(ModSounds.GRASSHOPPER_HOP.get(), this.giant() ? 0.7F : 0.25F, (this.giant() ? 0.7F : 1.3F) + this.random.nextFloat() * 0.2F);
        return true;
    }

    private boolean landing(double x, double z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, this.getY() + 2.0, z);
        if (!this.level().isLoaded(p)) return false;
        for (int i = 0; i < 8; i++, p.move(0, -1, 0)) {
            BlockState s = this.level().getBlockState(p);
            if (!s.getFluidState().isEmpty()) return false;
            if (!s.getCollisionShape(this.level(), p).isEmpty()) return i > 0;
        }
        return false;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (!super.hurtServer(level, source, damage)) return false;
        if (this.isAlive() && source.getDirectEntity() instanceof LivingEntity by) {
            float away = (float) (Mth.atan2(this.getZ() - by.getZ(), this.getX() - by.getX()) * Mth.RAD_TO_DEG) - 90.0F;
            if (this.giant() && this.distanceTo(by) < 3.5F) {
                // both hind legs, from behind
                this.setYRot(away);
                this.yBodyRot = this.yHeadRot = away;
                level.broadcastEntityEvent(this, EVENT_KICK);
                this.doHurtTarget(level, by);
            }
            if (!this.leap(away, true)) this.leap(away + (this.random.nextBoolean() ? 70.0F : -70.0F), true);
        }
        return true;
    }

    @Override
    public boolean causeFallDamage(double distance, float factor, DamageSource source) {
        return false;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide()) return;
        if (this.leapTicks > 0) this.leapTicks--;
        if (this.kickTicks > 0) this.kickTicks--;
        boolean air = !this.onGround() && !this.isInWater();
        this.airAnim.to(air || this.leapTicks > 0 ? 1.0F : 0.0F, air ? 0.7F : 0.35F);
        this.pitchAnim.to(air ? (float) Math.clamp((this.getY() - this.yo) * 1.6, -0.8, 0.8) : 0.0F, 0.5F);
        this.kickAnim.to(this.kickTicks > 0 ? 1.0F : 0.0F, 0.7F);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_LEAP) this.leapTicks = 3;
        else if (id == EVENT_KICK) this.kickTicks = 6;
        else super.handleEntityEvent(id);
    }

    /** Small ones come and go like the bats do. */
    @Override
    public boolean removeWhenFarAway(double distance) {
        return !this.giant();
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Override
    public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return null;
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData group) {
        this.entityData.set(DATA_VARIANT, level.getRandom().nextInt(4) == 0 ? 1 : 0);
        // there are no young ones
        return super.finalizeSpawn(level, difficulty, reason, group == null ? new AgeableMobGroupData(false) : group);
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return ModSounds.GRASSHOPPER_CHIRP.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return this.level().isDarkOutside() ? 160 : 320;
    }

    @Override
    public float getVoicePitch() {
        return (this.giant() ? 0.6F : 1.05F) + this.random.nextFloat() * 0.15F;
    }

    @Override
    protected float getSoundVolume() {
        return this.giant() ? 0.8F : 0.4F;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.GRASSHOPPER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.GRASSHOPPER_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {}

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("variant", this.variant());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.entityData.set(DATA_VARIANT, input.getIntOr("variant", 0));
    }

    private static final class LeapGoal extends Goal {
        private final GrasshopperEntity bug;
        private int wait = 40;

        LeapGoal(GrasshopperEntity bug) {
            this.bug = bug;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return this.bug.onGround() || this.bug.isInWater();
        }

        @Override
        public void tick() {
            if (this.wait > 0) this.wait--;
            if (!this.bug.onGround() || this.wait > 0 && (this.bug.tickCount & 2) != 0) return;
            RandomSource r = this.bug.getRandom();
            boolean giant = this.bug.giant();
            Player p = this.bug.level().getNearestPlayer(this.bug, giant ? 4.5 : 3.5);
            if (p != null && !p.isCreative() && !p.isSpectator() && !p.isShiftKeyDown()) {
                Vec3 off = this.bug.position().subtract(p.position());
                float away = (float) (Mth.atan2(off.z, off.x) * Mth.RAD_TO_DEG) - 90.0F;
                for (int i = 0; i < 5; i++) if (this.bug.leap(away + (r.nextFloat() - 0.5F) * (40 + i * 60), true)) break;
                this.wait = 8;
            } else if (this.wait == 0) {
                for (int i = 0; i < 4; i++) if (this.bug.leap(this.bug.getYRot() + (r.nextFloat() - 0.5F) * 220.0F, false)) break;
                this.wait = this.adjustedTickDelay((giant ? 90 : 50) + r.nextInt(giant ? 180 : 130));
            }
        }
    }
}
