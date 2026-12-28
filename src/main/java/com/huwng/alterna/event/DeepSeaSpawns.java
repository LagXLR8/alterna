package com.huwng.alterna.event;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.entity.fish.BayFish;
import com.huwng.alterna.worldgen.sea.SeaZone;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;

/** Keeps the fish of the upper water, vanilla ones included, out of the dark part of the rift sea. */
@EventBusSubscriber(modid = Alterna.MODID)
public final class DeepSeaSpawns {
    private DeepSeaSpawns() {}

    @SubscribeEvent
    public static void onSpawnPlacement(MobSpawnEvent.SpawnPlacementCheck event) {
        if (event.getPos().getY() > BayFish.DEEPEST || event.getSpawnType() != EntitySpawnReason.NATURAL && event.getSpawnType() != EntitySpawnReason.CHUNK_GENERATION) return;
        MobCategory category = event.getEntityType().getCategory();
        if (category != MobCategory.WATER_AMBIENT && category != MobCategory.WATER_CREATURE && category != MobCategory.UNDERGROUND_WATER_CREATURE) return;
        if (event.getLevel().getBiome(event.getPos()).is(SeaZone.TAG)) event.setResult(MobSpawnEvent.SpawnPlacementCheck.Result.FAIL);
    }
}
