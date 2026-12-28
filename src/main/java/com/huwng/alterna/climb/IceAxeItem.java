package com.huwng.alterna.climb;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** One for each hand. The climbing itself is in ClimbServer and in the client's Climber. */
public class IceAxeItem extends Item {
    public IceAxeItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        for (int i = 1; i <= 4; i++) lines.accept(Component.translatable("item.alterna.ice_axe.tip" + i).withStyle(ChatFormatting.GRAY));
    }
}
