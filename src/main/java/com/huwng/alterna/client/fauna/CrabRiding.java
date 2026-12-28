package com.huwng.alterna.client.fauna;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.entity.crab.CrabEntity;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Whoever stands on the shell of a crab moves along with it. Done after the whole level has ticked, so the view glides instead of jerking. */
@EventBusSubscriber(modid = Alterna.MODID, value = Dist.CLIENT)
final class CrabRiding {
    private CrabRiding() {}

    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.isPaused()) return;
        for (CrabEntity crab : mc.level.getEntitiesOfClass(CrabEntity.class, mc.player.getBoundingBox().inflate(3.0, 5.0, 3.0), CrabEntity::hasDeck)) crab.carry(mc.player);
    }
}
