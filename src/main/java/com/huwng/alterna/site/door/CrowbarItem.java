package com.huwng.alterna.site.door;

import com.huwng.alterna.site.SiteSounds;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Held against a locked door for five seconds it prises it open, one time in four. */
public class CrowbarItem extends Item {
    public static final int TICKS = 100;
    /** One pull in this many ticks. */
    public static final int PULL = 20;
    private static final float LUCK = 0.25F;

    public CrowbarItem(Properties properties) {
        super(properties);
    }

    private static @Nullable BlockHitResult doorInFront(Player player) {
        if (!(player.pick(player.blockInteractionRange(), 1.0F, false) instanceof BlockHitResult hit)) return null;
        BlockState state = player.level().getBlockState(hit.getBlockPos());
        return state.getBlock() instanceof BigDoorBlock && !state.getValue(BigDoorBlock.OPEN) ? hit : null;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        BlockState state = context.getLevel().getBlockState(context.getClickedPos());
        if (player == null || !(state.getBlock() instanceof BigDoorBlock) || state.getValue(BigDoorBlock.OPEN)) return InteractionResult.PASS;
        player.startUsingItem(context.getHand());
        return InteractionResult.CONSUME;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return TICKS;
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int left) {
        if (!(user instanceof Player player)) return;
        BlockHitResult hit = doorInFront(player);
        if (hit == null) {
            user.releaseUsingItem();
            return;
        }
        int past = TICKS - left;
        if (!(level instanceof ServerLevel server) || past % PULL != PULL / 2) return;
        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        ((BigDoorBlock) state.getBlock()).heave(level, pos, state, true);
        server.playSound(null, pos, SiteSounds.CROWBAR_PULL.get(), SoundSource.BLOCKS, 1.3F, 0.88F + 0.05F * past / PULL + 0.06F * level.getRandom().nextFloat());
        Vec3 at = hit.getLocation();
        server.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 4, 0.06, 0.06, 0.06, 0.12);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        if (!(level instanceof ServerLevel server) || !(user instanceof Player player)) return stack;
        BlockHitResult hit = doorInFront(player);
        if (hit == null) return stack;
        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        BigDoorBlock door = (BigDoorBlock) state.getBlock();
        if (level.getRandom().nextFloat() < LUCK) {
            server.playSound(null, pos, SiteSounds.CROWBAR_BREAK.get(), SoundSource.BLOCKS, 1.6F, 1.0F);
            door.setOpen(level, pos, state, true);
            player.sendOverlayMessage(Component.translatable("item.alterna.crowbar.open"));
        } else {
            server.playSound(null, pos, SiteSounds.CROWBAR_SLIP.get(), SoundSource.BLOCKS, 1.3F, 0.95F + 0.1F * level.getRandom().nextFloat());
            door.heave(level, pos, state, false);
            player.sendOverlayMessage(Component.translatable("item.alterna.crowbar.slip"));
        }
        stack.hurtAndBreak(1, player, player.getUsedItemHand() == InteractionHand.OFF_HAND ? net.minecraft.world.entity.EquipmentSlot.OFFHAND : net.minecraft.world.entity.EquipmentSlot.MAINHAND);
        player.getCooldowns().addCooldown(stack, 15);
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, lines, flag);
        lines.accept(Component.translatable("item.alterna.crowbar.tip").withStyle(ChatFormatting.GRAY));
    }
}
