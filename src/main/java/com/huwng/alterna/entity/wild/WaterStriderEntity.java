package com.huwng.alterna.entity.wild;

import com.huwng.alterna.entity.crab.CrabEntity;
import com.huwng.alterna.entity.crab.CrabShapes;
import com.huwng.alterna.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Water Strider: stands on the water and shoots across it in long glides. Raw fish makes it a friend for good, and a friend
 * may sit on its back. On land it is slow and clumsy.
 */
public class WaterStriderEntity extends CrabEntity {
    private static final byte EVENT_TAMED = 74, EVENT_NOT_YET = 75;
    private static final double GLIDE = 0.945;
    private static final EntityDataAccessor<Boolean> DATA_TAME = SynchedEntityData.defineId(WaterStriderEntity.class, EntityDataSerializers.BOOLEAN);
    private int nextGlide = 20;
    private boolean afloat;

    public WaterStriderEntity(EntityType<? extends WaterStriderEntity> type, Level level) {
        super(type, level, CrabShapes.WATER_STRIDER);
        this.walkOnWater();
        this.xpReward = 2;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 16.0).add(Attributes.ATTACK_DAMAGE, 1.0).add(Attributes.MOVEMENT_SPEED, 0.12).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_TAME, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(5, new RandomStrollGoal(this, 1.0, 40) {
            @Override
            public boolean canUse() {
                return !WaterStriderEntity.this.afloat && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return !WaterStriderEntity.this.afloat && super.canContinueToUse();
            }
        });
    }

    @Override
    protected boolean grazes() {
        return false;
    }

    @Override
    protected boolean isHeavy() {
        return false;
    }

    @Override
    protected boolean walksSideways() {
        return false;
    }

    public boolean isTame() {
        return this.entityData.get(DATA_TAME);
    }

    public boolean isAfloat() {
        return this.afloat;
    }

    // ------------------------------------------------------------------ on the water
    /** Height of open water right under or around its feet, or NaN. */
    private double surface(double x, double z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, this.getY() + 1.4, z);
        for (int i = 0; i < 4; i++) {
            FluidState f = this.level().getFluidState(p);
            if (f.is(FluidTags.WATER)) return this.level().getFluidState(p.above()).isEmpty() ? p.getY() + f.getOwnHeight() : p.getY() + 1.6;
            p.setY(p.getY() - 1);
            if (p.getY() + 1 < this.getY() - 0.6) break;
        }
        return Double.NaN;
    }

    @Override
    public void travel(Vec3 input) {
        double top = this.surface(this.getX(), this.getZ());
        this.afloat = !Double.isNaN(top) && top > this.getY() - 0.45;
        if (!this.afloat) {
            super.travel(input);
            return;
        }
        Vec3 v = this.getDeltaMovement();
        double push = this.getControllingPassenger() == null ? 0.0 : 0.034, yaw = this.getYRot() * Mth.DEG_TO_RAD, sin = Math.sin(yaw), cos = Math.cos(yaw);
        double rise = Mth.clamp((top - this.getY()) * 0.4, -0.25, 0.3);
        this.move(MoverType.SELF, new Vec3(v.x + (input.x * cos - input.z * sin) * push, rise, v.z + (input.z * cos + input.x * sin) * push));
        Vec3 now = new Vec3(v.x + (input.x * cos - input.z * sin) * push, 0.0, v.z + (input.z * cos + input.x * sin) * push);
        this.setDeltaMovement((this.horizontalCollision ? now.scale(0.3) : now).scale(GLIDE));
        this.setOnGround(true);
        this.fallDistance = 0.0;
        this.calculateEntityAnimation(false);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (!this.afloat || this.isVehicle()) return;
        double speed = this.getDeltaMovement().horizontalDistance();
        if (speed > 0.05) {
            this.setYRot(Mth.approachDegrees(this.getYRot(), (float) (Mth.atan2(this.getDeltaMovement().z, this.getDeltaMovement().x) * Mth.RAD_TO_DEG) - 90.0F, 25.0F));
            this.yBodyRot = this.yHeadRot = this.getYRot();
        }
        if (--this.nextGlide > 0) return;
        this.nextGlide = 25 + this.random.nextInt(70);
        for (int i = 0; i < 6; i++) {
            float yaw = this.getYRot() + (this.random.nextFloat() - 0.5F) * (90.0F + i * 50.0F);
            Vec3 way = Vec3.directionFromRotation(0.0F, yaw);
            if (Double.isNaN(this.surface(this.getX() + way.x * 3.0, this.getZ() + way.z * 3.0)) || Double.isNaN(this.surface(this.getX() + way.x * 6.5, this.getZ() + way.z * 6.5))) continue;
            this.glide(way.scale(0.28 + this.random.nextDouble() * 0.16));
            return;
        }
    }

    private void glide(Vec3 v) {
        this.setDeltaMovement(v.x, 0.0, v.z);
        this.sound(ModSounds.WATER_STRIDER_GLIDE.get(), 0.5F, 1.0F);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (!super.hurtServer(level, source, damage)) return false;
        Vec3 from = source.getSourcePosition();
        if (from != null && this.afloat) {
            Vec3 away = this.position().subtract(from).multiply(1.0, 0.0, 1.0);
            if (away.lengthSqr() > 0.01) this.glide(away.normalize().scale(0.6));
            this.nextGlide = 12;
        }
        return true;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide()) return;
        double top = this.surface(this.getX(), this.getZ());
        this.afloat = !Double.isNaN(top) && Math.abs(top - this.getY()) < 0.45;
        double dx = this.getX() - this.xo, dz = this.getZ() - this.zo;
        if (this.afloat && dx * dx + dz * dz > 0.02) for (int i = 0; i < 2; i++)
            this.level().addParticle(ParticleTypes.SPLASH, this.getX() + (this.random.nextDouble() - 0.5) * 3.0, top + 0.05, this.getZ() + (this.random.nextDouble() - 0.5) * 3.0, dx, 0.02, dz);
    }

    // ------------------------------------------------------------------ riding
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(ItemTags.FISHES) && (!this.isTame() || this.getHealth() < this.getMaxHealth())) {
            if (!this.level().isClientSide()) {
                stack.consume(1, player);
                this.heal(5.0F);
                this.sound(SoundEvents.GENERIC_EAT.value(), 0.7F, 1.4F);
                if (!this.isTame() && this.random.nextInt(3) != 0) {
                    this.entityData.set(DATA_TAME, true);
                    this.setPersistenceRequired();
                    this.level().broadcastEntityEvent(this, EVENT_TAMED);
                } else this.level().broadcastEntityEvent(this, this.isTame() ? EVENT_TAMED : EVENT_NOT_YET);
            }
            return InteractionResult.SUCCESS;
        }
        if (this.isTame() && !this.isVehicle() && !player.isSecondaryUseActive()) {
            if (!this.level().isClientSide()) player.startRiding(this);
            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_TAMED || id == EVENT_NOT_YET) for (int i = 0; i < 7; i++) this.level().addParticle(id == EVENT_TAMED ? ParticleTypes.HEART : ParticleTypes.SMOKE, this.getRandomX(1.0), this.getY() + 1.0 + this.random.nextDouble() * 0.6, this.getRandomZ(1.0), 0.0, 0.02, 0.0);
        else super.handleEntityEvent(id);
    }

    @Override
    public @Nullable LivingEntity getControllingPassenger() {
        return this.isTame() && this.getFirstPassenger() instanceof Player p ? p : super.getControllingPassenger();
    }

    @Override
    protected void tickRidden(Player rider, Vec3 input) {
        super.tickRidden(rider, input);
        this.setRot(Mth.approachDegrees(this.getYRot(), rider.getYRot(), 9.0F), rider.getXRot() * 0.5F);
        this.yBodyRot = this.yHeadRot = this.getYRot();
    }

    @Override
    protected Vec3 getRiddenInput(Player rider, Vec3 input) {
        return new Vec3(rider.xxa * 0.4F, 0.0, rider.zza < 0.0F ? rider.zza * 0.4F : rider.zza);
    }

    @Override
    protected float getRiddenSpeed(Player rider) {
        return (float) this.getAttributeValue(Attributes.MOVEMENT_SPEED);
    }

    // ------------------------------------------------------------------ the rest
    @Override
    protected int choose(LivingEntity target, double gap) {
        return NONE;
    }

    @Override
    protected int strikeAt(int act) {
        return 5;
    }

    @Override
    protected int length(int act) {
        return 10;
    }

    @Override
    protected void strike(ServerLevel level, int act) {}

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.WATER_STRIDER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.WATER_STRIDER_DEATH.get();
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("Tame", this.isTame());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.entityData.set(DATA_TAME, input.getBooleanOr("Tame", false));
    }
}
