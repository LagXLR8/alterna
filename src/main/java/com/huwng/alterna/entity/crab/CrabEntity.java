package com.huwng.alterna.entity.crab;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.entity.BodyPart;
import com.huwng.alterna.entity.Ease;
import com.huwng.alterna.entity.Footed;
import com.huwng.alterna.sound.ModSounds;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import org.jspecify.annotations.Nullable;

/**
 * What the crabs of the rift have in common. They walk on the bottom, in water as well as on land, and they walk sideways:
 * only when they are after somebody do they turn their front to him. A move (pinch, slam ...) is announced to the clients
 * with its number, and its blow falls some ticks later, so that one can see it coming.
 */
public abstract class CrabEntity extends PathfinderMob implements Footed {
    /** The moves. What each one looks like is up to CrabModel. */
    public static final int NONE = 0, PINCH = 1, SLAM = 2, WAKE = 3, SHOVE = 4, EAT = 5;
    /** What they pick off the sea floor, and what they take from a hand. */
    public static final TagKey<Block> GRAZED = TagKey.create(Registries.BLOCK, Alterna.id("crab_food"));
    public static final TagKey<Item> FOOD = TagKey.create(Registries.ITEM, Alterna.id("crab_food"));
    private static final int GROWS_FOR = 24000, MEAL = 46;
    private static final byte EVENT_LOVE = 90, EVENT_GROWS = 91;
    private static final AttributeModifier SMALL = new AttributeModifier(Alterna.id("young"), -0.65, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    private static final EntityDataAccessor<Byte> DATA_ACT = SynchedEntityData.defineId(CrabEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_HIDDEN = SynchedEntityData.defineId(CrabEntity.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<Boolean> DATA_BABY = SynchedEntityData.defineId(CrabEntity.class, EntityDataSerializers.BOOLEAN);

    /** The young of a kind: a model of its own, and a hitbox to go with it. */
    public record Young(CrabShape shape, EntityDimensions size) {}

    public final CrabShape shape;
    private final BodyPart[] parts;
    private int actTicks, rest;
    /** Below zero: ticks until it is grown. */
    private int age;
    private int love;
    private boolean stoodOn;
    /** Server: who stood on it, and until which of its ticks that counts (jumping up there does not end it). */
    private final java.util.Map<java.util.UUID, Integer> riders = new java.util.HashMap<>();
    private @Nullable BlockPos meal;

    // ---- client
    public CrabGait gait;
    public final Ease hideAnim = new Ease(), aggroAnim = new Ease(), flinchAnim = new Ease();
    private float facing, facingO;
    /** Both sides: 0 out .. 1 tucked in. */
    private float hiding;
    private int shownAct, shownTicks;

    protected CrabEntity(EntityType<? extends CrabEntity> type, Level level, CrabShape shape) {
        super(type, level);
        this.shape = shape;
        this.gait = new CrabGait(shape);
        this.setPathfindingMalus(PathType.WATER, 0.0F);
        this.setPathfindingMalus(PathType.WATER_BORDER, 0.0F);
        this.parts = this.makeParts();
        if (this.parts.length > 0) this.setId(ENTITY_COUNTER.getAndAdd(this.parts.length + 1) + 1);
        if (!level.isClientSide()) this.addHabits();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ACT, (byte) NONE);
        builder.define(DATA_HIDDEN, false);
        builder.define(DATA_BABY, false);
    }

    // ------------------------------------------------------------------ hitboxes besides the main one
    protected BodyPart[] makeParts() {
        return new BodyPart[0];
    }

    /** Puts the parts where they belong; yaw is where the front points. */
    protected void moveParts(BodyPart[] parts, float yaw) {}

    @Override
    public void setId(int id) {
        super.setId(id);
        if (this.parts != null) for (int i = 0; i < this.parts.length; i++) this.parts[i].setId(id + i + 1);
    }

    @Override
    public boolean isMultipartEntity() {
        return this.parts != null && this.parts.length > 0;
    }

    @Override
    public PartEntity<?>[] getParts() {
        return this.parts;
    }

    /** How far it has tucked itself in, eased like the picture. */
    protected final double tucked() {
        double t = Mth.clamp((this.hiding - 0.1) / 0.62, 0.0, 1.0);
        return t * t * (3.0 - 2.0 * t);
    }

    /** Client, after everything has moved: takes a player who stands on its back along. */
    public void carry(Player player) {
        for (BodyPart part : this.parts) {
            if (!part.holds(player, part.yo + part.getBbHeight())) continue;
            double dx = part.getX() - part.xo, dz = part.getZ() - part.zo, dy = part.getBoundingBox().maxY - player.getY();
            if (dx * dx + dz * dz > 1.0) return;
            if (!this.level().noCollision(player, player.getBoundingBox().move(dx, dy + 1.0E-4, dz))) dx = dz = 0.0;
            player.setPos(player.getX() + dx, player.getY() + dy, player.getZ() + dz);
            Vec3 v = player.getDeltaMovement();
            // still pressing down a little, or the next step would find no ground under it
            player.setDeltaMovement(v.x, Math.max(-0.0784, v.y), v.z);
            player.setOnGround(true);
            player.resetFallDistance();
            return;
        }
    }

    public final boolean hasDeck() {
        for (BodyPart part : this.parts) if (part.isDeck()) return true;
        return false;
    }

    /** Server: is anybody standing on it? Those are neither falling nor flying. */
    private boolean bearing(ServerLevel level) {
        boolean any = false;
        if (!this.riders.isEmpty()) this.riders.values().removeIf(until -> until < this.tickCount);
        for (net.minecraft.server.level.ServerPlayer p : level.players()) {
            if (p.distanceToSqr(this) > 64.0) continue;
            for (BodyPart part : this.parts) if (part.holds(p, part.yo + part.getBbHeight(), 2.2)) {
                p.resetFallDistance();
                p.connection.resetFlyingTicks();
                this.riders.put(p.getUUID(), this.tickCount + 30);
                any = true;
                break;
            }
        }
        return any;
    }

    /** It cannot reach its own back, so it leaves whoever stands there alone; only somebody who hits it from up there gets thrown off. */
    private boolean spares(LivingEntity e) {
        return this.riders.containsKey(e.getUUID()) && this.getLastHurtByMob() != e;
    }

    /** Somebody is standing on its back. */
    protected final boolean isStoodOn() {
        return this.stoodOn;
    }

    // ------------------------------------------------------------------ hiding
    public boolean isHidden() {
        return this.entityData.get(DATA_HIDDEN);
    }

    public void setHidden(boolean hidden) {
        if (hidden && this.isBaby() && !this.youngHide()) return;
        if (hidden) this.getNavigation().stop();
        this.entityData.set(DATA_HIDDEN, hidden);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_HIDDEN.equals(key)) this.refreshDimensions();
        if (DATA_BABY.equals(key)) {
            this.refreshDimensions();
            Young young = this.young();
            if (young != null) this.gait = new CrabGait(this.isBaby() ? young.shape() : this.shape);
        }
        if (DATA_ACT.equals(key)) {
            this.shownAct = this.entityData.get(DATA_ACT);
            this.shownTicks = 0;
        }
    }

    // ------------------------------------------------------------------ moves
    public int act() {
        return this.entityData.get(DATA_ACT);
    }

    /** Starts a move, unless one is under way. */
    protected boolean start(int act) {
        if (this.act() != NONE || this.isBaby() && act != EAT) return false;
        this.actTicks = 0;
        this.entityData.set(DATA_ACT, (byte) act);
        return true;
    }

    /** Drops whatever it is doing. */
    protected final void breakOff() {
        this.entityData.set(DATA_ACT, (byte) NONE);
    }

    /** Ticks from the start of a move until its blow falls, and until it is over. */
    protected abstract int strikeAt(int act);

    protected abstract int length(int act);

    /** The blow. */
    protected abstract void strike(ServerLevel level, int act);

    /** Which move to make against a target this near, or NONE to come closer. gap: free space between the two. */
    protected abstract int choose(LivingEntity target, double gap);

    /** Ticks to wait between two moves. */
    protected int pause() {
        return 14;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (this.rest > 0) this.rest--;
        if (this.getTarget() != null && this.spares(this.getTarget())) this.setTarget(null);
        if (this.age < 0 && ++this.age == 0) this.setBaby(false);
        if (this.love > 0) this.love--;
        int act = this.act();
        if (act == NONE) return;
        this.actTicks++;
        this.getNavigation().stop();
        if (act == EAT) {
            this.eat(level);
            return;
        }
        if (this.getTarget() != null && this.actTicks < this.strikeAt(act)) this.faceTo(this.getTarget(), 12.0F);
        if (this.actTicks == this.strikeAt(act)) this.strike(level, act);
        if (this.actTicks >= this.length(act)) {
            this.entityData.set(DATA_ACT, (byte) NONE);
            this.rest = this.pause();
        }
    }

    protected final void faceTo(Entity e, float most) {
        this.faceTo(e.getX(), e.getZ(), most);
    }

    private void faceTo(double x, double z, float most) {
        float yaw = (float) (Mth.atan2(z - this.getZ(), x - this.getX()) * Mth.RAD_TO_DEG) - 90.0F;
        this.setYRot(Mth.approachDegrees(this.getYRot(), yaw, most));
        this.yBodyRot = this.yHeadRot = this.getYRot();
    }

    /** Strikes everyone in front within reach. Returns whether anybody was hit. */
    protected final boolean sweep(ServerLevel level, double reach, double cosine, float factor, double push, double lift) {
        boolean any = false;
        Vec3 ahead = Vec3.directionFromRotation(0.0F, this.getYRot());
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(reach, 1.5, reach))) {
            if (e == this || !e.isAlive() || e instanceof CrabEntity && e != this.getTarget() || !this.canAttack(e)) continue;
            Vec3 to = new Vec3(e.getX() - this.getX(), 0.0, e.getZ() - this.getZ());
            if (gap(this, e) > reach || cosine > -1.0 && to.lengthSqr() > 0.01 && to.normalize().dot(ahead) < cosine) continue;
            if (e.hurtServer(level, this.damageSources().mobAttack(this), (float) this.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) * factor)) {
                any = true;
                if (to.lengthSqr() > 0.01 && push != 0.0) {
                    Vec3 v = to.normalize().scale(push);
                    e.push(v.x, lift, v.z);
                    e.hurtMarked = true;
                }
            }
        }
        return any;
    }

    protected static double gap(Entity a, Entity b) {
        double dx = Math.max(0.0, Math.abs(a.getX() - b.getX()) - (a.getBbWidth() + b.getBbWidth()) * 0.5), dz = Math.max(0.0, Math.abs(a.getZ() - b.getZ()) - (a.getBbWidth() + b.getBbWidth()) * 0.5);
        return Math.sqrt(dx * dx + dz * dz);
    }

    /** Bits of the ground thrown up around it. */
    protected final void dust(ServerLevel level, double radius, int count) {
        BlockState ground = level.getBlockState(this.getOnPos());
        if (ground.isAir()) return;
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), this.getX(), this.getY() + 0.2, this.getZ(), count, radius, 0.15, radius, 0.15);
    }

    // ------------------------------------------------------------------ both sides, every tick
    @Override
    public void aiStep() {
        super.aiStep();
        this.hiding = this.tickCount < 3 ? this.isHidden() ? 1.0F : 0.0F : Mth.clamp(this.hiding + (this.isHidden() ? 0.055F : -0.09F), 0.0F, 1.0F);
        float front = this.level().isClientSide() ? this.facing : this.yBodyRot;
        if (this.parts.length > 0 && this.isBaby()) for (BodyPart part : this.parts) part.follow(front, 0.0, 0.05);
        else if (this.parts.length > 0) this.moveParts(this.parts, front);
        if (this.level() instanceof ServerLevel level && this.parts.length > 0) this.stoodOn = this.bearing(level);
        if (!this.level().isClientSide()) return;
        this.shownTicks++;
        this.hideAnim.to(this.hiding, 1.0F);
        this.aggroAnim.to(this.isAggressive() ? 1.0F : 0.0F, 0.15F);
        this.flinchAnim.to(this.hurtTime > 5 ? 1.0F : 0.0F, 0.4F);
        this.facingO = this.facing;
        if (this.tickCount < 3) {
            this.facing = this.facingO = this.yBodyRot;
            this.hideAnim.snap(this.hiding);
        } else this.facing = Mth.rotLerp(0.35F, this.facing, Mth.approachDegrees(this.facing, this.wantedFacing(), 26.0F));
        if (!this.isDeadOrDying()) {
            this.gait.tick(this, this.facing, 1.0);
            if (this.gait.landed() && !this.isSilent()) this.stepped();
        }
    }

    private float wantedFacing() {
        if (!this.walksSideways() || this.isAggressive() || this.act() != NONE || this.isHidden()) return this.yBodyRot;
        double dx = this.getX() - this.xo, dz = this.getZ() - this.zo;
        if (dx * dx + dz * dz < 4.0E-4) return this.facing;
        // sideways, over whichever shoulder is nearer
        float way = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F, a = way + 90.0F, b = way - 90.0F;
        return Math.abs(Mth.degreesDifference(this.facing, a)) < Math.abs(Mth.degreesDifference(this.facing, b)) ? a : b;
    }

    /** The animals that are built like crabs without being any walk straight ahead. */
    protected boolean walksSideways() {
        return true;
    }

    protected final void walkOnWater() {
        this.gait.onWater = true;
    }

    @Override
    public @Nullable Feet feet() {
        return this.gait.ready() ? this.gait : null;
    }

    /** Client: a foot came down. */
    protected void stepped() {}

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {}

    public float facing(float partial) {
        return Mth.rotLerp(partial, this.facingO, this.facing);
    }

    public int shownAct() {
        return this.shownAct;
    }

    public float shownTicks(float partial) {
        return this.shownTicks + partial;
    }

    // ------------------------------------------------------------------ living on the bottom
    /** Walks on the bottom with its full weight. The game lets everything in water paddle upwards at each step and sink back slowly, which looks like floating. */
    protected boolean isHeavy() {
        return true;
    }

    @Override
    public boolean isAffectedByFluids() {
        return !this.isHeavy() && super.isAffectedByFluids();
    }

    @Override
    protected double getEffectiveGravity() {
        return this.isHeavy() && this.isInWater() ? 0.055 : super.getEffectiveGravity();
    }

    @Override
    public void travel(Vec3 input) {
        super.travel(input);
        if (!this.isHeavy() || !this.isInWater() || this.onGround()) return;
        // the water brakes what is thrown through it
        Vec3 v = this.getDeltaMovement();
        this.setDeltaMovement(v.x * 0.86, Math.max(v.y, -0.42), v.z * 0.86);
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
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {}

    @Override
    public boolean removeWhenFarAway(double distanceSqr) {
        return !this.hasCustomName();
    }

    // ------------------------------------------------------------------ young ones
    /** Null for the kinds that have none. */
    protected @Nullable Young young() {
        return null;
    }

    /** Its young can tuck themselves in as well. */
    protected boolean youngHide() {
        return false;
    }

    /** Lets itself be fed by hand until it looks for a mate. */
    protected boolean breeds() {
        return false;
    }

    /** Comes to the help of its young. */
    protected boolean guardsYoung() {
        return false;
    }

    protected boolean grazes() {
        return true;
    }

    private void addHabits() {
        if (this.young() != null) {
            this.goalSelector.addGoal(1, new PanicGoal(this, 1.6) {
                @Override
                public boolean canUse() {
                    return CrabEntity.this.isBaby() && !CrabEntity.this.youngHide() && super.canUse();
                }
            });
            this.goalSelector.addGoal(3, new CrabHabits.Follow(this));
        }
        if (this.breeds()) {
            this.goalSelector.addGoal(2, new CrabHabits.Court(this));
            this.goalSelector.addGoal(3, new TemptGoal(this, 1.15, s -> s.is(FOOD), false));
        }
        if (this.grazes()) this.goalSelector.addGoal(4, new CrabHabits.Graze(this));
    }

    @Override
    public boolean isBaby() {
        return this.entityData.get(DATA_BABY);
    }

    @Override
    public void setBaby(boolean baby) {
        if (this.young() == null) return;
        this.entityData.set(DATA_BABY, baby);
        if (this.level().isClientSide()) return;
        this.age = baby ? -GROWS_FOR : 0;
        AttributeInstance health = this.getAttribute(Attributes.MAX_HEALTH);
        if (health == null) return;
        float share = this.getHealth() / this.getMaxHealth();
        health.removeModifier(SMALL.id());
        if (baby) {
            health.addTransientModifier(SMALL);
            this.entityData.set(DATA_HIDDEN, false);
        }
        this.setHealth(Math.max(1.0F, share * this.getMaxHealth()));
    }

    private void grow(int ticks) {
        if (this.age < 0) this.age = Math.min(-1, this.age + ticks);
    }

    @Override
    public float getAgeScale() {
        return this.isBaby() ? 0.36F : 1.0F;
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        Young young = this.isBaby() ? this.young() : null;
        return young != null ? young.size() : super.getDefaultDimensions(pose);
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !this.isBaby() && !this.spares(target) && super.canAttack(target);
    }

    final boolean isInLove() {
        return this.love > 0;
    }

    final void mate(ServerLevel level, CrabEntity other) {
        this.love = other.love = 0;
        if (!(this.getType().create(level, EntitySpawnReason.BREEDING) instanceof CrabEntity child)) return;
        child.setBaby(true);
        child.snapTo(this.position().lerp(other.position(), 0.5).with(net.minecraft.core.Direction.Axis.Y, this.getY()), this.getYRot(), 0.0F);
        child.setPersistenceRequired();
        level.addFreshEntity(child);
        level.broadcastEntityEvent(this, EVENT_LOVE);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean hurt = this.getHealth() < this.getMaxHealth();
        if (!stack.is(FOOD) || this.getTarget() != null || this.isHidden() || !this.isBaby() && (!this.breeds() || !hurt && this.love > 0)) return super.mobInteract(player, hand);
        if (this.level() instanceof ServerLevel level) {
            stack.consume(1, player);
            this.heal(6.0F);
            if (this.isBaby()) this.grow(GROWS_FOR / 10);
            else if (!hurt) this.love = 700;
            this.setPersistenceRequired();
            this.sound(ModSounds.CRAB_EAT.get(), 1.0F, this.isBaby() ? 1.4F : 1.0F);
            level.broadcastEntityEvent(this, this.love > 0 ? EVENT_LOVE : EVENT_GROWS);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_LOVE || id == EVENT_GROWS) for (int i = 0; i < 7; i++) this.level().addParticle(id == EVENT_LOVE ? ParticleTypes.HEART : ParticleTypes.HAPPY_VILLAGER, this.getRandomX(1.0), this.getRandomY() + 0.5, this.getRandomZ(1.0), 0.0, 0.02, 0.0);
        else super.handleEntityEvent(id);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (!super.hurtServer(level, source, damage)) return false;
        if (this.act() == EAT) this.entityData.set(DATA_ACT, (byte) NONE);
        if (this.isBaby() && source.getEntity() instanceof LivingEntity e && !(e instanceof Player p && (p.isCreative() || p.isSpectator())))
            for (CrabEntity c : level.getEntitiesOfClass(CrabEntity.class, this.getBoundingBox().inflate(18.0, 8.0, 18.0), c -> c.getType() == this.getType() && !c.isBaby() && c.guardsYoung() && c.getTarget() == null && c.canAttack(e))) c.setTarget(e);
        return true;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        if (this.age < 0) output.putInt("Age", this.age);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        int age = input.getIntOr("Age", 0);
        if (age >= 0 || this.young() == null) return;
        float health = this.getHealth();
        this.setBaby(true);
        this.setHealth(Math.min(health, this.getMaxHealth()));
        this.age = age;
    }

    // ------------------------------------------------------------------ eating
    /** Starts to pick at something. The plant is left as it is: a meadow would not grow back. */
    final boolean startMeal(BlockPos at) {
        this.meal = at;
        return this.start(EAT);
    }

    private void eat(ServerLevel level) {
        BlockState food = this.meal == null ? null : level.getBlockState(this.meal);
        if (food == null || !food.is(GRAZED) || this.actTicks >= MEAL || alive(this.getTarget()) != null) {
            this.entityData.set(DATA_ACT, (byte) NONE);
            if (this.actTicks >= MEAL) {
                this.heal(3.0F);
                this.grow(1200);
            }
            return;
        }
        this.faceTo(this.meal.getX() + 0.5, this.meal.getZ() + 0.5, 12.0F);
        if (this.actTicks < 8 || this.actTicks % 9 != 0) return;
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, food), this.meal.getX() + 0.5, this.meal.getY() + 0.4, this.meal.getZ() + 0.5, 7, 0.22, 0.2, 0.22, 0.05);
        this.sound(ModSounds.CRAB_EAT.get(), Mth.clamp(0.35F + this.getBbWidth() * 0.3F, 0.4F, 1.3F), this.isBaby() ? 1.45F : Mth.clamp(1.35F - this.getBbWidth() * 0.22F, 0.7F, 1.3F));
    }

    /** Is the blow coming from in front? */
    protected final boolean fromAhead(DamageSource source, double cosine) {
        Vec3 at = source.getSourcePosition();
        if (at == null) return false;
        Vec3 to = new Vec3(at.x - this.getX(), 0.0, at.z - this.getZ());
        return to.lengthSqr() > 1.0E-4 && to.normalize().dot(Vec3.directionFromRotation(0.0F, this.yBodyRot)) > cosine;
    }

    protected final void sound(SoundEvent sound, float volume, float pitch) {
        this.playSound(sound, volume, pitch * (0.93F + this.random.nextFloat() * 0.14F));
    }

    /** Comes close enough, then makes whatever move fits. */
    protected static class Hunt extends Goal {
        private final CrabEntity crab;
        private final double speed;
        private int repath;

        Hunt(CrabEntity crab, double speed) {
            this.crab = crab;
            this.speed = speed;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = this.crab.getTarget();
            return t != null && t.isAlive() && !this.crab.isHidden();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            this.crab.setAggressive(true);
            this.repath = 0;
        }

        @Override
        public void stop() {
            this.crab.setAggressive(false);
            this.crab.getNavigation().stop();
        }

        @Override
        public void tick() {
            LivingEntity t = this.crab.getTarget();
            if (t == null) return;
            this.crab.getLookControl().setLookAt(t, 30.0F, 30.0F);
            if (this.crab.act() != NONE) return;
            double gap = gap(this.crab, t);
            int act = this.crab.rest > 0 ? NONE : this.crab.choose(t, gap);
            if (act != NONE) {
                this.crab.start(act);
                return;
            }
            if (gap < 0.9) {
                this.crab.getNavigation().stop();
                this.crab.faceTo(t, 8.0F);
            } else if (--this.repath <= 0) {
                this.repath = 8 + this.crab.getRandom().nextInt(6);
                if (!this.crab.getNavigation().moveTo(t, this.speed)) this.repath += 10;
            }
        }
    }

    protected static @Nullable LivingEntity alive(@Nullable LivingEntity e) {
        return e != null && e.isAlive() ? e : null;
    }
}
