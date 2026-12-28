package com.huwng.alterna.climb;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** As long as it is in the bag, every ice screw goes on it. Used on another player it ties the two together; used in the air it comes off. */
public class ClimbingRopeItem extends Item {
    public ClimbingRopeItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof Player other)) return InteractionResult.PASS;
        if (player instanceof ServerPlayer one && other instanceof ServerPlayer two) ClimbServer.tie(one, two);
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!ClimbState.of(player).roped()) return InteractionResult.PASS;
        if (player instanceof ServerPlayer one) ClimbServer.untie(one);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        for (int i = 1; i <= 3; i++) lines.accept(Component.translatable("item.alterna.climbing_rope.tip" + i).withStyle(ChatFormatting.GRAY));
    }
}
