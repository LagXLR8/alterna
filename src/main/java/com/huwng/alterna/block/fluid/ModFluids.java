package com.huwng.alterna.block.fluid;

import com.huwng.alterna.Alterna;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModFluids {
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, Alterna.MODID);
    public static final DeferredHolder<Fluid, AbyssLavaFluid> ABYSS_LAVA = FLUIDS.register("abyss_lava", AbyssLavaFluid::new);

    private ModFluids() {}

    public static void register(IEventBus bus) {
        FLUIDS.register(bus);
    }
}
