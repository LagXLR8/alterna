package com.huwng.alterna.entity.wild;

import com.huwng.alterna.entity.BodyPart;
import com.huwng.alterna.entity.Ease;
import com.huwng.alterna.entity.crab.CrabEntity;
import com.huwng.alterna.entity.crab.CrabShapes;
import com.huwng.alterna.sound.ModSounds;
import java.util.Optional;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Cinderhusk: a glowing body that walks about under a hollow stump. It has fire to spare: whatever a furnace could smelt,
 * a handful at a time, it takes in and gives back done. Whoever strikes it by hand burns himself.
 */
public class CinderhuskEntity extends CrabEntity {
    private static final int HANDFUL = 8, COOK = 100, REST = 160;
    private static final EntityDataAccessor<Boolean> DATA_COOKING = SynchedEntityData.defineId(CinderhuskEntity.class, EntityDataSerializers.BOOLEAN);
    public final Ease cookAnim = new Ease();
    private ItemStack inside = ItemStack.EMPTY;
    private int cook, tired;

    public CinderhuskEntity(EntityType<? extends CinderhuskEntity> type, Level level) {
        super(type, level, CrabShapes.CINDERHUSK);
        this.xpReward = 4;
    }

    private static final Young YOUNG = new Young(CrabShapes.CINDERHUSK_BABY, EntityDimensions.scalable(0.8F, 1.15F).withEyeHeight(0.6F));

    @Override
    protected Young young() {
        return YOUNG;
    }

    @Override
    protected boolean breeds() {
        return true;
    }

    @Override
    protected BodyPart[] makeParts() {
        return new BodyPart[]{new BodyPart(this, 1.7F, 0.75F).deck(), new BodyPart(this, 1.25F, 0.58F).deck()};
    }

    @Override
    protected void moveParts(BodyPart[] parts, float yaw) {
        parts[0].follow(yaw, 0.0, 1.98);
        parts[1].follow(yaw, -0.05, 2.72);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes().add(Attributes.TEMPT_RANGE, 10.0).add(Attributes.MAX_HEALTH, 26.0).add(Attributes.ARMOR, 6.0).add(Attributes.ATTACK_DAMAGE, 2.0).add(Attributes.MOVEMENT_SPEED, 0.19).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COOKING, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.6));
        this.goalSelector.addGoal(5, new RandomStrollGoal(this, 0.8, 80));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    protected boolean walksSideways() {
        return false;
    }

    private static Optional<RecipeHolder<SmeltingRecipe>> recipe(ServerLevel level, ItemStack stack) {
        return level.recipeAccess().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(stack), level);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.isEmpty() || this.isBaby() || !this.inside.isEmpty()) return super.mobInteract(player, hand);
        if (!(this.level() instanceof ServerLevel level)) return InteractionResult.CONSUME;
        if (recipe(level, stack).isEmpty()) return super.mobInteract(player, hand);
        if (this.tired > 0) {
            // it needs to get its breath back
            level.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY() + 1.9, this.getZ(), 8, 0.3, 0.1, 0.3, 0.01);
            return InteractionResult.SUCCESS_SERVER;
        }
        this.inside = stack.copyWithCount(Math.min(HANDFUL, stack.getCount()));
        stack.consume(this.inside.getCount(), player);
        this.cook = COOK;
        this.setPersistenceRequired();
        this.entityData.set(DATA_COOKING, true);
        this.sound(ModSounds.CINDERHUSK_EAT.get(), 1.0F, 1.0F);
        return InteractionResult.SUCCESS_SERVER;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (this.tired > 0) this.tired--;
        if (this.inside.isEmpty()) return;
        this.getNavigation().stop();
        if (this.cook % 20 == 0) this.sound(SoundEvents.FURNACE_FIRE_CRACKLE, 1.0F, 1.0F);
        if (--this.cook > 0) return;
        ItemStack done = recipe(level, this.inside).map(h -> h.value().assemble(new SingleRecipeInput(this.inside))).orElse(ItemStack.EMPTY);
        if (done.isEmpty()) done = this.inside;
        else done.setCount(done.getCount() * this.inside.getCount());
        this.inside = ItemStack.EMPTY;
        this.tired = REST;
        this.entityData.set(DATA_COOKING, false);
        this.sound(ModSounds.CINDERHUSK_SPIT.get(), 1.0F, 1.0F);
        Player near = level.getNearestPlayer(this, 8.0);
        Vec3 way = near == null ? this.getLookAngle().scale(0.2) : near.position().subtract(this.position()).multiply(0.07, 0.0, 0.07);
        ItemEntity item = new ItemEntity(level, this.getX(), this.getY() + 1.0, this.getZ(), done, way.x, 0.25, way.z);
        item.setPickUpDelay(10);
        level.addFreshEntity(item);
        level.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 1.1, this.getZ(), 14, 0.35, 0.2, 0.35, 0.03);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide()) return;
        boolean cooking = this.entityData.get(DATA_COOKING);
        this.cookAnim.to(cooking ? 1.0F : 0.0F, 0.12F);
        if (this.random.nextInt(cooking ? 2 : 14) != 0) return;
        if (this.isInWater()) {
            // down in the sea the heat boils off as bubbles
            this.level().addParticle(ParticleTypes.BUBBLE_COLUMN_UP, this.getRandomX(0.6), this.getY() + this.getBbHeight(), this.getRandomZ(0.6), 0.0, 0.06, 0.0);
            return;
        }
        double x = this.getX() + (this.random.nextDouble() - 0.5) * 0.7, z = this.getZ() + (this.random.nextDouble() - 0.5) * 0.7;
        this.level().addParticle(cooking && this.random.nextBoolean() ? ParticleTypes.CAMPFIRE_COSY_SMOKE : ParticleTypes.SMOKE, x, this.getY() + this.getBbHeight(), z, 0.0, 0.03, 0.0);
        if (cooking || this.random.nextInt(4) == 0) this.level().addParticle(ParticleTypes.SMALL_FLAME, x, this.getY() + 0.9 + this.random.nextDouble() * 0.4, z, 0.0, 0.01, 0.0);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (!super.hurtServer(level, source, damage)) return false;
        if (source.isDirect() && source.getEntity() instanceof LivingEntity e) {
            if (this.isInWater()) e.hurtServer(level, this.damageSources().hotFloor(), 2.0F);
            else e.igniteForSeconds(3.0F);
        }
        return true;
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean byPlayer) {
        super.dropCustomDeathLoot(level, source, byPlayer);
        if (!this.inside.isEmpty()) this.spawnAtLocation(level, this.inside);
        this.inside = ItemStack.EMPTY;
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
    protected void stepped() {
        this.level().playLocalSound(this.getX(), this.getY(), this.getZ(), SoundEvents.WOOD_STEP, this.getSoundSource(), 0.25F, 0.8F + this.random.nextFloat() * 0.2F, false);
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return ModSounds.CINDERHUSK_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.CINDERHUSK_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.CINDERHUSK_DEATH.get();
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        if (!this.inside.isEmpty()) output.store("Inside", ItemStack.CODEC, this.inside);
        output.putInt("Cook", this.cook);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.inside = input.read("Inside", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        this.cook = Math.max(1, input.getIntOr("Cook", 1));
        this.entityData.set(DATA_COOKING, !this.inside.isEmpty());
    }
}
