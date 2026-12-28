package com.huwng.alterna.entity.crab;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.entity.ModEntities;
import com.huwng.alterna.worldgen.FungiteBay;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Scuttlerafts turn up in the open sea at the bottom of the rift, out of sight of the player: under the
 * surface, over deep water, at most one around anybody at a time. Fungite Bay stays free of them.
 */
@EventBusSubscriber(modid = Alterna.MODID)
public final class ScuttleraftSpawner {
    private static final int EVERY = 200, ONE_IN = 4, NEAREST = 30, FARTHEST = 56, KEEP_APART = 110, DEPTH = 14;

    private ScuttleraftSpawner() {
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD || level.getGameTime() % EVERY != 0) return;
        if (level.getDifficulty() == Difficulty.PEACEFUL || !level.getGameRules().get(GameRules.SPAWN_MOBS)) return;
        for (ServerPlayer player : level.players()) {
            double high = player.getY() - FungiteBay.WATER_Y;
            if (player.isSpectator() || high > 60.0 || high < -100.0 || level.getRandom().nextInt(ONE_IN) != 0) continue;
            for (int tries = 0; tries < 8; tries++) {
                if (trySpawn(level, player, level.getRandom())) break;
            }
        }
    }

    private static boolean trySpawn(ServerLevel level, ServerPlayer player, RandomSource random) {
        double angle = random.nextDouble() * Math.PI * 2.0, dist = Mth.lerp(random.nextDouble(), NEAREST, FARTHEST);
        BlockPos at = BlockPos.containing(player.getX() + Math.sin(angle) * dist, FungiteBay.WATER_Y - 3, player.getZ() + Math.cos(angle) * dist);
        if (!openSea(level, at)) return false;
        AABB around = new AABB(at).inflate(KEEP_APART, 40.0, KEEP_APART);
        if (!level.getEntitiesOfClass(ScuttleraftEntity.class, around).isEmpty()) return false;
        for (ServerPlayer other : level.players()) if (!other.isSpectator() && other.distanceToSqr(at.getX(), at.getY(), at.getZ()) < (NEAREST - 4) * (NEAREST - 4)) return false;
        ScuttleraftEntity raft = ModEntities.SCUTTLERAFT.get().create(level, EntitySpawnReason.NATURAL);
        if (raft == null) return false;
        raft.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
        return level.addFreshEntity(raft);
    }

    /** Deep water with room for the raft to every side. */
    private static boolean openSea(ServerLevel level, BlockPos at) {
        for (int dx = -8; dx <= 8; dx += 8) {
            for (int dz = -8; dz <= 8; dz += 8) {
                BlockPos p = at.offset(dx, 0, dz);
                // loaded is not enough: where nothing ticks yet, a raft would not even be seen by the next check
                if (!level.isPositionEntityTicking(p) || !level.getFluidState(p).is(FluidTags.WATER) || !level.getFluidState(p.below(DEPTH)).is(FluidTags.WATER)) return false;
            }
        }
        BlockPos top = at.atY(FungiteBay.WATER_Y);
        return level.getFluidState(top).is(FluidTags.WATER) && level.getBlockState(top.above()).isAir() && !level.getBiome(at).is(FungiteBay.BIOME);
    }
}
