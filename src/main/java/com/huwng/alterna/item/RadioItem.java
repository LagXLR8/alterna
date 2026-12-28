package com.huwng.alterna.item;

import com.huwng.alterna.radio.RadioSettings;
import com.huwng.alterna.sound.ModSounds;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Hand-held radio. Holding use is the talk button; the knobs are turned with the mouse wheel while
 * sneaking (client.radio.RadioClient). What reaches whom is worked out in radio.RadioNetwork.
 */
public class RadioItem extends Item {
    public RadioItem(Properties properties) {
        super(properties);
    }

    public static boolean is(ItemStack stack) {
        return stack.getItem() instanceof RadioItem;
    }

    public static RadioSettings settings(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.RADIO_SETTINGS, RadioSettings.DEFAULT);
    }

    /** The talk button is down. */
    public static boolean isSending(LivingEntity entity) {
        return entity.isUsingItem() && is(entity.getUseItem()) && settings(entity.getUseItem()).on();
    }

    /** The one radio a player listens to: the one in a hand first, then the first one in the bag that is on. */
    public static @Nullable ItemStack listeningTo(Player player) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (is(stack) && settings(stack).on()) return stack;
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (is(stack) && settings(stack).on()) return stack;
        }
        return null;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        click(level, player, ModSounds.RADIO_PRESS.get());
        if (!settings(player.getItemInHand(hand)).on()) return InteractionResult.FAIL;
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public void onStopUsing(ItemStack stack, LivingEntity entity, int count) {
        click(entity.level(), entity, ModSounds.RADIO_RELEASE.get());
    }

    private static void click(Level level, LivingEntity entity, SoundEvent sound) {
        // the owner hears it at once, everybody else from the server
        level.playSound(entity instanceof Player player ? player : null, entity.getX(), entity.getEyeY(), entity.getZ(), sound, SoundSource.PLAYERS, 0.35F, 1.0F);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !ItemStack.isSameItem(oldStack, newStack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        RadioSettings settings = settings(stack);
        builder.accept(settings.on()
                ? Component.translatable("item.alterna.radio.set_to", settings.frequency(), settings.volume()).withStyle(ChatFormatting.GOLD)
                : Component.translatable("item.alterna.radio.off").withStyle(ChatFormatting.DARK_GRAY));
        for (int i = 1; i <= 3; i++) builder.accept(Component.translatable("item.alterna.radio.tooltip" + i).withStyle(ChatFormatting.GRAY));
    }
}
