package com.huwng.alterna;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;

import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Particle types for the rift's atmosphere effects. */
public class AlternaParticles {

    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, Alterna.MODID);

    // overrideLimiter = true: the mist is the whole effect down there, it
    // must not get culled by the global particle budget.
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RIFT_MIST =
            PARTICLE_TYPES.register("rift_mist", () -> new SimpleParticleType(true));

    /** Vinewyrm and Smoke Bomb smoke; not thinned out by the particle setting, since it is there to hide in. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> WYRM_SMOKE =
            PARTICLE_TYPES.register("wyrm_smoke", () -> new SimpleParticleType(true));

    /** Smoke of the deep-sea chimneys. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SMOKER_SMOKE =
            PARTICLE_TYPES.register("smoker_smoke", () -> new SimpleParticleType(true));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> ENCHANT =
            PARTICLE_TYPES.register("enchant", () -> new SimpleParticleType(false));

    /** Flakes sinking through the deep part of the rift sea. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> MARINE_SNOW =
            PARTICLE_TYPES.register("marine_snow", () -> new SimpleParticleType(false));

    /** Blue mist lying on the floor of the Leviathan Grave. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> GRAVE_MIST =
            PARTICLE_TYPES.register("grave_mist", () -> new SimpleParticleType(true));

    /** Sparks rising from the lava of the Ember Rift. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> EMBER =
            PARTICLE_TYPES.register("ember", () -> new SimpleParticleType(false));

    /** Hot-spring steam of the Rimstone Grove. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> STEAM =
            PARTICLE_TYPES.register("steam", () -> new SimpleParticleType(false));

    /** Sand and mud stirred up from the bottom of any water. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SILT =
            PARTICLE_TYPES.register("silt", () -> new SimpleParticleType(false));
}
