package com.huwng.alterna.entity.wyrm;

import com.huwng.alterna.entity.ModEntities;
import com.huwng.alterna.item.ModItems;
import com.huwng.alterna.sound.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A thrown Smoke Bomb: bursts into a bank of smoke where it lands. */
public class SmokeBombEntity extends ThrowableItemProjectile {
    public SmokeBombEntity(EntityType<? extends SmokeBombEntity> type, Level level) {
        super(type, level);
    }

    public SmokeBombEntity(Level level, LivingEntity thrower, ItemStack stack) {
        super(ModEntities.SMOKE_BOMB.get(), thrower, level, stack);
    }

    public SmokeBombEntity(Level level, double x, double y, double z, ItemStack stack) {
        super(ModEntities.SMOKE_BOMB.get(), x, y, z, level, stack);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.SMOKE_BOMB.get();
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!(this.level() instanceof ServerLevel level)) return;
        Vec3 at = hit.getLocation().add(0.0, 0.9, 0.0);
        SmokeCloudEntity.release(level, at, Vec3.ZERO, 3.6F, 200, this.getOwner() instanceof LivingEntity e ? e : null, false);
        level.playSound(null, at.x, at.y, at.z, ModSounds.SMOKE_BOMB_BURST.get(), SoundSource.PLAYERS, 1.4F, 0.9F + this.random.nextFloat() * 0.2F);
        this.discard();
    }
}
