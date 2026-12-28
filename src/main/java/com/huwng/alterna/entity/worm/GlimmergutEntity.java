package com.huwng.alterna.entity.worm;

import com.huwng.alterna.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import org.jspecify.annotations.Nullable;
import org.joml.Vector3f;
import org.joml.Vector3fc;


/**
 * Glimmergut: a pale, eyeless worm with a glowing gut that lives in a hole in the rock. It never leaves
 * the hole on its own. When something passes in front it rustles, dust falls, and it shoots out, bites,
 * holds on and reels the catch back to the hole for a crushing second bite. Hurt it enough while it is
 * holding and it lets go. A miss leaves it hanging out limp for a moment.
 *
 * It does not use goals or navigation: {@link #tickHunter} is a small state machine that only moves the
 * neck, and {@link WormSpine} turns the neck position into a body.
 */
public class GlimmergutEntity extends Monster {
    public enum Phase {
        /** Inside, only its feelers showing. */
        HIDDEN,
        /** Slowly swaying a little way out. */
        PEEK,
        /** About to strike: draws back, dust falls. */
        WARN,
        STRIKE,
        /** Has something in its mouth and is reeling it in. */
        HOLD,
        /** The catch is at the hole: the big bite. */
        CHEW,
        /** Missed or was blocked: hangs out, easy to hit. */
        LIMP,
        RETRACT,
        /** Its burrow was dug open: thrashes on the ground until it can dig in again. */
        LOOSE;

        static final Phase[] ALL = values();
    }

    public static final double LENGTH = 5.0;
    /** Neck to the middle of the mouth. */
    public static final double JAW = 0.7;
    private static final double REACH = 4.4;
    private static final double REST = -1.15;
    private static final int WARN_TICKS = 14, STRIKE_TICKS = 5, HOLD_TICKS = 46, CHEW_TICKS = 18;

    private static final EntityDataAccessor<Byte> PHASE = SynchedEntityData.defineId(GlimmergutEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Direction> FACING = SynchedEntityData.defineId(GlimmergutEntity.class, EntityDataSerializers.DIRECTION);
    private static final EntityDataAccessor<Vector3fc> NECK = SynchedEntityData.defineId(GlimmergutEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Float> BODY_SCALE = SynchedEntityData.defineId(GlimmergutEntity.class, EntityDataSerializers.FLOAT);

    private final GlimmergutPart[] parts;

    // ---- server
    private boolean settled;
    private int phaseTicks;
    private int cooldown = 20;
    /** Ticks until it is hungry enough to bother with animals. */
    private int sated;
    private int peekTicks;
    private Vec3 neck = Vec3.ZERO;
    private Vec3 from = Vec3.ZERO;
    private Vec3 to = Vec3.ZERO;
    private @Nullable LivingEntity prey;
    private Vec3 grabbedAt = Vec3.ZERO;
    private float damageWhileHolding;
    private int slipping;
    private int limpFor;

    // ---- client, for drawing
    private Vec3 neckShown = Vec3.ZERO, neckShownO = Vec3.ZERO;
    private float mouth, mouthO, glow = 0.3F, glowO = 0.3F, splay, splayO;
    private int clientPhaseTicks;
    private boolean clientReady;

    public GlimmergutEntity(EntityType<? extends GlimmergutEntity> type, Level level) {
        super(type, level);
        this.xpReward = 8;
        this.setPersistenceRequired();
        this.parts = new GlimmergutPart[]{
                new GlimmergutPart(this, 0.9F), new GlimmergutPart(this, 0.7F), new GlimmergutPart(this, 0.7F),
                new GlimmergutPart(this, 0.7F), new GlimmergutPart(this, 0.7F), new GlimmergutPart(this, 0.7F)};
        this.setId(ENTITY_COUNTER.getAndAdd(this.parts.length + 1) + 1);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 36.0).add(Attributes.ATTACK_DAMAGE, 5.0)
                .add(Attributes.ARMOR, 2.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.MOVEMENT_SPEED, 0.0)
                .add(Attributes.FOLLOW_RANGE, 8.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PHASE, (byte) 0);
        builder.define(FACING, Direction.NORTH);
        builder.define(NECK, new Vector3f());
        builder.define(BODY_SCALE, 1.0F);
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

    private void moveParts() {
        WormSpine spine = this.spine(1.0F);
        double scale = this.bodyScale();
        for (int i = 0; i < this.parts.length; i++) {
            GlimmergutPart part = this.parts[i];
            Vec3 c = i == 0 ? spine.at(0.0).add(spine.look().scale(0.35 * scale)) : spine.at((0.35 + (i - 1) * 0.85) * scale);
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

    public Direction facing() {
        return this.entityData.get(FACING);
    }

    /** 1 in the sinkholes, bigger on the deep crack walls. */
    public float bodyScale() {
        return this.entityData.get(BODY_SCALE);
    }

    private Vec3 out() {
        Direction d = this.facing();
        return new Vec3(d.getStepX(), d.getStepY(), d.getStepZ());
    }

    /** Middle of the burrow opening. */
    public Vec3 mouthOfBurrow() {
        return this.getBoundingBox().getCenter().add(this.out().scale(0.5));
    }

    public WormSpine spine(float partialTick) {
        boolean client = this.level().isClientSide();
        double time = this.tickCount + partialTick;
        if (this.phase() == Phase.LOOSE) {
            float yaw = Mth.rotLerp(partialTick, this.yRotO, this.getYRot()) * Mth.DEG_TO_RAD;
            Vec3 base = client ? new Vec3(Mth.lerp(partialTick, this.xo, this.getX()), Mth.lerp(partialTick, this.yo, this.getY()), Mth.lerp(partialTick, this.zo, this.getZ())) : this.position();
            return WormSpine.loose(base.add(0.0, 0.32 * this.bodyScale(), 0.0), new Vec3(-Mth.sin(yaw), 0.0, Mth.cos(yaw)), this.isDeadOrDying() ? 0.0 : time);
        }
        Vec3 n = client ? this.neckShownO.lerp(this.neckShown, partialTick) : this.neck;
        Vec3 out = this.out();
        Phase phase = this.phase();
        // the free part of the body sways; pulled tight while it has something in its mouth
        double sway = phase == Phase.HOLD || phase == Phase.STRIKE || this.isDeadOrDying() ? 0.04 : 0.2;
        Vec3 s1 = Math.abs(out.y) > 0.5 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 s2 = out.cross(s1);
        double free = Mth.clamp(n.dot(out), 0.0, 2.0) * sway;
        Vec3 bow = s1.scale(Math.sin(time * 0.09 + this.getId()) * free * 0.6).add(s2.scale(Math.cos(time * 0.073 + this.getId() * 1.7) * free));
        return WormSpine.burrowed(this.mouthOfBurrow(), out, n, bow);
    }

    public float mouthOpen(float partialTick) {
        return Mth.lerp(partialTick, this.mouthO, this.mouth);
    }

    public float glow(float partialTick) {
        return Mth.lerp(partialTick, this.glowO, this.glow);
    }

    /** 0 = feelers trailing forward out of the hole, 1 = thrown back. */
    public float splay(float partialTick) {
        return Mth.lerp(partialTick, this.splayO, this.splay);
    }

    // ------------------------------------------------------------------ burrow
    /** Puts it into a burrow. {@code cell} is the first block of the tunnel, {@code out} the way it faces. */
    public void settle(BlockPos cell, Direction out, float scale) {
        this.entityData.set(FACING, out);
        this.setBodyScale(scale, true);
        this.settled = true;
        this.setNoGravity(true);
        this.setDeltaMovement(Vec3.ZERO);
        this.snapTo(cell.getX() + 0.5, cell.getY() + (1.0 - this.getBbHeight()) * 0.5, cell.getZ() + 0.5, out.getAxis().isHorizontal() ? out.toYRot() : 0.0F, 0.0F);
        this.neck = this.restNeck();
        this.setPhase(Phase.HIDDEN);
        this.syncNeck();
    }

    private void setBodyScale(float scale, boolean heal) {
        this.entityData.set(BODY_SCALE, scale);
        AttributeInstance health = this.getAttribute(Attributes.MAX_HEALTH);
        AttributeInstance attack = this.getAttribute(Attributes.ATTACK_DAMAGE);
        if (health != null) health.setBaseValue(Math.round(36.0 * scale * scale));
        if (attack != null) attack.setBaseValue(Math.round(5.0 * scale * scale));
        if (heal) this.setHealth(this.getMaxHealth());
    }

    private Vec3 restNeck() {
        return this.out().scale(REST * this.bodyScale());
    }

    /** Looks for rock close by and moves in. */
    private boolean tryDigIn(ServerLevel level, int radius) {
        GlimmergutBurrows.Spot spot = GlimmergutBurrows.nearest(level, this.blockPosition(), this.position(), radius);
        if (spot == null) return false;
        BlockState rock = level.getBlockState(spot.cell());
        if (level.getGameRules().get(GameRules.MOB_GRIEFING)) GlimmergutBurrows.dig(level, spot);
        this.settle(spot.cell(), spot.out(), this.bodyScale());
        this.cooldown = 60;
        this.crumble(level, rock, 24);
        this.playSound(ModSounds.GLIMMERGUT_RETRACT.get(), 1.0F, 0.8F);
        return true;
    }

    private boolean burrowIntact() {
        BlockPos cell = this.blockPosition();
        Direction out = this.facing();
        int solid = 0;
        for (Direction d : Direction.values()) {
            if (d.getAxis() != out.getAxis() && GlimmergutBurrows.isSolid(this.level(), cell.relative(d))) solid++;
        }
        return solid >= 3;
    }

    // ------------------------------------------------------------------ ticking
    @Override
    public void tick() {
        super.tick();
        if (this.level() instanceof ServerLevel level) {
            if (this.isDeadOrDying()) this.tickLimp();
            else if (!this.isNoAi()) this.tickHunter(level);
            this.syncNeck();
        } else {
            this.tickShown();
        }
        this.moveParts();
    }

    private void setPhase(Phase phase) {
        this.entityData.set(PHASE, (byte) phase.ordinal());
        this.phaseTicks = 0;
    }

    private void syncNeck() {
        Vector3fc shown = this.entityData.get(NECK);
        if (Math.abs(shown.x() - this.neck.x) + Math.abs(shown.y() - this.neck.y) + Math.abs(shown.z() - this.neck.z) > 0.004) {
            this.entityData.set(NECK, this.neck.toVector3f());
        }
    }

    private void tickHunter(ServerLevel level) {
        if (!this.settled && this.phase() != Phase.LOOSE && !this.tryDigIn(level, 3)) this.breakLoose();
        if (this.cooldown > 0) this.cooldown--;
        if (this.sated > 0) this.sated--;
        Phase phase = this.phase();
        this.phaseTicks++;
        if (phase != Phase.LOOSE && (this.tickCount + this.getId()) % 20 == 0 && !this.burrowIntact()) {
            this.letGo(false);
            this.breakLoose();
            return;
        }
        Vec3 out = this.out();
        double scale = this.bodyScale();
        switch (phase) {
            case HIDDEN -> {
                this.neck = this.neck.lerp(this.restNeck(), 0.3);
                if (this.watch(level)) return;
                if (this.random.nextInt(500) == 0) {
                    this.peekTicks = 70 + this.random.nextInt(80);
                    this.setPhase(Phase.PEEK);
                }
            }
            case PEEK -> {
                double t = this.phaseTicks * 0.05;
                Vec3 s1 = Math.abs(out.y) > 0.5 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
                Vec3 want = out.scale((0.15 + 0.35 * Math.sin(t * 0.7)) * scale).add(s1.scale(Math.sin(t) * 0.25)).add(out.cross(s1).scale(Math.cos(t * 0.8) * 0.4));
                this.neck = this.neck.lerp(want, 0.06);
                if (this.watch(level)) return;
                if (this.phaseTicks > this.peekTicks) this.setPhase(Phase.RETRACT);
            }
            case WARN -> {
                this.neck = this.neck.lerp(out.scale((REST - 0.3) * scale), 0.25);
                if (this.phaseTicks % 2 == 0) this.crumble(level, level.getBlockState(this.blockPosition().relative(this.dustSide())), 4);
                if (this.phaseTicks >= WARN_TICKS) {
                    if (this.prey == null || !this.inReach(this.prey, 1.25)) {
                        this.prey = null;
                        this.cooldown = 25;
                        this.setPhase(Phase.HIDDEN);
                    } else this.strike(level);
                }
            }
            case STRIKE -> {
                double t = Math.min(1.0, this.phaseTicks / (double) STRIKE_TICKS);
                Vec3 next = this.from.lerp(this.to, 1.0 - (1.0 - t) * (1.0 - t));
                Vec3 mouth = this.mouthOfBurrow();
                Vec3 base = mouth.add(out.scale(0.05));
                Vec3 tip = mouth.add(next).add(this.to.normalize().scale(0.4 * scale));
                HitResult wall = level.clip(new ClipContext(base, tip, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
                if (wall.getType() != HitResult.Type.MISS && next.dot(out) > 0.0) {
                    this.goLimp(18);
                    return;
                }
                this.neck = next;
                LivingEntity caught = this.inJaws(level);
                if (caught != null) this.bite(level, caught);
                else if (t >= 1.0) this.goLimp(26);
            }
            case HOLD -> {
                if (!this.stillHolding()) return;
                double t = Mth.clamp(this.phaseTicks / (double) HOLD_TICKS, 0.0, 1.0);
                t = t * t * (3.0 - 2.0 * t);
                Vec3 end = out.scale(0.4 * scale);
                Vec3 tug = out.cross(new Vec3(0.31, 0.87, 0.37)).normalize().scale(Math.sin(this.phaseTicks * 0.85) * 0.14 * (1.0 - t));
                this.neck = this.from.lerp(end, t).add(tug);
                this.drag();
                if (this.phaseTicks >= HOLD_TICKS) this.setPhase(Phase.CHEW);
            }
            case CHEW -> {
                if (!this.stillHolding()) return;
                double shake = Math.sin(this.phaseTicks * 1.5) * 0.16;
                this.neck = this.neck.lerp(out.scale(0.35 * scale).add(out.cross(new Vec3(0.31, 0.87, 0.37)).normalize().scale(shake)), 0.6);
                this.drag();
                if (this.phaseTicks == CHEW_TICKS / 2 && this.prey != null) {
                    LivingEntity victim = this.prey;
                    this.playSound(ModSounds.GLIMMERGUT_CHEW.get(), 1.4F, 0.9F + this.random.nextFloat() * 0.2F);
                    victim.invulnerableTime = 0;
                    this.wound(level, victim, (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE) * 2.0F);
                    Vec3 jaws = this.jaws();
                    level.sendParticles(ParticleTypes.ITEM_SLIME, jaws.x, jaws.y, jaws.z, 14, 0.25, 0.25, 0.25, 0.05);
                }
                if (this.phaseTicks >= CHEW_TICKS) {
                    this.letGo(true);
                    this.cooldown = 120;
                    this.setPhase(Phase.RETRACT);
                }
            }
            case LIMP -> {
                this.tickLimp();
                if (this.phaseTicks >= this.limpFor) this.setPhase(Phase.RETRACT);
            }
            case RETRACT -> {
                if (this.phaseTicks == 1) this.playSound(ModSounds.GLIMMERGUT_RETRACT.get(), 0.8F, 0.9F + this.random.nextFloat() * 0.2F);
                Vec3 rest = this.restNeck();
                // back out of the bend first, then down the hole
                double ahead = this.neck.dot(out);
                Vec3 onAxis = out.scale(ahead);
                Vec3 want = this.neck.distanceTo(onAxis) > 0.3 && ahead > 0.0 ? onAxis.scale(0.6) : rest;
                Vec3 step = want.subtract(this.neck);
                double speed = 0.26 * scale;
                this.neck = step.length() <= speed ? want : this.neck.add(step.normalize().scale(speed));
                if (this.neck.distanceToSqr(rest) < 0.01) {
                    this.cooldown = Math.max(this.cooldown, 30);
                    this.setPhase(Phase.HIDDEN);
                }
            }
            case LOOSE -> {
                if (this.onGround() && this.phaseTicks % 14 == 0) {
                    this.setYRot(this.getYRot() + (this.random.nextFloat() - 0.5F) * 90.0F);
                    float yaw = this.getYRot() * Mth.DEG_TO_RAD;
                    this.setDeltaMovement(-Mth.sin(yaw) * 0.18, 0.24, Mth.cos(yaw) * 0.18);
                    this.playSound(ModSounds.GLIMMERGUT_AMBIENT.get(), 0.8F, 1.3F);
                }
                if (this.phaseTicks > 70 && this.phaseTicks % 10 == 0 && (this.onGround() || this.isInWater()) && this.tryDigIn(level, 4)) return;
                // no rock anywhere near: it dries out
                if (this.phaseTicks > 400 && this.phaseTicks % 20 == 0) super.hurtServer(level, this.damageSources().dryOut(), 2.0F);
            }
        }
    }

    /** Senses things moving in front of the hole. Sneaking gets you past unless you nearly touch it. */
    private boolean watch(ServerLevel level) {
        if (this.cooldown > 0 || (this.tickCount + this.getId()) % 4 != 0) return false;
        Vec3 mouth = this.mouthOfBurrow();
        double reach = REACH * this.bodyScale();
        LivingEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(mouth, mouth).inflate(reach), this::isPrey)) {
            if (!this.inReach(e, 1.0)) continue;
            double d = e.getBoundingBox().getCenter().distanceTo(mouth);
            if (e.isShiftKeyDown() && d > 1.7) continue;
            if (d < bestDist) {
                bestDist = d;
                best = e;
            }
        }
        if (best == null) return false;
        this.prey = best;
        this.setPhase(Phase.WARN);
        this.playSound(ModSounds.GLIMMERGUT_WARN.get(), 1.3F, 0.9F + this.random.nextFloat() * 0.2F);
        return true;
    }

    private boolean isPrey(LivingEntity e) {
        if (e == this || e instanceof GlimmergutEntity || e instanceof ArmorStand || !e.isAlive() || e.isInvulnerable()) return false;
        if (e instanceof Player p) return !p.isCreative() && !p.isSpectator() && this.canAttack(p);
        return this.sated <= 0 && e.getBbWidth() <= 1.5F && e.getBbHeight() <= 2.6F && this.canAttack(e);
    }

    private boolean inReach(LivingEntity e, double slack) {
        if (!e.isAlive() || e.isRemoved() || e.level() != this.level()) return false;
        Vec3 mouth = this.mouthOfBurrow();
        Vec3 centre = e.getBoundingBox().getCenter();
        Vec3 d = centre.subtract(mouth);
        double dist = d.length();
        if (dist > REACH * this.bodyScale() * slack || d.dot(this.out()) < 0.2 * dist) return false;
        return this.level().clip(new ClipContext(mouth.add(this.out().scale(0.05)), centre, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    private void strike(ServerLevel level) {
        LivingEntity target = this.prey;
        Vec3 centre = target.getBoundingBox().getCenter();
        Vec3 lead = new Vec3(target.getX() - target.xo, target.getY() - target.yo, target.getZ() - target.zo).scale(3.0);
        if (lead.lengthSqr() > 2.25) lead = lead.normalize().scale(1.5);
        Vec3 aim = centre.add(lead).subtract(this.mouthOfBurrow());
        double scale = this.bodyScale(), max = (REACH + 0.3) * scale;
        if (aim.length() > max) aim = aim.normalize().scale(max);
        this.from = this.neck;
        this.to = aim.subtract(aim.normalize().scale(JAW * 0.8 * scale));
        this.setPhase(Phase.STRIKE);
        this.playSound(ModSounds.GLIMMERGUT_STRIKE.get(), 1.5F, 0.9F + this.random.nextFloat() * 0.2F);
    }

    /** Where its mouth is right now. */
    private Vec3 jaws() {
        WormSpine spine = this.spine(1.0F);
        return spine.at(0.0).add(spine.look().scale(JAW * this.bodyScale()));
    }

    private @Nullable LivingEntity inJaws(ServerLevel level) {
        Vec3 jaws = this.jaws();
        double r = 0.55 * this.bodyScale();
        AABB box = new AABB(jaws, jaws).inflate(r);
        if (this.prey != null && this.prey.isAlive() && this.prey.getBoundingBox().intersects(box)) return this.prey;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, this::isPrey)) return e;
        return null;
    }

    private void bite(ServerLevel level, LivingEntity victim) {
        Vec3 towardsWorm = this.jaws().subtract(victim.getEyePosition());
        if (victim.isBlocking() && victim.getViewVector(1.0F).dot(towardsWorm.normalize()) > -0.1) {
            // teeth on a shield: it is stunned
            level.playSound(null, victim.blockPosition(), SoundEvents.SHIELD_BLOCK.value(), victim.getSoundSource(), 1.0F, 0.8F + this.random.nextFloat() * 0.3F);
            this.goLimp(55);
            return;
        }
        if (victim.isPassenger()) victim.stopRiding();
        if (!this.wound(level, victim, (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE))) {
            this.goLimp(20);
            return;
        }
        this.playSound(ModSounds.GLIMMERGUT_BITE.get(), 1.4F, 0.9F + this.random.nextFloat() * 0.2F);
        this.prey = victim;
        this.grabbedAt = victim.position();
        this.damageWhileHolding = 0.0F;
        this.slipping = 0;
        this.from = this.neck;
        this.setPhase(Phase.HOLD);
    }

    private boolean wound(ServerLevel level, LivingEntity victim, float amount) {
        return victim.hurtServer(level, this.damageSources().mobAttack(this), amount);
    }

    private boolean stillHolding() {
        LivingEntity v = this.prey;
        if (v != null && !v.isAlive()) {
            // swallowed
            this.heal(8.0F);
            this.sated = 1200;
            this.prey = null;
            this.cooldown = 160;
            this.setPhase(Phase.RETRACT);
            return false;
        }
        if (v == null || v.isRemoved() || v.level() != this.level() || v.isSpectator() || this.slipping > 8) {
            this.letGo(false);
            this.cooldown = 60;
            this.setPhase(Phase.RETRACT);
            return false;
        }
        return true;
    }

    /** Hauls the catch along with the jaws. */
    private void drag() {
        LivingEntity v = this.prey;
        if (v == null) return;
        WormSpine spine = this.spine(1.0F);
        Vec3 want = this.jaws().add(spine.look().scale(0.25 * this.bodyScale())).subtract(v.getBoundingBox().getCenter());
        this.slipping = want.length() > 2.6 * this.bodyScale() ? this.slipping + 1 : 0;
        Vec3 pull = want.scale(0.55);
        if (pull.length() > 0.9) pull = pull.normalize().scale(0.9);
        this.push(v, pull);
        v.resetFallDistance();
    }

    private void push(LivingEntity v, Vec3 motion) {
        v.setDeltaMovement(motion);
        v.hurtMarked = true;
    }

    /** Lets go of the catch, tossing it back towards where it was standing. */
    private void letGo(boolean finished) {
        LivingEntity v = this.prey;
        this.prey = null;
        if (finished) this.sated = 600;
        Phase phase = this.phase();
        if (v == null || !v.isAlive() || v.level() != this.level() || phase != Phase.HOLD && phase != Phase.CHEW) return;
        Vec3 d = this.grabbedAt.subtract(v.position());
        double ticks = 12.0;
        double vx = d.x / ticks * 1.3, vz = d.z / ticks * 1.3;
        double h = Math.sqrt(vx * vx + vz * vz);
        if (h > 1.0) {
            vx /= h;
            vz /= h;
        }
        this.push(v, new Vec3(vx, Mth.clamp(d.y / ticks + 0.5 * 0.08 * ticks, 0.25, 0.9), vz));
        v.resetFallDistance();
    }

    private void goLimp(int ticks) {
        this.limpFor = ticks;
        this.prey = null;
        this.cooldown = 50;
        this.setPhase(Phase.LIMP);
    }

    /** Hangs down out of the hole under its own weight. */
    private void tickLimp() {
        if (this.phase() == Phase.LOOSE) return;
        Vec3 out = this.out();
        double scale = this.bodyScale();
        double hang = Math.max(1.3, Math.min(this.neck.length(), 2.6 * scale));
        Vec3 want = out.y < -0.5 ? new Vec3(0, -hang, 0)
                : out.y > 0.5 ? new Vec3(Math.cos(this.getId()) * 0.9, 0.35, Math.sin(this.getId()) * 0.9).scale(scale)
                : out.scale(0.75 * scale).add(0.0, -hang * 0.8, 0.0);
        this.neck = this.neck.lerp(want, 0.13);
    }

    private void breakLoose() {
        this.prey = null;
        this.setNoGravity(false);
        this.neck = Vec3.ZERO;
        this.setPhase(Phase.LOOSE);
        this.playSound(ModSounds.GLIMMERGUT_HURT.get(), 1.0F, 1.2F);
    }

    /** A side of the hole for the dust to come from. */
    private Direction dustSide() {
        Direction out = this.facing();
        return out.getAxis().isHorizontal() ? Direction.UP : Direction.NORTH;
    }

    private void crumble(ServerLevel level, BlockState rock, int count) {
        if (rock.isAir()) return;
        Vec3 m = this.mouthOfBurrow().add(this.out().scale(0.08));
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, rock), m.x, m.y + 0.25, m.z, count, 0.3, 0.2, 0.3, 0.02);
    }

    // ------------------------------------------------------------------ client motion
    private void tickShown() {
        Vector3fc n = this.entityData.get(NECK);
        Vec3 target = new Vec3(n.x(), n.y(), n.z());
        if (!this.clientReady) {
            this.clientReady = true;
            this.neckShown = target;
        }
        Phase phase = this.phase();
        this.clientPhaseTicks++;
        this.neckShownO = this.neckShown;
        this.neckShown = this.neckShown.lerp(target, phase == Phase.STRIKE || phase == Phase.HOLD ? 0.85 : 0.5);
        this.mouthO = this.mouth;
        this.glowO = this.glow;
        this.splayO = this.splay;
        boolean dead = this.isDeadOrDying();
        float open = dead ? 0.5F : switch (phase) {
            case HIDDEN -> 0.06F + 0.05F * Mth.sin(this.tickCount * 0.08F);
            case PEEK -> 0.12F + 0.1F * Mth.sin(this.tickCount * 0.15F);
            case WARN -> 0.3F;
            case STRIKE -> 1.0F;
            case HOLD -> 0.42F;
            case CHEW -> 0.45F + 0.4F * Mth.sin(this.clientPhaseTicks * 1.4F);
            case LIMP -> 0.65F;
            case RETRACT -> 0.1F;
            case LOOSE -> 0.4F + 0.35F * Mth.sin(this.tickCount * 0.6F);
        };
        float light = dead ? 0.0F : switch (phase) {
            case HIDDEN, RETRACT -> 0.35F;
            case PEEK -> 0.55F;
            case LIMP -> 0.3F;
            case LOOSE -> 0.6F;
            default -> 1.0F;
        };
        float back = dead ? 0.6F : switch (phase) {
            case HIDDEN -> 0.0F;
            case PEEK, WARN -> 0.15F;
            case LIMP -> 0.55F;
            case LOOSE -> 0.7F;
            default -> 1.0F;
        };
        this.mouth += (open - this.mouth) * (phase == Phase.STRIKE ? 0.7F : 0.4F);
        this.glow += (light - this.glow) * (dead ? 0.12F : 0.3F);
        this.splay += (back - this.splay) * 0.35F;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (PHASE.equals(key)) this.clientPhaseTicks = 0;
        if (BODY_SCALE.equals(key) && this.parts != null) for (GlimmergutPart p : this.parts) p.refreshDimensions();
    }

    // ------------------------------------------------------------------ being hit
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        Phase phase = this.phase();
        // little to aim at down in the hole, nothing to protect it out of it
        if (phase == Phase.HIDDEN) amount *= 0.5F;
        else if (phase == Phase.LOOSE) amount *= 1.5F;
        float before = this.getHealth();
        if (!super.hurtServer(level, source, amount)) return false;
        this.whenHurt(before - this.getHealth(), source.getEntity());
        return true;
    }

    private void whenHurt(float dealt, @Nullable Entity attacker) {
        if (this.isDeadOrDying()) {
            this.letGo(false);
            return;
        }
        Phase phase = this.phase();
        if (phase == Phase.HOLD || phase == Phase.CHEW) {
            this.damageWhileHolding += dealt;
            if (this.damageWhileHolding >= this.breakFreeDamage()) {
                this.letGo(false);
                this.goLimp(14);
                this.cooldown = 90;
            }
        } else if (phase == Phase.HIDDEN || phase == Phase.PEEK) {
            this.cooldown = Math.min(this.cooldown, 5);
        }
    }

    /** Damage that makes it let go of its catch. */
    public float breakFreeDamage() {
        return Math.max(6.0F, this.getMaxHealth() * 0.2F);
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (this.deathTime >= 30 && !this.level().isClientSide() && !this.isRemoved()) {
            this.level().broadcastEntityEvent(this, (byte) 60);
            this.remove(RemovalReason.KILLED);
        }
    }

    // ------------------------------------------------------------------ stays where it is
    private boolean anchored() {
        return this.phase() != Phase.LOOSE;
    }

    @Override
    public void travel(Vec3 input) {
        if (this.anchored()) this.setDeltaMovement(Vec3.ZERO);
        else super.travel(input);
    }

    @Override
    public void move(MoverType type, Vec3 motion) {
        if (!this.anchored()) super.move(type, motion);
    }

    @Override
    public void push(double x, double y, double z) {
        if (!this.anchored()) super.push(x, y, z);
    }

    @Override
    public void knockback(double strength, double x, double z) {
        if (!this.anchored()) super.knockback(strength, x, z);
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
    public boolean startRiding(Entity vehicle, boolean force, boolean sendEventAndTriggers) {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    // ------------------------------------------------------------------ saving
    @Override
    public void addAdditionalSaveData(ValueOutput tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Settled", this.settled && this.anchored());
        tag.putInt("Facing", this.facing().get3DDataValue());
        tag.putFloat("BodyScale", this.bodyScale());
        tag.putInt("Sated", this.sated);
    }

    @Override
    public void readAdditionalSaveData(ValueInput tag) {
        super.readAdditionalSaveData(tag);
        this.sated = tag.getIntOr("Sated", 0);
        this.setBodyScale(Mth.clamp(tag.getFloatOr("BodyScale", 1.0F), 0.5F, 2.0F), false);
        this.settled = tag.getBooleanOr("Settled", false);
        if (this.settled) {
            this.entityData.set(FACING, Direction.from3DDataValue(tag.getIntOr("Facing", Direction.NORTH.get3DDataValue())));
            this.setNoGravity(true);
            this.neck = this.restNeck();
            this.syncNeck();
        }
    }

    // ------------------------------------------------------------------ sounds
    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return this.phase() == Phase.HIDDEN || this.phase() == Phase.PEEK ? ModSounds.GLIMMERGUT_AMBIENT.get() : null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.GLIMMERGUT_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.GLIMMERGUT_DEATH.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 260;
    }
}
