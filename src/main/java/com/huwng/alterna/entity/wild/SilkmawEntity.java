package com.huwng.alterna.entity.wild;

import com.huwng.alterna.entity.BodyPart;
import com.huwng.alterna.entity.Ease;
import com.huwng.alterna.sound.ModSounds;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import org.jspecify.annotations.Nullable;

/**
 * Silkmaw: a worm as long as a boat that lives upright in the sea floor. Only its four jaws lie open on the sand. What swims
 * over them is snatched and dragged down. It never leaves its hole; after a miss it stands about in the open for a while,
 * and that is the time to hit it. Buried it hardly feels anything.
 */
public class SilkmawEntity extends Mob implements Enemy {
    public enum Phase {
        BURIED, WARN, LUNGE, HOLD, SWAY;

        static final Phase[] ALL = values();
    }

    public static final int RINGS = 14;
    /** Length of one ring in blocks, and how big the model is drawn. */
    public static final float SIZE = 1.5F, RING = 10.0F * SIZE / 16.0F;
    private static final double REACH = 7.5;
    private static final EntityDataAccessor<Byte> DATA_PHASE = SynchedEntityData.defineId(SilkmawEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> DATA_PREY = SynchedEntityData.defineId(SilkmawEntity.class, EntityDataSerializers.INT);

    private final BodyPart[] parts;
    private int phaseTicks, rest;
    private float hurtWhileHolding;

    // ---- both sides
    private Vec3 head = Vec3.ZERO, headO = Vec3.ZERO, look = new Vec3(0.0, 1.0, 0.0), lookO = this.look;
    private float plane, planeO;
    private boolean placed;
    // ---- client
    public final Ease jaws = new Ease(), flinch = new Ease();

    public SilkmawEntity(EntityType<? extends SilkmawEntity> type, Level level) {
        super(type, level);
        this.xpReward = 12;
        this.setNoGravity(true);
        this.parts = new BodyPart[]{new BodyPart(this, 1.6F, 1.4F), new BodyPart(this, 1.2F, 1.2F), new BodyPart(this, 1.2F, 1.2F), new BodyPart(this, 1.2F, 1.2F), new BodyPart(this, 1.2F, 1.2F)};
        this.setId(ENTITY_COUNTER.getAndAdd(this.parts.length + 1) + 1);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 50.0).add(Attributes.ARMOR, 4.0).add(Attributes.ATTACK_DAMAGE, 7.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.MOVEMENT_SPEED, 0.0).add(Attributes.FOLLOW_RANGE, 12.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_PHASE, (byte) 0);
        builder.define(DATA_PREY, 0);
    }

    public Phase phase() {
        return Phase.ALL[Mth.clamp(this.entityData.get(DATA_PHASE), 0, Phase.ALL.length - 1)];
    }

    private void enter(Phase phase) {
        this.entityData.set(DATA_PHASE, (byte) phase.ordinal());
        this.phaseTicks = 0;
    }

    private @Nullable LivingEntity prey() {
        return this.level().getEntity(this.entityData.get(DATA_PREY)) instanceof LivingEntity e && e.isAlive() ? e : null;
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

    // ------------------------------------------------------------------ hunting
    private boolean edible(LivingEntity e) {
        return e != this && e.isAlive() && !(e instanceof SilkmawEntity) && e.getBbWidth() < 1.6F && e.isInWater() && this.canAttack(e) && this.position().distanceToSqr(e.getBoundingBox().getCenter()) < REACH * REACH
                && e.getY() > this.getY() - 1.5 && this.hasLineOfSight(e);
    }

    @Override
    public boolean hasLineOfSight(Entity e) {
        // from just over the hole: the eyes are down in the sand
        return this.level().clip(new net.minecraft.world.level.ClipContext(this.position().add(0.0, 1.2, 0.0), e.getBoundingBox().getCenter(), net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE, this)).getType() == net.minecraft.world.phys.HitResult.Type.MISS;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        this.phaseTicks++;
        if (this.rest > 0) this.rest--;
        LivingEntity prey = this.prey();
        switch (this.phase()) {
            case BURIED -> {
                if (this.rest > 0 || this.phaseTicks % 5 != 0) return;
                LivingEntity best = null;
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(this.position(), this.position()).inflate(REACH), this::edible)) {
                    // people first, then whatever is nearest
                    if (best == null || e instanceof Player && !(best instanceof Player) || e instanceof Player == best instanceof Player && e.distanceToSqr(this) < best.distanceToSqr(this)) best = e;
                }
                if (best == null) return;
                this.entityData.set(DATA_PREY, best.getId());
                this.enter(Phase.WARN);
                this.playSound(ModSounds.SILKMAW_STIR.get(), 1.4F, 1.0F);
                this.sand(level, 12);
            }
            case WARN -> {
                if (prey == null) this.enter(Phase.BURIED);
                else if (this.phaseTicks >= 14) {
                    this.enter(Phase.LUNGE);
                    this.playSound(ModSounds.SILKMAW_LUNGE.get(), 2.0F, 1.0F);
                    this.sand(level, 60);
                }
            }
            case LUNGE -> {
                if (prey != null && this.head.distanceTo(prey.getBoundingBox().getCenter()) < 1.5 + prey.getBbWidth() * 0.5) {
                    this.playSound(ModSounds.SILKMAW_BITE.get(), 1.8F, 1.0F);
                    prey.hurtServer(level, this.damageSources().mobAttack(this), (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE));
                    this.hurtWhileHolding = 0.0F;
                    this.enter(Phase.HOLD);
                } else if (this.phaseTicks > 13 || prey == null) this.enter(Phase.SWAY);
            }
            case HOLD -> {
                if (prey == null || this.phaseTicks > 50 || this.hurtWhileHolding >= 8.0F || prey.distanceToSqr(this.head) > 20.0) {
                    this.enter(this.hurtWhileHolding >= 8.0F ? Phase.SWAY : Phase.BURIED);
                    this.rest = 120;
                    return;
                }
                Vec3 to = this.head.add(this.look.scale(0.6)).subtract(prey.getBoundingBox().getCenter());
                prey.setDeltaMovement(to.scale(0.45));
                prey.hurtMarked = true;
                prey.fallDistance = 0.0;
                if (this.phaseTicks % 12 == 0) prey.hurtServer(level, this.damageSources().mobAttack(this), 2.0F);
            }
            case SWAY -> {
                if (this.phaseTicks > 60) {
                    this.enter(Phase.BURIED);
                    this.rest = 60;
                    this.playSound(ModSounds.SILKMAW_STIR.get(), 1.4F, 0.8F);
                }
            }
        }
    }

    private void sand(ServerLevel level, int count) {
        BlockState s = level.getBlockState(this.blockPosition().below());
        if (!s.isAir()) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s), this.getX(), this.getY() + 0.2, this.getZ(), count, 0.6, 0.15, 0.6, 0.15);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        Phase phase = this.phase();
        if (phase == Phase.BURIED && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_ARMOR)) damage *= 0.25F;
        if (!super.hurtServer(level, source, damage)) return false;
        this.hurtWhileHolding += damage;
        if (phase == Phase.BURIED && source.getEntity() instanceof LivingEntity e && this.edible(e)) this.rest = Math.min(this.rest, 10);
        return true;
    }

    // ------------------------------------------------------------------ the body, the same on both sides
    @Override
    public void aiStep() {
        super.aiStep();
        this.setDeltaMovement(Vec3.ZERO);
        this.yBodyRot = this.yHeadRot = 0.0F;
        this.setYRot(0.0F);
        Phase phase = this.phase();
        LivingEntity prey = this.prey();
        Vec3 hole = this.position(), goal, turn;
        double rate, time = (this.tickCount + this.getId() * 37) * 0.05;
        Vec3 at = prey == null ? hole.add(Math.sin(this.getId() * 1.7) * 4.0, 3.0, Math.cos(this.getId() * 1.7) * 4.0) : prey.getBoundingBox().getCenter();
        Vec3 side = at.subtract(hole).multiply(1.0, 0.0, 1.0);
        side = side.lengthSqr() < 0.04 ? new Vec3(Math.sin(this.getId() * 1.7), 0.0, Math.cos(this.getId() * 1.7)) : side.normalize();
        switch (phase) {
            case BURIED -> {
                goal = hole.add(0.0, -0.92 + Math.sin(time) * 0.05, 0.0);
                turn = new Vec3(0.0, 1.0, 0.0);
                rate = 0.10;
            }
            case WARN -> {
                goal = hole.add(0.0, 0.1, 0.0);
                turn = side.scale(0.35).add(0.0, 1.0, 0.0);
                rate = 0.2;
            }
            case LUNGE -> {
                goal = at.subtract(at.subtract(hole).normalize().scale(1.0));
                turn = at.subtract(this.head);
                rate = 0.30;
            }
            case HOLD -> {
                goal = hole.add(side.scale(0.4)).add(0.0, 1.5 + Math.sin(this.tickCount * 0.8) * 0.35, 0.0);
                turn = side.scale(0.8).add(Math.sin(this.tickCount * 0.9) * 0.4, 0.8, Math.cos(this.tickCount * 0.9) * 0.4);
                rate = 0.09;
            }
            default -> {
                goal = hole.add(side.scale(2.2 + Math.sin(time) * 0.6)).add(0.0, 4.2 + Math.sin(time * 1.7) * 0.5, 0.0);
                turn = at.subtract(this.head).add(0.0, -0.5, 0.0);
                rate = 0.12;
            }
        }
        if (!this.placed) {
            this.placed = true;
            this.head = hole.add(0.0, -0.92, 0.0);
            this.plane = (float) (Mth.atan2(side.x, side.z) * Mth.RAD_TO_DEG);
            this.planeO = this.plane;
            this.headO = this.head;
        }
        this.headO = this.head;
        this.lookO = this.look;
        this.planeO = this.plane;
        this.head = this.head.lerp(goal, rate);
        if (turn.lengthSqr() > 1.0E-4) this.look = this.look.lerp(turn.normalize(), 0.25).normalize();
        this.plane = Mth.rotLerp(0.25F, this.plane, (float) (Mth.atan2(side.x, side.z) * Mth.RAD_TO_DEG));
        this.moveParts();
        if (this.level().isClientSide()) {
            float open = switch (phase) {
                case BURIED -> 1.16F + (float) Math.sin(time * 1.3) * 0.06F;
                case WARN -> 0.95F;
                case LUNGE -> 0.85F;
                case HOLD -> 0.08F + (float) Math.max(0.0, Math.sin(this.tickCount * 0.5)) * 0.12F;
                default -> 0.42F + (float) Math.sin(time * 2.2) * 0.18F;
            };
            this.jaws.to(open, phase == Phase.HOLD ? 0.65F : 0.25F);
            this.flinch.to(this.hurtTime > 5 ? 1.0F : 0.0F, 0.4F);
        }
    }

    private void moveParts() {
        Vec3[] line = this.line(1.0F);
        for (int i = 0; i < this.parts.length; i++) {
            BodyPart part = this.parts[i];
            Vec3 c = i == 0 ? this.head : line[Math.min(line.length - 1, i * 2)];
            part.setOldPosAndRot();
            part.setPos(c.x, Math.max(c.y - part.getBbHeight() * 0.5, this.getY() - part.getBbHeight() + 0.15), c.z);
        }
    }

    public Vec3 head(float partial) {
        return this.headO.lerp(this.head, partial);
    }

    public Vec3 look(float partial) {
        Vec3 v = this.lookO.lerp(this.look, partial);
        return v.lengthSqr() < 1.0E-4 ? this.look : v.normalize();
    }

    /** The direction the body leans in, degrees, 0 = +z, 90 = +x. */
    public float plane(float partial) {
        return Mth.rotLerp(partial, this.planeO, this.plane);
    }

    /** The joints between the rings from the head down, RINGS + 1 of them. What does not fit in between lies straight down in the ground. */
    public Vec3[] line(float partial) {
        Vec3 nose = this.head(partial), dir = this.look(partial), hole = this.position(), d = nose.subtract(dir.scale(0.35));
        double far = d.distanceTo(hole);
        Vec3 a = hole.add(0.0, -2.0, 0.0), b = hole.add(0.0, Math.min(3.4, far * 0.62), 0.0), c = d.subtract(dir.scale(Math.min(3.0, far * 0.42)));
        Vec3[] joints = new Vec3[RINGS + 1];
        joints[0] = d;
        int n = 1;
        Vec3 last = d;
        for (int k = 1; k <= 90 && n <= RINGS; k++) {
            double t = 1.0 - k / 90.0, u = 1.0 - t;
            Vec3 p = a.scale(u * u * u).add(b.scale(3.0 * u * u * t)).add(c.scale(3.0 * u * t * t)).add(d.scale(t * t * t));
            while (n <= RINGS && p.distanceTo(joints[n - 1]) >= RING) {
                Vec3 step = p.subtract(joints[n - 1]);
                joints[n] = joints[n - 1].add(step.scale(RING / step.length()));
                n++;
            }
            last = p;
        }
        for (; n <= RINGS; n++) joints[n] = joints[n - 1].add(0.0, -RING, 0.0);
        return joints;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {}

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceSqr) {
        return !this.hasCustomName();
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.SILKMAW_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.SILKMAW_DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 1.6F;
    }
}
