package com.huwng.alterna.site.crate;

import com.huwng.alterna.site.physics.PhysicalEntity;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

public class CrateItem extends Item {
    public final CrateKind kind;

    public CrateItem(CrateKind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getPlayer() == null) return InteractionResult.PASS;
        return this.put(context.getLevel(), context.getPlayer(), context.getItemInHand(), context.getClickLocation(), Vec3.atLowerCornerOf(context.getClickedFace().getUnitVec3i()));
    }

    /** Sets it down where it was pointed at, its front to whoever does it; a little to the side if it does not fit there. */
    InteractionResult put(Level level, Player player, ItemStack stack, Vec3 at, Vec3 out) {
        int quarter = Math.round(-player.getYRot() / 90.0F) + 2;
        Vec3 half = this.kind.size.scale(0.5), across = (quarter & 1) == 0 ? half : new Vec3(half.z, half.y, half.x);
        double away = Math.abs(out.x) * across.x + Math.abs(out.y) * across.y + Math.abs(out.z) * across.z + 0.006;
        Vec3 middle = at.add(out.scale(away));
        Vec3 side = Math.abs(out.y) > 0.7 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0), other = out.cross(side).normalize();
        side = other.cross(out).normalize();
        Vec3 free = null;
        for (int ring = 0; ring <= 6 && free == null; ring++) {
            for (int i = 0; i < Math.max(ring * 8, 1) && free == null; i++) {
                double angle = i * Mth.TWO_PI / Math.max(ring * 8, 1);
                Vec3 place = middle.add(side.scale(Math.cos(angle) * ring * 0.08)).add(other.scale(Math.sin(angle) * ring * 0.08));
                AABB box = new AABB(place.subtract(across), place.add(across));
                if (level.noBlockCollision(null, box) && level.getEntitiesOfClass(PhysicalEntity.class, box).isEmpty()
                        && level.getEntities(player, box, entity -> entity.blocksBuilding).isEmpty()) free = place;
            }
        }
        if (free == null || !level.mayInteract(player, BlockPos.containing(free))) return InteractionResult.FAIL;
        if (level instanceof ServerLevel server) {
            CrateEntity crate = CrateEntity.of(server, this.kind, stack);
            crate.place(free, new Quaternionf().rotationY(quarter * Mth.HALF_PI));
            server.addFreshEntity(crate);
            server.playSound(null, free.x, free.y, free.z, this.kind.hit.get(), SoundSource.BLOCKS, 0.5F, 1.05F);
            stack.consume(1, player);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, lines, flag);
        lines.accept(Component.translatable("item.alterna.crate.slots", this.kind.slots).withStyle(ChatFormatting.BLUE));
        for (int i = 1; i <= 3; i++) lines.accept(Component.translatable("item.alterna.crate.tip" + i, Component.keybind("key.alterna.turn_crate")).withStyle(ChatFormatting.GRAY));
    }
}
