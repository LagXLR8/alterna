package com.huwng.alterna.entity.ant;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.block.HoneypotNestBlock;
import com.huwng.alterna.block.ModBlocks;
import com.huwng.alterna.entity.Ease;
import com.huwng.alterna.sound.ModSounds;
import java.util.EnumSet;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Honeypot Ant: a small ant dragging a huge bag of glowing honey. It sips from flowers and bushes, fills up, and carries the
 * honey home to the nest. Fed fruit it fills faster, and a full one can be milked into a bottle. Leave the nest alone.
 */
public class HoneypotAntEntity extends Animal {
    public static final TagKey<Item> FOOD = TagKey.create(Registries.ITEM, Alterna.id("honeypot_ant_food"));
    public static final int FULL = 3;
    private static final byte EVENT_BITE = 70, EVENT_FED = 71;
    private static final EntityDataAccessor<Integer> DATA_HONEY = SynchedEntityData.defineId(HoneypotAntEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_SIPPING = SynchedEntityData.defineId(HoneypotAntEntity.class, EntityDataSerializers.BOOLEAN);

    /** Client only. */
    public final Ease honeyAnim = new Ease(), biteAnim = new Ease(), sipAnim = new Ease();
    private int biteTicks, sated, calm, leaking;

    public HoneypotAntEntity(EntityType<? extends HoneypotAntEntity> type, Level level) {
        super(type, level);
        this.xpReward = 2;
        this.sated = this.random.nextInt(400);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 14.0).add(Attributes.ARMOR, 4.0).add(Attributes.MOVEMENT_SPEED, 0.22).add(Attributes.ATTACK_DAMAGE, 3.0).add(Attributes.FOLLOW_RANGE, 24.0).add(Attributes.STEP_HEIGHT, 1.0);
    }

    public static boolean canSpawn(EntityType<HoneypotAntEntity> type, LevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        return level.getBlockState(pos.below()).is(BlockTags.DIRT) || level.getBlockState(pos.below()).is(Blocks.GRASS_BLOCK);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_HONEY, 1);
        builder.define(DATA_SIPPING, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.5, true));
        this.goalSelector.addGoal(2, new TemptGoal(this, 1.1, s -> s.is(FOOD), false));
        this.goalSelector.addGoal(3, new Errand(this, true));
        this.goalSelector.addGoal(4, new Errand(this, false));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
    }

    public int honey() {
        return this.entityData.get(DATA_HONEY);
    }

    public void setHoney(int honey) {
        this.entityData.set(DATA_HONEY, Math.clamp(honey, 0, FULL));
    }

    /** Everyone at home comes out for whoever meddles with the nest. */
    public static void defend(ServerLevel level, BlockPos nest, LivingEntity from) {
        for (HoneypotAntEntity ant : level.getEntitiesOfClass(HoneypotAntEntity.class, new net.minecraft.world.phys.AABB(nest).inflate(20.0, 8.0, 20.0))) {
            if (!ant.canAttack(from)) continue;
            ant.setTarget(from);
            ant.calm = 500;
        }
        level.playSound(null, nest, ModSounds.HONEYPOT_ANT_ANGRY.get(), net.minecraft.sounds.SoundSource.NEUTRAL, 1.6F, 0.9F);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (this.sated > 0) this.sated--;
        if (this.leaking > 0) {
            this.leaking--;
            if (this.leaking % 2 == 0) this.drip(level, ParticleTypes.FALLING_HONEY, 1, 0.0);
        }
        if (this.getTarget() != null && this.calm > 0 && --this.calm == 0) this.setTarget(null);
    }

    /** Honey running out of the bag behind it. */
    private void drip(ServerLevel level, net.minecraft.core.particles.ParticleOptions what, int count, double speed) {
        double back = this.yBodyRot * Math.PI / 180.0, x = this.getX() + Math.sin(back) * 0.55, z = this.getZ() - Math.cos(back) * 0.55;
        level.sendParticles(what, x, this.getY() + 0.45, z, count, 0.28, 0.16, 0.28, speed);
    }

    /** Every blow makes the bag burst a little: honey spurts out, some of what it carried is lost, and it keeps dripping for a while. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (!super.hurtServer(level, source, damage)) return false;
        boolean full = this.honey() > 0;
        this.drip(level, new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, Blocks.HONEY_BLOCK.defaultBlockState()), full ? 18 : 6, 0.1);
        this.drip(level, ParticleTypes.FALLING_HONEY, full ? 10 : 3, 0.0);
        if (full) {
            this.setHoney(this.honey() - 1);
            this.leaking = 50;
            this.playSound(SoundEvents.HONEY_BLOCK_BREAK, 0.9F, 1.1F);
        }
        return true;
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        level.broadcastEntityEvent(this, EVENT_BITE);
        this.playSound(ModSounds.HONEYPOT_ANT_BITE.get(), 1.0F, 1.0F);
        return super.doHurtTarget(level, target);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(FOOD) && this.honey() < FULL && this.getTarget() == null) {
            if (!this.level().isClientSide()) {
                this.usePlayerItem(player, hand, stack);
                this.setHoney(this.honey() + 1);
                this.heal(4.0F);
                this.playSound(SoundEvents.GENERIC_EAT.value(), 0.7F, 1.5F);
                this.level().broadcastEntityEvent(this, EVENT_FED);
            }
            return InteractionResult.SUCCESS;
        }
        if (stack.is(Items.GLASS_BOTTLE) && this.honey() == FULL && this.getTarget() == null) {
            if (!this.level().isClientSide()) {
                this.setHoney(0);
                this.sated = 200;
                this.playSound(SoundEvents.BOTTLE_FILL, 1.0F, 1.0F);
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.HONEY_BOTTLE)));
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide()) return;
        if (this.biteTicks > 0) this.biteTicks--;
        if (this.tickCount < 3) this.honeyAnim.snap(this.honey() / (float) FULL);
        this.honeyAnim.to(this.honey() / (float) FULL, 0.06F);
        this.biteAnim.to(this.biteTicks > 3 ? 1.0F : 0.0F, 0.5F);
        this.sipAnim.to(this.entityData.get(DATA_SIPPING) ? 1.0F : 0.0F, 0.2F);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_BITE) this.biteTicks = 7;
        else if (id == EVENT_FED) for (int i = 0; i < 5; i++) this.level().addParticle(ParticleTypes.HEART, this.getRandomX(1.0), this.getRandomY() + 0.4, this.getRandomZ(1.0), 0.0, 0.02, 0.0);
        else super.handleEntityEvent(id);
    }

    /** Two trips: to something that flowers, and, once full, home to the nest. */
    private static final class Errand extends Goal {
        private final HoneypotAntEntity ant;
        private final boolean home;
        private @Nullable BlockPos at;
        private int time, work;

        Errand(HoneypotAntEntity ant, boolean home) {
            this.ant = ant;
            this.home = home;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean fits(BlockState s) {
            return this.home ? s.is(ModBlocks.HONEYPOT_NEST.get()) && s.getValue(HoneypotNestBlock.HONEY) < HoneypotNestBlock.MOST
                    : s.is(BlockTags.FLOWERS) || s.is(Blocks.FIREFLY_BUSH) || s.is(Blocks.WILDFLOWERS) || s.is(Blocks.SWEET_BERRY_BUSH);
        }

        @Override
        public boolean canUse() {
            if (this.ant.getTarget() != null || this.ant.getRandom().nextInt(reducedTickDelay(40)) != 0) return false;
            if (this.home != (this.ant.honey() == FULL) || !this.home && this.ant.sated > 0) return false;
            Predicate<BlockState> fits = this::fits;
            this.at = BlockPos.findClosestMatch(this.ant.blockPosition(), this.home ? 16 : 9, this.home ? 2 : 4, p -> fits.test(this.ant.level().getBlockState(p))).orElse(null);
            return this.at != null;
        }

        @Override
        public boolean canContinueToUse() {
            return this.at != null && this.ant.getTarget() == null && this.time < 400 && this.fits(this.ant.level().getBlockState(this.at));
        }

        @Override
        public void start() {
            this.time = this.work = 0;
        }

        @Override
        public void stop() {
            this.at = null;
            this.ant.entityData.set(DATA_SIPPING, false);
            this.ant.getNavigation().stop();
            this.ant.sated = Math.max(this.ant.sated, 100);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            // goals tick once more between finishing and being stopped, and the block may be gone meanwhile
            if (this.at == null || !this.fits(this.ant.level().getBlockState(this.at))) return;
            this.time++;
            this.ant.getLookControl().setLookAt(this.at.getX() + 0.5, this.at.getY() + 0.3, this.at.getZ() + 0.5);
            if (this.ant.distanceToSqr(this.at.getX() + 0.5, this.at.getY(), this.at.getZ() + 0.5) > (this.home ? 6.5 : 4.0)) {
                if (this.time % 10 == 1) this.ant.getNavigation().moveTo(this.at.getX() + 0.5, this.at.getY(), this.at.getZ() + 0.5, 0.9);
                return;
            }
            this.ant.getNavigation().stop();
            this.ant.entityData.set(DATA_SIPPING, true);
            if (++this.work < 60) return;
            Level level = this.ant.level();
            if (this.home) {
                BlockState s = level.getBlockState(this.at);
                level.setBlockAndUpdate(this.at, s.setValue(HoneypotNestBlock.HONEY, s.getValue(HoneypotNestBlock.HONEY) + 1));
                level.playSound(null, this.at, SoundEvents.HONEY_BLOCK_PLACE, net.minecraft.sounds.SoundSource.BLOCKS, 0.7F, 0.9F);
                this.ant.setHoney(0);
            } else {
                this.ant.setHoney(this.ant.honey() + 1);
                this.ant.sated = 900 + this.ant.getRandom().nextInt(900);
            }
            this.at = null;
        }
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return ModSounds.HONEYPOT_ANT_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.HONEYPOT_ANT_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.HONEYPOT_ANT_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.SPIDER_STEP, 0.12F, 1.6F);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(FOOD);
    }

    @Override
    public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return null;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("honey", this.honey());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.setHoney(input.getIntOr("honey", 1));
    }
}
