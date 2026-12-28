package com.huwng.alterna.event;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.block.ModBlocks;
import net.minecraft.world.item.alchemy.Potions;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;

@EventBusSubscriber(modid = Alterna.MODID)
public final class ModBrewing {
    private ModBrewing() {}

    /** Glowing eggs do what golden carrots do. */
    @SubscribeEvent
    static void onBrewing(RegisterBrewingRecipesEvent event) {
        event.getBuilder().addMix(Potions.AWKWARD, ModBlocks.ATOMIC_EGG.get().asItem(), Potions.NIGHT_VISION);
    }
}
