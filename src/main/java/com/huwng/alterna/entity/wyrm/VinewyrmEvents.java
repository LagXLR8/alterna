package com.huwng.alterna.entity.wyrm;

import com.huwng.alterna.Alterna;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

@EventBusSubscriber(modid = Alterna.MODID)
public final class VinewyrmEvents {
    private VinewyrmEvents() {}

    /** Cutting into a Giant Vine or its fruit brings its Vinewyrm down on you. */
    @SubscribeEvent
    public static void onBreak(BreakBlockEvent event) {
        Player player = event.getPlayer();
        if (player.level().isClientSide() || player.isCreative() || player.isSpectator()) return;
        BlockState state = event.getState();
        boolean vine = state.is(VinePath.VINE), fruit = state.is(Blocks.MELON) || state.is(Blocks.MANGROVE_ROOTS);
        if (!vine && !fruit) return;
        for (VinewyrmEntity wyrm : player.level().getEntitiesOfClass(VinewyrmEntity.class, new AABB(event.getPos()).inflate(24.0))) {
            if (wyrm.clinging() && wyrm.owns(event.getPos())) wyrm.provoke(player);
        }
    }

    /** Nothing can pick out a target inside a bank of smoke. */
    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        LivingEntity target = event.getNewAboutToBeSetTarget();
        if (target != null && SmokeCloudEntity.hides(event.getEntity(), target)) event.setCanceled(true);
    }
}
