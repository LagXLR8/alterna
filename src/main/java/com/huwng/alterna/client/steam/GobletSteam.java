package com.huwng.alterna.client.steam;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.AlternaParticles;
import com.huwng.alterna.block.ModBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The same steam as in the Rimstone Grove over the water held by goblet trees. It goes by the blocks: water standing
 * on Goblet Membrane, so trees in old chunks and ones built or grown by hand steam too.
 */
@EventBusSubscriber(modid = Alterna.MODID, value = Dist.CLIENT)
public final class GobletSteam {
    private static final int RANGE = 72, HEIGHT = 80, MAX_DEPTH = 14;
    /** Puffs per tick for each block of water surface; about what the pools of the grove give off. */
    private static final float RATE = 0.0045F;
    private static final int MOST = 24;
    private static final Map<Long, BlockPos[]> BOWLS = new HashMap<>(); // water surface by chunk
    private static ClientLevel scanned;
    private static int cursor;

    private GobletSteam() {}

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level != scanned) { BOWLS.clear(); scanned = level; }
        if (level == null || mc.player == null || mc.isPaused()) return;
        BlockPos eye = mc.gameRenderer.getMainCamera().blockPosition();
        scan(level, eye);
        ParticleStatus amount = mc.options.particles().get();
        float rate = RATE * (amount == ParticleStatus.ALL ? 1 : amount == ParticleStatus.DECREASED ? 0.45F : 0.15F);
        RandomSource random = level.getRandom();
        int left = MOST;
        for (BlockPos[] bowl : BOWLS.values()) {
            float want = bowl.length * rate;
            int n = (int) want + (random.nextFloat() < want - (int) want ? 1 : 0);
            for (; n > 0 && left > 0; n--) {
                BlockPos p = bowl[random.nextInt(bowl.length)];
                if (p.distSqr(eye) > RANGE * RANGE || !level.getFluidState(p).is(Fluids.WATER)) continue;
                boolean high = random.nextInt(3) == 0;
                level.addParticle(AlternaParticles.STEAM.get(), p.getX() + random.nextDouble(),
                        p.getY() + 1.2 + random.nextDouble() * (high ? 7 : 1.2), p.getZ() + random.nextDouble(),
                        0, 0.007 + random.nextDouble() * 0.012, 0);
                left--;
            }
        }
    }

    /** One chunk column per tick; sections without membrane are ruled out by their palette. */
    private static void scan(ClientLevel level, BlockPos eye) {
        int r = RANGE / 16 + 1, side = r * 2 + 1, ex = eye.getX() >> 4, ez = eye.getZ() >> 4;
        cursor = (cursor + 1) % (side * side);
        if (cursor == 0) BOWLS.keySet().removeIf(k -> Math.abs((int) (k >> 32) - ex) > r || Math.abs((int) (long) k - ez) > r);
        int cx = ex + cursor % side - r, cz = ez + cursor / side - r;
        long key = (long) cx << 32 | cz & 0xFFFFFFFFL;
        LevelChunk chunk = level.getChunkSource().getChunk(cx, cz, false);
        if (chunk == null) { BOWLS.remove(key); return; }
        List<BlockPos> found = new ArrayList<>();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int index = 0; index < chunk.getSectionsCount(); index++) {
            int base = chunk.getSectionYFromSectionIndex(index) << 4;
            if (base > eye.getY() + HEIGHT || base + 16 < eye.getY() - HEIGHT) continue;
            LevelChunkSection section = chunk.getSection(index);
            if (section.hasOnlyAir() || !section.maybeHas(s -> s.is(ModBlocks.GOBLET_MEMBRANE.get()))) continue;
            for (int i = 0; i < 4096; i++) {
                int x = i & 15, z = i >> 4 & 15, y = i >> 8;
                if (!section.getBlockState(x, y, z).is(ModBlocks.GOBLET_MEMBRANE.get())) continue;
                p.set((cx << 4) + x, base + y + 1, (cz << 4) + z);
                int depth = 0;
                while (depth < MAX_DEPTH && chunk.getFluidState(p).is(Fluids.WATER)) { p.move(Direction.UP); depth++; }
                if (depth > 0 && depth < MAX_DEPTH && chunk.getBlockState(p).isAir()) found.add(p.below());
            }
        }
        if (found.isEmpty()) BOWLS.remove(key); else BOWLS.put(key, found.toArray(new BlockPos[0]));
    }
}
