package com.huwng.alterna.entity.burrow;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.entity.Ease;
import com.huwng.alterna.entity.ModEntities;
import com.huwng.alterna.sound.ModSounds;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.entity.animal.feline.Ocelot;
import net.minecraft.world.entity.animal.fox.Fox;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Burrow Cavy: a plump little thing that lives in a herd in the wall of a sinkhole. When one of them takes fright it squeals, and
 * everybody runs for the burrow. Walk up crouching, or with something to eat in hand; one that has been fed is never shy again.
 */
public class CavyEntity extends Animal {
    public static final TagKey<Item> FOOD = TagKey.create(Registries.ITEM, Alterna.id("cavy_food"));
    public static final int VARIANTS = 4, NIBBLING = 1, RESTING = 2;
    private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(CavyEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_DOING = SynchedEntityData.defineId(CavyEntity.class, EntityDataSerializers.INT);

    /** Client only. */
    public final Ease nibbleAnim = new Ease(), restAnim = new Ease(), airAnim = new Ease();
    private int alarmed;
    private boolean trusting;
    private @Nullable Vec3 scare;

    public CavyEntity(EntityType<? extends CavyEntity> type, Level level) {
        super(type, level);
        this.xpReward = 1;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 6.0).add(Attributes.MOVEMENT_SPEED, 0.24);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_VARIANT, 0);
        builder.define(DATA_DOING, 0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new BoltGoal(this));
        this.goalSelector.addGoal(2, new PanicGoal(this, 1.8));
        this.goalSelector.addGoal(3, new BreedGoal(this, 0.9));
        this.goalSelector.addGoal(4, new TemptGoal(this, 1.1, s -> s.is(FOOD), false));
        this.goalSelector.addGoal(5, new FollowParentGoal(this, 1.1));
        this.goalSelector.addGoal(6, new HerdGoal(this));
        this.goalSelector.addGoal(7, new SitStillGoal(this));
        this.goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 7.0F));
        this.goalSelector.addGoal(10, new RandomLookAroundGoal(this));
    }

    public int variant() {
        return Math.floorMod(this.entityData.get(DATA_VARIANT), VARIANTS);
    }

    public void setVariant(int variant) {
        this.entityData.set(DATA_VARIANT, variant);
    }

    public boolean alarmed() {
        return this.alarmed > 0;
    }

    private void doing(int what) {
        this.entityData.set(DATA_DOING, what);
    }

    private List<CavyEntity> herd(double range) {
        return this.level().getEntitiesOfClass(CavyEntity.class, this.getBoundingBox().inflate(range, 6.0, range), c -> c != this && c.isAlive());
    }

    private boolean scaredBy(LivingEntity e) {
        if (!e.isAlive() || e.isInvisible()) return false;
        if (e instanceof Player p) return !this.trusting && !p.isCreative() && !p.isSpectator() && !p.isShiftKeyDown() && !p.getMainHandItem().is(FOOD) && !p.getOffhandItem().is(FOOD);
        return e instanceof Enemy || e instanceof Fox || e instanceof Wolf || e instanceof Cat || e instanceof Ocelot;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (this.alarmed > 0) this.alarmed--;
        if ((this.tickCount + this.getId()) % 10 != 0) return;
        LivingEntity close = null;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(7.0, 3.0, 7.0), this::scaredBy)) {
            if (this.hasLineOfSight(e) && (close == null || this.distanceToSqr(e) < this.distanceToSqr(close))) close = e;
        }
        if (close != null) this.alarm(close.position());
        // now and then one of them just has to jump
        else if (this.alarmed == 0 && this.onGround() && this.entityData.get(DATA_DOING) == 0 && this.random.nextInt(this.isBaby() ? 40 : 110) == 0) {
            this.setDeltaMovement(this.getDeltaMovement().add((this.random.nextDouble() - 0.5) * 0.16, 0.30 + this.random.nextDouble() * 0.08, (this.random.nextDouble() - 0.5) * 0.16));
            this.setYRot(this.getYRot() + (this.random.nextFloat() - 0.5F) * 120.0F);
        }
    }

    /** One squeal is enough for the whole herd. */
    private void alarm(Vec3 from) {
        if (this.alarmed < 20) {
            boolean first = this.alarmed == 0;
            for (CavyEntity c : this.herd(14.0)) if (!c.alarmed() && !c.isNoAi()) {
                c.alarmed = 50 + this.random.nextInt(50);
                c.scare = from;
            }
            if (first) this.playSound(ModSounds.CAVY_ALARM.get(), 1.0F, this.getVoicePitch());
        }
        this.scare = from;
        this.alarmed = 60 + this.random.nextInt(40);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (!super.hurtServer(level, source, damage)) return false;
        if (source.getEntity() instanceof LivingEntity by) {
            this.trusting = false;
            this.alarmed = 0;
            this.alarm(by.position());
        }
        return true;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(FOOD) && !this.trusting && !this.level().isClientSide()) {
            this.trusting = true;
            this.alarmed = 0;
            this.playSound(ModSounds.CAVY_PURR.get(), 0.7F, this.getVoicePitch());
            ((ServerLevel) this.level()).sendParticles(ParticleTypes.HEART, this.getX(), this.getY() + 0.6, this.getZ(), 3, 0.25, 0.15, 0.25, 0.0);
            if (!this.canFallInLove() || this.getAge() != 0) {
                this.usePlayerItem(player, hand, stack);
                return InteractionResult.SUCCESS;
            }
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide()) return;
        int doing = this.entityData.get(DATA_DOING);
        this.nibbleAnim.to(doing == NIBBLING ? 1.0F : 0.0F, 0.3F);
        this.restAnim.to(doing == RESTING ? 1.0F : 0.0F, 0.12F);
        this.airAnim.to(this.onGround() ? 0.0F : (float) Math.clamp((this.getY() - this.yo) * 3.0, -1.0, 1.0), 0.6F);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(FOOD);
    }

    @Override
    public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        CavyEntity young = ModEntities.CAVY.get().create(level, EntitySpawnReason.BREEDING);
        if (young == null) return null;
        young.setVariant(this.random.nextInt(8) == 0 || !(partner instanceof CavyEntity other) ? this.random.nextInt(VARIANTS) : this.random.nextBoolean() ? this.variant() : other.variant());
        young.trusting = true;
        if (this.hasHome()) young.setHomeTo(this.getHomePosition(), 20);
        return young;
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData group) {
        this.setVariant(level.getRandom().nextInt(VARIANTS));
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return this.entityData.get(DATA_DOING) == RESTING ? ModSounds.CAVY_PURR.get() : ModSounds.CAVY_AMBIENT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 260;
    }

    @Override
    protected float getSoundVolume() {
        return 0.5F;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.CAVY_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.CAVY_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.RABBIT_JUMP, 0.05F, 1.7F);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("variant", this.variant());
        output.putBoolean("trusting", this.trusting);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.setVariant(input.getIntOr("variant", 0));
        this.trusting = input.getBooleanOr("trusting", false);
    }

    /** Home as fast as the short legs go; away from whatever it is if home is no better. */
    private static final class BoltGoal extends Goal {
        private final CavyEntity cavy;
        private int wait;

        BoltGoal(CavyEntity cavy) {
            this.cavy = cavy;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return this.cavy.alarmed();
        }

        @Override
        public void start() {
            this.wait = 0;
        }

        @Override
        public void stop() {
            this.cavy.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (this.wait-- > 0 && !this.cavy.getNavigation().isDone()) return;
            this.wait = this.adjustedTickDelay(20);
            Vec3 scare = this.cavy.scare != null ? this.cavy.scare : this.cavy.position();
            if (this.cavy.hasHome()) {
                BlockPos home = this.cavy.getHomePosition();
                Vec3 to = Vec3.atBottomCenterOf(home);
                if (to.distanceTo(scare) > 7.0 && this.cavy.distanceToSqr(to) > 30.0) {
                    this.cavy.getNavigation().moveTo(to.x, to.y, to.z, 1.9);
                    return;
                }
            }
            if (this.cavy.position().distanceTo(scare) > 11.0) return;
            Vec3 away = LandRandomPos.getPosAway(this.cavy, 10, 4, scare);
            if (away != null) this.cavy.getNavigation().moveTo(away.x, away.y, away.z, 1.9);
        }
    }

    /** Nobody likes to be alone; at night they lie down in heaps. */
    private static final class HerdGoal extends Goal {
        private final CavyEntity cavy;
        private @Nullable CavyEntity to;
        private int time;

        HerdGoal(CavyEntity cavy) {
            this.cavy = cavy;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (this.cavy.getRandom().nextInt(reducedTickDelay(40)) != 0) return false;
            double near = this.cavy.level().isDarkOutside() ? 1.2 : 5.0;
            this.to = null;
            double best = 400.0;
            for (CavyEntity c : this.cavy.herd(18.0)) {
                double d = this.cavy.distanceToSqr(c);
                if (d < near * near) return false;
                if (d < best) {
                    best = d;
                    this.to = c;
                }
            }
            return this.to != null;
        }

        @Override
        public void start() {
            this.time = this.adjustedTickDelay(160);
            this.cavy.getNavigation().moveTo(this.to, 1.0);
        }

        @Override
        public boolean canContinueToUse() {
            return this.to != null && this.to.isAlive() && --this.time > 0 && !this.cavy.getNavigation().isDone() && this.cavy.distanceToSqr(this.to) > 1.0;
        }

        @Override
        public void stop() {
            this.to = null;
            this.cavy.getNavigation().stop();
        }
    }

    /** By day a bite of grass, by night a long nap. */
    private static final class SitStillGoal extends Goal {
        private final CavyEntity cavy;
        private int time;

        SitStillGoal(CavyEntity cavy) {
            this.cavy = cavy;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return this.cavy.onGround() && !this.cavy.isInWater() && this.cavy.getRandom().nextInt(reducedTickDelay(this.cavy.level().isDarkOutside() ? 60 : 130)) == 0;
        }

        @Override
        public void start() {
            boolean night = this.cavy.level().isDarkOutside();
            this.cavy.getNavigation().stop();
            this.cavy.doing(night ? RESTING : NIBBLING);
            this.time = this.adjustedTickDelay(night ? 500 + this.cavy.getRandom().nextInt(700) : 50 + this.cavy.getRandom().nextInt(60));
        }

        @Override
        public boolean canContinueToUse() {
            return --this.time > 0 && this.cavy.onGround();
        }

        @Override
        public void stop() {
            this.cavy.doing(0);
        }
    }
}
