package com.huwng.alterna.entity;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.entity.PartEntity;
import org.jspecify.annotations.Nullable;

/**
 * A hitbox on the Reefback. The coral shell over its back is solid: you can stand and walk on it,
 * and blows there mostly glance off. The belly and the blue-black legs are soft. Each harvestable
 * node on the back has its own small box: hitting it breaks the node instead of hurting the beast.
 */
public class ReefbackPart extends PartEntity<ReefbackEntity> {
    public enum Zone { SHELL, BELLY, HEAD, LEG, NODE }

    public final Zone zone;
    /** Node slot for {@link Zone#NODE} boxes, else -1. */
    public final int slot;
    private final EntityDimensions size;

    public ReefbackPart(ReefbackEntity parent, Zone zone, int slot, float width, float height) {
        super(parent);
        this.zone = zone;
        this.slot = slot;
        this.size = EntityDimensions.scalable(width, height);
        this.refreshDimensions();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }

    /** Nodes can only be aimed at while something actually grows there. */
    @Override
    public boolean isPickable() {
        return this.zone != Zone.NODE || this.getParent().nodeAt(this.slot) != ReefbackNode.EMPTY;
    }

    /** The shell is solid ground for everything except the Reefback itself. */
    @Override
    public boolean canBeCollidedWith(@Nullable Entity other) {
        return this.zone == Zone.SHELL && other != this.getParent() && !(other instanceof ReefbackPart) && this.getParent().isAlive();
    }

    @Override
    public @Nullable ItemStack getPickResult() {
        return this.getParent().getPickResult();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (this.isInvulnerableToBase(source)) return false;
        if (this.zone == Zone.NODE) return this.getParent().hitNode(level, this.slot, source);
        return this.getParent().hurtZone(level, source, damage, this.zone);
    }

    @Override
    public boolean is(Entity other) {
        return this == other || this.getParent() == other;
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket(ServerEntity serverEntity) {
        throw new UnsupportedOperationException();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        // the size field is not assigned yet while the Entity constructor runs
        return this.size == null ? super.getDimensions(pose) : this.size;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
