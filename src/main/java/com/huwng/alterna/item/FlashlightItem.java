package com.huwng.alterna.item;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Flashlight: right-click switches it on or off, and it shines from either hand and from where it was dropped. The light is only
 * drawn (client.flashlight.Flashlights); it is no block light, so it neither stops monsters from
 * spawning nor helps crops grow.
 */
public class FlashlightItem extends Item {
    /** Blocks per tick, downwards. */
    private static final double SINKING = -0.11;

    public FlashlightItem(Properties properties) {
        super(properties);
    }

    public static boolean is(ItemStack stack) {
        return stack.getItem() instanceof FlashlightItem;
    }

    public static boolean isLit(ItemStack stack) {
        return stack.has(ModDataComponents.FLASHLIGHT_LIT) && stack.getItem() instanceof FlashlightItem;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean on = !isLit(stack);
        if (on) stack.set(ModDataComponents.FLASHLIGHT_LIT, Unit.INSTANCE);
        else stack.remove(ModDataComponents.FLASHLIGHT_LIT);
        level.playSound(player, player.getX(), player.getEyeY(), player.getZ(),
                on ? SoundEvents.COPPER_BULB_TURN_ON : SoundEvents.COPPER_BULB_TURN_OFF, SoundSource.PLAYERS, 0.6F, on ? 1.5F : 1.35F);
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResult.CONSUME;
    }

    /** Metal does not float: thrown into water it goes down, light and all. How it tumbles is client.flashlight.DroppedFlashlight. */
    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        sink(entity);
        return false;
    }

    /** For everything that falls like a flashlight, see client.flashlight.DroppedFlashlights. */
    public static void sink(ItemEntity entity) {
        if (entity.isInWater()) {
            Vec3 moving = entity.getDeltaMovement();
            entity.setDeltaMovement(moving.x * 0.97, moving.y > SINKING ? Math.max(moving.y * 0.9 - 0.01, SINKING) : moving.y * 0.9 + SINKING * 0.1, moving.z * 0.97);
        }
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        // the switch is under the thumb, no need to take the thing out again
        return slotChanged || !ItemStack.isSameItem(oldStack, newStack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        builder.accept(Component.translatable("item.alterna.flashlight.tooltip").withStyle(ChatFormatting.GRAY));
        builder.accept(Component.translatable("item.alterna.flashlight.tooltip_aim", Component.keybind("key.alterna.aim_flashlight")).withStyle(ChatFormatting.GRAY));
    }
}
