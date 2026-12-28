package com.huwng.alterna.entity.spider;

import com.huwng.alterna.block.ModBlocks;
import com.huwng.alterna.block.SilkVeilBlock;
import com.huwng.alterna.entity.ModEntities;
import com.huwng.alterna.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** A wad of silk: holds whoever it hits for a moment and leaves the place around it covered in silk. */
public class SilkShotEntity extends ThrowableItemProjectile {
    public SilkShotEntity(EntityType<? extends SilkShotEntity> type, Level level) {
        super(type, level);
    }

    public SilkShotEntity(Level level, LivingEntity from) {
        super(ModEntities.SILK_SHOT.get(), from, level, new ItemStack(Items.COBWEB));
    }

    @Override
    protected Item getDefaultItem() {
        return Items.COBWEB;
    }

    @Override
    protected double getDefaultGravity() {
        return 0.035;
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return !(target instanceof SilkSpider) && super.canHitEntity(target);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (!(this.level() instanceof ServerLevel level)) return;
        Entity target = hit.getEntity();
        target.hurtServer(level, this.damageSources().thrown(this, this.getOwner()), 3.0F);
        if (target instanceof LivingEntity e) e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 70, 3), this.getOwner());
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!(this.level() instanceof ServerLevel level)) return;
        BlockPos at = BlockPos.containing(hit instanceof EntityHitResult e ? e.getEntity().position() : hit.getLocation().subtract(this.getDeltaMovement().normalize().scale(0.3)));
        if (level.getGameRules().get(GameRules.MOB_GRIEFING)) {
            if (hit instanceof EntityHitResult && level.getBlockState(at).isAir()) level.setBlockAndUpdate(at, Blocks.COBWEB.defaultBlockState());
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) {
                if (this.random.nextInt(3) != 0) SilkVeilBlock.cover(level, p, this.random);
            }
        }
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ModBlocks.SILK_BLOCK.get().defaultBlockState()), this.getX(), this.getY(), this.getZ(), 24, 0.35, 0.35, 0.35, 0.08);
        level.playSound(null, this.getX(), this.getY(), this.getZ(), ModSounds.SILK_SPLAT.get(), SoundSource.HOSTILE, 1.0F, 0.9F + this.random.nextFloat() * 0.2F);
        this.discard();
    }
}
