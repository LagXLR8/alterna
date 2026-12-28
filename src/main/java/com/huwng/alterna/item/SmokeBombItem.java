package com.huwng.alterna.item;

import com.huwng.alterna.entity.wyrm.SmokeBombEntity;
import com.huwng.alterna.sound.ModSounds;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileItem;
import net.minecraft.world.level.Level;

/** Throws a {@link SmokeBombEntity}. */
public class SmokeBombItem extends Item implements ProjectileItem {
    public SmokeBombItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.SMOKE_BOMB_THROW.get(), SoundSource.PLAYERS,
                0.7F, 0.8F + level.getRandom().nextFloat() * 0.2F);
        if (level instanceof ServerLevel server) {
            Projectile.spawnProjectileFromRotation(SmokeBombEntity::new, server, stack, player, 0.0F, 1.1F, 0.8F);
        }
        player.getCooldowns().addCooldown(stack, 20);
        player.awardStat(Stats.ITEM_USED.get(this));
        stack.consume(1, player);
        return InteractionResult.SUCCESS;
    }

    @Override
    public Projectile asProjectile(Level level, Position at, ItemStack stack, Direction direction) {
        return new SmokeBombEntity(level, at.x(), at.y(), at.z(), stack);
    }
}
