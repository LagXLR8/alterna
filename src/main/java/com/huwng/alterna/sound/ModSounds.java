package com.huwng.alterna.sound;

import com.huwng.alterna.Alterna;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Custom creature sounds for the Lichen Savanna (files under assets/alterna/sounds/). */
public final class ModSounds {
    private ModSounds() {}

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(BuiltInRegistries.SOUND_EVENT, Alterna.MODID);

    public static final DeferredHolder<SoundEvent, SoundEvent> TETRA_AMBIENT = register("entity.tetra.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> TETRA_HURT = register("entity.tetra.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> TETRA_DEATH = register("entity.tetra.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> TETRA_FLAP = register("entity.tetra.flap");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRAGBACK_AMBIENT = register("entity.cragback.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRAGBACK_HURT = register("entity.cragback.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRAGBACK_DEATH = register("entity.cragback.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> OVERLORD_AMBIENT = register("entity.armor_overlord.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> OVERLORD_HURT = register("entity.armor_overlord.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> OVERLORD_DEATH = register("entity.armor_overlord.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> OVERLORD_ROAR = register("entity.armor_overlord.roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> OVERLORD_STEP = register("entity.armor_overlord.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> OVERLORD_HOOK = register("entity.armor_overlord.hook");
    public static final DeferredHolder<SoundEvent, SoundEvent> OVERLORD_STOMP = register("entity.armor_overlord.stomp");
    public static final DeferredHolder<SoundEvent, SoundEvent> OVERLORD_DEFLECT = register("entity.armor_overlord.deflect");

    // ---- Fungite Bay fish
    public static final DeferredHolder<SoundEvent, SoundEvent> RIBBONFIN_AMBIENT = register("entity.ribbonfin.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIBBONFIN_HURT = register("entity.ribbonfin.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIBBONFIN_DEATH = register("entity.ribbonfin.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> STARGLIDER_AMBIENT = register("entity.starglider.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> STARGLIDER_HURT = register("entity.starglider.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> STARGLIDER_DEATH = register("entity.starglider.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> STARGLIDER_LEAP = register("entity.starglider.leap");
    public static final DeferredHolder<SoundEvent, SoundEvent> STARGLIDER_GLIDE = register("entity.starglider.glide");
    public static final DeferredHolder<SoundEvent, SoundEvent> SPINEHORN_AMBIENT = register("entity.spinehorn.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> SPINEHORN_HURT = register("entity.spinehorn.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> SPINEHORN_DEATH = register("entity.spinehorn.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> SPINEHORN_PUFF_UP = register("entity.spinehorn.puff_up");
    public static final DeferredHolder<SoundEvent, SoundEvent> SPINEHORN_DEFLATE = register("entity.spinehorn.deflate");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHADOWRAY_AMBIENT = register("entity.shadowray.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHADOWRAY_HURT = register("entity.shadowray.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHADOWRAY_DEATH = register("entity.shadowray.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHADOWRAY_FLAP = register("entity.shadowray.flap");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHADOWRAY_WHIP = register("entity.shadowray.whip");
    public static final DeferredHolder<SoundEvent, SoundEvent> LANTERNMAW_AMBIENT = register("entity.lanternmaw.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> LANTERNMAW_HURT = register("entity.lanternmaw.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> LANTERNMAW_DEATH = register("entity.lanternmaw.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> LANTERNMAW_SNAP = register("entity.lanternmaw.snap");
    public static final DeferredHolder<SoundEvent, SoundEvent> FEATHERFIN_EEL_AMBIENT = register("entity.featherfin_eel.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> FEATHERFIN_EEL_HURT = register("entity.featherfin_eel.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> FEATHERFIN_EEL_DEATH = register("entity.featherfin_eel.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> FEATHERFIN_EEL_BITE = register("entity.featherfin_eel.bite");
    public static final DeferredHolder<SoundEvent, SoundEvent> BAY_FISH_FLOP = register("entity.bay_fish.flop");
    public static final DeferredHolder<SoundEvent, SoundEvent> BAY_FISH_HEAVY_FLOP = register("entity.bay_fish.heavy_flop");

    // ---- Reefback
    public static final DeferredHolder<SoundEvent, SoundEvent> REEFBACK_AMBIENT = register("entity.reefback.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> REEFBACK_SLEEP = register("entity.reefback.sleep");
    public static final DeferredHolder<SoundEvent, SoundEvent> REEFBACK_HURT = register("entity.reefback.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> REEFBACK_DEATH = register("entity.reefback.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> REEFBACK_WAKE = register("entity.reefback.wake");
    public static final DeferredHolder<SoundEvent, SoundEvent> REEFBACK_ROAR = register("entity.reefback.roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> REEFBACK_STEP = register("entity.reefback.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> REEFBACK_STOMP = register("entity.reefback.stomp");
    public static final DeferredHolder<SoundEvent, SoundEvent> REEFBACK_SLAP = register("entity.reefback.slap");
    public static final DeferredHolder<SoundEvent, SoundEvent> REEFBACK_WAVE = register("entity.reefback.wave");
    public static final DeferredHolder<SoundEvent, SoundEvent> REEFBACK_DEFLECT = register("entity.reefback.deflect");
    public static final DeferredHolder<SoundEvent, SoundEvent> REEFBACK_SETTLE = register("entity.reefback.settle");

    // ---- Glimmergut
    public static final DeferredHolder<SoundEvent, SoundEvent> GLIMMERGUT_AMBIENT = register("entity.glimmergut.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> GLIMMERGUT_WARN = register("entity.glimmergut.warn");
    public static final DeferredHolder<SoundEvent, SoundEvent> GLIMMERGUT_STRIKE = register("entity.glimmergut.strike");
    public static final DeferredHolder<SoundEvent, SoundEvent> GLIMMERGUT_BITE = register("entity.glimmergut.bite");
    public static final DeferredHolder<SoundEvent, SoundEvent> GLIMMERGUT_CHEW = register("entity.glimmergut.chew");
    public static final DeferredHolder<SoundEvent, SoundEvent> GLIMMERGUT_RETRACT = register("entity.glimmergut.retract");
    public static final DeferredHolder<SoundEvent, SoundEvent> GLIMMERGUT_HURT = register("entity.glimmergut.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> GLIMMERGUT_DEATH = register("entity.glimmergut.death");

    // ---- Vinewyrm
    public static final DeferredHolder<SoundEvent, SoundEvent> VINEWYRM_AMBIENT = register("entity.vinewyrm.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> VINEWYRM_HISS = register("entity.vinewyrm.hiss");
    public static final DeferredHolder<SoundEvent, SoundEvent> VINEWYRM_ROAR = register("entity.vinewyrm.roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> VINEWYRM_INHALE = register("entity.vinewyrm.inhale");
    public static final DeferredHolder<SoundEvent, SoundEvent> VINEWYRM_SMOKE = register("entity.vinewyrm.smoke");
    public static final DeferredHolder<SoundEvent, SoundEvent> VINEWYRM_COIL = register("entity.vinewyrm.coil");
    public static final DeferredHolder<SoundEvent, SoundEvent> VINEWYRM_LUNGE = register("entity.vinewyrm.lunge");
    public static final DeferredHolder<SoundEvent, SoundEvent> VINEWYRM_SNAP = register("entity.vinewyrm.snap");
    public static final DeferredHolder<SoundEvent, SoundEvent> VINEWYRM_LEAP = register("entity.vinewyrm.leap");
    public static final DeferredHolder<SoundEvent, SoundEvent> VINEWYRM_LAND = register("entity.vinewyrm.land");
    public static final DeferredHolder<SoundEvent, SoundEvent> VINEWYRM_CHOKE = register("entity.vinewyrm.choke");
    public static final DeferredHolder<SoundEvent, SoundEvent> VINEWYRM_SNIFF = register("entity.vinewyrm.sniff");
    public static final DeferredHolder<SoundEvent, SoundEvent> VINEWYRM_EAT = register("entity.vinewyrm.eat");
    public static final DeferredHolder<SoundEvent, SoundEvent> VINEWYRM_GNAW = register("entity.vinewyrm.gnaw");
    public static final DeferredHolder<SoundEvent, SoundEvent> VINEWYRM_STEP = register("entity.vinewyrm.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> VINEWYRM_HURT = register("entity.vinewyrm.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> VINEWYRM_DEATH = register("entity.vinewyrm.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> SMOKE_BOMB_THROW = register("entity.smoke_bomb.throw");
    public static final DeferredHolder<SoundEvent, SoundEvent> SMOKE_BOMB_BURST = register("entity.smoke_bomb.burst");

    // ---- Scuttleraft and its crabs
    public static final DeferredHolder<SoundEvent, SoundEvent> SCUTTLERAFT_AMBIENT = register("entity.scuttleraft.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> SCUTTLERAFT_WARN = register("entity.scuttleraft.warn");
    public static final DeferredHolder<SoundEvent, SoundEvent> SCUTTLERAFT_LASH = register("entity.scuttleraft.lash");
    public static final DeferredHolder<SoundEvent, SoundEvent> SCUTTLERAFT_GRAB = register("entity.scuttleraft.grab");
    public static final DeferredHolder<SoundEvent, SoundEvent> SCUTTLERAFT_PINCH = register("entity.scuttleraft.pinch");
    public static final DeferredHolder<SoundEvent, SoundEvent> SCUTTLERAFT_CHASE = register("entity.scuttleraft.chase");
    public static final DeferredHolder<SoundEvent, SoundEvent> SCUTTLERAFT_BURST = register("entity.scuttleraft.burst");
    public static final DeferredHolder<SoundEvent, SoundEvent> SCUTTLERAFT_HURT = register("entity.scuttleraft.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> SCUTTLERAFT_DEATH = register("entity.scuttleraft.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> SCUTTLER_AMBIENT = register("entity.scuttler.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> SCUTTLER_STEP = register("entity.scuttler.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> SCUTTLER_HURT = register("entity.scuttler.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> SCUTTLER_DEATH = register("entity.scuttler.death");

    // ---- Emberquill and the insects of the Rimstone Grove
    public static final DeferredHolder<SoundEvent, SoundEvent> EMBERQUILL_AMBIENT = register("entity.emberquill.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> EMBERQUILL_CALL = register("entity.emberquill.call");
    public static final DeferredHolder<SoundEvent, SoundEvent> EMBERQUILL_LEAP = register("entity.emberquill.leap");
    public static final DeferredHolder<SoundEvent, SoundEvent> EMBERQUILL_BITE = register("entity.emberquill.bite");
    public static final DeferredHolder<SoundEvent, SoundEvent> EMBERQUILL_HURT = register("entity.emberquill.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> EMBERQUILL_DEATH = register("entity.emberquill.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> HONEYPOT_ANT_AMBIENT = register("entity.honeypot_ant.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> HONEYPOT_ANT_ANGRY = register("entity.honeypot_ant.angry");
    public static final DeferredHolder<SoundEvent, SoundEvent> HONEYPOT_ANT_BITE = register("entity.honeypot_ant.bite");
    public static final DeferredHolder<SoundEvent, SoundEvent> HONEYPOT_ANT_HURT = register("entity.honeypot_ant.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> HONEYPOT_ANT_DEATH = register("entity.honeypot_ant.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIFT_DARTER_AMBIENT = register("entity.rift_darter.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> ATOMIC_DRAGONFLY_AMBIENT = register("entity.atomic_dragonfly.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> ATOMIC_DRAGONFLY_HATCH = register("entity.atomic_dragonfly.hatch");
    public static final DeferredHolder<SoundEvent, SoundEvent> DRAGONFLY_BITE = register("entity.dragonfly.bite");
    public static final DeferredHolder<SoundEvent, SoundEvent> DRAGONFLY_HURT = register("entity.dragonfly.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DRAGONFLY_DEATH = register("entity.dragonfly.death");

    // ---- cavies, grasshoppers, snails
    public static final DeferredHolder<SoundEvent, SoundEvent> CAVY_AMBIENT = register("entity.cavy.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> CAVY_ALARM = register("entity.cavy.alarm");
    public static final DeferredHolder<SoundEvent, SoundEvent> CAVY_PURR = register("entity.cavy.purr");
    public static final DeferredHolder<SoundEvent, SoundEvent> CAVY_HURT = register("entity.cavy.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> CAVY_DEATH = register("entity.cavy.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> GRASSHOPPER_CHIRP = register("entity.grasshopper.chirp");
    public static final DeferredHolder<SoundEvent, SoundEvent> GRASSHOPPER_HOP = register("entity.grasshopper.hop");
    public static final DeferredHolder<SoundEvent, SoundEvent> GRASSHOPPER_HURT = register("entity.grasshopper.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> GRASSHOPPER_DEATH = register("entity.grasshopper.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> SNAIL_TUCK = register("block.snail.tuck");

    // ---- spider dens
    public static final DeferredHolder<SoundEvent, SoundEvent> SILKBACK_AMBIENT = register("entity.silkback.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> SILKBACK_ALERT = register("entity.silkback.alert");
    public static final DeferredHolder<SoundEvent, SoundEvent> SILKBACK_CALL = register("entity.silkback.call");
    public static final DeferredHolder<SoundEvent, SoundEvent> SILKBACK_SPIT = register("entity.silkback.spit");
    public static final DeferredHolder<SoundEvent, SoundEvent> SILKBACK_LEAP = register("entity.silkback.leap");
    public static final DeferredHolder<SoundEvent, SoundEvent> SILKBACK_BITE = register("entity.silkback.bite");
    public static final DeferredHolder<SoundEvent, SoundEvent> SILKBACK_HURT = register("entity.silkback.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> SILKBACK_DEATH = register("entity.silkback.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> SILK_SPLAT = register("entity.silk_shot.splat");
    public static final DeferredHolder<SoundEvent, SoundEvent> COCOON_CRACK = register("block.spider_cocoon.crack");
    public static final DeferredHolder<SoundEvent, SoundEvent> COCOON_HATCH = register("block.spider_cocoon.hatch");

    // ---- radio
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_PRESS = register("item.radio.press");
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_RELEASE = register("item.radio.release");
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_KNOB = register("item.radio.knob");
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_SWITCH = register("item.radio.switch");
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_OPEN = register("item.radio.open");
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_TAIL = register("item.radio.tail");
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_STATIC = register("item.radio.static");

    // ---- scanner
// ---- the crabs of the rift; what they share is under "crab"
    public static final DeferredHolder<SoundEvent, SoundEvent> STONELODGER_AMBIENT = register("entity.stonelodger.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> STONELODGER_HURT = register("entity.stonelodger.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> STONELODGER_DEATH = register("entity.stonelodger.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> STONELODGER_STEP = register("entity.stonelodger.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> STONELODGER_SNAP = register("entity.stonelodger.snap");
    public static final DeferredHolder<SoundEvent, SoundEvent> MARBLEBACK_AMBIENT = register("entity.marbleback.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> MARBLEBACK_HURT = register("entity.marbleback.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> MARBLEBACK_DEATH = register("entity.marbleback.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> MARBLEBACK_STEP = register("entity.marbleback.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> MARBLEBACK_SNAP = register("entity.marbleback.snap");
    public static final DeferredHolder<SoundEvent, SoundEvent> STILTCRAB_AMBIENT = register("entity.stiltcrab.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> STILTCRAB_HURT = register("entity.stiltcrab.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> STILTCRAB_DEATH = register("entity.stiltcrab.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> STILTCRAB_STEP = register("entity.stiltcrab.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> STILTCRAB_SNAP = register("entity.stiltcrab.snap");
    public static final DeferredHolder<SoundEvent, SoundEvent> LOBSTER_AMBIENT = register("entity.lobster.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> LOBSTER_HURT = register("entity.lobster.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> LOBSTER_DEATH = register("entity.lobster.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRAB_EAT = register("entity.crab.eat");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIMECLAW_AMBIENT = register("entity.rimeclaw.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIMECLAW_WAKE = register("entity.rimeclaw.wake");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIMECLAW_OPEN = register("entity.rimeclaw.open");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIMECLAW_SNAP = register("entity.rimeclaw.snap");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIMECLAW_SLAM = register("entity.rimeclaw.slam");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIMECLAW_POLYP = register("entity.rimeclaw.polyp");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIMECLAW_STEP = register("entity.rimeclaw.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIMECLAW_HURT = register("entity.rimeclaw.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIMECLAW_DEATH = register("entity.rimeclaw.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> STONELODGER_WAKE = register("entity.stonelodger.wake");
    public static final DeferredHolder<SoundEvent, SoundEvent> STONELODGER_DIG = register("entity.stonelodger.dig");
    public static final DeferredHolder<SoundEvent, SoundEvent> STONELODGER_RING = register("entity.stonelodger.ring");
    public static final DeferredHolder<SoundEvent, SoundEvent> MARBLEBACK_PARRY = register("entity.marbleback.parry");
    public static final DeferredHolder<SoundEvent, SoundEvent> HERMIT_CRAB_SHUT = register("entity.hermit_crab.shut");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRAB_AMBIENT = register("entity.crab.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRAB_SNAP = register("entity.crab.snap");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRAB_SHOVE = register("entity.crab.shove");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRAB_STEP = register("entity.crab.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRAB_HURT = register("entity.crab.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRAB_DEATH = register("entity.crab.death");

    // ---- more animals of the rift
    public static final DeferredHolder<SoundEvent, SoundEvent> SILKMAW_STIR = register("entity.silkmaw.stir");
    public static final DeferredHolder<SoundEvent, SoundEvent> SILKMAW_LUNGE = register("entity.silkmaw.lunge");
    public static final DeferredHolder<SoundEvent, SoundEvent> SILKMAW_BITE = register("entity.silkmaw.bite");
    public static final DeferredHolder<SoundEvent, SoundEvent> SILKMAW_HURT = register("entity.silkmaw.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> SILKMAW_DEATH = register("entity.silkmaw.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> CINDERHUSK_AMBIENT = register("entity.cinderhusk.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> CINDERHUSK_EAT = register("entity.cinderhusk.eat");
    public static final DeferredHolder<SoundEvent, SoundEvent> CINDERHUSK_SPIT = register("entity.cinderhusk.spit");
    public static final DeferredHolder<SoundEvent, SoundEvent> CINDERHUSK_HURT = register("entity.cinderhusk.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> CINDERHUSK_DEATH = register("entity.cinderhusk.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> WATER_STRIDER_GLIDE = register("entity.water_strider.glide");
    public static final DeferredHolder<SoundEvent, SoundEvent> WATER_STRIDER_HURT = register("entity.water_strider.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> WATER_STRIDER_DEATH = register("entity.water_strider.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> LOBSTER_FLICK = register("entity.lobster.flick");
    public static final DeferredHolder<SoundEvent, SoundEvent> FRONDLING_AMBIENT = register("entity.frondling.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> FRONDLING_HAPPY = register("entity.frondling.happy");
    public static final DeferredHolder<SoundEvent, SoundEvent> FRONDLING_HURT = register("entity.frondling.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> FRONDLING_DEATH = register("entity.frondling.death");

    public static final DeferredHolder<SoundEvent, SoundEvent> SCAN_LOOP = register("item.scanner.loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> SCAN_COMPLETE = register("item.scanner.complete");
    public static final DeferredHolder<SoundEvent, SoundEvent> SCAN_FAIL = register("item.scanner.fail");
    public static final DeferredHolder<SoundEvent, SoundEvent> SCAN_PANEL = register("item.scanner.panel");
    /** Databank narration, one per scan entry (id -> sound). */
    public static final java.util.Map<String, DeferredHolder<SoundEvent, SoundEvent>> SCAN_VOICES = new java.util.HashMap<>();

    static {
        for (com.huwng.alterna.scanner.ScanEntries.Entry e : com.huwng.alterna.scanner.ScanEntries.all()) {
            SCAN_VOICES.put(e.id(), register("scanner.voice." + e.id()));
        }
    }

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(Alterna.id(name)));
    }

    public static void register(IEventBus bus) {
        SOUND_EVENTS.register(bus);
    }
}
