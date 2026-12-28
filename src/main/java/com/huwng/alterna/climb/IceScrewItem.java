package com.huwng.alterna.climb;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;

/** Something to hang a rope on. Can also be put in with a key, with both axes in the hands. */
public class IceScrewItem extends Item {
    public IceScrewItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getPlayer() == null || IceGrip.of(context.getLevel().getBlockState(context.getClickedPos())) == null) return InteractionResult.PASS;
        if (context.getPlayer() instanceof ServerPlayer player && !ClimbServer.screwIn(player, context.getClickLocation(), context.getClickedFace())) return InteractionResult.FAIL;
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        for (int i = 1; i <= 2; i++) lines.accept(Component.translatable("item.alterna.ice_screw.tip" + i).withStyle(ChatFormatting.GRAY));
    }
}
