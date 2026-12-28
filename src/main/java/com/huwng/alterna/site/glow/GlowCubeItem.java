package com.huwng.alterna.site.glow;

import com.huwng.alterna.site.Site;
import com.huwng.alterna.site.SiteSounds;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

public class GlowCubeItem extends Item {
    public final DyeColor color;

    public GlowCubeItem(DyeColor color, Properties properties) {
        super(properties);
        this.color = color;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel server) {
            GlowCubeEntity cube = new GlowCubeEntity(Site.GLOW_CUBE.get(), server);
            cube.setColor(this.color);
            RandomSource random = server.getRandom();
            Vec3 eye = player.getEyePosition(), look = player.getLookAngle(), from = eye.add(look.scale(0.7)).add(0.0, -0.12, 0.0);
            var wall = server.clip(new ClipContext(eye, eye.add(look.scale(1.0)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            if (wall.getType() != HitResult.Type.MISS) from = eye.add(look.scale(Math.max(wall.getLocation().distanceTo(eye) - 0.4, 0.0)));
            cube.place(from, new Quaternionf().rotationXYZ(random.nextFloat() * Mth.TWO_PI, random.nextFloat() * Mth.TWO_PI, random.nextFloat() * Mth.TWO_PI));
            double strength = player.isShiftKeyDown() ? 0.22 : 0.78;
            Vec3 speed = look.scale(strength).add(player.getKnownMovement().multiply(1.0, 0.3, 1.0)).add(0.0, 0.05, 0.0);
            cube.box().velocity.set(speed.x, speed.y, speed.z);
            cube.box().spin.set(random.nextGaussian() * 0.2, random.nextGaussian() * 0.2, random.nextGaussian() * 0.2);
            server.addFreshEntity(cube);
            server.playSound(null, player.getX(), player.getEyeY(), player.getZ(), SiteSounds.CUBE_THROW.get(), SoundSource.PLAYERS, 0.5F, 0.9F + 0.2F * random.nextFloat());
        }
        player.getCooldowns().addCooldown(stack, 4);
        stack.consume(1, player);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, lines, flag);
        lines.accept(Component.translatable("item.alterna.glow_cube.tip").withStyle(ChatFormatting.GRAY));
    }
}
