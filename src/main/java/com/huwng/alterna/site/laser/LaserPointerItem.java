package com.huwng.alterna.site.laser;

import com.huwng.alterna.item.FlashlightItem;
import com.huwng.alterna.site.Site;
import com.huwng.alterna.site.SiteSounds;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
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

/** Use switches it on and off, sneaking and using changes the colour. */
public class LaserPointerItem extends Item {
    /** In the order they come round, with the name of each. */
    public static final int[] COLORS = {0xFF1E1E, 0x24FF3C, 0x2F6BFF, 0xB03CFF, 0x1EF0FF, 0xFFD21E, 0xFF7A1A, 0xFF4FC8, 0xF4F8FF};
    private static final String[] NAMES = {"red", "green", "blue", "violet", "cyan", "yellow", "orange", "pink", "white"};

    public LaserPointerItem(Properties properties) {
        super(properties);
    }

    public static boolean isOn(ItemStack stack) {
        return stack.getItem() instanceof LaserPointerItem && stack.has(Site.LASER_ON.get());
    }

    private static int index(ItemStack stack) {
        return Math.floorMod(stack.getOrDefault(Site.LASER_COLOR.get(), 0), COLORS.length);
    }

    public static int color(ItemStack stack) {
        return COLORS[index(stack)];
    }

    private static Component name(ItemStack stack) {
        return Component.translatable("item.alterna.laser_pointer.color." + NAMES[index(stack)]).withColor(color(stack));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            if (player.isSecondaryUseActive()) {
                stack.set(Site.LASER_COLOR.get(), (index(stack) + 1) % COLORS.length);
                player.sendOverlayMessage(name(stack));
            } else if (isOn(stack)) stack.remove(Site.LASER_ON.get());
            else stack.set(Site.LASER_ON.get(), Unit.INSTANCE);
            level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), SiteSounds.LASER_CLICK.get(), SoundSource.PLAYERS, 0.4F, isOn(stack) ? 1.08F : 0.92F);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        FlashlightItem.sink(entity);
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, lines, flag);
        lines.accept(name(stack));
        lines.accept(Component.translatable("item.alterna.laser_pointer.tip1").withStyle(ChatFormatting.GRAY));
        lines.accept(Component.translatable("item.alterna.laser_pointer.tip2").withStyle(ChatFormatting.GRAY));
        lines.accept(Component.translatable("item.alterna.laser_pointer.tip3", Component.keybind("key.alterna.aim_flashlight")).withStyle(ChatFormatting.GRAY));
    }
}
