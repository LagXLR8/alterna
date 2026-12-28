package com.huwng.alterna.client.climb;

import com.huwng.alterna.block.frost.Blizzard;
import com.huwng.alterna.climb.WarmClothes;
import net.minecraft.world.entity.LivingEntity;

/** How much of the blizzard on the Frostlace Shelf a climber gets: cold hands tire sooner, in mittens less so. The push of the wind comes from the storm itself. */
final class ClimbWeather {
    static float storm(LivingEntity entity) {
        return Blizzard.exposure(entity) * (1.0F - 0.65F * WarmClothes.warmth(entity));
    }

    private ClimbWeather() {
    }
}
