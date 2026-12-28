package com.huwng.alterna.entity.crab;

import com.huwng.alterna.entity.ModEntities;
import com.huwng.alterna.sound.ModSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import org.jspecify.annotations.Nullable;

/**
 * Scuttleraft: a few hundred small crabs clinging to each other, drifting just under the surface of the
 * rift sea like a shadow. It slips under whoever swims or rows above it, spreads its arms of linked
 * crabs, lashes out, drags its catch down and closes around it like a net. Hit it and crabs break off
 * and fight on by themselves; hit it hard and the whole raft bursts apart and gathers again elsewhere.
 *
 * No goals and no path finding: {@link #tickHunter} is a state machine that steers the middle of the
 * raft, {@link RaftShape} says where the crabs go, {@link RaftSwarm} lets them get there.
 */
public class ScuttleraftEntity extends Monster {
    public enum Phase {
        /** Drifting about under the surface. */
        LURK(RaftShape.Form.RAFT),
        /** Has noticed someone and slips underneath. */
        STALK(RaftShape.Form.RAFT),
        /** Arms spread, eyes lit, clattering: about to lash out. */
        WARN(RaftShape.Form.RAFT),
        REACH(RaftShape.Form.RAFT),
        /** Three arms around the catch, hauling it in. */
        HOLD(RaftShape.Form.RAFT),
        /** The whole raft shut around the catch. */
        ENGULF(RaftShape.Form.NET),
        /** Stretched out into a stream, after someone who swims away. */
        CHASE(RaftShape.Form.STREAM),
        /** Burst apart; gathers again. */
        SCATTER(RaftShape.Form.CLOUD),
        /** Out of the water: rolled up into a ball. */
        STRANDED(RaftShape.Form.BALL);

        static final Phase[] ALL = values();
        public final RaftShape.Form form;

        Phase(RaftShape.Form form) {
            this.form = form;
        }
    }

    /** From the middle of the raft down from the surface while it lurks. */
    private static final double DRAFT = 2.2;
    private static final double SIGHT = 26.0, REACH = 11.0;
    private static final int WARN_TICKS = 24, REACH_TICKS = 16, HOLD_TICKS = 70, ENGULF_TICKS = 72, CHASE_TICKS = 90, SCATTER_TICKS = 50;
    private static final int MAX_BROOD = 8;
    private static final double[] BODY_PARTS = {-6.6, -3.3, 0.0, 3.3, 6.6};
    private static final double[] ARM_PARTS = {0.3, 0.62, 0.95};

    private static final EntityDataAccessor<Byte> PHASE = SynchedEntityData.defineId(ScuttleraftEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> PREY = SynchedEntityData.defineId(ScuttleraftEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> ARM = SynchedEntityData.defineId(ScuttleraftEntity.class, EntityDataSerializers.BYTE);

    private final ScuttleraftPart[] parts;

    // ---- both sides
    private final RaftShape shape = new RaftShape();
    private int phaseTicks;
    /** Where the reaching arms end, in the world. */
    private Vec3 tip = Vec3.ZERO;
    private Vec3 drift = Vec3.ZERO;

    // ---- server
    private @Nullable LivingEntity prey;
    private int cooldown = 40, chaseCooldown = 100, sated, lostSight;
    private float heading;
    private float held, anger, shedding;
    private Vec3 away = Vec3.ZERO, cruise = Vec3.ZERO;
    private final List<ScuttlerEntity> brood = new ArrayList<>();

    // ---- client
    private @Nullable RaftSwarm swarm;
    private float awake, awakeO;

    public ScuttleraftEntity(EntityType<? extends ScuttleraftEntity> type, Level level) {
        super(type, level);
        this.xpReward = 40;
        this.setNoGravity(true);
        this.parts = new ScuttleraftPart[BODY_PARTS.length + RaftShape.ARMS * ARM_PARTS.length];
        for (int i = 0; i < this.parts.length; i++) {
            this.parts[i] = i < BODY_PARTS.length ? new ScuttleraftPart(this, -1, 4.6F, 2.2F) : new ScuttleraftPart(this, (i - BODY_PARTS.length) / ARM_PARTS.length, 1.5F, 1.8F);
        }
        this.setId(ENTITY_COUNTER.getAndAdd(this.parts.length + 1) + 1);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 140.0).add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.ARMOR, 4.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PHASE, (byte) 0);
        builder.define(PREY, 0);
        builder.define(ARM, (byte) 0);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (PHASE.equals(key) && this.level().isClientSide()) this.phaseTicks = 0;
    }

    // ------------------------------------------------------------------ hitbox parts
    @Override
    public void setId(int id) {
        super.setId(id);
        if (this.parts != null) {
            for (int i = 0; i < this.parts.length; i++) this.parts[i].setId(id + i + 1);
        }
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public PartEntity<?>[] getParts() {
        return this.parts;
    }

    /** Only its parts can be hit. */
    @Override
    public boolean isPickable() {
        return false;
    }

    private void moveParts() {
        double[] p = new double[3];
        RaftShape.Form form = this.phase().form;
        for (int i = 0; i < this.parts.length; i++) {
            ScuttleraftPart part = this.parts[i];
            int k = i % BODY_PARTS.length;
            if (form == RaftShape.Form.RAFT) {
                if (part.arm < 0) {
                    p[0] = p[1] = 0.0;
                    p[2] = BODY_PARTS[i];
                } else this.shape.arm(part.arm, ARM_PARTS[(i - BODY_PARTS.length) % ARM_PARTS.length], p);
            } else if (form == RaftShape.Form.STREAM) {
                p[0] = p[1] = 0.0;
                p[2] = part.arm < 0 ? 7.0 - k * 4.0 : 9.0 - (i - BODY_PARTS.length) * 0.75;
            } else {
                // around the middle, on the shell of the net, the ball or the cloud
                double r = form == RaftShape.Form.NET ? Mth.lerp(this.shape.close, 5.0, 3.0) : form == RaftShape.Form.BALL ? 1.0 : 4.5;
                double y = 1 - 2 * (i + 0.5) / this.parts.length, s = Math.sqrt(1 - y * y), a = i * 2.39996323;
                p[0] = Math.sin(a) * s * r;
                p[1] = y * r * (form == RaftShape.Form.CLOUD ? 0.5 : 1.0);
                p[2] = Math.cos(a) * s * r;
            }
            Vec3 c = this.toWorld(p[0], p[1], p[2]);
            part.xo = part.xOld = part.getX();
            part.yo = part.yOld = part.getY();
            part.zo = part.zOld = part.getZ();
            part.setPos(c.x, c.y - part.getBbHeight() * 0.5, c.z);
        }
    }

    // ------------------------------------------------------------------ shape
    public Phase phase() {
        return Phase.ALL[Mth.clamp(this.entityData.get(PHASE), 0, Phase.ALL.length - 1)];
    }

    /** The middle of the raft. */
    public Vec3 centre() {
        return new Vec3(this.getX(), this.getY() + this.getBbHeight() * 0.5, this.getZ());
    }

    private Vec3 toWorld(double x, double y, double z) {
        double sin = Mth.sin(this.getYRot() * Mth.DEG_TO_RAD), cos = Mth.cos(this.getYRot() * Mth.DEG_TO_RAD);
        return this.centre().add(x * cos - z * sin, y, x * sin + z * cos);
    }

    private void toRaft(Vec3 d, double[] o) {
        double sin = Mth.sin(this.getYRot() * Mth.DEG_TO_RAD), cos = Mth.cos(this.getYRot() * Mth.DEG_TO_RAD);
        o[0] = d.x * cos + d.z * sin;
        o[1] = d.y;
        o[2] = -d.x * sin + d.z * cos;
    }

    private @Nullable Entity shownPrey() {
        if (!this.level().isClientSide()) return this.prey;
        int id = this.entityData.get(PREY);
        return id == 0 ? null : this.level().getEntity(id);
    }

    private void tickShape() {
        RaftShape s = this.shape;
        Phase phase = this.phase();
        Vec3 moved = new Vec3(this.getX() - this.xo, this.getY() - this.yo, this.getZ() - this.zo);
        if (moved.lengthSqr() < 4.0) this.drift = this.drift.lerp(moved, 0.12);
        this.toRaft(this.drift, s.drift);
        s.time = this.tickCount;
        s.arm = this.entityData.get(ARM);
        s.flare += ((phase == Phase.WARN ? 1.0 : phase == Phase.REACH || phase == Phase.HOLD ? 0.55 : phase == Phase.STALK ? 0.12 : 0.0) - s.flare) * 0.14;
        boolean out = phase == Phase.REACH || phase == Phase.HOLD;
        Entity target = this.shownPrey();
        if (phase == Phase.REACH && this.phaseTicks <= 1) {
            s.update();
            double[] o = new double[3];
            s.arm(s.arm, 1.0, o);
            this.tip = this.toWorld(o[0], o[1], o[2]);
        }
        if (out && target != null) {
            Vec3 d = target.getBoundingBox().getCenter().subtract(this.tip);
            double max = phase == Phase.HOLD ? 3.0 : Math.min(1.25, 0.35 + this.phaseTicks * 0.16);
            this.tip = d.length() <= max ? this.tip.add(d) : this.tip.add(d.normalize().scale(max));
        }
        s.reach += ((out ? 1.0 : 0.0) - s.reach) * (out ? 0.35 : 0.16);
        s.coil += ((phase == Phase.HOLD ? 1.0 : 0.0) - s.coil) * (phase == Phase.HOLD ? 0.22 : 0.4);
        s.close = phase == Phase.ENGULF ? Math.min(1.0, this.phaseTicks / 18.0) : 0.0;
        double[] o = new double[3];
        this.toRaft(this.tip.subtract(this.centre()), o);
        // an arm that lets go swings back from where it was, it does not chase the spot
        double far = Math.sqrt(o[0] * o[0] + o[1] * o[1] + o[2] * o[2]), scale = far > 15.0 ? 15.0 / far : 1.0;
        for (int i = 0; i < 3; i++) s.tip[i] = o[i] * scale;
        s.update();
    }

    /** The crabs, for drawing. Null until the first client tick. */
    public @Nullable RaftSwarm swarm() {
        return this.swarm;
    }

    /** 0 = eyes shut, 1 = all of them lit. */
    public float awake(float partialTick) {
        return Mth.lerp(partialTick, this.awakeO, this.awake);
    }

    // ------------------------------------------------------------------ ticking
    @Override
    public void tick() {
        super.tick();
        this.phaseTicks++;
        this.tickShape();
        if (this.level() instanceof ServerLevel level) {
            if (!this.isDeadOrDying() && !this.isNoAi()) this.tickHunter(level);
        } else this.tickShown();
        this.moveParts();
    }

    private void tickShown() {
        if (this.swarm == null) this.swarm = new RaftSwarm();
        Phase phase = this.phase();
        int alive = Mth.ceil(RaftShape.COUNT * Mth.clamp(0.12F + 0.88F * this.getHealth() / this.getMaxHealth(), 0.0F, 1.0F));
        Vec3 c = this.centre();
        this.swarm.tick(this.level(), this.shape, phase.form, c.x, c.y, c.z, this.getYRot(), alive, this.isDeadOrDying());
        this.awakeO = this.awake;
        float want = this.isDeadOrDying() ? 0.0F : switch (phase) {
            case LURK -> 0.0F;
            case STALK -> 0.3F;
            case STRANDED, SCATTER -> 0.6F;
            default -> 1.0F;
        };
        this.awake += (want - this.awake) * 0.12F;
    }

    private void setPhase(Phase phase) {
        this.entityData.set(PHASE, (byte) phase.ordinal());
        this.phaseTicks = 0;
    }

    private void setPrey(@Nullable LivingEntity e) {
        this.prey = e;
        this.entityData.set(PREY, e == null ? 0 : e.getId());
    }

    private void tickHunter(ServerLevel level) {
        if (this.cooldown > 0) this.cooldown--;
        if (this.chaseCooldown > 0) this.chaseCooldown--;
        if (this.sated > 0) this.sated--;
        if (this.anger > 0.0F) this.anger = Math.max(0.0F, this.anger - 0.12F);
        this.brood.removeIf(e -> e.isRemoved() || !e.isAlive());
        Phase phase = this.phase();
        boolean afloat = this.waterAt(level, this.getX(), this.getY() + 0.4, this.getZ());
        if (!afloat && phase != Phase.STRANDED && phase != Phase.HOLD && phase != Phase.ENGULF) {
            this.setPrey(null);
            this.setPhase(Phase.STRANDED);
            return;
        }
        if (this.prey != null && !this.stillPrey(this.prey)) {
            boolean ate = !this.prey.isAlive() && (phase == Phase.HOLD || phase == Phase.ENGULF);
            this.setPrey(null);
            if (ate) {
                this.heal(25.0F);
                this.sated = 700;
            }
            if (phase != Phase.SCATTER && phase != Phase.STRANDED) {
                this.cooldown = 40;
                this.setPhase(Phase.LURK);
            }
            return;
        }
        double top = this.surface(level);
        switch (phase) {
            case LURK -> this.lurk(level, top);
            case STALK -> this.stalk(level, top);
            case WARN -> {
                this.under(this.prey, top, 5.0, 0.07);
                if (this.phaseTicks % 3 == 0) this.bubbles(level, this.prey, 5);
                if (this.phaseTicks >= WARN_TICKS) this.lash(level);
            }
            case REACH -> {
                this.steer(Vec3.ZERO, 0.1);
                if (this.phaseTicks > 2 && this.tip.distanceTo(this.prey.getBoundingBox().getCenter()) < 0.9 && this.tip.distanceTo(this.centre()) < REACH + 4.0) this.grab(level, this.prey);
                else if (this.phaseTicks >= REACH_TICKS) {
                    this.cooldown = 45;
                    this.setPhase(Phase.STALK);
                }
            }
            case HOLD -> this.haul(level, top);
            case ENGULF -> this.engulf(level);
            case CHASE -> this.chase(level, top);
            case SCATTER -> {
                this.steer(this.away.scale(0.12).add(0.0, this.lift(top - DRAFT - 1.0), 0.0), 0.12);
                if (this.phaseTicks >= SCATTER_TICKS) {
                    this.anger = 0.0F;
                    this.cooldown = 30;
                    this.setPhase(this.prey == null ? Phase.LURK : Phase.STALK);
                }
            }
            case STRANDED -> this.roll(level, afloat);
        }
    }

    // ------------------------------------------------------------------ hunting
    private void lurk(ServerLevel level, double top) {
        if (this.phaseTicks % 50 == 1) this.heading += (this.random.nextFloat() - 0.5F) * 70.0F;
        // keeps off the shore: turns away from shallow water ahead
        Vec3 ahead = this.centre().add(-Mth.sin(this.heading * Mth.DEG_TO_RAD) * 12.0, 0.0, Mth.cos(this.heading * Mth.DEG_TO_RAD) * 12.0);
        if (!this.waterAt(level, ahead.x, ahead.y, ahead.z) || !this.waterAt(level, ahead.x, ahead.y - 3.0, ahead.z)) this.heading += 9.0F;
        double speed = this.sated > 0 ? 0.13 : 0.035;
        this.steer(new Vec3(-Mth.sin(this.heading * Mth.DEG_TO_RAD) * speed, this.lift(top - DRAFT - (this.sated > 0 ? 6.0 : 0.0)), Mth.cos(this.heading * Mth.DEG_TO_RAD) * speed), 0.05);
        this.face(this.heading, this.sated > 0 ? 2.5F : 0.8F);
        if (this.random.nextInt(24) == 0) {
            // the only thing that gives it away from above
            Vec3 at = this.toWorld((this.random.nextDouble() - 0.5) * 7.0, 0.0, (this.random.nextDouble() - 0.5) * 15.0);
            level.sendParticles(ParticleTypes.BUBBLE_POP, at.x, top + 0.05, at.z, 3, 0.3, 0.0, 0.3, 0.01);
        }
        if (this.sated > 0 || this.phaseTicks % 10 != 0) return;
        LivingEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(SIGHT, 16.0, SIGHT), this::isPrey)) {
            double d = e.distanceToSqr(this) * (e instanceof Player ? 0.4 : 1.0);
            if (d < bestDist) {
                bestDist = d;
                best = e;
            }
        }
        if (best != null) {
            this.setPrey(best);
            this.setPhase(Phase.STALK);
        }
    }

    private void stalk(ServerLevel level, double top) {
        LivingEntity p = this.prey;
        if (p == null) {
            this.setPhase(Phase.LURK);
            return;
        }
        double dist = p.getBoundingBox().getCenter().distanceTo(this.centre()), flat = Math.sqrt(this.flatDistanceSqr(p));
        this.under(p, top, 4.0, dist > 14.0 ? 0.15 : 0.10);
        if (this.cooldown > 0) return;
        if (dist < REACH - 1.0 && flat < 9.0 && this.seesFreely(p)) {
            double[] o = new double[3];
            this.toRaft(p.getBoundingBox().getCenter().subtract(this.centre()), o);
            this.entityData.set(ARM, (byte) RaftShape.armTowards(o[0], o[2]));
            this.setPhase(Phase.WARN);
            this.playSound(ModSounds.SCUTTLERAFT_WARN.get(), 2.2F, 0.9F + this.random.nextFloat() * 0.15F);
        } else if (dist > 13.0 && dist < SIGHT + 8.0 && this.chaseCooldown <= 0 && this.phaseTicks > 50 && p.isInWater()) {
            this.setPhase(Phase.CHASE);
            this.playSound(ModSounds.SCUTTLERAFT_CHASE.get(), 2.2F, 1.0F);
        }
    }

    /** Slides under the prey, staying a little to one side of it. */
    private void under(LivingEntity p, double top, double side, double speed) {
        Vec3 c = this.centre();
        double dx = p.getX() - c.x, dz = p.getZ() - c.z, flat = Math.sqrt(dx * dx + dz * dz) + 1.0E-4;
        double go = Mth.clamp((flat - side) * 0.1, -0.5, 1.0) * speed;
        double y = Math.min(top - DRAFT, p.getY() - 3.5);
        this.steer(new Vec3(dx / flat * go, this.lift(y), dz / flat * go), 0.08);
        if (flat > 2.0) this.face((float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F, 1.8F);
    }

    private void lash(ServerLevel level) {
        LivingEntity p = this.prey;
        if (p == null || p.getBoundingBox().getCenter().distanceTo(this.centre()) > REACH + 1.0 || !this.seesFreely(p)) {
            this.cooldown = 20;
            this.setPhase(p == null ? Phase.LURK : Phase.STALK);
            return;
        }
        double[] o = new double[3];
        this.toRaft(p.getBoundingBox().getCenter().subtract(this.centre()), o);
        this.entityData.set(ARM, (byte) RaftShape.armTowards(o[0], o[2]));
        this.setPhase(Phase.REACH);
        this.playSound(ModSounds.SCUTTLERAFT_LASH.get(), 2.0F, 0.9F + this.random.nextFloat() * 0.2F);
    }

    private void grab(ServerLevel level, LivingEntity p) {
        if (p.isBlocking() && p.getViewVector(1.0F).dot(this.tip.subtract(p.getEyePosition()).add(this.centre().subtract(p.getEyePosition()).normalize()).normalize()) > 0.0) {
            level.playSound(null, p.blockPosition(), SoundEvents.SHIELD_BLOCK.value(), p.getSoundSource(), 1.0F, 0.8F + this.random.nextFloat() * 0.3F);
            this.cooldown = 80;
            this.setPhase(Phase.STALK);
            return;
        }
        if (p.isPassenger()) p.stopRiding();
        this.wound(level, p, 0.5F);
        this.held = 0.0F;
        this.lostSight = 0;
        this.setPhase(Phase.HOLD);
        this.playSound(ModSounds.SCUTTLERAFT_GRAB.get(), 2.0F, 0.95F + this.random.nextFloat() * 0.1F);
    }

    /** Hauls the catch in and down. */
    private void haul(ServerLevel level, double top) {
        LivingEntity p = this.prey;
        Vec3 to = this.centre().subtract(p.getBoundingBox().getCenter());
        double dist = to.length();
        this.steer(new Vec3(to.x, 0.0, to.z).normalize().scale(dist > 6.0 ? -0.05 : 0.0).add(0.0, this.lift(Math.min(top - DRAFT - 3.0, p.getY() - 1.0)) * 0.7, 0.0), 0.1);
        this.push(p, to.normalize().scale(Math.min(dist * 0.3, 0.13 + this.phaseTicks * 0.003)).add(this.getDeltaMovement()));
        this.lostSight = dist > REACH + 7.0 ? this.lostSight + 1 : 0;
        if (this.lostSight > 8) {
            this.letGo(60);
            return;
        }
        if (this.phaseTicks % 22 == 0) this.wound(level, p, 0.5F);
        if (this.phaseTicks % 6 == 0) this.bubbles(level, p, 4);
        if (dist < 3.2 || this.phaseTicks >= HOLD_TICKS && dist < 6.0) {
            this.held = 0.0F;
            this.setPhase(Phase.ENGULF);
            this.playSound(ModSounds.SCUTTLERAFT_CHASE.get(), 2.2F, 0.8F);
        } else if (this.phaseTicks >= HOLD_TICKS * 2) this.letGo(80);
    }

    /** Shut around its catch, pinching from all sides. */
    private void engulf(ServerLevel level) {
        LivingEntity p = this.prey;
        Vec3 to = p.getBoundingBox().getCenter().subtract(this.centre());
        this.steer(to.scale(0.25).add(0.0, -0.02, 0.0), 0.3);
        this.push(p, to.scale(-0.25).add(this.getDeltaMovement()));
        if (to.length() > 6.0) {
            this.letGo(60);
            return;
        }
        if (this.phaseTicks >= 16 && this.phaseTicks % 16 == 2) {
            p.invulnerableTime = 0;
            this.wound(level, p, 1.0F);
            this.playSound(ModSounds.SCUTTLERAFT_PINCH.get(), 1.8F, 0.9F + this.random.nextFloat() * 0.25F);
            this.bubbles(level, p, 10);
        }
        if (this.phaseTicks >= ENGULF_TICKS) {
            // had its fill for now: lets go and makes off
            this.sated = 200;
            this.letGo(140);
            this.heading = this.random.nextFloat() * 360.0F;
            this.setPrey(null);
            this.setPhase(Phase.LURK);
        }
    }

    private void chase(ServerLevel level, double top) {
        LivingEntity p = this.prey;
        Vec3 c = this.centre(), to = p.getBoundingBox().getCenter().subtract(c);
        double y = Mth.clamp(to.y * 0.1, -0.2, 0.2);
        if (c.y + y > top - 1.4) y = this.lift(top - 1.6);
        Vec3 flat = new Vec3(to.x, 0.0, to.z);
        this.face((float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F, 7.0F);
        // swims the way it points, so it swings wide in a turn
        float yaw = this.getYRot() * Mth.DEG_TO_RAD;
        double speed = 0.34 * Mth.clamp(this.phaseTicks / 12.0, 0.2, 1.0);
        this.steer(new Vec3(-Mth.sin(yaw) * speed, y, Mth.cos(yaw) * speed), 0.25);
        if (this.phaseTicks % 5 == 0) level.sendParticles(ParticleTypes.BUBBLE, c.x, c.y, c.z, 12, 1.5, 1.0, 1.5, 0.05);
        if (to.length() < 4.0 && this.seesFreely(p)) {
            if (p.isPassenger()) p.stopRiding();
            this.held = 0.0F;
            this.chaseCooldown = 260;
            this.setPhase(Phase.ENGULF);
            this.playSound(ModSounds.SCUTTLERAFT_GRAB.get(), 2.0F, 0.9F);
        } else if (this.phaseTicks >= CHASE_TICKS || flat.length() > 44.0 || !p.isInWater() && this.phaseTicks > 20) {
            this.chaseCooldown = 260;
            this.cooldown = 30;
            this.setPhase(Phase.STALK);
        }
    }

    /** On dry land it is slow and clumsy: a ball of crabs rolling back to the water. */
    private void roll(ServerLevel level, boolean afloat) {
        if (afloat && this.phaseTicks > 10) {
            this.setPhase(Phase.LURK);
            return;
        }
        Vec3 v = this.getDeltaMovement();
        if (this.phaseTicks % 40 == 1) {
            BlockPos at = this.blockPosition(), best = null;
            for (BlockPos q : BlockPos.withinManhattan(at, 14, 6, 14)) {
                if (level.getFluidState(q).is(FluidTags.WATER)) {
                    best = q.immutable();
                    break;
                }
            }
            this.away = best == null ? new Vec3(this.random.nextDouble() - 0.5, 0.0, this.random.nextDouble() - 0.5).normalize() : Vec3.atCenterOf(best).subtract(this.position()).multiply(1, 0, 1).normalize();
        }
        double up = this.onGround() ? this.horizontalCollision ? 0.5 : this.random.nextInt(18) == 0 ? 0.25 : 0.0 : v.y - 0.07;
        this.setDeltaMovement(Mth.lerp(0.15, v.x, this.away.x * 0.13), up, Mth.lerp(0.15, v.z, this.away.z * 0.13));
        this.face((float) (Mth.atan2(this.away.z, this.away.x) * Mth.RAD_TO_DEG) - 90.0F, 4.0F);
    }

    private boolean isPrey(LivingEntity e) {
        if (!this.stillPrey(e)) return false;
        if (!(e instanceof Player || e instanceof Animal && e.getBbWidth() < 2.0F || e instanceof AbstractVillager)) return false;
        double flat = this.flatDistanceSqr(e), high = e.getY() - this.getY();
        // in the water or in a boat; on the shore only right beside it
        if (e.isInWater() || e.isPassenger() && e.getRootVehicle().isInWater()) return high < 9.0;
        return high < 7.0 && flat < 81.0;
    }

    private boolean stillPrey(LivingEntity e) {
        if (!e.isAlive() || e.isRemoved() || e.level() != this.level() || e.isInvulnerable()) return false;
        if (e instanceof Player p && (p.isCreative() || p.isSpectator())) return false;
        return e.distanceToSqr(this) < 48.0 * 48.0 && e.getY() - this.getY() < 14.0 && this.canAttack(e);
    }

    private boolean seesFreely(LivingEntity e) {
        return this.level().clip(new ClipContext(this.centre(), e.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    private double flatDistanceSqr(Entity e) {
        double dx = e.getX() - this.getX(), dz = e.getZ() - this.getZ();
        return dx * dx + dz * dz;
    }

    private boolean wound(ServerLevel level, LivingEntity victim, float share) {
        return victim.hurtServer(level, this.damageSources().mobAttack(this), (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE) * share);
    }

    private void push(LivingEntity v, Vec3 motion) {
        v.setDeltaMovement(motion);
        v.hurtMarked = true;
        v.resetFallDistance();
    }

    private void letGo(int rest) {
        LivingEntity p = this.prey;
        this.cooldown = rest;
        if (p != null && p.isAlive()) this.push(p, p.position().subtract(this.centre()).normalize().scale(0.25).add(0.0, 0.25, 0.0));
        this.setPhase(Phase.STALK);
    }

    private void bubbles(ServerLevel level, @Nullable Entity at, int count) {
        if (at == null) return;
        Vec3 c = at.getBoundingBox().getCenter();
        level.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, c.x, c.y - 1.2, c.z, count, 1.0, 0.7, 1.0, 0.1);
    }

    // ------------------------------------------------------------------ moving
    private boolean waterAt(Level level, double x, double y, double z) {
        return level.getFluidState(BlockPos.containing(x, y, z)).is(FluidTags.WATER);
    }

    /** Height of the water surface over the raft, or a good way up if it is far below it. */
    private double surface(Level level) {
        BlockPos.MutableBlockPos p = BlockPos.containing(this.getX(), this.getY() + 0.4, this.getZ()).mutable();
        for (int i = 0; i < 28; i++) {
            if (!level.getFluidState(p).is(FluidTags.WATER)) return p.getY() - 0.11;
            p.move(0, 1, 0);
        }
        return p.getY();
    }

    /** Vertical speed that brings the middle of the raft to this height. */
    private double lift(double y) {
        return Mth.clamp((y - this.centre().y) * 0.06, -0.16, 0.14);
    }

    private void steer(Vec3 want, double grip) {
        // kept separately: the game drops a mob's speed below 0.003, and a raft drifts slower than that at first
        this.cruise = (this.horizontalCollision || this.verticalCollision ? this.getDeltaMovement() : this.cruise).lerp(want, grip);
        this.setDeltaMovement(this.cruise);
    }

    private void face(float yaw, float max) {
        float next = Mth.approachDegrees(this.getYRot(), yaw, max);
        this.setYRot(next);
        this.setYBodyRot(next);
        this.setYHeadRot(next);
    }

    @Override
    public void travel(Vec3 input) {
        // steered entirely by tickHunter; water does not slow it down
        if (this.isLocalInstanceAuthoritative()) {
            if (this.phase() == Phase.STRANDED || this.isDeadOrDying() || this.isNoAi()) this.cruise = this.getDeltaMovement();
            else this.setDeltaMovement(this.cruise);
            this.move(MoverType.SELF, this.getDeltaMovement());
        }
        if (this.isDeadOrDying()) this.setDeltaMovement(this.getDeltaMovement().scale(0.92).add(0.0, -0.004, 0.0));
    }

    // ------------------------------------------------------------------ taking damage
    boolean hurtPart(ServerLevel level, ScuttleraftPart part, DamageSource source, float amount) {
        return this.hurtAt(level, part.getBoundingBox().getCenter(), part.arm, source, amount);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return this.hurtAt(level, this.centre(), -1, source, amount);
    }

    private boolean hurtAt(ServerLevel level, Vec3 at, int arm, DamageSource source, float amount) {
        float before = this.getHealth();
        // spread out as a cloud there is little to hit
        if (this.phase() == Phase.SCATTER && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) amount *= 0.5F;
        boolean hit = super.hurtServer(level, source, amount);
        float dealt = before - this.getHealth();
        if (hit && dealt > 0.0F) this.shaken(level, at, source, dealt);
        return hit;
    }

    private void shaken(ServerLevel level, Vec3 at, DamageSource source, float dealt) {
        LivingEntity by = source.getEntity() instanceof LivingEntity e && this.stillPrey(e) ? e : null;
        if (this.isDeadOrDying()) {
            this.shed(level, this.centre(), 6, by);
            return;
        }
        this.shedding += dealt;
        while (this.shedding >= 10.0F) {
            this.shedding -= 10.0F;
            this.shed(level, at, 1, by);
        }
        if (this.isNoAi()) return;
        Phase phase = this.phase();
        if (phase == Phase.HOLD) {
            this.held += dealt;
            if (this.held >= this.breakFreeDamage()) {
                // the arms tear, and the crabs that made them up are on their own now
                this.shed(level, this.tip, 3, by);
                this.letGo(90);
                this.playSound(ModSounds.SCUTTLERAFT_BURST.get(), 1.6F, 1.25F);
            }
        } else if (phase == Phase.ENGULF) {
            this.held += dealt;
            if (this.held >= this.breakFreeDamage() + 2.0F) this.burst(level, by);
        } else if (phase != Phase.SCATTER && phase != Phase.STRANDED) {
            this.anger += dealt;
            if (this.prey == null && by != null) {
                this.setPrey(by);
                this.sated = 0;
                this.setPhase(Phase.STALK);
            }
            if (this.anger >= 26.0F) this.burst(level, by);
        }
    }

    /** Damage while it holds someone that makes the arms tear. */
    public float breakFreeDamage() {
        return 12.0F;
    }

    /** The whole raft flies apart, leaves some crabs behind to fight and gathers again further off. */
    private void burst(ServerLevel level, @Nullable LivingEntity by) {
        if (this.prey != null && this.phase() == Phase.ENGULF) this.push(this.prey, new Vec3(0.0, 0.3, 0.0));
        Vec3 from = by == null ? new Vec3(this.random.nextDouble() - 0.5, 0.0, this.random.nextDouble() - 0.5) : this.position().subtract(by.position());
        this.away = from.multiply(1.0, 0.0, 1.0).normalize();
        this.shed(level, this.centre(), 4, by);
        this.setPhase(Phase.SCATTER);
        level.broadcastEntityEvent(this, (byte) 70);
        this.playSound(ModSounds.SCUTTLERAFT_BURST.get(), 2.4F, 0.9F);
        level.sendParticles(ParticleTypes.BUBBLE, this.getX(), this.getY() + 0.7, this.getZ(), 60, 3.0, 1.5, 3.0, 0.3);
    }

    private void shed(ServerLevel level, Vec3 at, int count, @Nullable LivingEntity foe) {
        for (int i = 0; i < count && (this.brood.size() < MAX_BROOD || this.isDeadOrDying()); i++) {
            ScuttlerEntity crab = ModEntities.SCUTTLER.get().create(level, EntitySpawnReason.MOB_SUMMONED);
            if (crab == null) return;
            Vec3 p = at.add((this.random.nextDouble() - 0.5) * 1.6, (this.random.nextDouble() - 0.5) * 0.8, (this.random.nextDouble() - 0.5) * 1.6);
            if (!level.noCollision(crab.getType().getSpawnAABB(p.x, p.y, p.z))) p = this.centre();
            crab.snapTo(p.x, p.y, p.z, this.random.nextFloat() * 360.0F, 0.0F);
            crab.breakOff(this, foe);
            crab.setDeltaMovement((this.random.nextDouble() - 0.5) * 0.5, 0.12 + this.random.nextDouble() * 0.15, (this.random.nextDouble() - 0.5) * 0.5);
            level.addFreshEntity(crab);
            this.brood.add(crab);
        }
    }

    /** A crab climbs back on. */
    void takeBack(ScuttlerEntity crab) {
        this.brood.remove(crab);
        this.heal(4.0F);
        this.playSound(ModSounds.SCUTTLER_STEP.get(), 1.0F, 0.8F);
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (this.deathTime >= 48 && !this.level().isClientSide() && !this.isRemoved()) this.remove(RemovalReason.KILLED);
    }

    // ---- client side of a blow
    @Override
    public void handleDamageEvent(DamageSource source) {
        super.handleDamageEvent(source);
        if (this.swarm == null) return;
        Entity by = source.getDirectEntity();
        Vec3 at = by instanceof LivingEntity e ? e.getEyePosition().add(e.getViewVector(1.0F).scale(2.6)) : by != null ? by.position() : source.getSourcePosition();
        if (at != null) this.swarm.shock(at.x, at.y, at.z, 3.2, 0.7);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 70) {
            Vec3 c = this.centre();
            if (this.swarm != null) this.swarm.shock(c.x, c.y - 1.0, c.z, 12.0, 1.1);
        } else super.handleEntityEvent(id);
    }

    // ------------------------------------------------------------------ odds and ends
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
    public boolean canBreatheUnderwater() {
        return true;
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
    protected void checkFallDamage(double y, boolean onGround, net.minecraft.world.level.block.state.BlockState state, BlockPos pos) {
    }

    @Override
    public boolean startRiding(Entity vehicle, boolean force, boolean sendEventAndTriggers) {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public void addAdditionalSaveData(ValueOutput tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Sated", this.sated);
    }

    @Override
    public void readAdditionalSaveData(ValueInput tag) {
        super.readAdditionalSaveData(tag);
        this.sated = tag.getIntOr("Sated", 0);
    }

    // ------------------------------------------------------------------ sounds
    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return ModSounds.SCUTTLERAFT_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.SCUTTLERAFT_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.SCUTTLERAFT_DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 1.8F;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 220;
    }
}
