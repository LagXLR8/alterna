package com.huwng.alterna.entity.raptor;

import com.huwng.alterna.block.EmberquillNestBlock;
import com.huwng.alterna.block.ModBlocks;
import com.huwng.alterna.entity.BodyPart;
import com.huwng.alterna.entity.CragbackEntity;
import com.huwng.alterna.entity.Ease;
import com.huwng.alterna.entity.Footed;
import com.huwng.alterna.entity.ModEntities;
import com.huwng.alterna.entity.TetraEntity;
import com.huwng.alterna.sound.ModSounds;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.entity.PartEntity;
import org.jspecify.annotations.Nullable;

/**
 * Emberquill, the red raptor of the Lichen Savanna. Lives and hunts in a pack behind a leader: the leader picks the prey, all
 * raise their quills and scream, spread out around it and pounce in turn. A badly hurt one runs, and without its leader the
 * whole pack scatters. One hatched from a stolen egg belongs to the thief, and carries its owner once it has grown.
 */
public class EmberquillEntity extends TamableAnimal implements PlayerRideableJumping, Footed {
    public static final int CALM = 0, CALL = 1, HUNT = 2, CROUCH = 3, LEAP = 4, FLEE = 5;
    public static final byte EVENT_BITE = 70;
    static final double PACK = 28.0;
    private static final EntityDataAccessor<Integer> DATA_MOOD = SynchedEntityData.defineId(EmberquillEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_LEADER = SynchedEntityData.defineId(EmberquillEntity.class, EntityDataSerializers.BOOLEAN);

    /** Eased animation values, client only. */
    public final Ease mane = new Ease(), call = new Ease(), crouch = new Ease(), leap = new Ease(), bite = new Ease(), turn = new Ease(), sit = new Ease(), groundRight = new Ease(), groundLeft = new Ease();
    private int biteTicks;

    int fleeTicks;
    /** Ticks until this one may start a hunt again. */
    int rest;
    private int leaderless;

    /** Rider's leap: how long it has been in the air, and whether it has hit something. */
    private int rideLeap;
    private boolean rideHit;
    private float pendingJump;

    /** The long neck and tail stick out of the square body box. */
    private final BodyPart headPart, tailPart;
    private final PartEntity<?>[] parts;

    public EmberquillEntity(EntityType<? extends EmberquillEntity> type, Level level) {
        super(type, level);
        this.xpReward = 5;
        this.rest = 100 + this.random.nextInt(200);
        this.moveControl = new RaptorMoveControl(this);
        this.headPart = new BodyPart(this, 0.75F, 0.8F);
        this.tailPart = new BodyPart(this, 0.7F, 0.6F);
        this.parts = new PartEntity<?>[]{this.headPart, this.tailPart};
        // part ids must directly follow the parent id so the client can match them up
        this.setId(ENTITY_COUNTER.getAndAdd(this.parts.length + 1) + 1);
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        if (this.parts != null) for (int i = 0; i < this.parts.length; i++) this.parts[i].setId(id + i + 1);
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public PartEntity<?>[] getParts() {
        return this.parts;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 34.0).add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.ATTACK_KNOCKBACK, 0.3).add(Attributes.FOLLOW_RANGE, 32.0).add(Attributes.STEP_HEIGHT, 1.0).add(Attributes.SAFE_FALL_DISTANCE, 10.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_MOOD, CALM);
        builder.define(DATA_LEADER, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new EmberquillGoals.Flee(this));
        this.goalSelector.addGoal(2, new SitWhenOrderedToGoal(this));
        this.goalSelector.addGoal(3, new EmberquillGoals.Hunt(this));
        this.goalSelector.addGoal(4, new BreedGoal(this, 1.0));
        this.goalSelector.addGoal(5, new FollowOwnerGoal(this, 1.2, 9.0F, 3.0F));
        this.goalSelector.addGoal(6, new FollowParentGoal(this, 1.2));
        this.goalSelector.addGoal(7, new EmberquillGoals.KeepUp(this));
        this.goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.75) {
            @Override
            public boolean canUse() {
                return !EmberquillEntity.this.isVehicle() && super.canUse();
            }
        });
        this.goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 14.0F));
        this.goalSelector.addGoal(10, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
    }

    public int mood() {
        return this.entityData.get(DATA_MOOD);
    }

    void setMood(int mood) {
        if (this.mood() != mood) this.entityData.set(DATA_MOOD, mood);
    }

    public boolean isLeader() {
        return this.entityData.get(DATA_LEADER);
    }

    public void setLeader(boolean leader) {
        this.entityData.set(DATA_LEADER, leader);
    }

    /** Everyone within reach, this one included. */
    List<EmberquillEntity> pack() {
        return this.level().getEntitiesOfClass(EmberquillEntity.class, this.getBoundingBox().inflate(PACK, 12.0, PACK),
                e -> e.isAlive() && e.isTame() == this.isTame() && (!this.isTame() || e.getOwner() == this.getOwner()));
    }

    @Nullable EmberquillEntity leader() {
        if (this.isTame()) return null;
        if (this.isLeader()) return this;
        EmberquillEntity best = null;
        for (EmberquillEntity e : this.pack()) if (e.isLeader() && (best == null || e.distanceToSqr(this) < best.distanceToSqr(this))) best = e;
        return best;
    }

    // ---------------------------------------------------------------- choosing prey
    boolean isPrey(LivingEntity e) {
        if (!e.isAlive() || !this.canAttack(e)) return false;
        if (e instanceof Player p) return !p.isCreative() && !p.isSpectator() && this.level().getDifficulty() != Difficulty.PEACEFUL;
        return e instanceof CragbackEntity c && c.isBaby() || e instanceof TetraEntity t && t.onGround();
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        this.leapWithRider(level);
        if (this.isVehicle() && this.getTarget() != null) this.setTarget(null);
        if (this.rest > 0) this.rest--;
        if (this.fleeTicks > 0) this.fleeTicks--;
        LivingEntity target = this.getTarget();
        if (target != null && (this.fleeTicks > 0 || !target.isAlive() || this.distanceToSqr(target) > 40 * 40 || !this.canAttack(target))) {
            this.setTarget(null);
            this.rest = Math.max(this.rest, 200 + this.random.nextInt(300));
        }
        if (this.tickCount % 20 != Math.floorMod(this.getId(), 20) || this.fleeTicks > 0 || this.isTame() || this.isBaby()) return;
        EmberquillEntity leader = this.leader();
        if (leader == null) {
            // after a while the oldest one left takes over
            if (++this.leaderless > 60 && this.pack().stream().noneMatch(e -> !e.isBaby() && e.getId() < this.getId())) this.setLeader(true);
            return;
        }
        this.leaderless = 0;
        if (leader != this) {
            // two packs that meet become one
            return;
        }
        for (EmberquillEntity e : this.pack()) if (e != this && e.isLeader() && e.getId() > this.getId()) e.setLeader(false);
        if (this.getTarget() == null && this.rest <= 0) {
            LivingEntity prey = null;
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(22.0, 8.0, 22.0), this::isPrey)) {
                if ((prey == null || e.distanceToSqr(this) < prey.distanceToSqr(this)) && this.hasLineOfSight(e)) prey = e;
            }
            if (prey != null) this.rally(prey);
        }
    }

    /** World generation: a nest with eggs and the pack that belongs to it - a leader, two to four others, sometimes a chick. */
    public static void settle(WorldGenLevel level, BlockPos nest, RandomSource r, ChunkPos chunk) {
        level.setBlock(nest, ModBlocks.EMBERQUILL_NEST.get().defaultBlockState().setValue(EmberquillNestBlock.EGGS, 1 + r.nextInt(3)), 2);
        int count = 3 + r.nextInt(3);
        for (int i = 0; i <= count; i++) {
            if (i == count && r.nextInt(5) > 1) break;
            BlockPos at = nest;
            for (int k = 0; k < 12; k++) {
                BlockPos p = nest.offset(r.nextInt(9) - 4, r.nextInt(3) - 1, r.nextInt(9) - 4);
                if (p.getX() >> 4 != chunk.x() || p.getZ() >> 4 != chunk.z() || !level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP) || !level.getFluidState(p).isEmpty() || !level.noCollision(new net.minecraft.world.phys.AABB(p).inflate(0.15, 0.0, 0.15).expandTowards(0.0, 0.8, 0.0))
                        || !level.getBlockState(p).getCollisionShape(level, p).isEmpty() || !level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()) continue;
                at = p;
                break;
            }
            EmberquillEntity e = ModEntities.EMBERQUILL.get().create(level.getLevel(), EntitySpawnReason.CHUNK_GENERATION);
            if (e == null) continue;
            e.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, r.nextFloat() * 360.0F, 0.0F);
            e.finalizeSpawn(level, level.getCurrentDifficultyAt(at), EntitySpawnReason.CHUNK_GENERATION, null);
            e.setLeader(i == 0);
            if (i == count) e.setAge(-24000);
            e.setHomeTo(nest, 28);
            level.addFreshEntityWithPassengers(e);
        }
    }

    /** Someone is at the nest: every wild one in earshot comes, hungry or not. */
    public static void defend(ServerLevel level, BlockPos nest, LivingEntity from) {
        for (EmberquillEntity e : level.getEntitiesOfClass(EmberquillEntity.class, new AABB(nest).inflate(32.0, 12.0, 32.0))) {
            if (e.isTame() || e.isBaby() || !e.canAttack(from)) continue;
            e.fleeTicks = 0;
            e.setTarget(from);
        }
    }

    /** The whole pack turns on one target. */
    void rally(LivingEntity prey) {
        for (EmberquillEntity e : this.pack()) if (!e.isBaby() && !e.isVehicle() && !e.isOrderedToSit() && e.fleeTicks <= 0 && e.getTarget() == null) e.setTarget(prey);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        boolean hurt = super.hurtServer(level, source, damage);
        if (hurt && this.isAlive()) {
            this.setOrderedToSit(false);
            if (this.isTame() || this.isBaby()) {
                if (this.isBaby()) this.fleeTicks = 100;
                else if (source.getEntity() instanceof LivingEntity by && this.canAttack(by) && this.getTarget() == null && !this.isVehicle()) this.setTarget(by);
                return true;
            }
            if (this.getHealth() < this.getMaxHealth() * 0.5F && this.fleeTicks <= 0 && this.random.nextInt(3) != 0) this.panic(200);
            else if (this.fleeTicks <= 0 && source.getEntity() instanceof LivingEntity by && !(by instanceof EmberquillEntity) && this.canAttack(by)) this.rally(by);
        }
        return hurt;
    }

    void panic(int ticks) {
        this.fleeTicks = ticks;
        this.setTarget(null);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (this.isLeader() && this.level() instanceof ServerLevel) for (EmberquillEntity e : this.pack()) if (e != this) e.panic(260 + this.random.nextInt(120));
    }

    /** A bite or a landed pounce. Grown Cragbacks do not take it kindly when it is one of their calves. */
    boolean strike(ServerLevel level, LivingEntity target, boolean pounce) {
        level.broadcastEntityEvent(this, EVENT_BITE);
        boolean hit = target.hurtServer(level, this.damageSources().mobAttack(this), pounce ? 7.0F : (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE));
        if (hit && pounce) {
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 3), this);
            target.setDeltaMovement(0.0, Math.min(0.0, target.getDeltaMovement().y), 0.0);
            target.hurtMarked = true;
        }
        if (hit && target instanceof CragbackEntity) {
            for (CragbackEntity c : level.getEntitiesOfClass(CragbackEntity.class, target.getBoundingBox().inflate(18.0, 6.0, 18.0), c -> !c.isBaby())) {
                c.setLastHurtByMob(this);
                c.setTarget(this);
            }
        }
        this.playSound(ModSounds.EMBERQUILL_BITE.get(), 1.4F, 0.95F + this.random.nextFloat() * 0.1F);
        return hit;
    }

    // ---------------------------------------------------------------- client animation
    @Override
    public void aiStep() {
        super.aiStep();
        double k = this.isBaby() ? 0.5 : 1.0;
        this.headPart.follow(this.yBodyRot, 1.15 * k, (this.isInSittingPose() ? 1.2 : 1.65) * k);
        this.tailPart.follow(this.yBodyRot, -1.3 * k, (this.isInSittingPose() ? 0.6 : 1.0) * k);
        if (!this.level().isClientSide()) return;
        int mood = this.mood();
        if (this.biteTicks > 0) this.biteTicks--;
        this.mane.to(mood == CALM || mood == FLEE ? 0.0F : 1.0F, 0.2F);
        this.call.to(mood == CALL ? 1.0F : 0.0F, 0.3F);
        this.crouch.to(mood == CROUCH ? 1.0F : 0.0F, 0.35F);
        this.leap.to(mood == LEAP ? 1.0F : 0.0F, 0.45F);
        this.bite.to(this.biteTicks > 3 ? 1.0F : 0.0F, 0.5F);
        this.sit.to(this.isInSittingPose() ? 1.0F : 0.0F, 0.2F);
        this.groundRight.to(this.ground(-1.0), 0.35F);
        this.groundLeft.to(this.ground(1.0), 0.35F);
        this.turn.to(Mth.clamp(Mth.wrapDegrees(this.yBodyRot - this.yBodyRotO) / 10.0F, -1.0F, 1.0F), 0.2F);
    }

    /** Its feet follow the cycle EmberquillModel draws: half of it on the ground, sliding back under the body, half of it in the air. */
    private final Feet feet = new Feet() {
        /** 0..1 through the cycle, on the ground until 0.5. */
        private float cycle(int i) {
            float phase = EmberquillEntity.this.walkAnimation.position() * (EmberquillEntity.this.isBaby() ? 0.8F : 0.5F) + i * Mth.PI;
            return Mth.positiveModulo(phase, Mth.TWO_PI) / Mth.TWO_PI;
        }

        @Override
        public int legs() {
            return 2;
        }

        @Override
        public Vec3 foot(int i) {
            EmberquillEntity e = EmberquillEntity.this;
            float c = this.cycle(i), t = c < 0.5F ? c * 2.0F : 2.0F - c * 2.0F, stride = (e.isBaby() ? 0.24F : 0.49F) * Math.min(1.0F, e.walkAnimation.speed());
            float yaw = e.yBodyRot * Mth.DEG_TO_RAD, side = (i == 0 ? -1.0F : 1.0F) * (e.isBaby() ? 0.12F : 0.23F), ahead = Mth.lerp(t, stride, -stride);
            return new Vec3(e.getX() + Mth.cos(yaw) * side - Mth.sin(yaw) * ahead, e.getY() + (i == 0 ? e.groundRight : e.groundLeft).get(1.0F), e.getZ() + Mth.sin(yaw) * side + Mth.cos(yaw) * ahead);
        }

        @Override
        public boolean stands(int i) {
            return EmberquillEntity.this.onGround() && EmberquillEntity.this.leap.get(1.0F) < 0.5F && this.cycle(i) < 0.5F;
        }

        @Override
        public double width() {
            return EmberquillEntity.this.isBaby() ? 0.12 : 0.26;
        }
    };

    @Override
    public Feet feet() {
        return this.feet;
    }

    /** How much higher or lower than its own feet the ground is under one of them. */
    private float ground(double side) {
        if (!this.onGround()) return 0.0F;
        float yaw = this.yBodyRot * Mth.DEG_TO_RAD, half = this.isBaby() ? 0.12F : 0.23F;
        double x = this.getX() + Mth.cos(yaw) * side * half, z = this.getZ() + Mth.sin(yaw) * side * half;
        for (int i = 1; i >= -1; i--) {
            BlockPos p = BlockPos.containing(x, this.getY() + i - 0.01, z);
            VoxelShape s = this.level().getBlockState(p).getCollisionShape(this.level(), p);
            if (s.isEmpty()) continue;
            return (float) Mth.clamp(p.getY() + s.max(Direction.Axis.Y) - this.getY(), -0.6, 0.6);
        }
        return -0.6F;
    }

    // ---------------------------------------------------------------- owner and rider
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!this.isTame()) return InteractionResult.PASS;
        if (this.isFood(stack)) {
            if (this.getHealth() < this.getMaxHealth()) {
                this.feed(player, hand, stack, 2.0F, 2.0F);
                return InteractionResult.SUCCESS;
            }
            return super.mobInteract(player, hand);
        }
        if (!this.isOwnedBy(player)) return InteractionResult.PASS;
        if (this.isBaby() || player.isSecondaryUseActive()) {
            if (!this.level().isClientSide()) {
                this.setOrderedToSit(!this.isOrderedToSit());
                this.jumping = false;
                this.navigation.stop();
                this.setTarget(null);
            }
            return InteractionResult.SUCCESS;
        }
        if (stack.isEmpty() && !this.isVehicle()) {
            if (!this.level().isClientSide()) {
                this.setOrderedToSit(false);
                this.setInSittingPose(false);
                player.setYRot(this.getYRot());
                player.setXRot(this.getXRot());
                player.startRiding(this);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public @Nullable LivingEntity getControllingPassenger() {
        return this.isTame() && this.getFirstPassenger() instanceof Player p && this.isOwnedBy(p) ? p : super.getControllingPassenger();
    }

    @Override
    protected void tickRidden(Player rider, Vec3 input) {
        super.tickRidden(rider, input);
        this.setRot(Mth.approachDegrees(this.getYRot(), rider.getYRot(), 14.0F), rider.getXRot() * 0.5F);
        this.yBodyRot = this.yHeadRot = this.getYRot();
        if (this.isLocalInstanceAuthoritative() && this.onGround()) {
            if (this.pendingJump > 0.0F) {
                // the longer the bar was held, the further it goes
                float yaw = this.getYRot() * Mth.DEG_TO_RAD, power = 0.45F + this.pendingJump * 0.75F;
                this.setDeltaMovement(-Mth.sin(yaw) * power, 0.40 + this.pendingJump * 0.22, Mth.cos(yaw) * power);
                this.needsSync = true;
            }
            this.pendingJump = 0.0F;
        }
    }

    @Override
    protected Vec3 getRiddenInput(Player rider, Vec3 input) {
        float forward = rider.zza;
        return new Vec3(rider.xxa * 0.4F, 0.0, forward < 0.0F ? forward * 0.3F : forward);
    }

    @Override
    protected float getRiddenSpeed(Player rider) {
        return (float) this.getAttributeValue(Attributes.MOVEMENT_SPEED) * (rider.isSprinting() ? 1.25F : 1.0F);
    }

    @Override
    public void onPlayerJump(int amount) {
        this.pendingJump = this.onGround() ? this.getPlayerJumpPendingScale(amount) : 0.0F;
    }

    @Override
    public boolean canJump() {
        return this.isTame() && !this.isBaby();
    }

    @Override
    public void handleStartJump(int scale) {
        this.rideLeap = 1;
        this.rideHit = false;
        this.setMood(LEAP);
        this.playSound(ModSounds.EMBERQUILL_LEAP.get(), 1.6F, 1.0F);
    }

    @Override
    public void handleStopJump() {}

    /** Whatever it lands on during a rider's leap is pounced on. */
    private void leapWithRider(ServerLevel level) {
        if (this.rideLeap <= 0) return;
        this.rideLeap++;
        if (!this.rideHit) {
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(0.7, 0.4, 0.7))) {
                if (e == this || this.hasPassenger(e) || !this.canAttack(e) || e instanceof TamableAnimal t && t.getOwner() == this.getOwner()) continue;
                this.rideHit = this.strike(level, e, true);
                if (this.rideHit) break;
            }
        }
        if (this.rideLeap > 5 && this.onGround() || this.rideLeap > 50 || !this.isVehicle()) {
            this.rideLeap = 0;
            this.setMood(CALM);
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_BITE) this.biteTicks = 7;
        else super.handleEntityEvent(id);
    }

    @Override
    public int getHeadRotSpeed() {
        return 14;
    }

    @Override
    public int getMaxHeadYRot() {
        return 65;
    }

    // ---------------------------------------------------------------- the rest
    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return this.mood() == CALM ? ModSounds.EMBERQUILL_AMBIENT.get() : null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.EMBERQUILL_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.EMBERQUILL_DEATH.get();
    }

    @Override
    public float getVoicePitch() {
        return (this.isBaby() ? 1.5F : 0.95F) + this.random.nextFloat() * 0.1F;
    }

    @Override
    protected float getSoundVolume() {
        return 1.4F;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(ItemTags.MEAT);
    }

    @Override
    public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        EmberquillEntity baby = ModEntities.EMBERQUILL.get().create(level, EntitySpawnReason.BREEDING);
        if (baby != null && this.isTame()) {
            baby.setOwnerReference(this.getOwnerReference());
            baby.setTame(true, true);
        }
        return baby;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("leader", this.isLeader());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.setLeader(input.getBooleanOr("leader", false));
    }
}
