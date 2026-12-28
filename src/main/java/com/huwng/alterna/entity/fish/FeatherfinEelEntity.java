package com.huwng.alterna.entity.fish;

import com.huwng.alterna.sound.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.fish.AbstractFish;
import net.minecraft.world.entity.animal.fish.AbstractSchoolingFish;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;

/**
 * Featherfin Eel: a seven-block eel with a row of feather fins and a long snout; hunts small fish in
 * mid-water. The body is far longer than one hitbox can be, so it carries a chain of part hitboxes
 * (like the ender dragon) laid along its body from snout to tail fin.
 */
public class FeatherfinEelEntity extends AbstractFish implements SwimAnim.Holder {
    /** forward offset from the entity centre (blocks, + = toward the snout), width, height */
    private static final float[][] PARTS = {
            {3.3F, 0.6F, 0.5F}, {2.2F, 0.75F, 0.6F}, {1.1F, 0.75F, 0.6F},
            {-1.1F, 0.65F, 0.55F}, {-2.2F, 0.5F, 0.45F}, {-3.2F, 0.55F, 0.6F}};
    /** height of the body's centre line above the entity's feet (model pivot y = 20 px) */
    private static final double SPINE_Y = 0.25;

    private final SwimAnim swimAnim = new SwimAnim();
    private final BayFishPart[] parts;

    public FeatherfinEelEntity(EntityType<? extends FeatherfinEelEntity> type, Level level) {
        super(type, level);
        this.moveControl = new BaySwimMoveControl(this, 7.0F, 28.0F, 0.1F);
        this.lookControl = new FishLookControl(this);
        this.parts = new BayFishPart[PARTS.length];
        for (int i = 0; i < PARTS.length; i++) this.parts[i] = new BayFishPart(this, PARTS[i][1], PARTS[i][2]);
        // part ids must follow the parent's id so the client can match them up
        this.setId(ENTITY_COUNTER.getAndAdd(this.parts.length + 1) + 1);
    }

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

    @Override
    public SwimAnim swimAnim() {
        return this.swimAnim;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) this.swimAnim.tick(this);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        this.placeParts();
    }

    /** Lay the hitboxes along the body axis (body yaw + swim pitch). */
    private void placeParts() {
        Vec3 dir = Vec3.directionFromRotation(this.getXRot(), this.yBodyRot);
        for (int i = 0; i < this.parts.length; i++) {
            BayFishPart p = this.parts[i];
            double f = PARTS[i][0];
            p.setOldPosAndRot();
            p.setPos(this.getX() + dir.x * f, this.getY() + SPINE_Y + dir.y * f - p.getBbHeight() / 2.0, this.getZ() + dir.z * f);
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return AbstractFish.createAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, 2.3)
                .add(Attributes.ATTACK_DAMAGE, 4.0).add(Attributes.FOLLOW_RANGE, 20.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.3, true));
        this.goalSelector.addGoal(4, new BayCruiseGoal(this, 1.0, 10, 24, 4));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, AbstractSchoolingFish.class, true));
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        boolean hit = super.doHurtTarget(level, target);
        if (hit) this.playSound(ModSounds.FEATHERFIN_EEL_BITE.get(), 1.0F, 0.9F + this.random.nextFloat() * 0.2F);
        return hit;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        return InteractionResult.PASS;
    }

    @Override
    public ItemStack getBucketItemStack() {
        return new ItemStack(Items.WATER_BUCKET);
    }

    @Override
    public int getMaxSpawnClusterSize() {
        return 2;
    }

    @Override protected SoundEvent getAmbientSound() { return ModSounds.FEATHERFIN_EEL_AMBIENT.get(); }
    @Override protected SoundEvent getDeathSound() { return ModSounds.FEATHERFIN_EEL_DEATH.get(); }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return ModSounds.FEATHERFIN_EEL_HURT.get(); }
    @Override protected SoundEvent getFlopSound() { return ModSounds.BAY_FISH_HEAVY_FLOP.get(); }
}
