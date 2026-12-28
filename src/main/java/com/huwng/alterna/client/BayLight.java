package com.huwng.alterna.client;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.worldgen.FungiteBay;
import com.huwng.alterna.worldgen.RimstoneGrove;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Daylight inside the Fungite Bay and the Rimstone Grove. A biome's ambient light is added to everything in view, the
 * rift outside included, so the bays do not use it. Instead block light counts for more while the camera is in or near one:
 * the caves are full of hidden lights and look bright, the open rift has none and stays dark.
 */
@EventBusSubscriber(modid = Alterna.MODID, value = Dist.CLIENT)
public final class BayLight {
    /** How many times stronger block light gets; raises the dim spots between the hidden lights most of all. */
    private static final float BOOST = 7.5F;
    private static float now, before;
    private static boolean near;

    private BayLight() {}

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        before = now;
        if (mc.level == null || mc.player == null) {
            now = before = 0;
            return;
        }
        if (mc.level.getGameTime() % 5 == 0) near = nearBay(mc.level, mc.gameRenderer.getMainCamera().blockPosition());
        now = Mth.clamp(now + (near ? 0.04F : -0.04F), 0, 1);
    }

    /** In a bay, or out on the rift sea close enough to look into one. */
    private static boolean nearBay(ClientLevel level, BlockPos eye) {
        if (isBay(level, eye)) return true;
        if (eye.getY() < FungiteBay.WATER_Y - 50 || eye.getY() > FungiteBay.WATER_Y + 90) return false;
        int y = Mth.clamp(eye.getY(), FungiteBay.WATER_Y - 8, FungiteBay.WATER_Y + 24);
        for (int far = 24; far <= 96; far += 24) for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6;
            if (isBay(level, new BlockPos(eye.getX() + (int) (Math.cos(a) * far), y, eye.getZ() + (int) (Math.sin(a) * far)))) return true;
        }
        return false;
    }

    private static boolean isBay(ClientLevel level, BlockPos pos) {
        Holder<Biome> biome = level.getNoiseBiome(pos.getX() >> 2, pos.getY() >> 2, pos.getZ() >> 2);
        return biome.is(FungiteBay.BIOME) || biome.is(RimstoneGrove.BIOME) || biome.is(com.huwng.alterna.worldgen.FrostlaceShelf.BIOME);
    }

    /** What to multiply the block light by this frame; 1 away from the bays. */
    public static float boost(float partialTick) {
        float t = Mth.lerp(partialTick, before, now);
        return 1 + (BOOST - 1) * t * t * (3 - 2 * t);
    }
}
