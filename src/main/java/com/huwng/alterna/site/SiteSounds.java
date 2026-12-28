package com.huwng.alterna.site;

import com.huwng.alterna.Alterna;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class SiteSounds {
    static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, Alterna.MODID);

    public static final DeferredHolder<SoundEvent, SoundEvent> STEEL_DOOR_OPEN = sound("block.steel_door.open"), STEEL_DOOR_CLOSE = sound("block.steel_door.close"),
            BUNKER_DOOR_OPEN = sound("block.bunker_door.open"), BUNKER_DOOR_CLOSE = sound("block.bunker_door.close"),
            LAB_DOOR_OPEN = sound("block.lab_door.open"), LAB_DOOR_CLOSE = sound("block.lab_door.close"), LIGHT_SWITCH = sound("block.tube_light.switch"),
            CARDBOARD_HIT = sound("entity.crate.hit_cardboard"), PLASTIC_HIT = sound("entity.crate.hit_plastic"), METAL_HIT = sound("entity.crate.hit_metal"),
            CRATE_OPEN = sound("entity.crate.open"), CRATE_CLOSE = sound("entity.crate.close"), CRATE_LIFT = sound("entity.crate.lift"), CRATE_THROW = sound("entity.crate.throw"),
            CUBE_HIT = sound("entity.glow_cube.hit"), CUBE_THROW = sound("entity.glow_cube.throw"), LASER_CLICK = sound("item.laser_pointer.click"),
            WOOD_HIT = sound("entity.crate.hit_wood"), DOOR_LOCKED = sound("block.big_door.locked"), CROWBAR_PULL = sound("item.crowbar.pull"), CROWBAR_SLIP = sound("item.crowbar.slip"), CROWBAR_BREAK = sound("item.crowbar.break"),
            BUTTON = sound("block.panel_button.click"), VALVE = sound("block.pipe_valve.turn"), FAN = sound("block.fan.hum");

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(Alterna.id(name)));
    }

    private SiteSounds() {
    }
}
