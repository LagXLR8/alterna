package com.huwng.alterna.entity.fish;

import com.huwng.alterna.item.ModItems;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.fish.AbstractFish;
import net.minecraft.world.entity.animal.fish.AbstractSchoolingFish;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Ribbonfin: red, sail-finned schooling fish with a pointed snout. Scatters when a player comes close. */
public class RibbonfinEntity extends AbstractSchoolingFish implements SwimAnim.Holder {
    private final SwimAnim swimAnim = new SwimAnim();

    public RibbonfinEntity(EntityType<? extends RibbonfinEntity> type, Level level) {
        super(type, level);
        this.moveControl = new BaySwimMoveControl(this, 12.0F, 35.0F, 0.18F);
        this.lookControl = new FishLookControl(this);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return AbstractFish.createAttributes().add(Attributes.MAX_HEALTH, 4.0).add(Attributes.MOVEMENT_SPEED, 1.9);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.removeAllGoals(g -> g instanceof net.minecraft.world.entity.ai.goal.RandomSwimmingGoal);
        this.goalSelector.addGoal(5, new BayCruiseGoal(this, 1.0, 6, 16, 2));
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
    public int getMaxSchoolSize() {
        return 12;
    }

    @Override
    public ItemStack getBucketItemStack() {
        return new ItemStack(ModItems.RIBBONFIN_BUCKET.get());
    }

    @Override protected SoundEvent getAmbientSound() { return com.huwng.alterna.sound.ModSounds.RIBBONFIN_AMBIENT.get(); }
    @Override protected SoundEvent getDeathSound() { return com.huwng.alterna.sound.ModSounds.RIBBONFIN_DEATH.get(); }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return com.huwng.alterna.sound.ModSounds.RIBBONFIN_HURT.get(); }
    @Override protected SoundEvent getFlopSound() { return com.huwng.alterna.sound.ModSounds.BAY_FISH_FLOP.get(); }
}
