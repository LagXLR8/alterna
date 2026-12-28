package com.huwng.alterna.entity.wyrm;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.AlternaParticles;
import com.huwng.alterna.entity.Footed;
import com.huwng.alterna.sound.ModSounds;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.event.EventHooks;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Vinewyrm: a long, shear-jawed climber that lives on the Giant Vines and eats their fruit. It leaves
 * travellers alone until they come close, then warns them off, and attacks whoever stays, touches its vine
 * or cuts into it: it breathes a bank of stinging smoke, strikes out of it and pulls back to the vine, or
 * drops on them from above. Any meat thrown on the ground buys safe passage while it eats.
 *
 * On the vine it moves by hand over {@link VinePath}; only off the vine, where it is slow and soft, does it
 * use the ordinary navigation. {@link WyrmBody} works out the body for both.
 */
public class VinewyrmEntity extends Monster implements Footed {
    public enum Phase {
        /** Crawling about its vine, or walking when it is off it. */
        PROWL,
        /** Lying flat with folded fins, hard to tell from the leaves. */
        REST,
        /** Fins up, hissing. */
        THREAT,
        /** Swells its throat. */
        INHALE,
        /** Breathes out smoke, throat bare. */
        EXHALE,
        /** Draws its neck back. */
        COIL,
        LUNGE,
        RETRACT,
        /** Stretches slowly towards food. */
        REACH,
        GNAW,
        /** About to jump down. */
        CROUCH,
        LEAP,
        /** Hit in the throat or stopped by a shield. */
        CHOKE;

        static final Phase[] ALL = values();

        /** The body is slid out from the vine. */
        boolean reaches() {
            return this == LUNGE || this == RETRACT || this == REACH || this == GNAW;
        }
    }

    /** Meat and fish: anything it accepts as an offering. */
    public static final TagKey<Item> TRIBUTE = TagKey.create(Registries.ITEM, Alterna.id("vinewyrm_tribute"));

    /** It ignores everyone farther away than this. */
    public static final double TERRITORY = 16.0;
    /** How far the chest can leave the vine. */
    private static final double SLIDE = 3.5;
    private static final double REACH = WyrmBody.FRONT + SLIDE;
    private static final double HALF = 0.5;
    /** Ticks someone can stay near before it has had enough; twice as fast up close. */
    private static final int PATIENCE = 300;
    private static final int INHALE_TICKS = 18, EXHALE_TICKS = 28, COIL_TICKS = 9, LUNGE_TICKS = 5, RETRACT_TICKS = 11, CROUCH_TICKS = 13;
    private static final int REGROW_TICKS = 24000;

    private static final EntityDataAccessor<Byte> PHASE = SynchedEntityData.defineId(VinewyrmEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> CLINGING = SynchedEntityData.defineId(VinewyrmEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> HEADING = SynchedEntityData.defineId(VinewyrmEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Vector3fc> LOOK = SynchedEntityData.defineId(VinewyrmEntity.class, EntityDataSerializers.VECTOR3);

    private final VinewyrmPart[] parts;
    private final WyrmBody body = new WyrmBody();
    private final WyrmBody.Motion motion = new WyrmBody.Motion();
    private final WyrmLegs legs = new WyrmLegs();
    /** The vine around it, as each side reads it from its own blocks. */
    private @Nullable VinePath path;
    private int pathAge;

    // ---- server: place on the vine
    private double y, a, heading;
    private double pace;
    private int spin = 1;
    private double homeY = Double.NaN;
    private boolean mustHaveVine, resume;

    // ---- server: mood
    private int phaseTicks;
    private int calm;
    private int patience, trespass;
    private @Nullable LivingEntity enemy;
    private int anger;
    private int hiding;
    private int biteCooldown, smokeCooldown = 40, leapCooldown = 60, hissCooldown;
    private int outOfReach;
    private int shiftTicks;
    private double shiftUp = 1.6, shiftSide;
    private float throatDamage;
    private double travelled;

    // ---- server: what it is reaching for
    private Vec3 reachFrom = Vec3.ZERO, reachDir = Vec3.ZERO;
    private double reachFar;
    private int reachTicks;
    private boolean landed, homing;

    // ---- server: food
    private @Nullable ItemEntity tribute;
    private int tributeTicks, meals, lastRefused = -1;
    /** Where on the vine it eats from. */
    private double @Nullable [] perch;
    private int hunger = 1200;
    private @Nullable BlockPos melon;
    private int melonTicks;
    private final List<Bite> eaten = new ArrayList<>();

    // ---- server: wandering
    private int restFor = 60;
    private double goalY;
    private boolean roaming;
    private int airTicks, groundTicks;
    private @Nullable Vec3 wayBack;

    // ---- client, for drawing
    private float headingShown;
    private boolean clientReady;
    private int clientPhaseTicks;
    private final float[] shown = new float[4], shownO = new float[4];

    /** A fruit block it ate, and when. */
    private record Bite(BlockPos pos, long when) {
        static final Codec<Bite> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockPos.CODEC.fieldOf("pos").forGetter(Bite::pos), Codec.LONG.fieldOf("when").forGetter(Bite::when)).apply(i, Bite::new));
    }

    public VinewyrmEntity(EntityType<? extends VinewyrmEntity> type, Level level) {
        super(type, level);
        this.xpReward = 15;
        this.setPersistenceRequired();
        this.moveControl = new GroundControl(this);
        this.parts = new VinewyrmPart[]{
                new VinewyrmPart(this, 0.85F, false), new VinewyrmPart(this, 0.7F, true), new VinewyrmPart(this, 0.95F, false),
                new VinewyrmPart(this, 0.9F, false), new VinewyrmPart(this, 0.7F, false), new VinewyrmPart(this, 0.6F, false)};
        this.setId(ENTITY_COUNTER.getAndAdd(this.parts.length + 1) + 1);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 60.0).add(Attributes.ATTACK_DAMAGE, 8.0)
                .add(Attributes.ARMOR, 4.0).add(Attributes.KNOCKBACK_RESISTANCE, 0.7).add(Attributes.MOVEMENT_SPEED, 0.17)
                .add(Attributes.STEP_HEIGHT, 1.0).add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PHASE, (byte) 0);
        builder.define(CLINGING, false);
        builder.define(HEADING, 0.0F);
        builder.define(LOOK, new Vector3f());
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
        WyrmBody b = this.body;
        this.movePart(this.parts[0], b.neck[2].add(b.look.scale(0.45)));
        this.movePart(this.parts[1], b.throat());
        this.movePart(this.parts[2], b.pos[WyrmBody.WAIST]);
        this.movePart(this.parts[3], b.pos[WyrmBody.HIPS]);
        this.movePart(this.parts[4], b.pos[WyrmBody.TAIL + 1]);
        this.movePart(this.parts[5], b.pos[WyrmBody.TAIL + 3]);
    }

    private void movePart(VinewyrmPart part, Vec3 c) {
        part.xo = part.xOld = part.getX();
        part.yo = part.yOld = part.getY();
        part.zo = part.zOld = part.getZ();
        part.setPos(c.x, c.y - part.getBbHeight() * 0.5, c.z);
    }

    // ------------------------------------------------------------------ state seen from outside
    public Phase phase() {
        return Phase.ALL[Mth.clamp(this.entityData.get(PHASE), 0, Phase.ALL.length - 1)];
    }

    public boolean clinging() {
        return this.entityData.get(CLINGING);
    }

    public WyrmBody body() {
        return this.body;
    }

    public WyrmLegs legs() {
        return this.legs;
    }

    @Override
    public @Nullable Feet feet() {
        return this.legs.ready() ? this.legs : null;
    }

    public Vec3 chest() {
        return new Vec3(this.getX(), this.getY() + HALF, this.getZ());
    }

    /** The throat is bare while it draws breath and while it breathes out. */
    public boolean throatBare() {
        Phase p = this.phase();
        return p == Phase.INHALE || p == Phase.EXHALE;
    }

    public @Nullable LivingEntity enemy() {
        return this.enemy;
    }

    private void setPhase(Phase phase) {
        this.entityData.set(PHASE, (byte) phase.ordinal());
        this.phaseTicks = 0;
    }

    private void lookAt(@Nullable Vec3 point) {
        Vec3 d = point == null ? Vec3.ZERO : point.subtract(this.body.placed() ? this.body.neck[2] : this.chest());
        if (d.lengthSqr() > 1.0E-4) d = d.normalize();
        Vector3fc now = this.entityData.get(LOOK);
        if (Math.abs(now.x() - d.x) + Math.abs(now.y() - d.y) + Math.abs(now.z() - d.z) > 0.04) this.entityData.set(LOOK, d.toVector3f());
    }

    private void setChest(Vec3 c) {
        this.setPos(c.x, c.y - HALF, c.z);
    }

    // ------------------------------------------------------------------ ticking
    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) this.tickShown();
        this.poseBody();
        this.moveParts();
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        this.phaseTicks++;
        if (this.calm > 0) this.calm--;
        if (this.biteCooldown > 0) this.biteCooldown--;
        if (this.smokeCooldown > 0) this.smokeCooldown--;
        if (this.leapCooldown > 0) this.leapCooldown--;
        if (this.hissCooldown > 0) this.hissCooldown--;
        if (this.hiding > 0) this.hiding--;
        if (this.hunger > 0) this.hunger--;
        if ((this.tickCount + this.getId()) % 200 == 0) this.regrow(level);
        this.checkEnemy();
        if ((this.tickCount + this.getId()) % 10 == 0) this.smellTribute(level);
        if (this.clinging()) this.onVine(level);
        else this.offVine(level);
        if (this.clinging()) {
            float h = this.entityData.get(HEADING);
            if (Math.abs(WyrmBody.wrap(h - this.heading)) > 0.02) this.entityData.set(HEADING, (float) this.heading);
            Vec3 f = WyrmBody.along(this.path, this.y, this.a, this.heading);
            if (f.horizontalDistanceSqr() > 0.01) this.setYRot((float) (Mth.atan2(f.z, f.x) * Mth.RAD_TO_DEG) - 90.0F);
            this.yBodyRot = this.yHeadRot = this.getYRot();
        }
    }

    private void poseBody() {
        WyrmBody.Motion m = this.motion;
        Phase phase = this.phase();
        boolean client = this.level().isClientSide(), cling = this.clinging();
        m.chest = this.chest();
        if (client) {
            if (!cling) this.path = null;
            else if (this.path == null || ++this.pathAge > 50 || !this.path.covers(m.chest.y)) {
                VinePath fresh = phase.reaches() && this.path != null ? this.path : VinePath.trace(this.level(), m.chest, 4.6, 14, 14);
                this.path = fresh != null && fresh.covers(m.chest.y) ? fresh : null;
                this.pathAge = 0;
            }
        }
        m.path = cling ? this.path : null;
        if (m.path != null && !phase.reaches()) {
            m.y = client ? m.chest.y : this.y;
            m.a = client ? m.path.angleOf(m.chest) : this.a;
            m.heading = client ? this.headingShown : this.heading;
        }
        float yaw = this.getYRot() * Mth.DEG_TO_RAD;
        m.facing = new Vec3(-Mth.sin(yaw), 0.0, Mth.cos(yaw));
        m.grounded = this.onGround() || cling;
        m.limp = this.isDeadOrDying();
        m.reaching = cling && phase.reaches();
        Vector3fc l = this.entityData.get(LOOK);
        m.look = m.limp ? Vec3.ZERO : new Vec3(l.x(), l.y(), l.z());
        m.raise = m.limp ? 0.0 : switch (phase) {
            case REST -> 0.0;
            case PROWL -> cling ? 0.12 : 0.3;
            case THREAT -> 0.85 + 0.1 * Math.sin(this.tickCount * 0.12);
            case INHALE -> 1.0;
            case EXHALE -> 0.7;
            case COIL -> 0.8;
            case CROUCH -> 0.2;
            case CHOKE -> 0.35 + 0.25 * Math.sin(this.tickCount * 0.9);
            default -> 0.15;
        };
        m.pull = phase == Phase.COIL ? 1.0 : phase == Phase.INHALE ? 0.6 : phase == Phase.CROUCH ? 0.5 : 0.0;
        this.body.tick(this.level(), m);
        if (client) this.legs.tick(this.level(), this, this.body, m.path, m.grounded && !m.limp, this.body.away());
    }

    // ------------------------------------------------------------------ on the vine
    private void onVine(ServerLevel level) {
        boolean stretched = this.phase().reaches();
        if (!stretched && (this.path == null || ++this.pathAge > (this.phase() == Phase.REST ? 120 : 40))) this.path = null;
        if (this.path == null) {
            this.path = VinePath.trace(level, new Vec3(this.getX(), this.y, this.getZ()), 4.6, 28, 28);
            this.pathAge = 0;
            if (this.resume && this.path != null) {
                this.resume = false;
                this.y = this.path.clampY(this.y, 1.0);
                this.a = this.path.nearestOpen(this.y, this.path.angleOf(this.chest()));
            }
        }
        if (this.path == null || !this.path.covers(this.y) || !this.path.usable(this.y)) {
            this.letGo();
            return;
        }
        switch (this.phase()) {
            case PROWL, REST, THREAT, GNAW, REACH -> this.live(level);
            case INHALE -> {
                if (this.enemy == null) {
                    this.setPhase(Phase.PROWL);
                    return;
                }
                this.lookAt(this.enemy.getBoundingBox().getCenter());
                if (this.phaseTicks >= INHALE_TICKS) {
                    this.setPhase(Phase.EXHALE);
                    this.playSound(ModSounds.VINEWYRM_SMOKE.get(), 1.6F, 0.9F + this.random.nextFloat() * 0.2F);
                }
            }
            case EXHALE -> {
                if (this.phaseTicks == 2) this.breatheSmoke(level);
                if (this.phaseTicks < 16 && this.phaseTicks % 2 == 0) this.puff(level, 4, 0.35);
                if (this.phaseTicks >= EXHALE_TICKS) {
                    this.biteCooldown = Math.min(this.biteCooldown, 6);
                    this.setPhase(Phase.THREAT);
                }
            }
            case COIL -> {
                if (this.enemy != null) this.lookAt(this.enemy.getBoundingBox().getCenter());
                if (this.phaseTicks >= COIL_TICKS) this.lunge();
            }
            case LUNGE -> this.tickLunge(level);
            case RETRACT -> {
                double t = Mth.clamp(this.phaseTicks / (double) this.reachTicks, 0.0, 1.0);
                double left = this.reachFar * (1.0 - t * t * (3.0 - 2.0 * t));
                this.setChest(this.reachFrom.add(this.reachDir.scale(left)));
                if (t >= 1.0) this.setPhase(this.enemy != null ? Phase.THREAT : Phase.PROWL);
            }
            case CROUCH -> {
                if (this.enemy == null || !this.enemy.isAlive()) {
                    this.setPhase(Phase.PROWL);
                    return;
                }
                this.lookAt(this.enemy.getBoundingBox().getCenter());
                if (this.phaseTicks >= CROUCH_TICKS) this.leap(level);
            }
            case CHOKE -> {
                this.lookAt(null);
                if (this.phaseTicks % 8 == 1) this.puff(level, 3, 0.15);
                if (this.phaseTicks >= 46) this.setPhase(this.enemy != null ? Phase.THREAT : Phase.PROWL);
            }
            case LEAP -> this.setPhase(Phase.PROWL);
        }
        if (this.clinging() && !this.phase().reaches()) {
            Vec3 want = this.path.point(this.y, this.a, 0.44);
            Vec3 now = this.chest();
            // the surface can shift a little when it is read again
            this.setChest(now.distanceToSqr(want) > 9.0 ? want : now.lerp(want, 0.6));
        }
    }

    /** What to do next, most pressing first. */
    private void live(ServerLevel level) {
        if (this.tribute != null) this.seekTribute(level);
        else if (this.phase() == Phase.REACH || this.phase() == Phase.GNAW || this.melon != null && this.enemy == null) this.eatFruit(level);
        else if (this.enemy != null) this.fight(level);
        else if (this.calm <= 0 && this.warnOff(level)) {
            this.roaming = false;
            this.melon = null;
        } else this.idle(level);
    }

    /** Crawls towards a place on the vine; true once it is there or cannot get closer. */
    private boolean crawl(double toY, double toA, double speed) {
        VinePath p = this.path;
        toY = p.clampY(toY, 1.2);
        double r = p.radius(this.y, this.a) + 0.44;
        double da = WyrmBody.wrap(toA - this.a);
        int way = da >= 0.0 ? 1 : -1;
        boolean blocked = false;
        if (Math.abs(da) > 0.2 && !p.wayAround(this.y, this.a, this.a + da, way)) {
            if (p.wayAround(this.y, this.a, this.a + da, -way)) da -= way * Math.PI * 2.0;
            else {
                blocked = true;
                da = 0.0;
            }
        }
        double du = da * r, dv = toY - this.y, left = Math.sqrt(du * du + dv * dv);
        if (left < 0.3) {
            this.pace *= 0.6;
            return true;
        }
        double turn = WyrmBody.wrap(Math.atan2(du, dv) - this.heading);
        // wide turns: the body has to follow round the bend
        double most = 0.022 + this.pace * 0.62;
        this.heading = WyrmBody.wrap(this.heading + Mth.clamp(turn, -most, most));
        double want = Math.min(speed, 0.02 + left * 0.2) * Math.max(0.5, Math.cos(Mth.clamp(turn, -1.4, 1.4)));
        this.pace += (want - this.pace) * 0.25;
        double ny = p.clampY(this.y + Math.cos(this.heading) * this.pace, 1.0);
        double na = this.a + Math.sin(this.heading) * this.pace / r;
        if (!p.usable(ny)) return true;
        if (!p.open(ny, na)) {
            double free = p.nearestOpen(ny, na);
            // squeezes past the edge of the rock without jumping
            na = this.a + Mth.clamp(WyrmBody.wrap(free - this.a), -0.12, 0.12);
        }
        this.y = ny;
        this.a = WyrmBody.wrap(na);
        this.travelled += this.pace;
        if (this.travelled > 0.85) {
            this.travelled = 0.0;
            this.playSound(ModSounds.VINEWYRM_STEP.get(), speed > 0.12 ? 0.6F : 0.35F, 0.85F + this.random.nextFloat() * 0.3F);
        }
        return blocked && Math.abs(dv) < 0.5;
    }

    private void idle(ServerLevel level) {
        if (this.patience > 0) this.patience -= 2;
        if (!this.roaming) {
            if (this.phase() != Phase.REST) this.setPhase(Phase.REST);
            this.pace *= 0.6;
            if (this.phaseTicks % 90 == 20) {
                this.lookAt(this.random.nextInt(3) == 0 ? this.body.neck[2].add(this.random.nextGaussian(), this.random.nextGaussian() * 0.6, this.random.nextGaussian()) : null);
            }
            if (--this.restFor > 0) return;
            if (this.hunger <= 0 && this.findFruit(level)) return;
            this.roaming = true;
            this.lookAt(null);
            double up = this.path.clampY(this.y + 26.0, 1.5) - this.y, down = this.y - this.path.clampY(this.y - 26.0, 1.5);
            double drift = Mth.clamp((this.homeY - this.y) / 24.0, -1.0, 1.0);
            boolean climb = down < 4.0 || up >= 4.0 && this.random.nextDouble() < 0.5 + 0.5 * drift;
            this.goalY = this.y + (climb ? 1.0 : -1.0) * Math.min(climb ? up : down, 7.0 + this.random.nextInt(11));
            this.spin = this.random.nextBoolean() ? 1 : -1;
            return;
        }
        if (this.phase() != Phase.PROWL) this.setPhase(Phase.PROWL);
        // winds round the vine on its way, turning back where rock closes it off
        double left = this.goalY - this.y;
        if (!this.path.open(this.y, this.a + this.spin * 0.45)) this.spin = -this.spin;
        boolean stuck = this.crawl(this.y + Mth.clamp(left, -1.4, 1.4), this.a + this.spin * 0.62, 0.085);
        if (Math.abs(left) < 0.8 || stuck && this.phaseTicks > 40 || this.phaseTicks > 500) {
            this.roaming = false;
            this.restFor = 80 + this.random.nextInt(200);
        }
    }

    // ------------------------------------------------------------------ territory
    private boolean isIntruder(Player p) {
        return p.isAlive() && !p.isCreative() && !p.isSpectator() && this.canAttack(p);
    }

    /** Watches whoever is inside its territory; false when nobody is. */
    private boolean warnOff(ServerLevel level) {
        Player who = null;
        double best = TERRITORY * TERRITORY;
        for (Player p : level.players()) {
            double d = p.distanceToSqr(this.chest());
            if (d < best && this.isIntruder(p) && (d < 64.0 || this.hasLineOfSight(p))) {
                best = d;
                who = p;
            }
        }
        if (who == null) {
            this.trespass = 0;
            return false;
        }
        double dist = Math.sqrt(best);
        if (this.phase() != Phase.THREAT) {
            this.setPhase(Phase.THREAT);
            this.hissCooldown = 0;
        }
        this.lookAt(who.getEyePosition());
        if (this.hissCooldown <= 0) {
            this.hissCooldown = 55 + this.random.nextInt(35);
            this.playSound(ModSounds.VINEWYRM_HISS.get(), 1.5F, 0.9F + this.random.nextFloat() * 0.2F);
            this.puff(level, 2, 0.12);
        }
        // turns to face them, without coming down to meet them
        this.crawl(this.y + Mth.clamp(who.getY() + 2.5 - this.y, -1.0, 1.0), this.path.angleOf(who.position()), 0.05);
        this.patience += dist < 8.0 ? 2 : 1;
        this.trespass = this.touchesVine(who) ? this.trespass + 1 : Math.max(0, this.trespass - 1);
        if (this.patience > PATIENCE || this.trespass > 12) this.provoke(who);
        return true;
    }

    /** On the vine itself, or hanging against it. */
    private boolean touchesVine(LivingEntity e) {
        if (this.level().getBlockState(e.getBlockPosBelowThatAffectsMyMovement()).is(VinePath.VINE)) return true;
        if (this.path == null || e.onGround() || !this.path.covers(e.getY())) return false;
        Vec3 c = this.path.centre(e.getY());
        double dx = e.getX() - c.x, dz = e.getZ() - c.z;
        return Math.sqrt(dx * dx + dz * dz) < this.path.radius(e.getY(), Math.atan2(dz, dx)) + 0.9;
    }

    /** Whether that block is part of the vine it sits on, or of a fruit hanging from it. */
    public boolean owns(BlockPos pos) {
        VinePath p = this.path;
        if (p == null) return false;
        Vec3 at = Vec3.atCenterOf(pos), c = p.centre(Mth.clamp(at.y, p.bottom(), p.top()));
        double dx = at.x - c.x, dz = at.z - c.z;
        return dx * dx + dz * dz < 49.0;
    }

    /** Turns on someone. */
    public void provoke(LivingEntity who) {
        if (this.isDeadOrDying() || who == this || who instanceof VinewyrmEntity || who instanceof Player p && !this.isIntruder(p) || !this.canAttack(who)) return;
        if (this.enemy == null) {
            this.playSound(ModSounds.VINEWYRM_ROAR.get(), 1.8F, 0.95F + this.random.nextFloat() * 0.1F);
            if (this.phase() == Phase.REST || this.phase() == Phase.PROWL) this.setPhase(this.clinging() ? Phase.THREAT : Phase.PROWL);
        }
        this.enemy = who;
        this.setTarget(who);
        this.anger = 400;
        this.calm = 0;
        this.patience = PATIENCE / 2;
        this.tribute = null;
        this.melon = null;
        this.roaming = false;
    }

    private void checkEnemy() {
        LivingEntity e = this.enemy;
        if (e == null) return;
        boolean gone = !e.isAlive() || e.isRemoved() || e.level() != this.level() || e instanceof Player p && !this.isIntruder(p);
        if (!gone && e.distanceToSqr(this.chest()) < TERRITORY * TERRITORY * 1.3) this.anger = Math.max(this.anger, 160);
        if (gone || --this.anger <= 0) {
            this.enemy = null;
            this.setTarget(null);
            this.patience = 0;
            this.hiding = 0;
        }
    }

    // ------------------------------------------------------------------ fighting
    private void fight(ServerLevel level) {
        LivingEntity e = this.enemy;
        if (this.phase() != Phase.THREAT) this.setPhase(Phase.THREAT);
        Vec3 at = e.getBoundingBox().getCenter(), from = this.chest();
        double dist = at.distanceTo(from);
        this.lookAt(at);
        double facing = this.path.angleOf(at);
        if (this.hiding > 0) {
            // shot at from out of reach: puts the vine between them
            this.crawl(this.y, facing + Math.PI, 0.2);
            return;
        }
        boolean sees = this.clear(this.body.neck[2], at);
        boolean inReach = sees && dist < REACH - 0.2;
        this.outOfReach = inReach ? 0 : this.outOfReach + 1;
        if (sees && this.smokeCooldown <= 0 && dist < 10.0 && this.phaseTicks > 8) {
            this.smokeCooldown = 280 + this.random.nextInt(100);
            this.throatDamage = 0.0F;
            this.setPhase(Phase.INHALE);
            this.playSound(ModSounds.VINEWYRM_INHALE.get(), 1.4F, 0.9F + this.random.nextFloat() * 0.2F);
            return;
        }
        if (inReach && this.biteCooldown <= 0 && this.phaseTicks > 4) {
            this.setPhase(Phase.COIL);
            this.playSound(ModSounds.VINEWYRM_COIL.get(), 1.0F, 0.9F + this.random.nextFloat() * 0.2F);
            return;
        }
        if (this.leapCooldown <= 0 && this.outOfReach > 40 && sees && this.canDropOn(e)) {
            this.setPhase(Phase.CROUCH);
            this.playSound(ModSounds.VINEWYRM_HISS.get(), 1.5F, 0.75F);
            return;
        }
        // stays a little above them on their side of the vine, never long in one spot
        if (--this.shiftTicks <= 0) {
            this.shiftTicks = 22 + this.random.nextInt(26);
            this.shiftUp = 0.6 + this.random.nextDouble() * 2.2;
            this.shiftSide = (this.shiftSide > 0.0 ? -1.0 : 1.0) * (0.25 + this.random.nextDouble() * 0.6);
        }
        this.crawl(this.path.clampY(at.y + this.shiftUp, 1.5), facing + this.shiftSide, 0.15);
    }

    private boolean clear(Vec3 from, Vec3 to) {
        return this.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    private boolean mayBite(LivingEntity e) {
        return e != this && !(e instanceof VinewyrmEntity) && !(e instanceof ArmorStand) && e.isAlive() && (e == this.enemy || e instanceof Player p && this.isIntruder(p));
    }

    private void breatheSmoke(ServerLevel level) {
        Vec3 mouth = this.body.jaws();
        Vec3 aim = this.enemy != null ? this.enemy.getBoundingBox().getCenter().subtract(mouth) : this.body.look.scale(4.0);
        // it slows by 0.82 a tick, so it covers about 5.5 times its first step
        double far = Mth.clamp(aim.length() * 0.85, 1.5, 7.0);
        SmokeCloudEntity.release(level, mouth, aim.normalize().scale(far * 0.18), 3.4F, 170, this, true);
    }

    private void puff(ServerLevel level, int count, double spread) {
        Vec3 j = this.body.jaws();
        level.sendParticles(AlternaParticles.WYRM_SMOKE.get(), j.x, j.y, j.z, count, spread, spread, spread, 0.015);
    }

    /** Starts sliding out from the vine so that the jaws end up at {@code target}. */
    private void reachFor(Vec3 target, int ticks, Phase phase) {
        this.reachFrom = this.chest();
        Vec3 d = target.subtract(this.reachFrom);
        this.reachDir = d.normalize();
        this.reachFar = Mth.clamp(d.length() - WyrmBody.FRONT, 0.0, SLIDE);
        this.reachTicks = ticks;
        this.setPhase(phase);
        this.lookAt(target);
    }

    private void retract(int ticks) {
        Vec3 d = this.chest().subtract(this.reachFrom);
        this.reachFar = d.length();
        if (this.reachFar > 0.01) this.reachDir = d.normalize();
        this.reachTicks = ticks;
        this.setPhase(Phase.RETRACT);
    }

    private void lunge() {
        LivingEntity e = this.enemy;
        if (e == null || !e.isAlive()) {
            this.setPhase(Phase.PROWL);
            return;
        }
        Vec3 lead = new Vec3(e.getX() - e.xo, 0.0, e.getZ() - e.zo).scale(2.5);
        if (lead.lengthSqr() > 1.44) lead = lead.normalize().scale(1.2);
        this.landed = false;
        this.reachFor(e.getBoundingBox().getCenter().add(lead), LUNGE_TICKS, Phase.LUNGE);
        this.playSound(ModSounds.VINEWYRM_LUNGE.get(), 1.5F, 0.9F + this.random.nextFloat() * 0.2F);
    }

    private void tickLunge(ServerLevel level) {
        double t = Mth.clamp(this.phaseTicks / (double) this.reachTicks, 0.0, 1.0);
        double out = this.reachFar * (1.0 - (1.0 - t) * (1.0 - t));
        Vec3 next = this.reachFrom.add(this.reachDir.scale(out));
        if (out > 0.6 && !this.clear(this.reachFrom.add(this.reachDir.scale(0.6)), next.add(this.reachDir.scale(0.5)))) {
            this.endLunge(level);
            return;
        }
        this.setChest(next);
        if (!this.landed && this.phaseTicks >= 2) this.snapAt(level, 0.55, (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE));
        if (this.phaseTicks >= this.reachTicks + 2) this.endLunge(level);
    }

    private void endLunge(ServerLevel level) {
        this.biteCooldown = this.landed ? 45 + this.random.nextInt(20) : 26 + this.random.nextInt(14);
        this.retract(RETRACT_TICKS);
    }

    /** Snaps the jaws shut on whatever is between them. */
    private boolean snapAt(ServerLevel level, double size, float damage) {
        Vec3 jaws = this.body.jaws();
        AABB box = new AABB(jaws, jaws).inflate(size).expandTowards(this.body.look.scale(-0.9));
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, this::mayBite)) {
            this.landed = true;
            Vec3 way = this.body.look;
            if (e.isBlocking() && e.getViewVector(1.0F).dot(way) < 0.1) {
                level.playSound(null, e.blockPosition(), SoundEvents.SHIELD_BLOCK.value(), e.getSoundSource(), 1.0F, 0.8F + this.random.nextFloat() * 0.3F);
                this.stagger();
                return true;
            }
            this.playSound(ModSounds.VINEWYRM_SNAP.get(), 1.5F, 0.9F + this.random.nextFloat() * 0.2F);
            if (e.hurtServer(level, this.damageSources().mobAttack(this), damage)) {
                level.sendParticles(ParticleTypes.CRIT, jaws.x, jaws.y, jaws.z, 8, 0.2, 0.2, 0.2, 0.2);
            }
            return true;
        }
        if (this.phaseTicks == this.reachTicks) this.playSound(ModSounds.VINEWYRM_SNAP.get(), 1.0F, 1.15F);
        return false;
    }

    /** Out of the fight for a moment. */
    private void stagger() {
        this.biteCooldown = 60;
        this.setPhase(Phase.CHOKE);
        this.playSound(ModSounds.VINEWYRM_CHOKE.get(), 1.4F, 0.9F + this.random.nextFloat() * 0.2F);
    }

    // ------------------------------------------------------------------ jumping down
    private boolean canDropOn(LivingEntity e) {
        Vec3 from = this.chest(), to = e.position();
        double flat = Math.sqrt((to.x - from.x) * (to.x - from.x) + (to.z - from.z) * (to.z - from.z)), drop = from.y - to.y;
        if (drop < 2.0 || drop > 15.0 || flat < 1.5 || flat > 9.0) return false;
        // only where there is ground to land on, all round: a miss must not end at the bottom of the crack
        for (int i = 0; i < 4; i++) {
            Direction d = Direction.from2DDataValue(i);
            if (Double.isNaN(WyrmBody.floor(this.level(), to.x + d.getStepX() * 1.6, to.y + 0.6, to.z + d.getStepZ() * 1.6))) return false;
        }
        return !Double.isNaN(WyrmBody.floor(this.level(), to.x, to.y + 0.6, to.z));
    }

    private void leap(ServerLevel level) {
        LivingEntity e = this.enemy;
        Vec3 n = this.path.normal(this.y, this.a);
        this.wayBack = this.path.point(this.y, this.a, 0.6);
        this.letGo();
        Vec3 from = this.chest(), to = e.position().add(0.0, 0.5, 0.0);
        this.setDeltaMovement(ballistic(from, to, Mth.clamp((int) (from.distanceTo(to) * 1.6), 9, 20)).add(n.scale(0.04)));
        this.setYRot((float) (Mth.atan2(to.z - from.z, to.x - from.x) * Mth.RAD_TO_DEG) - 90.0F);
        this.leapCooldown = 260 + this.random.nextInt(120);
        this.landed = this.homing = false;
        this.setPhase(Phase.LEAP);
        this.playSound(ModSounds.VINEWYRM_LEAP.get(), 1.6F, 0.9F + this.random.nextFloat() * 0.2F);
    }

    /** First motion that carries a falling animal from one point to another in that many ticks. */
    private static Vec3 ballistic(Vec3 from, Vec3 to, int ticks) {
        double flat = 0, share = 1, height = 0, vy = 0, up = 0, vu = 1;
        for (int i = 0; i < ticks; i++) {
            flat += share;
            share *= 0.91;
            height += vy;
            vy = (vy - 0.08) * 0.98;
            up += vu;
            vu *= 0.98;
        }
        Vec3 d = to.subtract(from);
        return new Vec3(Mth.clamp(d.x / flat, -1.4, 1.4), Mth.clamp((d.y - height) / up, -0.8, 1.1), Mth.clamp(d.z / flat, -1.4, 1.4));
    }

    // ------------------------------------------------------------------ getting on and off the vine
    private void letGo() {
        if (this.clinging()) {
            if (this.path != null && this.path.covers(this.y)) {
                this.wayBack = this.path.point(this.y, this.a, 0.6);
                this.setChest(this.chest().add(this.path.normal(this.y, this.a).scale(0.3)));
            }
            this.entityData.set(CLINGING, false);
        }
        this.path = null;
        this.melon = null;
        this.roaming = false;
        this.setNoGravity(false);
        this.airTicks = this.groundTicks = 0;
        if (this.phase() != Phase.PROWL) this.setPhase(Phase.PROWL);
    }

    /** Takes hold of a vine within reach. */
    private boolean tryCling(ServerLevel level, double search) {
        VinePath p = VinePath.trace(level, this.chest(), search, 28, 28);
        if (p == null) return false;
        double[] at = p.nearest(this.chest(), 1.2);
        if (!p.usable(at[0]) || p.point(at[0], at[1], 0.44).distanceTo(this.chest()) > search + 1.0) return false;
        this.path = p;
        this.pathAge = 0;
        this.y = at[0];
        this.a = at[1];
        this.heading = this.body.placed() && !this.mustHaveVine ? 0.0 : this.random.nextBoolean() ? 0.6 : -0.6;
        this.pace = 0.0;
        if (Double.isNaN(this.homeY)) this.homeY = this.y;
        this.wayBack = null;
        this.mustHaveVine = false;
        this.roaming = false;
        this.restFor = 40;
        this.getNavigation().stop();
        this.setNoGravity(true);
        this.setDeltaMovement(Vec3.ZERO);
        this.resetFallDistance();
        this.entityData.set(HEADING, (float) this.heading);
        this.entityData.set(CLINGING, true);
        this.setPhase(Phase.PROWL);
        this.playSound(ModSounds.VINEWYRM_STEP.get(), 0.9F, 0.7F);
        return true;
    }

    /** For one born with the world: it belongs on the vine at this spot, or it was never there. */
    public void bornOnVine() {
        this.mustHaveVine = true;
        this.setNoGravity(true);
    }

    private boolean crowded(ServerLevel level) {
        return !level.getEntitiesOfClass(VinewyrmEntity.class, this.getBoundingBox().inflate(28.0), w -> w != this && w.isAlive() && w.clinging()).isEmpty();
    }

    private void offVine(ServerLevel level) {
        if (this.mustHaveVine) {
            // vines often run side by side: whoever settled first keeps the spot
            if (this.crowded(level) || !this.tryCling(level, 4.0)) this.discard();
            return;
        }
        this.airTicks = this.onGround() || this.isInWater() ? 0 : this.airTicks + 1;
        Phase phase = this.phase();
        if (phase == Phase.LEAP) {
            this.tickLeap(level);
            return;
        }
        if (this.airTicks > 5) {
            // falling: grabs any vine it passes
            if (this.tickCount % 3 == 0) this.tryCling(level, 3.2);
            return;
        }
        this.groundTicks++;
        if (phase == Phase.CHOKE) {
            this.getNavigation().stop();
            if (this.phaseTicks >= 46) this.setPhase(Phase.PROWL);
            return;
        }
        if (phase == Phase.COIL) {
            this.getNavigation().stop();
            if (this.enemy != null) this.faceTowards(this.enemy.position());
            if (this.phaseTicks == COIL_TICKS) {
                this.landed = false;
                this.reachTicks = COIL_TICKS;
                this.snapAt(level, 0.7, (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.7F);
                this.biteCooldown = 34;
                if (this.phase() == Phase.COIL) this.setPhase(Phase.PROWL);
            }
            return;
        }
        if (this.tribute != null) {
            this.seekTribute(level);
            return;
        }
        if (phase != Phase.PROWL) this.setPhase(Phase.PROWL);
        if (this.enemy != null) {
            Vec3 at = this.enemy.getBoundingBox().getCenter();
            this.lookAt(at);
            if (this.biteCooldown <= 0 && at.distanceTo(this.chest()) < WyrmBody.FRONT + 0.5 && this.clear(this.chest(), at)) {
                this.getNavigation().stop();
                this.setPhase(Phase.COIL);
                return;
            }
        } else this.lookAt(null);
        this.goBackToVine(level);
    }

    private void tickLeap(ServerLevel level) {
        if (!this.landed) {
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(0.7), this::mayBite)) {
                this.landed = true;
                if (e.isBlocking() && e.getViewVector(1.0F).dot(this.getDeltaMovement().normalize()) < 0.0) {
                    level.playSound(null, e.blockPosition(), SoundEvents.SHIELD_BLOCK.value(), e.getSoundSource(), 1.0F, 0.8F);
                    this.setDeltaMovement(this.getDeltaMovement().scale(-0.3));
                    this.stagger();
                    return;
                }
                if (e.hurtServer(level, this.damageSources().mobAttack(this), (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE) + 2.0F)) {
                    e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 3), this);
                    e.setDeltaMovement(0.0, -0.2, 0.0);
                    e.hurtMarked = true;
                }
                this.playSound(ModSounds.VINEWYRM_SNAP.get(), 1.5F, 0.8F);
                this.setDeltaMovement(this.getDeltaMovement().multiply(0.3, 1.0, 0.3));
            }
        }
        if (this.onGround() && this.phaseTicks > 2 || this.isInWater()) {
            this.playSound(ModSounds.VINEWYRM_LAND.get(), 1.2F, 0.9F);
            this.biteCooldown = Math.max(this.biteCooldown, 16);
            this.groundTicks = 0;
            this.setPhase(Phase.PROWL);
        } else if (this.phaseTicks > (this.homing ? 5 : 30) && this.phaseTicks % 2 == 0) this.tryCling(level, this.homing ? 2.4 : 3.2);
    }

    private void faceTowards(Vec3 at) {
        float want = (float) (Mth.atan2(at.z - this.getZ(), at.x - this.getX()) * Mth.RAD_TO_DEG) - 90.0F;
        this.setYRot(this.getYRot() + Mth.clamp(Mth.wrapDegrees(want - this.getYRot()), -14.0F, 14.0F));
    }

    private void goBackToVine(ServerLevel level) {
        if (this.groundTicks % 5 == 0 && this.groundTicks > 25 && this.tryCling(level, 2.6)) return;
        if (this.wayBack == null) {
            if (this.groundTicks % 100 == 30) this.wayBack = this.findVine(level);
            if (this.wayBack == null) {
                if (this.getNavigation().isDone() && this.random.nextInt(80) == 0) {
                    Vec3 to = LandRandomPos.getPos(this, 9, 5);
                    if (to != null) this.getNavigation().moveTo(to.x, to.y, to.z, 0.9);
                }
                return;
            }
        }
        Vec3 to = this.wayBack;
        double dx = to.x - this.getX(), dz = to.z - this.getZ(), flat = Math.sqrt(dx * dx + dz * dz);
        if (this.groundTicks % 20 == 0) {
            if (!this.getNavigation().moveTo(to.x, to.y, to.z, 1.35)) this.getMoveControl().setWantedPosition(to.x, this.getY(), to.z, 1.35);
        } else if (this.getNavigation().isDone()) this.getMoveControl().setWantedPosition(to.x, this.getY(), to.z, 1.35);
        if (this.groundTicks > 160 && this.groundTicks % 60 == 0 && this.onGround()) {
            if (flat < 9.0 && Math.abs(to.y - this.getY()) < 7.0) {
                // cannot walk there: jumps for it
                this.setDeltaMovement(ballistic(this.chest(), to, 14));
                this.landed = this.homing = true;
                this.setPhase(Phase.LEAP);
                this.playSound(ModSounds.VINEWYRM_LEAP.get(), 1.2F, 1.0F);
            } else if (this.groundTicks > 600) {
                this.wayBack = this.findVine(level);
                this.groundTicks = 0;
            }
        }
    }

    /** Looks for a vine to go to from here. */
    private @Nullable Vec3 findVine(ServerLevel level) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        BlockPos c = this.blockPosition();
        double best = Double.MAX_VALUE;
        Vec3 found = null;
        for (int dy = -8; dy <= 10; dy += 3) {
            for (int dx = -22; dx <= 22; dx += 2) {
                for (int dz = -22; dz <= 22; dz += 2) {
                    double d = dx * dx + dz * dz + dy * dy * 3.0;
                    if (d >= best || !level.getBlockState(p.set(c.getX() + dx, c.getY() + dy, c.getZ() + dz)).is(VinePath.VINE)) continue;
                    if (VinePath.trace(level, Vec3.atCenterOf(p), 1.5, 5, 5) == null) continue;
                    best = d;
                    found = Vec3.atCenterOf(p);
                }
            }
        }
        return found;
    }

    // ------------------------------------------------------------------ offerings
    private void smellTribute(ServerLevel level) {
        if (this.tribute != null || this.isDeadOrDying()) return;
        Phase phase = this.phase();
        if (phase != Phase.PROWL && phase != Phase.REST && phase != Phase.THREAT) return;
        // too sore to be bought off right after a hit
        if (this.enemy != null && this.getLastHurtByMob() == this.enemy && this.tickCount - this.getLastHurtByMobTimestamp() < 60) return;
        ItemEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, this.getBoundingBox().inflate(TERRITORY), e -> e.isAlive() && e.getItem().is(TRIBUTE))) {
            if (e.getId() == this.lastRefused || !e.onGround() && e.tickCount < 20) continue;
            double d = e.distanceToSqr(this);
            if (d < bestDist && this.canGetTo(e)) {
                best = e;
                bestDist = d;
            }
        }
        if (best == null) return;
        this.tribute = best;
        this.tributeTicks = this.meals = 0;
        this.perch = null;
        this.enemy = null;
        this.setTarget(null);
        this.patience = this.trespass = 0;
        this.melon = null;
        this.roaming = false;
        this.playSound(ModSounds.VINEWYRM_SNIFF.get(), 1.2F, 0.9F + this.random.nextFloat() * 0.2F);
    }

    /** Within reach from the vine, or lying on ground it can climb down to. */
    private boolean canGetTo(ItemEntity e) {
        if (!this.clinging() || this.path == null) return Math.abs(e.getY() - this.getY()) < 5.0;
        if (this.perchFor(e.position().add(0.0, 0.2, 0.0), null) != null) return true;
        double[] at = this.path.nearest(e.position(), 1.2);
        return Math.abs(at[0] - e.getY()) < 5.0 && !Double.isNaN(this.groundBelow(at[0], at[1]));
    }

    /** Place on the vine from which its jaws reach a point comfortably, or null. A block there may be the thing itself. */
    private double @Nullable [] perchFor(Vec3 at, @Nullable BlockPos food) {
        VinePath p = this.path;
        double best = Double.MAX_VALUE;
        double[] found = null;
        for (int dy = -3; dy <= 6; dy++) {
            double py = p.clampY(at.y + dy, 1.2);
            if (Math.abs(py - at.y - dy) > 0.6 || !p.usable(py)) continue;
            for (int k = 0; k < VinePath.ANGLES; k++) {
                double pa = Math.PI * 2.0 * k / VinePath.ANGLES;
                if (!p.open(py, pa)) continue;
                Vec3 chest = p.point(py, pa, 0.44);
                double d = chest.distanceTo(at);
                if (d > REACH - 0.3 || d < 2.0) continue;
                double score = Math.abs(d - 3.4) + 0.12 * Math.abs(py - this.y);
                if (score >= best) continue;
                BlockHitResult hit = this.level().clip(new ClipContext(chest.add(p.normal(py, pa).scale(0.4)), at, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
                if (hit.getType() != HitResult.Type.MISS && !(food != null && hit.getBlockPos().equals(food))) continue;
                best = score;
                found = new double[]{py, pa};
            }
        }
        return found;
    }

    /** Ground it could step down to from a place on the vine. */
    private double groundBelow(double y, double a) {
        Vec3 p = this.path.point(y, a, 1.0);
        return WyrmBody.floor(this.level(), p.x, p.y - 0.5, p.z);
    }

    private void seekTribute(ServerLevel level) {
        ItemEntity e = this.tribute;
        Phase phase = this.phase();
        boolean cling = this.clinging();
        if (e == null || !e.isAlive() || e.getItem().isEmpty() || ++this.tributeTicks > 700) {
            if (e != null) this.lastRefused = e.getId();
            this.finishMeal();
            return;
        }
        Vec3 at = e.position().add(0.0, 0.2, 0.0);
        if (phase == Phase.GNAW) {
            this.lookAt(at);
            if (!cling) {
                this.getNavigation().stop();
                this.faceTowards(at);
            }
            this.chew(level, e);
            return;
        }
        if (phase == Phase.REACH) {
            this.slideOut();
            if (this.phaseTicks >= this.reachTicks) this.setPhase(Phase.GNAW);
            return;
        }
        if (phase != Phase.PROWL) this.setPhase(Phase.PROWL);
        this.lookAt(at);
        if (cling) {
            if (this.perch == null || this.tributeTicks % 30 == 0) this.perch = this.perchFor(at, null);
            if (this.perch != null) {
                if (this.crawl(this.perch[0], this.perch[1], 0.15) || this.tributeTicks > 200 && this.clear(this.body.neck[2], at)) {
                    if (this.chest().distanceTo(at) < REACH) this.reachFor(at, 14, Phase.REACH);
                    else this.refuse(e);
                }
                return;
            }
            // out of reach from up here: goes down to it, if there is anything to stand on
            double[] foot = this.path.nearest(at, 1.2);
            if (!this.crawl(foot[0], foot[1], 0.15)) return;
            if (!Double.isNaN(this.groundBelow(this.y, this.a))) this.letGo();
            else this.refuse(e);
        } else {
            double d = at.distanceTo(this.chest());
            if (d < WyrmBody.FRONT - 0.2) this.setPhase(Phase.GNAW);
            else if (this.tributeTicks % 10 == 0 || this.getNavigation().isDone()) this.getNavigation().moveTo(at.x, at.y, at.z, 1.4);
        }
    }

    private void refuse(ItemEntity e) {
        this.lastRefused = e.getId();
        this.finishMeal();
    }

    private void slideOut() {
        double t = Mth.clamp(this.phaseTicks / (double) this.reachTicks, 0.0, 1.0);
        this.setChest(this.reachFrom.add(this.reachDir.scale(this.reachFar * t * t * (3.0 - 2.0 * t))));
    }

    private void chew(ServerLevel level, ItemEntity e) {
        ItemStack stack = e.getItem();
        if (this.phaseTicks % 6 == 0) {
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, ItemStackTemplate.fromNonEmptyStack(stack)), e.getX(), e.getY() + 0.25, e.getZ(), 5, 0.12, 0.1, 0.12, 0.06);
        }
        if (this.phaseTicks % 12 == 1) this.playSound(ModSounds.VINEWYRM_EAT.get(), 1.0F, 0.85F + this.random.nextFloat() * 0.25F);
        if (this.phaseTicks % 36 != 0) return;
        this.heal(5.0F);
        this.meals++;
        stack.shrink(1);
        if (stack.isEmpty()) e.discard();
        else e.setItem(stack.copy());
        if (stack.isEmpty() || this.meals >= 5) {
            this.lastRefused = e.getId();
            this.finishMeal();
        }
    }

    /** Fed or gave up; a fed one lets people be for a while. */
    private void finishMeal() {
        this.tribute = null;
        if (this.meals > 0) this.calm = 240 + this.meals * 60;
        this.meals = 0;
        this.patience = 0;
        this.lookAt(null);
        if (!this.phase().reaches()) return;
        if (this.clinging()) this.retract(14);
        else this.setPhase(Phase.PROWL);
    }

    // ------------------------------------------------------------------ fruit
    private boolean findFruit(ServerLevel level) {
        this.hunger = 400;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        double best = Double.MAX_VALUE;
        BlockPos found = null;
        for (double at = this.path.clampY(this.y - 16.0, 1.0); at <= this.path.clampY(this.y + 16.0, 1.0); at += 1.0) {
            Vec3 c = this.path.centre(at);
            for (int dx = -6; dx <= 6; dx++) {
                for (int dz = -6; dz <= 6; dz++) {
                    p.set(Mth.floor(c.x) + dx, Mth.floor(at), Mth.floor(c.z) + dz);
                    if (!level.getBlockState(p).is(Blocks.MELON)) continue;
                    double score = Math.abs(at - this.y) + this.random.nextDouble() * 6.0;
                    if (score >= best || !this.bareSide(level, p)) continue;
                    best = score;
                    found = p.immutable();
                }
            }
        }
        this.melon = found;
        this.melonTicks = 0;
        this.perch = null;
        return found != null;
    }

    private boolean bareSide(Level level, BlockPos p) {
        for (Direction d : Direction.values()) if (level.getBlockState(p.relative(d)).isAir()) return true;
        return false;
    }

    private void eatFruit(ServerLevel level) {
        BlockPos p = this.melon;
        Phase phase = this.phase();
        if (p == null || this.enemy != null || ++this.melonTicks > 600 || !level.getBlockState(p).is(Blocks.MELON)) {
            this.melon = null;
            if (this.phase().reaches()) this.retract(12);
            return;
        }
        Vec3 at = Vec3.atCenterOf(p);
        this.lookAt(at);
        if (phase == Phase.REACH) {
            this.slideOut();
            if (this.phaseTicks >= this.reachTicks) this.setPhase(Phase.GNAW);
            return;
        }
        if (phase == Phase.GNAW) {
            if (this.phaseTicks % 14 == 1) {
                this.playSound(ModSounds.VINEWYRM_GNAW.get(), 1.0F, 0.85F + this.random.nextFloat() * 0.3F);
                Vec3 j = this.body.jaws();
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MELON.defaultBlockState()), j.x, j.y, j.z, 9, 0.2, 0.2, 0.2, 0.05);
            }
            if (this.phaseTicks < 70) return;
            if (EventHooks.canEntityGrief(level, this)) {
                level.destroyBlock(p, false, this);
                this.eaten.add(new Bite(p, level.getGameTime()));
            }
            this.heal(6.0F);
            this.hunger = 5000 + this.random.nextInt(4000);
            this.melon = null;
            this.lookAt(null);
            this.retract(14);
            return;
        }
        if (phase != Phase.PROWL) this.setPhase(Phase.PROWL);
        if (this.perch == null) this.perch = this.perchFor(at, p);
        if (this.perch == null) {
            this.melon = null;
            this.restFor = 60;
            return;
        }
        if (!this.crawl(this.perch[0], this.perch[1], 0.09)) return;
        BlockHitResult hit = level.clip(new ClipContext(this.body.neck[2], at, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        // whichever fruit block is in front of its nose will do
        if (hit.getType() == HitResult.Type.MISS || this.chest().distanceTo(at) > REACH || !level.getBlockState(hit.getBlockPos()).is(Blocks.MELON)) {
            this.melon = null;
            this.restFor = 60;
            return;
        }
        this.melon = hit.getBlockPos().immutable();
        this.reachFor(hit.getLocation(), 16, Phase.REACH);
    }

    /** Fruit it has eaten grows back after a day, so a vine is never picked clean. */
    private void regrow(ServerLevel level) {
        long now = level.getGameTime();
        this.eaten.removeIf(b -> {
            if (now - b.when < REGROW_TICKS) return false;
            if (!level.isLoaded(b.pos)) return false;
            if (!level.getBlockState(b.pos).isAir()) return true;
            for (Direction d : Direction.values()) {
                if (level.getBlockState(b.pos.relative(d)).is(Blocks.MELON)) {
                    level.setBlockAndUpdate(b.pos, Blocks.MELON.defaultBlockState());
                    break;
                }
            }
            return true;
        });
    }

    // ------------------------------------------------------------------ being hit
    boolean hurtPart(ServerLevel level, VinewyrmPart part, DamageSource source, float amount) {
        boolean throat = part.throat && this.throatBare();
        if (!this.hurtServer(level, source, throat ? amount * 2.0F : amount)) return false;
        if (throat && !this.isDeadOrDying()) {
            this.throatDamage += amount * 2.0F;
            if (this.throatDamage >= 8.0F) {
                // chokes on its own smoke
                this.throatDamage = 0.0F;
                this.puff(level, 14, 0.3);
                this.stagger();
            }
        }
        return true;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        // built for the vine: on the ground it cannot guard its belly
        if (!this.clinging() && !this.mustHaveVine) amount *= 1.5F;
        if (!super.hurtServer(level, source, amount)) return false;
        if (this.isDeadOrDying()) return true;
        if (source.getEntity() instanceof LivingEntity who) {
            boolean far = who.distanceToSqr(this.chest()) > REACH * REACH;
            this.provoke(who);
            if (far && source.getDirectEntity() != who && this.clinging() && this.random.nextInt(3) == 0) this.hiding = 50 + this.random.nextInt(40);
        }
        return true;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!this.level().isClientSide()) this.letGo();
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (this.deathTime >= 40 && !this.level().isClientSide() && !this.isRemoved()) {
            this.level().broadcastEntityEvent(this, (byte) 60);
            this.remove(RemovalReason.KILLED);
        }
    }

    /** Killed high up on the vine, it throws what it drops to whoever killed it instead of into the crack. */
    @Override
    public @Nullable ItemEntity spawnAtLocation(ServerLevel level, ItemStack stack, Vec3 offset) {
        ItemEntity item = super.spawnAtLocation(level, stack, offset);
        LivingEntity killer = this.getKillCredit();
        if (item == null || !this.isDeadOrDying() || killer == null || killer.distanceToSqr(this) > 32.0 * 32.0) return item;
        if (!Double.isNaN(WyrmBody.floor(level, this.getX(), this.getY() + 0.5, this.getZ()))) return item;
        Vec3 d = killer.position().add(0.0, 0.6, 0.0).subtract(item.position());
        item.setDeltaMovement(d.x / 15.0, d.y / 15.0 + 0.36, d.z / 15.0);
        item.setNoPickUpDelay();
        return item;
    }

    // ------------------------------------------------------------------ moving, or not
    @Override
    public void travel(Vec3 input) {
        if (this.clinging()) this.setDeltaMovement(Vec3.ZERO);
        else super.travel(input);
    }

    @Override
    public void move(MoverType type, Vec3 motion) {
        if (!this.clinging()) super.move(type, motion);
    }

    @Override
    public void push(double x, double y, double z) {
        if (!this.clinging()) super.push(x, y, z);
    }

    @Override
    public void knockback(double strength, double x, double z) {
        if (!this.clinging()) super.knockback(strength, x, z);
    }

    /** Scrambles up rock when it is trying to get back to its vine. */
    @Override
    public boolean onClimbable() {
        return !this.clinging() && !this.isDeadOrDying() && this.horizontalCollision && this.phase() == Phase.PROWL || super.onClimbable();
    }

    @Override
    public boolean causeFallDamage(double distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return !this.clinging() && super.isPushable();
    }

    @Override
    public boolean isPushedByFluid() {
        return !this.clinging();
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

    /** Turns in an arc instead of snapping round. */
    private static class GroundControl extends MoveControl {
        GroundControl(VinewyrmEntity wyrm) {
            super(wyrm);
        }

        @Override
        public void tick() {
            if (!((VinewyrmEntity) this.mob).clinging()) super.tick();
        }

        @Override
        protected float rotlerp(float from, float to, float max) {
            return super.rotlerp(from, to, Math.min(max, 11.0F));
        }
    }

    // ------------------------------------------------------------------ client motion
    private void tickShown() {
        this.clientPhaseTicks++;
        float h = this.entityData.get(HEADING);
        if (!this.clientReady) {
            this.clientReady = true;
            this.headingShown = h;
        }
        this.headingShown = (float) WyrmBody.wrap(this.headingShown + WyrmBody.wrap(h - this.headingShown) * 0.4);
        System.arraycopy(this.shown, 0, this.shownO, 0, this.shown.length);
        Phase phase = this.phase();
        float t = this.tickCount;
        float fins = this.isDeadOrDying() ? 0.35F : switch (phase) {
            case REST -> 0.0F;
            case PROWL -> 0.14F + 0.05F * Mth.sin(t * 0.07F);
            case THREAT -> 0.92F + 0.08F * Mth.sin(t * 0.5F);
            case REACH, GNAW -> 0.1F;
            case LEAP -> 0.75F;
            case CHOKE -> 0.45F;
            default -> 1.0F;
        };
        float jaw = this.isDeadOrDying() ? 0.5F : switch (phase) {
            case REST, PROWL -> 0.03F + 0.03F * Mth.sin(t * 0.06F);
            case THREAT -> 0.42F + 0.1F * Mth.sin(t * 0.33F);
            case INHALE -> 0.25F;
            case EXHALE, COIL -> 0.9F;
            case LUNGE -> this.clientPhaseTicks < 4 ? 1.0F : 0.0F;
            case LEAP -> 1.0F;
            case RETRACT -> 0.05F;
            case REACH -> 0.5F;
            case GNAW -> 0.25F + 0.25F * Mth.sin(t * 0.9F);
            case CROUCH -> 0.3F;
            case CHOKE -> 0.55F + 0.3F * Mth.sin(t * 1.3F);
        };
        float sac = this.isDeadOrDying() ? 0.0F : switch (phase) {
            case INHALE -> Math.min(1.0F, this.clientPhaseTicks / 14.0F);
            case EXHALE -> Math.max(0.15F, 1.0F - this.clientPhaseTicks / 20.0F);
            case THREAT -> 0.22F + 0.12F * Mth.sin(t * 0.3F);
            case CHOKE -> 0.3F + 0.2F * Mth.sin(t * 1.1F);
            default -> 0.0F;
        };
        float glow = this.isDeadOrDying() ? 0.0F : phase == Phase.INHALE || phase == Phase.EXHALE ? 1.0F : phase == Phase.THREAT ? 0.3F : 0.0F;
        this.shown[0] += (fins - this.shown[0]) * 0.28F;
        this.shown[1] += (jaw - this.shown[1]) * (phase == Phase.LUNGE ? 0.8F : 0.45F);
        this.shown[2] += (sac - this.shown[2]) * 0.4F;
        this.shown[3] += (glow - this.shown[3]) * 0.25F;
    }

    /** 0 folded along the back, 1 spread. */
    public float fins(float partialTick) {
        return Mth.lerp(partialTick, this.shownO[0], this.shown[0]);
    }

    public float jawOpen(float partialTick) {
        return Mth.lerp(partialTick, this.shownO[1], this.shown[1]);
    }

    /** How far the throat is blown up. */
    public float throatSac(float partialTick) {
        return Mth.lerp(partialTick, this.shownO[2], this.shown[2]);
    }

    public float throatGlow(float partialTick) {
        return Mth.lerp(partialTick, this.shownO[3], this.shown[3]);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (PHASE.equals(key)) this.clientPhaseTicks = 0;
    }

    // ------------------------------------------------------------------ saving
    @Override
    public void addAdditionalSaveData(ValueOutput tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("OnVine", this.clinging());
        tag.putBoolean("BornOnVine", this.mustHaveVine);
        if (!Double.isNaN(this.homeY)) tag.putDouble("HomeY", this.homeY);
        tag.putInt("Hunger", this.hunger);
        tag.putInt("Calm", this.calm);
        ValueOutput.TypedOutputList<Bite> bites = tag.list("Eaten", Bite.CODEC);
        for (Bite b : this.eaten) bites.add(b);
    }

    @Override
    public void readAdditionalSaveData(ValueInput tag) {
        super.readAdditionalSaveData(tag);
        this.mustHaveVine = tag.getBooleanOr("BornOnVine", false);
        this.homeY = tag.getDoubleOr("HomeY", Double.NaN);
        this.hunger = tag.getIntOr("Hunger", 1200);
        this.calm = tag.getIntOr("Calm", 0);
        this.eaten.clear();
        for (Bite b : tag.listOrEmpty("Eaten", Bite.CODEC)) this.eaten.add(b);
        if (tag.getBooleanOr("OnVine", false)) {
            this.y = this.getY() + HALF;
            this.setNoGravity(true);
            this.entityData.set(CLINGING, true);
            this.goalY = this.y;
            this.resume = true;
        }
    }

    // ------------------------------------------------------------------ sounds
    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return this.phase() == Phase.REST || this.phase() == Phase.PROWL ? ModSounds.VINEWYRM_AMBIENT.get() : null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.VINEWYRM_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.VINEWYRM_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(ModSounds.VINEWYRM_STEP.get(), 0.4F, 0.8F + this.random.nextFloat() * 0.3F);
    }

    @Override
    public int getAmbientSoundInterval() {
        return 220;
    }
}
