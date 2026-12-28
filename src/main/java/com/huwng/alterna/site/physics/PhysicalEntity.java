package com.huwng.alterna.site.physics;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;

/**
 * Something that is a solid box as far as physics goes. The server moves it (see {@link PhysicsSpace}),
 * the clients follow. The position is the middle of the box, not its underside as with other entities.
 */
public abstract class PhysicalEntity extends Entity {
    private static final EntityDataAccessor<Quaternionfc> TURN = SynchedEntityData.defineId(PhysicalEntity.class, EntityDataSerializers.QUATERNION);
    private static final int FOLLOW = 2;

    private @Nullable RigidBox box;
    private final InterpolationHandler interpolation = new InterpolationHandler(this, FOLLOW);
    private final Quaternionf turn = new Quaternionf(), oldTurn = new Quaternionf();
    private boolean placed;
    long ticked = Long.MIN_VALUE;
    int surroundings, sinceKnock;

    protected PhysicalEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.blocksBuilding = true;
    }

    /** Length of the sides, in blocks. */
    public abstract Vec3 size();

    protected abstract RigidBox createBox();

    /** It ran into something, at that speed in blocks per tick. */
    protected void onKnock(ServerLevel level, double speed) {
    }

    protected void onKnockInto(ServerLevel level, Entity entity, double speed) {
    }

    /** Whoever carries it does not run into it. */
    public @Nullable Entity carrier() {
        return null;
    }

    /** Called before each step, on the server. */
    protected void steer(ServerLevel level) {
    }

    /** The box as the server moves it. */
    public final RigidBox box() {
        if (this.box == null) {
            this.box = this.createBox();
            this.box.pos.set(this.getX(), this.getY(), this.getZ());
            this.box.turn.set(this.turn);
            this.box.refresh();
        }
        return this.box;
    }

    public final Quaternionf turn(float partial) {
        return new Quaternionf(this.oldTurn).slerp(this.turn, partial);
    }

    public final void place(Vec3 middle, Quaternionf turn) {
        this.turn.set(turn);
        this.oldTurn.set(turn);
        this.entityData.set(TURN, new Quaternionf(turn));
        this.setPos(middle);
        this.setOldPosAndRot();
        RigidBox box = this.box();
        box.pos.set(middle.x, middle.y, middle.z);
        box.turn.set(turn);
        box.refresh();
    }

    /** Takes over from the box after a step. */
    final void follow() {
        RigidBox box = this.box();
        this.turn.set(box.turn);
        if (Math.abs(this.turn.dot(new Quaternionf(this.entityData.get(TURN)))) < 0.999998F) this.entityData.set(TURN, new Quaternionf(this.turn));
        super.setPos(box.pos.x, box.pos.y, box.pos.z);
    }

    /** Put somewhere else by a command, a portal and so on: the box goes along. */
    @Override
    public void setPos(double x, double y, double z) {
        super.setPos(x, y, z);
        if (this.box == null) return;
        this.box.pos.set(x, y, z);
        this.box.wake();
    }

    public final void impulse(Vec3 at, Vec3 push) {
        RigidBox box = this.box();
        this.rouse();
        box.push(at.x, at.y, at.z, new Vector3d(push.x, push.y, push.z));
    }

    /** Wakes it and all it touches. */
    public final void rouse() {
        if (this.level() instanceof ServerLevel level) PhysicsSpace.of(level).wake(this);
    }

    /** Where a line first meets it, with the direction out of it there, or null. */
    public final @Nullable Vec3 clip(Vec3 from, Vec3 to, @Nullable Vector3d normal) {
        Vec3 size = this.size();
        double at = RigidSolver.clip(new Vector3d(this.getX(), this.getY(), this.getZ()), new Quaterniond(this.turn), size.x * 0.5, size.y * 0.5, size.z * 0.5,
                new Vector3d(from.x, from.y, from.z), new Vector3d(to.x, to.y, to.z), normal);
        return at < 0.0 ? null : from.lerp(to, at);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        data.define(TURN, new Quaternionf());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        // the first one says how it lies; it does not turn there from somewhere else
        if (TURN.equals(accessor) && this.level().isClientSide() && !this.placed && this.turn != null) {
            this.placed = true;
            this.turn.set(this.entityData.get(TURN));
            this.oldTurn.set(this.turn);
            this.setBoundingBox(this.makeBoundingBox(this.position()));
        }
    }

    @Override
    protected AABB makeBoundingBox(Vec3 middle) {
        if (this.turn == null) return super.makeBoundingBox(middle);
        Vec3 size = this.size();
        Quaternionf q = this.turn;
        double x = 0.0, y = 0.0, z = 0.0;
        org.joml.Vector3f side = new org.joml.Vector3f();
        for (int i = 0; i < 3; i++) {
            float half = (float) (i == 0 ? size.x : i == 1 ? size.y : size.z) * 0.5F;
            q.transform(side.set(i == 0 ? half : 0.0F, i == 1 ? half : 0.0F, i == 2 ? half : 0.0F));
            x += Math.abs(side.x);
            y += Math.abs(side.y);
            z += Math.abs(side.z);
        }
        return new AABB(middle.x - x, middle.y - y, middle.z - z, middle.x + x, middle.y + y, middle.z + z);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            this.oldTurn.set(this.turn);
            this.interpolation.interpolate();
            Quaternionf target = new Quaternionf(this.entityData.get(TURN));
            if (this.turn.dot(target) < 0.0F) target.mul(-1.0F);
            // all the way in the end: what someone stands on must not go on creeping
            if (this.turn.dot(target) > 0.999995F) this.turn.set(target);
            else this.turn.slerp(target, 0.6F);
            this.setBoundingBox(this.makeBoundingBox(this.position()));
        } else {
            this.oldTurn.set(this.turn);
            this.ticked = this.level().getGameTime();
        }
    }

    @Override
    public InterpolationHandler getInterpolation() {
        return this.interpolation;
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (this.level() instanceof ServerLevel level) PhysicsSpace.of(level).add(this);
    }

    @Override
    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        if (this.level() instanceof ServerLevel level) PhysicsSpace.of(level).remove(this);
    }

    /** Explosions and the like. */
    @Override
    public void push(Vec3 impulse) {
        if (this.level().isClientSide()) return;
        var random = this.random;
        Vec3 off = new Vec3(random.nextDouble() - 0.5, random.nextDouble() - 0.5, random.nextDouble() - 0.5).scale(0.3);
        this.impulse(this.position().add(off), impulse.scale(1.0 / Math.max(this.box().inverseMass, 0.1)));
    }

    @Override
    public void push(double x, double y, double z) {
        this.push(new Vec3(x, y, z));
    }

    @Override
    public void push(Entity entity) {
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return !this.isRemoved();
    }

    @Override
    protected MovementEmission getMovementEmission() {
        return MovementEmission.NONE;
    }

    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.store("turn", ExtraCodecs.QUATERNIONF, new Quaternionf(this.turn));
        output.putBoolean("resting", this.box().asleep);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        input.read("turn", ExtraCodecs.QUATERNIONF).ifPresent(turn -> this.place(this.position(), new Quaternionf(turn).normalize()));
        this.box().asleep = input.getBooleanOr("resting", false);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 96.0 * 96.0;
    }

    @Override
    public BlockPos getOnPos() {
        return this.blockPosition().below();
    }
}
