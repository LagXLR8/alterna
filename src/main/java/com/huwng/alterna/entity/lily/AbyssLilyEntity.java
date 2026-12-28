package com.huwng.alterna.entity.lily;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import org.jspecify.annotations.Nullable;

/**
 * An animal that passes for a plant: a pale stalk as tall as a tree with a crown of feathered arms, grown
 * onto the sea floor. It leaves everyone alone who does the same. Whoever touches or strikes it is seized by
 * the arms and held until it has calmed down or been hurt enough; then it stays shut for a while. Its heart
 * hangs unprotected at the foot of the stalk and takes double damage.
 */
public class AbyssLilyEntity extends Mob {
    public enum Phase {
        /** Open, swaying; nothing bothers it. */
        CALM,
        /** The arms fly shut around whoever touched it. */
        SNAP,
        HOLD,
        /** Closed like a bud. */
        SHUT;

        static final Phase[] ALL = values();
    }

    /** From the ground to where the arms begin, at scale 1. */
    public static final double STALK = 7.6;
    private static final int STALK_PARTS = 6;
    private static final int SNAP_TICKS = 7, HOLD_TICKS = 64, SHUT_TICKS = 220, BITE_EVERY = 16;
    /** How far from the crown the arms can catch something. */
    private static final double REACH = 6.0;

    private static final EntityDataAccessor<Byte> PHASE = SynchedEntityData.defineId(AbyssLilyEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> BODY_SCALE = SynchedEntityData.defineId(AbyssLilyEntity.class, EntityDataSerializers.FLOAT);
    /** Entity id of what it is after, or 0. */
    private static final EntityDataAccessor<Integer> CATCH = SynchedEntityData.defineId(AbyssLilyEntity.class, EntityDataSerializers.INT);

    private final AbyssLilyPart[] parts;

    // ---- server
    private int phaseTicks;
    private float hurtWhileHolding;

    // ---- both sides: how far the crown leans over to its catch
    private Vec3 lean = Vec3.ZERO, leanO = Vec3.ZERO;
    // ---- client
    private float open = 1.0F, openO = 1.0F, stir, stirO;

    public AbyssLilyEntity(EntityType<? extends AbyssLilyEntity> type, Level level) {
        super(type, level);
        this.xpReward = 6;
        this.setPersistenceRequired();
        this.setNoGravity(true);
        this.parts = new AbyssLilyPart[STALK_PARTS + 1];
        for (int i = 0; i < STALK_PARTS; i++) this.parts[i] = new AbyssLilyPart(this, 0.55F, 1.1F);
        this.parts[STALK_PARTS] = new AbyssLilyPart(this, 1.7F, 1.5F);
        this.setId(ENTITY_COUNTER.getAndAdd(this.parts.length + 1) + 1);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 40.0).add(Attributes.ATTACK_DAMAGE, 2.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.MOVEMENT_SPEED, 0.0).add(Attributes.FOLLOW_RANGE, 8.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PHASE, (byte) 0);
        builder.define(BODY_SCALE, 1.0F);
        builder.define(CATCH, 0);
    }

    // ------------------------------------------------------------------ hitboxes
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

    private void moveParts() {
        for (int i = 0; i < this.parts.length; i++) {
            AbyssLilyPart part = this.parts[i];
            Vec3 c = this.stalk(i == STALK_PARTS ? 1.06 : (i + 1.0) / STALK_PARTS - 0.04, 1.0F);
            part.xo = part.xOld = part.getX();
            part.yo = part.yOld = part.getY();
            part.zo = part.zOld = part.getZ();
            part.setPos(c.x, c.y - part.getBbHeight() * (i == STALK_PARTS ? 0.25 : 0.5), c.z);
        }
    }

    // ------------------------------------------------------------------ shape
    public Phase phase() {
        return Phase.ALL[Mth.clamp(this.entityData.get(PHASE), 0, Phase.ALL.length - 1)];
    }

    public float bodyScale() {
        return this.entityData.get(BODY_SCALE);
    }

    /** A place on the stalk, 0 at the ground and 1 at the crown. */
    public Vec3 stalk(double t, float partialTick) {
        double high = STALK * this.bodyScale(), time = this.tickCount + partialTick, seed = this.getId() * 1.7, bend = t * t;
        double sway = (this.isDeadOrDying() ? 0.1 : 0.55) * this.bodyScale();
        Vec3 over = this.leanO.lerp(this.lean, partialTick);
        double x = sway * bend * (Math.sin(time * 0.021 + seed) + 0.5 * Math.sin(time * 0.034 + seed * 2.0 + t * 2.0));
        double z = sway * bend * (Math.cos(time * 0.018 + seed * 1.3) + 0.5 * Math.cos(time * 0.031 + seed + t * 2.0));
        double drop = (over.x * over.x + over.z * over.z) * 0.055 * bend;
        return new Vec3(this.getX() + x + over.x * bend, this.getY() + 0.5 + (high - 0.5) * t - drop, this.getZ() + z + over.z * bend);
    }

    public Vec3 crown() {
        return this.stalk(1.0, 1.0F).add(0.0, 0.7 * this.bodyScale(), 0.0);
    }

    /** 1 spread wide, 0 shut. */
    public float open(float partialTick) {
        return Mth.lerp(partialTick, this.openO, this.open);
    }

    /** How excited it is, for its light. */
    public float stir(float partialTick) {
        return Mth.lerp(partialTick, this.stirO, this.stir);
    }

    /** Puts it onto the ground, for the world generator. */
    public void settle(double x, double y, double z, float scale) {
        this.setBodyScale(scale);
        this.setHealth(this.getMaxHealth());
        this.snapTo(x, y, z, 0.0F, 0.0F);
    }

    private void setBodyScale(float scale) {
        this.entityData.set(BODY_SCALE, scale);
        AttributeInstance health = this.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) health.setBaseValue(Math.round(40.0 * scale));
    }

    // ------------------------------------------------------------------ behaviour
    @Override
    protected void registerGoals() {
    }

    private void setPhase(Phase phase) {
        this.entityData.set(PHASE, (byte) phase.ordinal());
        this.phaseTicks = 0;
    }

    public @Nullable LivingEntity caught() {
        int id = this.entityData.get(CATCH);
        return id != 0 && this.level().getEntity(id) instanceof LivingEntity living && living.isAlive() ? living : null;
    }

    @Override
    public void tick() {
        super.tick();
        this.setDeltaMovement(Vec3.ZERO);
        this.leanOver();
        if (this.level() instanceof ServerLevel level) {
            if (!this.isDeadOrDying()) this.behave(level);
        } else {
            this.openO = this.open;
            this.stirO = this.stir;
            Phase phase = this.phase();
            float want = this.isDeadOrDying() ? 0.45F : switch (phase) {
                case CALM -> 1.0F;
                case SNAP -> 0.35F;
                case HOLD -> 0.22F;
                case SHUT -> 0.0F;
            };
            this.open += (want - this.open) * (phase == Phase.SNAP || phase == Phase.HOLD ? 0.4F : 0.04F);
            this.stir += ((phase == Phase.CALM || phase == Phase.SHUT ? 0.0F : 1.0F) - this.stir) * 0.15F;
        }
        this.moveParts();
    }

    private void leanOver() {
        this.leanO = this.lean;
        LivingEntity target = this.phase() == Phase.SNAP || this.phase() == Phase.HOLD ? this.caught() : null;
        Vec3 want = Vec3.ZERO;
        if (target != null) {
            Vec3 d = target.getBoundingBox().getCenter().subtract(this.getX(), 0.0, this.getZ());
            double far = Math.sqrt(d.x * d.x + d.z * d.z), most = 4.2 * this.bodyScale();
            // half way over to what it is reaching for
            double share = far < 1.0E-3 ? 0.0 : Math.min(most, Math.max(0.0, far - 0.6)) / far * (this.phase() == Phase.SNAP ? 1.0 : 0.8);
            want = new Vec3(d.x * share, 0.0, d.z * share);
        }
        this.lean = this.lean.lerp(want, this.phase() == Phase.SNAP ? 0.45 : 0.12);
    }

    private static boolean canBother(Entity e) {
        return e instanceof LivingEntity living && living.isAlive() && !living.isSpectator() && !(e instanceof AbyssLilyEntity) && !(e instanceof Player p && p.isCreative());
    }

    private void behave(ServerLevel level) {
        this.phaseTicks++;
        switch (this.phase()) {
            case CALM -> {
                if ((this.tickCount + this.getId() & 3) != 0) return;
                AABB around = this.parts[STALK_PARTS].getBoundingBox().inflate(0.15).minmax(this.getBoundingBox());
                for (Entity e : level.getEntities(this, around, AbyssLilyEntity::canBother)) {
                    AABB box = e.getBoundingBox();
                    boolean touches = false;
                    for (AbyssLilyPart part : this.parts) touches |= box.intersects(part.getBoundingBox());
                    if (touches) {
                        this.seize((LivingEntity) e);
                        return;
                    }
                }
            }
            case SNAP -> {
                LivingEntity target = this.caught();
                if (this.phaseTicks < SNAP_TICKS) return;
                if (target == null || !this.inReach(target)) {
                    this.shut();
                    return;
                }
                this.hurtWhileHolding = 0.0F;
                this.setPhase(Phase.HOLD);
                this.squeeze(level, target);
            }
            case HOLD -> {
                LivingEntity target = this.caught();
                if (target == null || !canBother(target) || this.phaseTicks > HOLD_TICKS || target.getBoundingBox().getCenter().distanceTo(this.crown()) > REACH * this.bodyScale()) {
                    this.shut();
                    return;
                }
                Vec3 pull = this.crown().subtract(target.getBoundingBox().getCenter());
                double far = pull.length();
                target.setDeltaMovement(far < 0.4 ? pull.scale(0.3) : pull.scale(Math.min(0.42, far * 0.3) / far));
                target.hurtMarked = true;
                target.resetFallDistance();
                if (this.phaseTicks % BITE_EVERY == 0) this.squeeze(level, target);
            }
            case SHUT -> {
                if (this.phaseTicks % 40 == 0) this.heal(1.0F);
                if (this.phaseTicks > SHUT_TICKS) this.setPhase(Phase.CALM);
            }
        }
    }

    private boolean inReach(LivingEntity target) {
        Vec3 c = target.getBoundingBox().getCenter();
        double s = this.bodyScale();
        // anywhere along the stalk: the crown bends down to it
        return c.y < this.getY() + (STALK + 4.0) * s && Math.hypot(c.x - this.getX(), c.z - this.getZ()) < REACH * s && c.y > this.getY() - 1.5;
    }

    private void seize(LivingEntity target) {
        this.entityData.set(CATCH, target.getId());
        this.setPhase(Phase.SNAP);
        this.playSound(SoundEvents.CONDUIT_ATTACK_TARGET, 1.4F, 0.6F);
    }

    private void squeeze(ServerLevel level, LivingEntity target) {
        target.hurtServer(level, this.damageSources().mobAttack(this), (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE));
        this.playSound(SoundEvents.HONEY_BLOCK_SLIDE, 1.0F, 0.6F);
    }

    private void shut() {
        this.entityData.set(CATCH, 0);
        this.setPhase(Phase.SHUT);
        this.playSound(SoundEvents.BIG_DRIPLEAF_TILT_DOWN, 1.4F, 0.5F);
    }

    // ------------------------------------------------------------------ being hit

    /** The box of the animal itself is its heart. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return this.hurtStalk(level, source, amount * 2.0F);
    }

    boolean hurtStalk(ServerLevel level, DamageSource source, float amount) {
        float before = this.getHealth();
        if (!super.hurtServer(level, source, amount) || this.isDeadOrDying()) return false;
        Phase phase = this.phase();
        if (phase == Phase.HOLD) {
            this.hurtWhileHolding += before - this.getHealth();
            if (this.hurtWhileHolding >= this.getMaxHealth() * 0.2F) this.shut();
        } else if (phase != Phase.SNAP) {
            if (source.getEntity() instanceof LivingEntity attacker && canBother(attacker) && this.inReach(attacker)) this.seize(attacker);
            else this.shut();
        }
        return true;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        this.entityData.set(CATCH, 0);
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (this.deathTime >= 40 && !this.level().isClientSide() && !this.isRemoved()) {
            this.level().broadcastEntityEvent(this, (byte) 60);
            this.remove(RemovalReason.KILLED);
        }
    }

    // ------------------------------------------------------------------ stays where it is
    @Override
    public void travel(Vec3 input) {
    }

    /** Only falls when the ground under it is gone. */
    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide() || this.tickCount % 20 != 0) return;
        BlockPos below = BlockPos.containing(this.getX(), this.getY() - 0.1, this.getZ());
        if (this.level().getBlockState(below).getCollisionShape(this.level(), below).isEmpty()) this.setPos(this.getX(), this.getY() - 0.5, this.getZ());
    }

    @Override
    public void move(MoverType type, Vec3 motion) {
    }

    @Override
    public void push(double x, double y, double z) {
    }

    @Override
    public void knockback(double strength, double x, double z) {
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean isInWall() {
        return false;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean startRiding(Entity vehicle, boolean force, boolean sendEventAndTriggers) {
        return false;
    }

    @Override
    public Direction getMotionDirection() {
        return Direction.NORTH;
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SLIME_HURT_SMALL;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SLIME_DEATH_SMALL;
    }

    // ------------------------------------------------------------------ saving
    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putFloat("BodyScale", this.bodyScale());
        output.putBoolean("Shut", this.phase() != Phase.CALM);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        this.setBodyScale(Mth.clamp(input.getFloatOr("BodyScale", 1.0F), 0.4F, 2.0F));
        super.readAdditionalSaveData(input);
        if (input.getBooleanOr("Shut", false)) this.setPhase(Phase.SHUT);
    }
}
