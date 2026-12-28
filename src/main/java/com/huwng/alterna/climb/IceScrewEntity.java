package com.huwng.alterna.climb;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A screw in the ice. Its position is where it goes into the surface. */
public class IceScrewEntity extends Entity {
    private static final EntityDataAccessor<Direction> FACE = SynchedEntityData.defineId(IceScrewEntity.class, EntityDataSerializers.DIRECTION);

    public IceScrewEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    IceScrewEntity(Level level, Vec3 at, Direction face) {
        this(Climb.SCREW.get(), level);
        this.entityData.set(FACE, face);
        this.setPos(at);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(FACE, Direction.NORTH);
    }

    public Direction face() {
        return this.entityData.get(FACE);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (FACE.equals(accessor)) this.setPos(this.position());
    }

    /** Where the rope runs through. */
    public Vec3 eye() {
        return this.position().add(this.face().getUnitVec3().scale(0.20)).add(0.0, -0.16, 0.0);
    }

    @Override
    protected AABB makeBoundingBox(Vec3 at) {
        Vec3 out = this.entityData == null ? Vec3.ZERO : this.face().getUnitVec3().scale(0.2);
        return AABB.ofSize(at.add(out).add(0.0, -0.05, 0.0), 0.42, 0.5, 0.42);
    }

    private BlockPos ice() {
        return BlockPos.containing(this.position().subtract(this.face().getUnitVec3().scale(0.2)));
    }

    public @Nullable IceGrip grip() {
        return IceGrip.of(this.level().getBlockState(this.ice()));
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide() && this.tickCount % 10 == 0 && this.level().isLoaded(this.ice()) && this.grip() == null) this.comeOut();
    }

    /** Falls out of the ice. */
    void comeOut() {
        if (!(this.level() instanceof ServerLevel level) || this.isRemoved()) return;
        this.playSound(Climb.SCREW_POP.get(), 1.0F, 0.95F + 0.1F * this.random.nextFloat());
        this.spawnAtLocation(level, new ItemStack(Climb.ICE_SCREW.get()));
        this.discard();
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (!(player instanceof ServerPlayer climber)) return InteractionResult.SUCCESS;
        if (player.getItemInHand(hand).is(Climb.CLIMBING_ROPE.get())) ClimbServer.clip(climber, this);
        else if (player.isSecondaryUseActive()) {
            ItemStack stack = new ItemStack(Climb.ICE_SCREW.get());
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), Climb.SCREW_TURN.get(), SoundSource.PLAYERS, 0.8F, 1.15F);
            if (!player.hasInfiniteMaterials() && !player.getInventory().add(stack)) player.drop(stack, false);
            this.discard();
        } else return InteractionResult.PASS;
        return InteractionResult.SUCCESS_SERVER;
    }

    @Override
    public boolean isPickable() {
        return !this.isRemoved();
    }

    @Override
    public boolean skipAttackInteraction(Entity source) {
        return true;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        this.entityData.set(FACE, input.read("Face", Direction.CODEC).orElse(Direction.NORTH));
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.store("Face", Direction.CODEC, this.face());
    }
}
