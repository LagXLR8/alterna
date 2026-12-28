package com.huwng.alterna.entity.fly;

import com.huwng.alterna.block.ModBlocks;
import com.huwng.alterna.sound.ModSounds;
import com.huwng.alterna.worldgen.RimstoneGrove;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Rift Darter: small, green, golden-eyed, in loose swarms over water. Harmless and easily caught in a bottle - unless its
 * mother, an Atomic Dragonfly, has just been hurt.
 */
public class RiftDarterEntity extends DragonflyEntity {
    private static final EntityDataAccessor<Boolean> DATA_ANGRY = SynchedEntityData.defineId(RiftDarterEntity.class, EntityDataSerializers.BOOLEAN);
    private int anger;
    private int sting;
    private boolean caught;

    public RiftDarterEntity(EntityType<? extends RiftDarterEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 5.0).add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.ATTACK_DAMAGE, 2.0).add(Attributes.FOLLOW_RANGE, 24.0);
    }

    public static boolean canSpawn(EntityType<RiftDarterEntity> type, LevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        return level.getBlockState(pos).isAir() && level.getBiome(pos).is(RimstoneGrove.BIOME) && nearWater(level, pos);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ANGRY, false);
    }

    public boolean isAngry() {
        return this.entityData.get(DATA_ANGRY);
    }

    /** Hatched to defend its mother. */
    public void sendAfter(LivingEntity target) {
        this.setTarget(target);
        this.anger = 500 + this.random.nextInt(200);
        this.entityData.set(DATA_ANGRY, true);
    }

    @Override
    protected double thrust() {
        return this.isAngry() ? 0.085 : 0.07;
    }

    @Override
    protected double reach() {
        return 7.0;
    }

    @Override
    public float wingSpeed() {
        return 2.7F;
    }

    @Override
    protected @Nullable Vec3 urgent() {
        LivingEntity target = this.getTarget();
        if (target == null) return null;
        // it does not stop at the target but shoots past, turns and comes again
        return this.sting > 0 ? target.getEyePosition().add(Math.cos(this.getId() * 2.4 + this.tickCount * 0.12) * 3.5, 1.8, Math.sin(this.getId() * 2.4 + this.tickCount * 0.12) * 3.5) : target.getEyePosition().add(0.0, -0.3, 0.0);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        if (this.sting > 0) this.sting--;
        if (this.anger > 0 && --this.anger == 0 || this.getTarget() != null && (!this.getTarget().isAlive() || !this.canAttack(this.getTarget()) || this.distanceToSqr(this.getTarget()) > 32 * 32)) {
            this.anger = 0;
            this.setTarget(null);
            this.entityData.set(DATA_ANGRY, false);
        }
        super.customServerAiStep(level);
        LivingEntity target = this.getTarget();
        if (target != null && this.sting == 0 && this.getBoundingBox().inflate(0.35).intersects(target.getBoundingBox())) {
            target.hurtServer(level, this.damageSources().mobAttack(this), (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE));
            this.playSound(ModSounds.DRAGONFLY_BITE.get(), 0.8F, 1.5F);
            this.sting = 24 + this.random.nextInt(20);
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        boolean hurt = super.hurtServer(level, source, damage);
        if (hurt) {
            this.setPerched(false);
            this.arrive();
            this.wait = 0;
        }
        return hurt;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(Items.GLASS_BOTTLE) || this.isAngry() || !this.isAlive()) return super.mobInteract(player, hand);
        if (!this.level().isClientSide()) {
            this.playSound(SoundEvents.BOTTLE_FILL_DRAGONBREATH, 1.0F, 1.2F);
            player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(ModBlocks.DARTER_JAR.get())));
            this.discard();
        }
        return InteractionResult.SUCCESS;
    }

    /** Let out of a jar: it stays around. */
    public void setCaught() {
        this.caught = true;
        this.setPersistenceRequired();
    }

    @Override
    public boolean removeWhenFarAway(double distSqr) {
        return !this.caught && !this.hasCustomName();
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return this.isPerched() ? null : ModSounds.RIFT_DARTER_AMBIENT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;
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
        return 1.35F + this.random.nextFloat() * 0.2F;
    }

    @Override
    protected float getSoundVolume() {
        return 0.45F;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("caught", this.caught);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.caught = input.getBooleanOr("caught", false);
    }
}
