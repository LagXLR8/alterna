package com.huwng.alterna.client.steam;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.AlternaParticles;
import com.huwng.alterna.block.HydrothermalVentBlock;
import com.huwng.alterna.worldgen.RimstoneGrove;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Steam in the Rimstone Grove: haze lying on the pools around the camera, and the plume of every vent near it. */
@EventBusSubscriber(modid = Alterna.MODID, value = Dist.CLIENT)
public final class GroveSteam {
    private static final int HAZE_RANGE = 40, VENT_RANGE = 72;
    private static final Map<Long, BlockPos[]> VENTS = new HashMap<>(); // by chunk, refreshed as the scan comes round
    private static ClientLevel scanned;
    private static int cursor;

    private GroveSteam() {}

    @SubscribeEvent
    public static void providers(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(AlternaParticles.STEAM.get(), SteamParticle.Provider::new);
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level != scanned) { VENTS.clear(); scanned = level; }
        if (level == null || mc.player == null || mc.isPaused()) return;
        BlockPos eye = mc.gameRenderer.getMainCamera().blockPosition();
        RandomSource random = level.getRandom();
        scan(level, eye);
        ParticleStatus amount = mc.options.particles().get();
        for (Iterator<Map.Entry<Long, BlockPos[]>> it = VENTS.entrySet().iterator(); it.hasNext(); ) {
            for (BlockPos vent : it.next().getValue()) {
                double d = vent.distSqr(eye);
                if (d > VENT_RANGE * VENT_RANGE || d > 32 * 32 && random.nextInt(2) == 0) continue;
                if (level.getBlockState(vent).getBlock() instanceof HydrothermalVentBlock) HydrothermalVentBlock.breathe(level, vent, random);
            }
        }
        int puffs = amount == ParticleStatus.ALL ? 26 : amount == ParticleStatus.DECREASED ? 12 : 4;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = 0; i < puffs; i++) {
            int x = eye.getX() + random.nextInt(HAZE_RANGE * 2) - HAZE_RANGE, z = eye.getZ() + random.nextInt(HAZE_RANGE * 2) - HAZE_RANGE;
            int top = Math.min(eye.getY() + 14, RimstoneGrove.WATER_Y + 40);
            for (int y = top; y >= Math.max(RimstoneGrove.WATER_Y, top - 50); y--) {
                p.set(x, y, z);
                if (level.getFluidState(p).isEmpty()) {
                    if (level.getBlockState(p).isSolidRender()) break; // dry ground or a wall
                    continue;
                }
                // full strength over the pools, little out on the open sea
                if (level.getFluidState(p).is(Fluids.WATER) && level.getBiome(p).is(RimstoneGrove.BIOME)
                        && (y > RimstoneGrove.WATER_Y || random.nextInt(5) == 0)) {
                    level.addParticle(AlternaParticles.STEAM.get(), x + random.nextDouble(), y + 1.3 + (random.nextInt(3) == 0 ? random.nextDouble() * 16 : random.nextDouble() * 1.5),
                            z + random.nextDouble(), 0, 0.006 + random.nextDouble() * 0.012, 0);
                }
                break;
            }
        }
    }

    /** Looks through one chunk column per tick for vents; the palette check makes empty ones free. */
    private static void scan(ClientLevel level, BlockPos eye) {
        if (eye.getY() > RimstoneGrove.WATER_Y + 120 || eye.getY() < RimstoneGrove.WATER_Y - 80) {
            VENTS.clear();
            return;
        }
        int r = VENT_RANGE / 16 + 1, side = r * 2 + 1;
        cursor = (cursor + 1) % (side * side);
        int cx = (eye.getX() >> 4) + cursor % side - r, cz = (eye.getZ() >> 4) + cursor / side - r;
        if (cursor == 0) VENTS.keySet().removeIf(k -> Math.abs((int) (k >> 32) - (eye.getX() >> 4)) > r || Math.abs((int) (long) k - (eye.getZ() >> 4)) > r);
        LevelChunk chunk = level.getChunkSource().getChunk(cx, cz, false);
        if (chunk == null) return;
        java.util.List<BlockPos> found = new java.util.ArrayList<>();
        for (int y = RimstoneGrove.WATER_Y - 16; y < RimstoneGrove.WATER_Y + 48; y += 16) {
            int index = chunk.getSectionIndex(y);
            if (index < 0 || index >= chunk.getSectionsCount()) continue;
            LevelChunkSection section = chunk.getSection(index);
            if (!section.maybeHas(s -> s.getBlock() instanceof HydrothermalVentBlock)) continue;
            int base = chunk.getSectionYFromSectionIndex(index) << 4;
            for (int i = 0; i < 4096; i++) {
                int x = i & 15, z = i >> 4 & 15, yy = i >> 8;
                if (section.getBlockState(x, yy, z).getBlock() instanceof HydrothermalVentBlock) found.add(new BlockPos((cx << 4) + x, base + yy, (cz << 4) + z));
            }
        }
        long key = (long) cx << 32 | cz & 0xFFFFFFFFL;
        if (found.isEmpty()) VENTS.remove(key); else VENTS.put(key, found.toArray(new BlockPos[0]));
    }
}
