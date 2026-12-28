package com.huwng.alterna.site.glow;

import com.huwng.alterna.site.Site;
import com.huwng.alterna.site.SiteSounds;
import com.huwng.alterna.site.physics.PhysicalEntity;
import com.huwng.alterna.site.physics.RigidBox;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** A small cube that shines in its colour and stays where it comes to rest. */
public class GlowCubeEntity extends PhysicalEntity {
    private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(GlowCubeEntity.class, EntityDataSerializers.INT);
    private static final double SIDE = 6.0 / 16.0;
    private static final Vec3 SIZE = new Vec3(SIDE, SIDE, SIDE);

    public GlowCubeEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(COLOR, 0);
    }

    public DyeColor color() {
        return DyeColor.byId(this.entityData.get(COLOR));
    }

    public void setColor(DyeColor color) {
        this.entityData.set(COLOR, color.getId());
    }

    @Override
    public Vec3 size() {
        return SIZE;
    }

    @Override
    protected RigidBox createBox() {
        RigidBox box = new RigidBox(SIDE * 0.5, SIDE * 0.5, SIDE * 0.5, 0.3);
        box.bounce = 0.48;
        box.friction = 0.5;
        box.buoyancy = 0.86;
        return box;
    }

    public ItemStack asItem() {
        return new ItemStack(Site.GLOW_CUBES.get(this.color()).get());
    }

    @Override
    public ItemStack getPickResult() {
        return this.asItem();
    }

    private void take(Player player) {
        ItemStack stack = this.asItem();
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.2F, 1.4F + this.random.nextFloat());
        this.discard();
        if (!player.hasInfiniteMaterials() || !player.getInventory().contains(stack)) if (!player.getInventory().add(stack)) player.drop(stack, false);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (!this.level().isClientSide() && !this.isRemoved()) this.take(player);
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean skipAttackInteraction(Entity source) {
        if (!(source instanceof Player player) || this.level().isClientSide()) return true;
        if (player.isShiftKeyDown()) this.take(player);
        else this.impulse(this.position().add(0.0, 0.05, 0.0), player.getLookAngle().add(0.0, 0.25, 0.0).scale(0.13));
        return true;
    }

    @Override
    protected void onKnock(ServerLevel level, double speed) {
        level.playSound(null, this.getX(), this.getY(), this.getZ(), SiteSounds.CUBE_HIT.get(), SoundSource.NEUTRAL, (float) Mth.clamp(speed * 1.3, 0.06, 0.6), 0.94F + 0.12F * this.random.nextFloat());
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.store("color", DyeColor.CODEC, this.color());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        this.setColor(input.read("color", DyeColor.CODEC).orElse(DyeColor.WHITE));
        super.readAdditionalSaveData(input);
    }
}
