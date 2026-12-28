package com.huwng.alterna.entity;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.entity.PartEntity;
import org.jspecify.annotations.Nullable;

/** One more hitbox on an animal that is longer than its own box; hits and clicks go to the animal. */
public class BodyPart extends PartEntity<LivingEntity> {
    private final EntityDimensions size;
    private boolean deck;

    public BodyPart(LivingEntity parent, float width, float height) {
        super(parent);
        this.size = EntityDimensions.scalable(width, height);
        this.refreshDimensions();
    }

    /** Firm on top: players can stand on it. From the sides and from below it lets them through. */
    public BodyPart deck() {
        this.deck = true;
        return this;
    }

    public boolean isDeck() {
        return this.deck && this.getParent().isAlive() && !this.getParent().isBaby();
    }

    @Override
    public boolean canBeCollidedWith(@Nullable Entity other) {
        return other instanceof Player && this.isDeck() && other.getY() >= this.getBoundingBox().maxY - 0.2;
    }

    /** Does this player stand on it? before: how high it was a tick ago. */
    public boolean holds(Player player, double before) {
        return this.holds(player, before, 0.0);
    }

    /** spare: how far beside it still counts; the server does not know exactly which way a crab is shown turned. */
    public boolean holds(Player player, double before, double spare) {
        if (!this.isDeck() || player.isSpectator() || player.isPassenger() || player.getAbilities().flying || player.getDeltaMovement().y > 0.02) return false;
        net.minecraft.world.phys.AABB b = this.getBoundingBox().inflate(spare, 0.0, spare), p = player.getBoundingBox();
        double top = b.maxY;
        return p.maxX > b.minX && p.minX < b.maxX && p.maxZ > b.minZ && p.minZ < b.maxZ && p.minY > Math.min(top, before) - 0.3 && p.minY < Math.max(top, before) + 0.12;
    }

    /** Puts it so far ahead of the animal's middle (negative: behind) and so high up. */
    public void follow(float yawDeg, double ahead, double up) {
        float yaw = yawDeg * net.minecraft.util.Mth.DEG_TO_RAD;
        Entity p = this.getParent();
        this.refreshDimensions();
        this.setOldPosAndRot();
        this.setPos(p.getX() - Math.sin(yaw) * ahead, p.getY() + up, p.getZ() + Math.cos(yaw) * ahead);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected void readAdditionalSaveData(ValueInput input) {}

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {}

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public @Nullable ItemStack getPickResult() {
        return this.getParent().getPickResult();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return !this.isInvulnerableToBase(source) && this.getParent().hurtServer(level, source, damage);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, net.minecraft.world.phys.Vec3 location) {
        return this.getParent().interact(player, hand, location);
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
        // not assigned yet while the Entity constructor runs
        return this.size == null ? super.getDimensions(pose) : this.size.scale(this.getParent().getScale() * this.getParent().getAgeScale());
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
