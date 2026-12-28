package com.huwng.alterna.entity.crab;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.sound.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.jspecify.annotations.Nullable;

/** A small hermit crab of the beaches. Startled, it is gone into its shell. Given kelp or seagrass, it hands over something it has found. */
public class HermitCrabEntity extends CrabEntity {
    public static final int SHELLS = 3;
    public static final ResourceKey<LootTable> GIFTS = ResourceKey.create(Registries.LOOT_TABLE, Alterna.id("gameplay/hermit_crab_gift"));
    private static final byte EVENT_THANKS = 72;
    private static final EntityDataAccessor<Byte> DATA_SHELL = SynchedEntityData.defineId(HermitCrabEntity.class, EntityDataSerializers.BYTE);
    private int shut, giftIn;

    public HermitCrabEntity(EntityType<? extends HermitCrabEntity> type, Level level) {
        super(type, level, CrabShapes.HERMIT_CRAB);
        this.xpReward = 1;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 8.0).add(Attributes.ARMOR, 4.0).add(Attributes.ATTACK_DAMAGE, 1.0).add(Attributes.MOVEMENT_SPEED, 0.16)
                .add(Attributes.TEMPT_RANGE, 8.0).add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1.0).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SHELL, (byte) 0);
    }

    public static boolean likes(ItemStack s) {
        return s.is(Items.KELP) || s.is(Items.SEAGRASS) || s.is(Items.DRIED_KELP);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(2, new TemptGoal(this, 1.2, HermitCrabEntity::likes, false));
        this.goalSelector.addGoal(5, new RandomStrollGoal(this, 0.9, 60));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData group) {
        this.entityData.set(DATA_SHELL, (byte) this.random.nextInt(SHELLS));
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    public int shell() {
        return Mth.clamp(this.entityData.get(DATA_SHELL), 0, SHELLS - 1);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (this.giftIn > 0) this.giftIn--;
        if (this.tickCount % 5 == 0) {
            Player p = level.getNearestPlayer(this, 3.5);
            if (p != null && p.isSprinting() && !p.isCreative()) this.shut = Math.max(this.shut, 60 + this.random.nextInt(40));
        }
        if (this.shut > 0) {
            this.shut--;
            this.getNavigation().stop();
        }
        if (this.isHidden() != this.shut > 0) {
            this.setHidden(this.shut > 0);
            this.sound(ModSounds.HERMIT_CRAB_SHUT.get(), 0.8F, this.shut > 0 ? 1.0F : 1.3F);
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        boolean shell = this.isHidden() && !source.is(DamageTypeTags.BYPASSES_ARMOR);
        if (!super.hurtServer(level, source, shell ? damage * 0.25F : damage)) return false;
        this.shut = 120;
        return true;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!likes(stack) || this.isHidden()) return super.mobInteract(player, hand);
        if (this.level() instanceof ServerLevel level) {
            stack.consume(1, player);
            this.heal(4.0F);
            this.setPersistenceRequired();
            this.sound(SoundEvents.GENERIC_EAT.value(), 0.6F, 1.6F);
            level.broadcastEntityEvent(this, EVENT_THANKS);
            if (this.giftIn == 0) {
                this.giftIn = 6000;
                LootParams with = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, this.position()).withParameter(LootContextParams.THIS_ENTITY, this).create(LootContextParamSets.GIFT);
                for (ItemStack found : level.getServer().reloadableRegistries().getLootTable(GIFTS).getRandomItems(with)) this.spawnAtLocation(level, found);
                this.sound(SoundEvents.ITEM_PICKUP, 0.5F, 0.8F);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_THANKS) for (int i = 0; i < 5; i++) this.level().addParticle(ParticleTypes.HEART, this.getRandomX(1.0), this.getRandomY() + 0.4, this.getRandomZ(1.0), 0.0, 0.02, 0.0);
        else super.handleEntityEvent(id);
    }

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
    protected @Nullable SoundEvent getAmbientSound() {
        return this.isHidden() ? null : ModSounds.CRAB_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.CRAB_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.CRAB_DEATH.get();
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 1.6F;
    }

    @Override
    protected float getSoundVolume() {
        return 0.5F;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("Shell", this.shell());
        output.putInt("GiftIn", this.giftIn);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.entityData.set(DATA_SHELL, (byte) Mth.clamp(input.getIntOr("Shell", 0), 0, SHELLS - 1));
        this.giftIn = input.getIntOr("GiftIn", 0);
    }
}
