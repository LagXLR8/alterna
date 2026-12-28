package com.huwng.alterna.entity;

import com.huwng.alterna.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.GameEventTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.DynamicGameEventListener;
import net.minecraft.world.level.gameevent.EntityPositionSource;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.PositionSource;
import net.minecraft.world.level.gameevent.vibrations.VibrationSystem;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * Reefback - a ten-block, four-legged giant of the Fungite Bay islands, armoured in crimson coral
 * scales with an orange coral growing out of its hump.
 *
 * - Asleep (its normal state) it lies flat with its limbs folded and is indistinguishable from a
 *   reef-covered rock. Corals, sea pickles, ferns and ore lumps grow on its back; you can climb up,
 *   walk around on it and break them off (ores need a pickaxe). They slowly grow back while it sleeps.
 * - It wakes when disturbed: hit it, blow something up, break too many nodes, or make too much noise
 *   nearby (it feels vibrations like a Warden; sneaking is quiet). Before it gets up it trembles,
 *   sheds sand and water and rumbles for a few seconds - time to get off.
 * - Awake it wanders slowly. Provoked, it stomps (area slam), slaps with a front limb (launches you
 *   and sends a wave out from the impact) and heaves anything standing on its back off it.
 * - Left alone for 30-60 seconds it walks back to where it slept, lies down and turns to stone again.
 * - The shell takes little damage; the belly and the blue-black legs are soft.
 */
public class ReefbackEntity extends Monster implements VibrationSystem, Footed {
    public static final int NODE_SLOTS = 9;
    /** Render scale of the model (authored at half size). */
    public static final float SCALE = 2.0F;

    public static final int SLEEPING = 0, WAKING = 1, AWAKE = 2, SETTLING = 3;
    static final int WAKE_TIME = 70, SETTLE_TIME = 60;
    public static final byte EVENT_STOMP = 50, EVENT_SLAP_RIGHT = 51, EVENT_SLAP_LEFT = 52, EVENT_BUCK = 53, EVENT_ROAR = 54;
    public static final int STOMP_TIME = 34, STOMP_HIT = 16, SLAP_TIME = 32, SLAP_HIT = 18, BUCK_TIME = 44, ROAR_TIME = 34;
    static final float WAKE_THRESHOLD = 100.0F;
    /** How far the body sinks lying down (matches ReefbackModel.SLEEP_DROP x SCALE / 16). */
    static final double SLEEP_DROP_BLOCKS = 1.0;
    /** Folded feet when lying down (entity's right, forward), blocks (matches ReefbackModel FOLD). */
    static final double[][] FOLD_BLOCKS = {{3.5, 4.0}, {-3.5, 4.0}, {2.375, -2.125}, {-2.375, -2.125}};

    private static final EntityDataAccessor<Integer> DATA_STATE = SynchedEntityData.defineId(ReefbackEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> DATA_NODES = SynchedEntityData.defineId(ReefbackEntity.class, EntityDataSerializers.LONG);

    /** Node slots on the shell: (entity's right, forward, height above its feet when standing), blocks. */
    static final double[][] SLOTS = {
            {-1.7, 3.3, 6.0}, {1.7, 3.3, 6.0}, {-2.3, 0.9, 5.7}, {2.3, 0.9, 5.7}, {-2.3, -1.2, 5.25},
            {2.4, -0.4, 5.3}, {-1.9, -2.7, 5.1}, {0.7, -2.9, 5.1}, {-0.2, -4.0, 4.85}};

    private final ReefbackPart shellFront, shellRear, belly, head;
    private final ReefbackPart[] legParts = new ReefbackPart[4];
    private final ReefbackPart[] nodeParts = new ReefbackPart[NODE_SLOTS];
    private final PartEntity<?>[] parts;
    private final ServerBossEvent bossEvent = new ServerBossEvent(UUID.randomUUID(), this.getDisplayName(),
            BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);

    // ---- vibrations (Warden-style hearing while asleep)
    private final DynamicGameEventListener<VibrationSystem.Listener> vibrationListener;
    private final VibrationSystem.User vibrationUser;
    private VibrationSystem.Data vibrationData;

    // ---- server state
    float disturbance;
    int stateTime;
    int calmTicks, calmLimit = 900;
    @Nullable BlockPos home;
    @Nullable UUID lastDisturber;
    int stompCooldown, slapCooldown, buckCooldown, homeTries;
    /** Attack in progress: 0 none, 1 stomp, 2 slap, 3 buck. */
    int attack, attackTick, slapSide;
    int riderTicks;
    // the travelling wave from a slap
    @Nullable Vec3 waveOrigin;
    Vec3 waveDir = Vec3.ZERO;
    int waveTick = -1;
    private final List<Entity> waveHit = new ArrayList<>();

    // ---- both sides
    float sleepAmt = 1.0F, sleepAmtO = 1.0F;
    private @Nullable ReefbackLegs legs;
    private int lastState = SLEEPING;

    // ---- client animation
    int clStomp, clBuck, clRoar;
    final int[] clSlap = new int[2];
    float glow, glowO;

    public ReefbackEntity(EntityType<? extends ReefbackEntity> type, Level level) {
        super(type, level);
        this.xpReward = 80;
        this.shellFront = new ReefbackPart(this, ReefbackPart.Zone.SHELL, -1, 5.6F, 1.4F);
        this.shellRear = new ReefbackPart(this, ReefbackPart.Zone.SHELL, -1, 5.2F, 1.2F);
        this.belly = new ReefbackPart(this, ReefbackPart.Zone.BELLY, -1, 3.4F, 1.6F);
        this.head = new ReefbackPart(this, ReefbackPart.Zone.HEAD, -1, 2.2F, 1.8F);
        for (int i = 0; i < 4; i++) this.legParts[i] = new ReefbackPart(this, ReefbackPart.Zone.LEG, -1, i < 2 ? 1.8F : 1.6F, i < 2 ? 3.8F : 2.6F);
        for (int i = 0; i < NODE_SLOTS; i++) this.nodeParts[i] = new ReefbackPart(this, ReefbackPart.Zone.NODE, i, 0.95F, 0.9F);
        List<PartEntity<?>> all = new ArrayList<>(List.of(this.shellFront, this.shellRear, this.belly, this.head));
        all.addAll(List.of(this.legParts));
        all.addAll(List.of(this.nodeParts));
        this.parts = all.toArray(new PartEntity<?>[0]);
        this.vibrationUser = new VibrationUser();
        this.vibrationData = new VibrationSystem.Data();
        this.vibrationListener = new DynamicGameEventListener<>(new VibrationSystem.Listener(this));
        if (!level.isClientSide()) {
            long packed = 0L;
            for (int i = 0; i < NODE_SLOTS; i++) {
                if (this.random.nextFloat() < 0.8F) packed |= (long) ReefbackNode.random(this.random).ordinal() << (i * 4);
            }
            this.entityData.set(DATA_NODES, packed);
        }
        // part ids must directly follow the parent id so the client can match them up
        this.setId(ENTITY_COUNTER.getAndAdd(this.parts.length + 1) + 1);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 600.0)
                .add(Attributes.ARMOR, 24.0)
                .add(Attributes.ARMOR_TOUGHNESS, 6.0)
                .add(Attributes.ATTACK_DAMAGE, 28.0)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.STEP_HEIGHT, 2.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_STATE, SLEEPING);
        builder.define(DATA_NODES, 0L);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new ReefbackGoals.AttackGoal(this));
        this.goalSelector.addGoal(4, new ReefbackGoals.WanderGoal(this));
        this.goalSelector.addGoal(6, new ReefbackGoals.LookGoal(this));
    }

    // ---------------------------------------------------------------- state
    public int state() {
        return this.entityData.get(DATA_STATE);
    }

    public boolean isAwake() {
        return this.state() == AWAKE;
    }

    public boolean isDormant() {
        int s = this.state();
        return s == SLEEPING || s == SETTLING;
    }

    private void setState(int s) {
        this.entityData.set(DATA_STATE, s);
        this.stateTime = 0;
    }

    /** Something disturbed it: noise, a hit, a broken node. Enough of it wakes it up. */
    void disturb(float amount, @Nullable Entity cause) {
        if (cause instanceof Player p && (p.isCreative() || p.isSpectator()) && amount < WAKE_THRESHOLD) return;
        this.disturbance += amount;
        if (cause instanceof LivingEntity) this.lastDisturber = cause.getUUID();
        if (this.isAwake()) {
            this.calmTicks = 0;
            if (cause instanceof LivingEntity living && this.canProvoke(living) && amount >= 15.0F) this.setTarget(living);
        }
    }

    boolean canProvoke(LivingEntity e) {
        if (e == this || !e.isAlive() || e instanceof ReefbackEntity) return false;
        if (e instanceof Player p) return !p.isCreative() && !p.isSpectator();
        return true;
    }

    private void startWaking() {
        this.setState(WAKING);
        this.disturbance = 0.0F;
        this.playSound(ModSounds.REEFBACK_WAKE.get(), 3.0F, 0.9F + this.random.nextFloat() * 0.1F);
    }

    private void becomeAwake(ServerLevel level) {
        this.setState(AWAKE);
        this.calmTicks = 0;
        this.calmLimit = 600 + this.random.nextInt(600);
        this.homeTries = 0;
        if (this.home == null) this.home = this.blockPosition();
        this.roar();
        // whatever woke it is the first thing it goes for
        if (this.lastDisturber != null && level.getEntity(this.lastDisturber) instanceof LivingEntity cause
                && this.canProvoke(cause) && this.distanceToSqr(cause) < 28 * 28) {
            this.setTarget(cause);
        }
        // shrug off anyone still standing on its back
        for (Entity e : this.ridersOnBack()) this.throwOff(level, e, 4.0F);
    }

    private void lieDown() {
        this.setState(SETTLING);
        this.setTarget(null);
        this.getNavigation().stop();
        this.attack = 0;
        this.playSound(ModSounds.REEFBACK_SETTLE.get(), 2.5F, 0.9F);
    }

    void roar() {
        this.level().broadcastEntityEvent(this, EVENT_ROAR);
        this.playSound(ModSounds.REEFBACK_ROAR.get(), 4.0F, 0.9F + this.random.nextFloat() * 0.1F);
    }

    // ---------------------------------------------------------------- nodes
    public ReefbackNode nodeAt(int slot) {
        return ReefbackNode.byId((int) (this.entityData.get(DATA_NODES) >>> (slot * 4) & 0xF));
    }

    void setNode(int slot, ReefbackNode node) {
        long packed = this.entityData.get(DATA_NODES);
        packed &= ~(0xFL << (slot * 4));
        packed |= (long) node.ordinal() << (slot * 4);
        this.entityData.set(DATA_NODES, packed);
    }

    /** A blow on a node: knocks it off (ores need a pickaxe). Returns true if something broke. */
    boolean hitNode(ServerLevel level, int slot, DamageSource source) {
        ReefbackNode node = this.nodeAt(slot);
        if (node == ReefbackNode.EMPTY) return false;
        Entity attacker = source.getEntity();
        Vec3 at = this.nodeParts[slot].position().add(0, 0.4, 0);
        if (node.ore) {
            ItemStack tool = attacker instanceof LivingEntity l ? l.getMainHandItem() : ItemStack.EMPTY;
            if (!tool.is(ItemTags.PICKAXES)) {
                level.playSound(null, at.x, at.y, at.z, SoundEvents.STONE_HIT, this.getSoundSource(), 1.0F, 0.7F);
                return false;
            }
        }
        BlockState state = node.blockState();
        level.levelEvent(2001, BlockPos.containing(at), Block.getId(state));
        for (ItemStack stack : node.drops(this.random)) {
            ItemEntity item = new ItemEntity(level, at.x, at.y + 0.2, at.z, stack);
            item.setDeltaMovement((this.random.nextDouble() - 0.5) * 0.15, 0.25, (this.random.nextDouble() - 0.5) * 0.15);
            item.setDefaultPickUpDelay();
            level.addFreshEntity(item);
        }
        this.setNode(slot, ReefbackNode.EMPTY);
        // the whole beast feels it
        this.disturb(node.ore ? 34.0F : 20.0F, attacker);
        return true;
    }

    // ---------------------------------------------------------------- multipart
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

    /** Body lift in blocks: sinks when asleep, follows the ground under its feet when up. */
    double lift() {
        double drop = this.legs != null && this.legs.ready() ? this.legs.drop : 0.0;
        return drop * (1.0 - this.sleepAmt) - this.sleepAmt * (SLEEP_DROP_BLOCKS);
    }

    /** A point fixed to the body: (entity's right, height above its feet when standing, forward), blocks. */
    Vec3 bodyPoint(double right, double up, double fwd) {
        float yaw = this.yBodyRot * Mth.DEG_TO_RAD;
        double fx = -Mth.sin(yaw), fz = Mth.cos(yaw);
        double rx = -Mth.cos(yaw), rz = -Mth.sin(yaw);
        return new Vec3(this.getX() + rx * right + fx * fwd, this.getY() + up + this.lift(), this.getZ() + rz * right + fz * fwd);
    }

    public Vec3 nodePos(int slot) {
        return this.bodyPoint(SLOTS[slot][0], SLOTS[slot][2], SLOTS[slot][1]);
    }

    private static void place(ReefbackPart part, Vec3 p) {
        part.setOldPosAndRot();
        part.setPos(p.x, p.y, p.z);
    }

    private void tickParts() {
        place(this.shellFront, this.bodyPoint(0, 4.8, 1.9));
        place(this.shellRear, this.bodyPoint(0, 4.1, -2.3));
        place(this.belly, this.bodyPoint(0, 1.1, 0.3));
        place(this.head, this.bodyPoint(0, 1.9 - this.sleepAmt * 0.3, 4.6));
        for (int i = 0; i < 4; i++) {
            Vec3 p;
            if (this.legs != null && this.legs.ready() && this.sleepAmt < 0.5F) {
                Vec3 f = this.legs.foot(i);
                p = new Vec3(Mth.lerp(0.15, f.x, this.getX()), f.y, Mth.lerp(0.15, f.z, this.getZ()));
            } else {
                double[] fold = FOLD_BLOCKS[i];
                p = this.bodyPoint(fold[0], 0, fold[1]);
                p = new Vec3(p.x, this.getY(), p.z);
            }
            place(this.legParts[i], p);
        }
        for (int i = 0; i < NODE_SLOTS; i++) place(this.nodeParts[i], this.nodePos(i).add(0, -0.15, 0));
    }

    /** The shell boxes you can stand on. */
    public ReefbackPart[] shells() {
        return new ReefbackPart[]{this.shellFront, this.shellRear};
    }

    /** Is this entity standing on its back? */
    boolean isOnBack(Entity e) {
        for (ReefbackPart s : this.shells()) {
            AABB top = s.getBoundingBox();
            AABB bb = e.getBoundingBox();
            if (bb.maxX > top.minX && bb.minX < top.maxX && bb.maxZ > top.minZ && bb.minZ < top.maxZ
                    && bb.minY >= top.maxY - 0.3 && bb.minY <= top.maxY + 0.6) return true;
        }
        return false;
    }

    List<Entity> ridersOnBack() {
        List<Entity> out = new ArrayList<>();
        AABB area = this.shellFront.getBoundingBox().minmax(this.shellRear.getBoundingBox()).expandTowards(0, 1.0, 0);
        for (Entity e : this.level().getEntities(this, area, e -> !(e instanceof ReefbackPart) && !e.isSpectator())) {
            if (this.isOnBack(e)) out.add(e);
        }
        return out;
    }

    /** Things standing on its back move with it. Players are moved on their own client. */
    private void carryRiders() {
        if (this.level().isClientSide()) {
            com.huwng.alterna.client.ReefbackClientHooks.carryLocalPlayer(this, this.shells());
            return;
        }
        for (ReefbackPart s : this.shells()) {
            double dx = s.getX() - s.xo, dy = s.getY() - s.yo, dz = s.getZ() - s.zo;
            if (dx * dx + dy * dy + dz * dz < 1.0E-8) continue;
            AABB area = s.getBoundingBox().expandTowards(0, 1.2, 0).inflate(0.1, 0, 0.1);
            for (Entity e : this.level().getEntities(this, area, e -> !(e instanceof ReefbackPart) && !(e instanceof Player))) {
                if (this.isOnBack(e)) e.setPos(e.getX() + dx, e.getY() + dy, e.getZ() + dz);
            }
        }
    }

    // ---------------------------------------------------------------- body
    /** The main box only handles terrain; hits land on the part boxes. */
    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {
        if (this.isDormant()) return;
        for (ReefbackPart leg : this.legParts) {
            for (Entity e : this.level().getEntities(this, leg.getBoundingBox(), net.minecraft.world.entity.EntitySelector.pushableBy(this))) {
                if (e instanceof ReefbackPart) continue;
                double dx = e.getX() - leg.getX(), dz = e.getZ() - leg.getZ();
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d < 1.0E-3) { dx = 1.0; dz = 0.0; d = 1.0; }
                e.push(dx / d * 0.15, 0.0, dz / d * 0.15);
            }
        }
    }

    @Override
    protected void tickHeadTurn(float yBodyRotT) {
        this.yBodyRot = this.getYRot();
        float d = Mth.wrapDegrees(this.yHeadRot - this.yBodyRot);
        float max = this.getMaxHeadYRot();
        if (Math.abs(d) > max) this.yHeadRot = this.yBodyRot + Math.signum(d) * max;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level() instanceof ServerLevel server) VibrationSystem.Ticker.tick(server, this.vibrationData, this.vibrationUser);
    }

    @Override
    public void aiStep() {
        int st = this.state();
        boolean dormant = st == SLEEPING || st == SETTLING;
        if (dormant || st == WAKING) {
            // lying still: no sliding about, no turning
            this.setDeltaMovement(0.0, this.getDeltaMovement().y, 0.0);
            this.setYRot(this.yRotO);
            this.yHeadRot = this.getYRot();
        }
        super.aiStep();

        // sinking down / getting up
        this.sleepAmtO = this.sleepAmt;
        float target = switch (st) {
            case SLEEPING, SETTLING -> 1.0F;
            case WAKING -> 0.55F;
            default -> 0.0F;
        };
        float rate = st == SETTLING ? 1.0F / SETTLE_TIME : st == SLEEPING ? 0.1F : st == WAKING ? 0.012F : 0.035F;
        this.sleepAmt += Mth.clamp(target - this.sleepAmt, -rate, rate);

        if (st != this.lastState) {
            if (st == AWAKE && this.legs != null) this.legs.reset();
            this.lastState = st;
        }
        if (!dormant) {
            if (this.legs == null) this.legs = new ReefbackLegs();
            if (st == AWAKE) this.legs.tick(this);
            if (st == AWAKE && !this.level().isClientSide()) {
                // like the Overlord, it can only twist a little past where its planted feet hold it
                float support = this.legs.supportYaw(this.position(), this.getYRot());
                float twist = Mth.wrapDegrees(this.getYRot() - support);
                float delta = Mth.wrapDegrees(this.getYRot() - this.yRotO);
                if (Math.abs(twist) > 16.0F && Math.signum(twist) == Math.signum(delta)) {
                    float limited = support + Math.signum(twist) * 16.0F;
                    if (Math.signum(Mth.wrapDegrees(limited - this.yRotO)) != Math.signum(delta)) limited = this.yRotO;
                    this.setYRot(limited);
                }
                this.yBodyRot = this.getYRot();
            }
        }
        this.tickParts();
        this.carryRiders();

        if (this.level().isClientSide()) this.clientTick(st);
    }

    private void clientTick(int st) {
        if (this.clStomp > 0) this.clStomp--;
        if (this.clBuck > 0) this.clBuck--;
        if (this.clRoar > 0) this.clRoar--;
        for (int i = 0; i < 2; i++) if (this.clSlap[i] > 0) this.clSlap[i]--;
        this.glowO = this.glow;
        float want = st == AWAKE ? (this.getTarget() != null || this.clRoar > 0 ? 1.0F : 0.6F) : st == WAKING ? 0.8F : 0.12F;
        this.glow += (want - this.glow) * 0.05F;
        if (st == WAKING) {
            // sand, grit and water pouring off the shell
            for (int k = 0; k < 3; k++) {
                Vec3 p = this.bodyPoint((this.random.nextDouble() - 0.5) * 5.5, 4.6 + this.random.nextDouble(), (this.random.nextDouble() - 0.5) * 8.0);
                this.level().addParticle(this.random.nextBoolean() ? ParticleTypes.FALLING_WATER
                                : new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState()),
                        p.x, p.y, p.z, 0, 0, 0);
            }
        }
    }

    // ---------------------------------------------------------------- server brain
    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        this.stateTime++;
        if (this.home == null) this.home = this.blockPosition();
        if (this.stompCooldown > 0) this.stompCooldown--;
        if (this.slapCooldown > 0) this.slapCooldown--;
        if (this.buckCooldown > 0) this.buckCooldown--;
        this.tickWave(level);

        switch (this.state()) {
            case SLEEPING -> {
                this.getNavigation().stop();
                this.disturbance = Math.max(0.0F, this.disturbance - 0.12F);
                // the reef on its back slowly grows back
                if (this.tickCount % 20 == 0) {
                    for (int i = 0; i < NODE_SLOTS; i++) {
                        if (this.nodeAt(i) == ReefbackNode.EMPTY && this.random.nextInt(300) == 0) this.setNode(i, ReefbackNode.random(this.random));
                    }
                }
                if (this.disturbance >= WAKE_THRESHOLD) this.startWaking();
            }
            case WAKING -> {
                this.getNavigation().stop();
                if (this.stateTime % 22 == 0) this.playSound(ModSounds.REEFBACK_WAKE.get(), 2.5F, 0.8F + this.random.nextFloat() * 0.15F);
                if (this.stateTime >= WAKE_TIME) this.becomeAwake(level);
            }
            case AWAKE -> this.tickAwake(level);
            case SETTLING -> {
                this.getNavigation().stop();
                if (this.stateTime >= SETTLE_TIME) {
                    this.setState(SLEEPING);
                    this.home = this.blockPosition();
                    this.disturbance = 0.0F;
                }
            }
            default -> this.setState(SLEEPING);
        }

        // boss bar for whoever it is after
        LivingEntity target = this.getTarget();
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
        for (ServerPlayer p : List.copyOf(this.bossEvent.getPlayers())) {
            if (p != target || !p.isAlive()) this.bossEvent.removePlayer(p);
        }
        if (target instanceof ServerPlayer sp && !this.bossEvent.getPlayers().contains(sp)) this.bossEvent.addPlayer(sp);
    }

    private void tickAwake(ServerLevel level) {
        LivingEntity target = this.getTarget();
        if (target != null && (!target.isAlive() || !this.canProvoke(target) || this.distanceToSqr(target) > 40 * 40)) {
            this.setTarget(null);
            target = null;
        }
        // anyone climbing about on its back while it is up gets noticed - and shaken off
        List<Entity> riders = this.ridersOnBack();
        boolean ridden = false;
        for (Entity e : riders) {
            if (e instanceof LivingEntity l && this.canProvoke(l)) {
                ridden = true;
                if (target == null) this.setTarget(l);
            }
        }
        this.riderTicks = ridden ? this.riderTicks + 1 : 0;

        if (target != null || this.attack != 0) {
            this.calmTicks = 0;
        } else if (++this.calmTicks > this.calmLimit) {
            // calm again: go back to its bed and lie down
            BlockPos h = this.home != null ? this.home : this.blockPosition();
            double d2 = this.distanceToSqr(h.getX() + 0.5, h.getY(), h.getZ() + 0.5);
            if (d2 < 3.0 * 3.0 || this.homeTries > 400 || d2 > 64 * 64) {
                this.lieDown();
            } else {
                this.homeTries++;
                if (this.getNavigation().isDone()) this.getNavigation().moveTo(h.getX() + 0.5, h.getY(), h.getZ() + 0.5, 0.8);
            }
        }
        if (this.attack != 0) this.tickAttack(level);
    }

    // ---------------------------------------------------------------- attacks
    void startAttack(int kind, int side) {
        this.attack = kind;
        this.attackTick = 0;
        this.slapSide = side;
        this.getNavigation().stop();
        switch (kind) {
            case 1 -> {
                this.stompCooldown = 90 + this.random.nextInt(40);
                this.level().broadcastEntityEvent(this, EVENT_STOMP);
                this.playSound(ModSounds.REEFBACK_ROAR.get(), 2.0F, 1.15F);
            }
            case 2 -> {
                this.slapCooldown = 50 + this.random.nextInt(30);
                this.level().broadcastEntityEvent(this, side > 0 ? EVENT_SLAP_LEFT : EVENT_SLAP_RIGHT);
            }
            case 3 -> {
                this.buckCooldown = 70;
                this.level().broadcastEntityEvent(this, EVENT_BUCK);
                this.playSound(ModSounds.REEFBACK_WAKE.get(), 2.5F, 1.1F);
            }
            default -> {}
        }
    }

    private void tickAttack(ServerLevel level) {
        this.attackTick++;
        switch (this.attack) {
            case 1 -> {
                if (this.attackTick == STOMP_HIT) this.stompNow(level);
                if (this.attackTick >= STOMP_TIME) this.attack = 0;
            }
            case 2 -> {
                if (this.attackTick == SLAP_HIT) this.slapNow(level, this.slapSide);
                if (this.attackTick >= SLAP_TIME) this.attack = 0;
            }
            case 3 -> {
                if (this.attackTick == 14 || this.attackTick == 28) {
                    for (Entity e : this.ridersOnBack()) this.throwOff(level, e, 6.0F);
                }
                if (this.attackTick >= BUCK_TIME) this.attack = 0;
            }
            default -> this.attack = 0;
        }
    }

    private boolean immune(Entity e) {
        return e == this || e instanceof ReefbackPart || e instanceof Player p && (p.isCreative() || p.isSpectator());
    }

    /** Heave something off its back: flung sideways, away from the spine. */
    void throwOff(ServerLevel level, Entity e, float damage) {
        if (this.immune(e)) return;
        Vec3 c = this.position();
        Vec3 away = e.position().subtract(c).multiply(1, 0, 1);
        float yaw = this.yBodyRot * Mth.DEG_TO_RAD;
        Vec3 right = new Vec3(-Mth.cos(yaw), 0, -Mth.sin(yaw));
        double side = away.dot(right) >= 0 ? 1.0 : -1.0;
        Vec3 v = right.scale(side * 1.35).add(0, 0.85, 0);
        e.setDeltaMovement(v);
        e.hurtMarked = true;
        if (damage > 0 && e instanceof LivingEntity l) l.hurtServer(level, this.damageSources().mobAttack(this), damage);
    }

    /** Area slam: everything around it is hurt and thrown up and away. */
    void stompNow(ServerLevel level) {
        this.playSound(ModSounds.REEFBACK_STOMP.get(), 4.0F, 0.85F + this.random.nextFloat() * 0.1F);
        BlockState ground = level.getBlockState(this.blockPosition().below());
        boolean wet = !level.getFluidState(this.blockPosition()).isEmpty();
        for (int k = 0; k < 40; k++) {
            double a = k / 40.0 * Mth.TWO_PI;
            double r = 4.5 + this.random.nextDouble() * 1.5;
            if (!ground.isAir()) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), this.getX() + Math.cos(a) * r, this.getY() + 0.1,
                        this.getZ() + Math.sin(a) * r, 3, 0.3, 0.05, 0.3, 0.2);
            }
            if (wet) level.sendParticles(ParticleTypes.SPLASH, this.getX() + Math.cos(a) * r, this.getY() + 0.6, this.getZ() + Math.sin(a) * r, 4, 0.3, 0.2, 0.3, 0.2);
        }
        level.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY() + 0.5, this.getZ(), 2, 1.0, 0, 1.0, 0);
        AABB area = this.getBoundingBox().inflate(7.0, 1.0, 7.0);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, area, e -> !this.immune(e) && e.isAlive())) {
            double d = Math.sqrt(e.distanceToSqr(this.getX(), e.getY(), this.getZ()));
            if (d > 8.0 || e.getY() > this.getY() + 2.5) continue;
            float dmg = (float) Math.max(8.0, 20.0 * (1.0 - d / 9.0));
            if (e.hurtServer(level, this.damageSources().mobAttack(this), dmg)) {
                Vec3 away = e.position().subtract(this.position()).multiply(1, 0, 1);
                if (away.lengthSqr() < 1.0E-4) away = new Vec3(1, 0, 0);
                away = away.normalize();
                e.setDeltaMovement(e.getDeltaMovement().add(away.x * 1.3, 0.75, away.z * 1.3));
                e.hurtMarked = true;
            }
        }
    }

    /** Front-limb slap: smashes the ground ahead, launching what it hits, and sends a wave rolling out. */
    void slapNow(ServerLevel level, int side) {
        float yaw = this.yBodyRot * Mth.DEG_TO_RAD;
        Vec3 fwd = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
        Vec3 left = new Vec3(Mth.cos(yaw), 0, Mth.sin(yaw));
        Vec3 impact = this.position().add(fwd.scale(6.3)).add(left.scale(side * 2.2));
        this.playSound(ModSounds.REEFBACK_SLAP.get(), 4.0F, 0.9F + this.random.nextFloat() * 0.1F);
        level.sendParticles(ParticleTypes.EXPLOSION, impact.x, impact.y + 0.3, impact.z, 1, 0, 0, 0, 0);
        float dmg = (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE);
        AABB box = new AABB(impact, impact).inflate(3.2, 2.5, 3.2);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, e -> !this.immune(e) && e.isAlive())) {
            double d = Math.sqrt(e.distanceToSqr(impact.x, e.getY(), impact.z));
            if (d > 3.4) continue;
            if (e.hurtServer(level, this.damageSources().mobAttack(this), d < 2.2 ? dmg : dmg * 0.7F)) {
                Vec3 away = e.position().subtract(impact).multiply(1, 0, 1);
                away = away.lengthSqr() < 1.0E-4 ? fwd : away.normalize();
                Vec3 push = away.add(fwd).normalize();
                e.setDeltaMovement(push.x * 1.5, 1.1, push.z * 1.5);
                e.hurtMarked = true;
            }
        }
        // the wave
        this.waveOrigin = impact;
        this.waveDir = fwd;
        this.waveTick = 0;
        this.waveHit.clear();
        this.playSound(ModSounds.REEFBACK_WAVE.get(), 3.0F, 0.95F);
    }

    /** A ring of water rolling out from a slap over half a second, shoving whatever it passes. */
    private void tickWave(ServerLevel level) {
        if (this.waveTick < 0 || this.waveOrigin == null) return;
        double r = 2.0 + this.waveTick * 0.85;
        Vec3 o = this.waveOrigin;
        double baseAng = Math.atan2(this.waveDir.z, this.waveDir.x);
        for (int k = 0; k < 18; k++) {
            double a = baseAng + (k / 17.0 - 0.5) * Math.PI * 1.3;
            double x = o.x + Math.cos(a) * r, z = o.z + Math.sin(a) * r;
            level.sendParticles(ParticleTypes.SPLASH, x, o.y + 0.5, z, 6, 0.25, 0.3, 0.25, 0.25);
            if (k % 3 == 0) level.sendParticles(ParticleTypes.BUBBLE_POP, x, o.y + 0.9, z, 2, 0.2, 0.2, 0.2, 0.05);
        }
        AABB box = new AABB(o, o).inflate(r + 1.0, 2.0, r + 1.0);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, e -> !this.immune(e) && e.isAlive() && !this.waveHit.contains(e))) {
            double d = Math.sqrt(e.distanceToSqr(o.x, e.getY(), o.z));
            if (d < r - 1.0 || d > r + 0.6) continue;
            Vec3 away = e.position().subtract(o).multiply(1, 0, 1);
            if (away.dot(this.waveDir) < -0.2 * away.length()) continue;   // only the front half rolls out
            away = away.normalize();
            this.waveHit.add(e);
            e.setDeltaMovement(e.getDeltaMovement().add(away.x * 0.9, 0.35, away.z * 0.9));
            e.hurtMarked = true;
            e.hurtServer(level, this.damageSources().mobAttack(this), 4.0F);
        }
        if (++this.waveTick > 10) this.waveTick = -1;
    }

    // ---------------------------------------------------------------- damage zones
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return this.hurtZone(level, source, damage, ReefbackPart.Zone.BELLY);
    }

    boolean hurtZone(ServerLevel level, DamageSource source, float damage, ReefbackPart.Zone zone) {
        if (this.isInvulnerableTo(level, source)) return false;
        if (!source.is(DamageTypeTags.BYPASSES_ARMOR) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            float mul = switch (zone) {
                case SHELL -> 0.25F;
                case BELLY -> 1.5F;
                case LEG -> 1.25F;
                default -> 1.0F;
            };
            if (zone == ReefbackPart.Zone.SHELL) {
                this.playSound(ModSounds.REEFBACK_DEFLECT.get(), 1.4F, 0.85F + this.random.nextFloat() * 0.2F);
                Vec3 p = source.getSourcePosition() != null ? source.getSourcePosition() : this.shellFront.position();
                level.sendParticles(ParticleTypes.CRIT, Mth.lerp(0.6, p.x, this.getX()), Math.max(p.y, this.getY() + 4.0), Mth.lerp(0.6, p.z, this.getZ()),
                        6, 0.3, 0.1, 0.3, 0.25);
            }
            damage *= mul;
        }
        Entity attacker = source.getEntity();
        // any real blow wakes it at once; an explosion certainly does
        if (this.state() != AWAKE) this.disturb(WAKE_THRESHOLD * 2.0F, attacker);
        boolean hurt = super.hurtServer(level, source, damage);
        if (hurt && this.isAwake() && attacker instanceof LivingEntity living && this.canProvoke(living)) {
            this.calmTicks = 0;
            if (this.getTarget() == null) this.roar();
            this.setTarget(living);
        }
        return hurt;
    }

    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        return source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.CACTUS) || source.is(DamageTypes.SWEET_BERRY_BUSH)
                || source.is(DamageTypes.FALL) || source.is(DamageTypes.DROWN) || super.isInvulnerableTo(level, source);
    }

    @Override
    public boolean causeFallDamage(double fallDistance, float damageModifier, DamageSource damageSource) {
        return false;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean killedByPlayer) {
        super.dropCustomDeathLoot(level, source, killedByPlayer);
        // whatever still grows on its back comes down with it
        for (int i = 0; i < NODE_SLOTS; i++) {
            ReefbackNode node = this.nodeAt(i);
            if (node == ReefbackNode.EMPTY) continue;
            for (ItemStack stack : node.drops(this.random)) this.spawnAtLocation(level, stack);
        }
    }

    @Override
    protected void tickDeath() {
        // it sinks down onto its folded limbs and lies still, instead of flipping over
        this.deathTime++;
        this.sleepAmtO = this.sleepAmt;
        this.sleepAmt = Math.min(1.0F, this.sleepAmt + 0.04F);
        if (this.deathTime >= 50 && !this.level().isClientSide() && !this.isRemoved()) {
            this.level().broadcastEntityEvent(this, (byte) 60);
            this.remove(RemovalReason.KILLED);
        }
    }

    // ---------------------------------------------------------------- client events
    @Override
    public void handleEntityEvent(byte id) {
        switch (id) {
            case EVENT_STOMP -> this.clStomp = STOMP_TIME;
            case EVENT_SLAP_RIGHT -> this.clSlap[0] = SLAP_TIME;
            case EVENT_SLAP_LEFT -> this.clSlap[1] = SLAP_TIME;
            case EVENT_BUCK -> this.clBuck = BUCK_TIME;
            case EVENT_ROAR -> this.clRoar = ROAR_TIME;
            default -> super.handleEntityEvent(id);
        }
    }

    public @Nullable ReefbackLegs legs() {
        return this.legs;
    }

    @Override
    public @Nullable Feet feet() {
        return this.legs != null && this.legs.ready() ? this.legs : null;
    }

    // ---------------------------------------------------------------- vibrations
    @Override
    public VibrationSystem.Data getVibrationData() {
        return this.vibrationData;
    }

    @Override
    public VibrationSystem.User getVibrationUser() {
        return this.vibrationUser;
    }

    @Override
    public void updateDynamicGameEventListener(BiConsumer<DynamicGameEventListener<?>, ServerLevel> action) {
        if (this.level() instanceof ServerLevel server) action.accept(this.vibrationListener, server);
    }

    private class VibrationUser implements VibrationSystem.User {
        private final PositionSource source = new EntityPositionSource(ReefbackEntity.this, 3.0F);

        @Override
        public int getListenerRadius() {
            return 16;
        }

        @Override
        public PositionSource getPositionSource() {
            return this.source;
        }

        @Override
        public TagKey<GameEvent> getListenableEvents() {
            return GameEventTags.WARDEN_CAN_LISTEN;
        }

        @Override
        public boolean canReceiveVibration(ServerLevel level, BlockPos pos, Holder<GameEvent> event, GameEvent.Context context) {
            Entity src = context.sourceEntity();
            return !ReefbackEntity.this.isNoAi() && ReefbackEntity.this.state() == SLEEPING
                    && src != ReefbackEntity.this && !(src instanceof ReefbackPart);
        }

        @Override
        public void onReceiveVibration(ServerLevel level, BlockPos pos, Holder<GameEvent> event, @Nullable Entity sourceEntity,
                                       @Nullable Entity projectileOwner, float distance) {
            float w;
            if (event.is(GameEvent.EXPLODE)) w = 120.0F;
            else if (event.is(GameEvent.PROJECTILE_LAND) || event.is(GameEvent.HIT_GROUND)) w = 10.0F;
            else if (event.is(GameEvent.BLOCK_DESTROY) || event.is(GameEvent.BLOCK_PLACE)) w = 9.0F;
            else if (event.is(GameEvent.STEP) || event.is(GameEvent.SWIM) || event.is(GameEvent.SPLASH)) w = 5.0F;
            else w = 7.0F;
            w *= Math.max(0.25F, 1.0F - distance / 18.0F);
            ReefbackEntity.this.disturb(w, projectileOwner != null ? projectileOwner : sourceEntity);
        }
    }

    // ---------------------------------------------------------------- misc
    @Override
    public int getMaxHeadYRot() {
        return 25;
    }

    @Override
    public int getHeadRotSpeed() {
        return 3;
    }

    @Override
    public int getMaxHeadXRot() {
        return 20;
    }

    @Override
    public boolean removeWhenFarAway(double distSqr) {
        return false;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    @Override
    public void remove(RemovalReason reason) {
        this.bossEvent.removeAllPlayers();
        super.remove(reason);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("ReefState", this.state() == AWAKE || this.state() == WAKING ? AWAKE : SLEEPING);
        output.putLong("ReefNodes", this.entityData.get(DATA_NODES));
        output.putFloat("Disturbance", this.disturbance);
        if (this.home != null) {
            output.putInt("HomeX", this.home.getX());
            output.putInt("HomeY", this.home.getY());
            output.putInt("HomeZ", this.home.getZ());
        }
        output.store("listener", VibrationSystem.Data.CODEC, this.vibrationData);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        int st = input.getIntOr("ReefState", SLEEPING);
        this.entityData.set(DATA_STATE, st);
        this.sleepAmt = this.sleepAmtO = st == SLEEPING ? 1.0F : 0.0F;
        this.lastState = st;
        this.entityData.set(DATA_NODES, input.getLongOr("ReefNodes", this.entityData.get(DATA_NODES)));
        this.disturbance = input.getFloatOr("Disturbance", 0.0F);
        if (input.getInt("HomeX").isPresent()) {
            this.home = new BlockPos(input.getIntOr("HomeX", 0), input.getIntOr("HomeY", 0), input.getIntOr("HomeZ", 0));
        }
        this.vibrationData = input.read("listener", VibrationSystem.Data.CODEC).orElseGet(VibrationSystem.Data::new);
        this.bossEvent.setName(this.getDisplayName());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_STATE.equals(key) && this.level().isClientSide() && this.state() == SLEEPING && this.tickCount < 5) {
            // just loaded in asleep: no getting-up animation
            this.sleepAmt = this.sleepAmtO = 1.0F;
        }
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        int st = this.state();
        if (st == SLEEPING) return ModSounds.REEFBACK_SLEEP.get();
        return st == AWAKE ? ModSounds.REEFBACK_AMBIENT.get() : null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.REEFBACK_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.REEFBACK_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        // each foot plays its own footfall (client side, ReefbackLegs)
    }

    @Override
    protected float getSoundVolume() {
        return this.state() == SLEEPING ? 0.8F : 2.5F;
    }

    @Override
    public int getAmbientSoundInterval() {
        return this.state() == SLEEPING ? 260 : 180;
    }
}
