package com.huwng.alterna.item;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.radio.RadioSettings;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.Unit;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModDataComponents {
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Alterna.MODID);

    /** Present on a flashlight that is switched on. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> FLASHLIGHT_LIT =
            COMPONENTS.registerComponentType("flashlight_lit", builder -> builder.persistent(Unit.CODEC).networkSynchronized(Unit.STREAM_CODEC));

    /** Where the knobs of a radio stand. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<RadioSettings>> RADIO_SETTINGS =
            COMPONENTS.registerComponentType("radio_settings", builder -> builder.persistent(RadioSettings.CODEC).networkSynchronized(RadioSettings.STREAM_CODEC));

    private ModDataComponents() {
    }

    public static void register(IEventBus eventBus) {
        COMPONENTS.register(eventBus);
    }
}
