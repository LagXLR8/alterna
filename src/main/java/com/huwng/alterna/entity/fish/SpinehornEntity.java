package com.huwng.alterna.entity.fish;

import com.huwng.alterna.item.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.fish.Pufferfish;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Spinehorn: deep-bodied orange fish with a crest of spines, a forehead horn and a long tail stalk
 * ending in a paddle fin. Threatened, it raises the crest and swells into a spiky triangle (puff states
 * come from the vanilla pufferfish logic); touching it then stings, lightly.
 */
public class SpinehornEntity extends Pufferfish implements SwimAnim.Holder {
    private final SwimAnim swimAnim = new SwimAnim();

    public SpinehornEntity(EntityType<? extends SpinehornEntity> type, Level level) {
        super(type, level);
        this.moveControl = new BaySwimMoveControl(this, 9.0F, 25.0F, 0.14F);
        this.lookControl = new FishLookControl(this);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.removeAllGoals(g -> g instanceof net.minecraft.world.entity.ai.goal.RandomSwimmingGoal);
        this.goalSelector.addGoal(5, new BayCruiseGoal(this, 1.6, 5, 12, 2));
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

    /** The pufferfish logic calls makeSound for inflating / deflating: swap in our own sounds. */
    @Override
    public void makeSound(@org.jspecify.annotations.Nullable SoundEvent sound) {
        if (sound == SoundEvents.PUFFER_FISH_BLOW_UP) sound = com.huwng.alterna.sound.ModSounds.SPINEHORN_PUFF_UP.get();
        else if (sound == SoundEvents.PUFFER_FISH_BLOW_OUT) sound = com.huwng.alterna.sound.ModSounds.SPINEHORN_DEFLATE.get();
        super.makeSound(sound);
    }

    @Override protected SoundEvent getAmbientSound() { return com.huwng.alterna.sound.ModSounds.SPINEHORN_AMBIENT.get(); }
    @Override protected SoundEvent getDeathSound() { return com.huwng.alterna.sound.ModSounds.SPINEHORN_DEATH.get(); }
    @Override protected SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) { return com.huwng.alterna.sound.ModSounds.SPINEHORN_HURT.get(); }
    @Override protected SoundEvent getFlopSound() { return com.huwng.alterna.sound.ModSounds.BAY_FISH_FLOP.get(); }

    @Override
    public ItemStack getBucketItemStack() {
        return new ItemStack(ModItems.SPINEHORN_BUCKET.get());
    }

    /** A light sting only: a little damage, no poison. */
    @Override
    public void playerTouch(Player player) {
        int puff = this.getPuffState();
        if (player instanceof ServerPlayer sp && puff > 0
                && player.hurtServer(sp.level(), this.damageSources().mobAttack(this), puff)) {
            this.playSound(SoundEvents.PUFFER_FISH_STING, 1.0F, 1.3F);
        }
    }
}
