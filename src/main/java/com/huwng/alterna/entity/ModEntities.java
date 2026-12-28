package com.huwng.alterna.entity;

import com.huwng.alterna.Alterna;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, Alterna.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<ClimbingZombieEntity>> CLIMBING_ZOMBIE =
            ENTITY_TYPES.register("climbing_zombie",
                    () -> EntityType.Builder.<ClimbingZombieEntity>of(ClimbingZombieEntity::new, MobCategory.MONSTER)
                            .sized(0.6F, 1.95F)
                            .clientTrackingRange(8)
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Alterna.MODID, "climbing_zombie"))));

    public static final DeferredHolder<EntityType<?>, EntityType<ThrownStormbreakerEntity>> THROWN_STORMBREAKER =
            ENTITY_TYPES.register("thrown_stormbreaker",
                    () -> EntityType.Builder.<ThrownStormbreakerEntity>of(ThrownStormbreakerEntity::new, MobCategory.MISC)
                            .sized(0.5F, 0.5F)
                            .clientTrackingRange(4)
                            .updateInterval(20)
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Alterna.MODID, "thrown_stormbreaker"))));

    /** Lichen Savanna grazer - a heavily armoured, peaceful herd animal. */
    public static final DeferredHolder<EntityType<?>, EntityType<CragbackEntity>> CRAGBACK =
            ENTITY_TYPES.register("cragback",
                    () -> EntityType.Builder.<CragbackEntity>of(CragbackEntity::new, MobCategory.CREATURE)
                            .sized(2.4F, 2.35F)
                            .eyeHeight(1.9F)
                            .clientTrackingRange(10)
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Alterna.MODID, "cragback"))));

    /** Four-winged flock flier that nests on the cliffs above the Lichen Savanna. */
    public static final DeferredHolder<EntityType<?>, EntityType<TetraEntity>> TETRA =
            ENTITY_TYPES.register("tetra",
                    () -> EntityType.Builder.<TetraEntity>of(TetraEntity::new, MobCategory.CREATURE)
                            .sized(1.1F, 0.9F)
                            .eyeHeight(0.6F)
                            .clientTrackingRange(12)
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Alterna.MODID, "tetra"))));

    /** Apex hunter of the Rootshroom Forest: a five-block-tall capped spider with hooked arms. */
    public static final DeferredHolder<EntityType<?>, EntityType<ArmorOverlordEntity>> ARMOR_OVERLORD =
            ENTITY_TYPES.register("armor_overlord",
                    () -> EntityType.Builder.<ArmorOverlordEntity>of(ArmorOverlordEntity::new, MobCategory.MONSTER)
                            .sized(1.4F, 4.4F)
                            .eyeHeight(2.4F)
                            .clientTrackingRange(12)
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Alterna.MODID, "armor_overlord"))));

    /** Ten-block coral-armoured giant that sleeps on the Fungite Bay islands. */
    public static final DeferredHolder<EntityType<?>, EntityType<ReefbackEntity>> REEFBACK =
            ENTITY_TYPES.register("reefback",
                    () -> EntityType.Builder.<ReefbackEntity>of(ReefbackEntity::new, MobCategory.MONSTER)
                            .sized(3.6F, 3.2F)
                            .eyeHeight(2.4F)
                            .clientTrackingRange(12)
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Alterna.MODID, "reefback"))));

    /** The claw fired by the Overlord Grapple. */
    public static final DeferredHolder<EntityType<?>, EntityType<GrappleHookEntity>> GRAPPLE_HOOK =
            ENTITY_TYPES.register("grapple_hook",
                    () -> EntityType.Builder.<GrappleHookEntity>of(GrappleHookEntity::new, MobCategory.MISC)
                            .sized(0.3F, 0.3F)
                            .noSave()
                            .clientTrackingRange(6)
                            .updateInterval(1)
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Alterna.MODID, "grapple_hook"))));


    // ---- Fungite Bay fish
    /** Flat red-orange schooling fish (Fungite Bay shallows / kelp). */
    public static final DeferredHolder<EntityType<?>, EntityType<com.huwng.alterna.entity.fish.RibbonfinEntity>> RIBBONFIN =
            ENTITY_TYPES.register("ribbonfin",
                    () -> EntityType.Builder.<com.huwng.alterna.entity.fish.RibbonfinEntity>of(com.huwng.alterna.entity.fish.RibbonfinEntity::new, MobCategory.WATER_AMBIENT)
                            .sized(0.55F, 0.45F)
                            .clientTrackingRange(8)
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Alterna.MODID, "ribbonfin"))));

    /** Blue wing-finned fish that leaps out and glides. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.huwng.alterna.entity.fish.StargliderEntity>> STARGLIDER =
            ENTITY_TYPES.register("starglider",
                    () -> EntityType.Builder.<com.huwng.alterna.entity.fish.StargliderEntity>of(com.huwng.alterna.entity.fish.StargliderEntity::new, MobCategory.WATER_AMBIENT)
                            .sized(0.6F, 0.35F)
                            .clientTrackingRange(8)
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Alterna.MODID, "starglider"))));

    /** Small yellow spiny fish that bristles like a pufferfish. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.huwng.alterna.entity.fish.SpinehornEntity>> SPINEHORN =
            ENTITY_TYPES.register("spinehorn",
                    () -> EntityType.Builder.<com.huwng.alterna.entity.fish.SpinehornEntity>of(com.huwng.alterna.entity.fish.SpinehornEntity::new, MobCategory.WATER_AMBIENT)
                            .sized(0.7F, 0.7F)
                            .clientTrackingRange(8)
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Alterna.MODID, "spinehorn"))));

    /** Four-block black ray with a whip tail. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.huwng.alterna.entity.fish.ShadowrayEntity>> SHADOWRAY =
            ENTITY_TYPES.register("shadowray",
                    () -> EntityType.Builder.<com.huwng.alterna.entity.fish.ShadowrayEntity>of(com.huwng.alterna.entity.fish.ShadowrayEntity::new, MobCategory.WATER_CREATURE)
                            .sized(3.2F, 0.5F)
                            .clientTrackingRange(8)
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Alterna.MODID, "shadowray"))));

    /** Ambush anglerfish with a glowing lure. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.huwng.alterna.entity.fish.LanternmawEntity>> LANTERNMAW =
            ENTITY_TYPES.register("lanternmaw",
                    () -> EntityType.Builder.<com.huwng.alterna.entity.fish.LanternmawEntity>of(com.huwng.alterna.entity.fish.LanternmawEntity::new, MobCategory.WATER_CREATURE)
                            .sized(1.4F, 1.2F)
                            .clientTrackingRange(8)
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Alterna.MODID, "lanternmaw"))));

    /** Six-block paddle-finned eel that hunts small fish. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.huwng.alterna.entity.fish.FeatherfinEelEntity>> FEATHERFIN_EEL =
            ENTITY_TYPES.register("featherfin_eel",
                    () -> EntityType.Builder.<com.huwng.alterna.entity.fish.FeatherfinEelEntity>of(com.huwng.alterna.entity.fish.FeatherfinEelEntity::new, MobCategory.WATER_CREATURE)
                            .sized(0.9F, 0.6F)
                            .clientTrackingRange(8)
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Alterna.MODID, "featherfin_eel"))));

    /** An animal that passes for a tall glowing plant; only defends itself. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.huwng.alterna.entity.lily.AbyssLilyEntity>> ABYSS_LILY =
            ENTITY_TYPES.register("abyss_lily",
                    () -> EntityType.Builder.<com.huwng.alterna.entity.lily.AbyssLilyEntity>of(com.huwng.alterna.entity.lily.AbyssLilyEntity::new, MobCategory.MISC)
                            .sized(1.1F, 1.0F)
                            .eyeHeight(0.5F)
                            .clientTrackingRange(6)
                            .updateInterval(4)
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Alterna.MODID, "abyss_lily"))));

    /** Glowing worm that ambushes from holes in the sinkhole and deep crack walls. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.huwng.alterna.entity.worm.GlimmergutEntity>> GLIMMERGUT =
            ENTITY_TYPES.register("glimmergut",
                    () -> EntityType.Builder.<com.huwng.alterna.entity.worm.GlimmergutEntity>of(com.huwng.alterna.entity.worm.GlimmergutEntity::new, MobCategory.MONSTER)
                            .sized(0.9F, 0.9F)
                            .eyeHeight(0.45F)
                            .clientTrackingRange(6)
                            .updateInterval(2)
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Alterna.MODID, "glimmergut"))));

    /** Shear-jawed climber that lives on the Giant Vines. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.huwng.alterna.entity.wyrm.VinewyrmEntity>> VINEWYRM =
            ENTITY_TYPES.register("vinewyrm",
                    () -> EntityType.Builder.<com.huwng.alterna.entity.wyrm.VinewyrmEntity>of(com.huwng.alterna.entity.wyrm.VinewyrmEntity::new, MobCategory.MONSTER)
                            .sized(1.0F, 1.0F)
                            .eyeHeight(0.6F)
                            .clientTrackingRange(8)
                            .updateInterval(1)
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Alterna.MODID, "vinewyrm"))));

    /** A bank of Vinewyrm smoke. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.huwng.alterna.entity.wyrm.SmokeCloudEntity>> SMOKE_CLOUD =
            ENTITY_TYPES.register("smoke_cloud",
                    () -> EntityType.Builder.<com.huwng.alterna.entity.wyrm.SmokeCloudEntity>of(com.huwng.alterna.entity.wyrm.SmokeCloudEntity::new, MobCategory.MISC)
                            .sized(1.0F, 1.0F)
                            .fireImmune()
                            .noSave()
                            .noSummon()
                            .clientTrackingRange(6)
                            .updateInterval(1)
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Alterna.MODID, "smoke_cloud"))));

    /** A thrown Smoke Bomb. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.huwng.alterna.entity.wyrm.SmokeBombEntity>> SMOKE_BOMB =
            ENTITY_TYPES.register("smoke_bomb",
                    () -> EntityType.Builder.<com.huwng.alterna.entity.wyrm.SmokeBombEntity>of(com.huwng.alterna.entity.wyrm.SmokeBombEntity::new, MobCategory.MISC)
                            .sized(0.25F, 0.25F)
                            .clientTrackingRange(4)
                            .updateInterval(10)
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Alterna.MODID, "smoke_bomb"))));

    /** Hundreds of crabs clinging together, lurking under the surface of the rift sea. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.huwng.alterna.entity.crab.ScuttleraftEntity>> SCUTTLERAFT =
            ENTITY_TYPES.register("scuttleraft",
                    () -> EntityType.Builder.<com.huwng.alterna.entity.crab.ScuttleraftEntity>of(com.huwng.alterna.entity.crab.ScuttleraftEntity::new, MobCategory.MONSTER)
                            .sized(3.0F, 1.5F)
                            .eyeHeight(0.75F)
                            .clientTrackingRange(8)
                            .updateInterval(1)
                            .notInPeaceful()
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Alterna.MODID, "scuttleraft"))));

    /** One of those crabs on its own. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.huwng.alterna.entity.crab.ScuttlerEntity>> SCUTTLER =
            ENTITY_TYPES.register("scuttler",
                    () -> EntityType.Builder.<com.huwng.alterna.entity.crab.ScuttlerEntity>of(com.huwng.alterna.entity.crab.ScuttlerEntity::new, MobCategory.MONSTER)
                            .sized(0.8F, 0.5F)
                            .eyeHeight(0.4F)
                            .clientTrackingRange(6)
                            .notInPeaceful()
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Alterna.MODID, "scuttler"))));

    /** The red raptor of the Lichen Savanna; hunts in packs. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.huwng.alterna.entity.raptor.EmberquillEntity>> EMBERQUILL =
            ENTITY_TYPES.register("emberquill",
                    () -> EntityType.Builder.<com.huwng.alterna.entity.raptor.EmberquillEntity>of(com.huwng.alterna.entity.raptor.EmberquillEntity::new, MobCategory.CREATURE)
                            .sized(1.1F, 1.7F)
                            .eyeHeight(1.6F)
                            .passengerAttachments(new net.minecraft.world.phys.Vec3(0.0, 1.32, -0.05))
                            .clientTrackingRange(10)
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Alterna.MODID, "emberquill"))));

    // ---- insects of the Rimstone Grove
    public static final DeferredHolder<EntityType<?>, EntityType<com.huwng.alterna.entity.ant.HoneypotAntEntity>> HONEYPOT_ANT =
            ENTITY_TYPES.register("honeypot_ant",
                    () -> EntityType.Builder.<com.huwng.alterna.entity.ant.HoneypotAntEntity>of(com.huwng.alterna.entity.ant.HoneypotAntEntity::new, MobCategory.CREATURE)
                            .sized(1.0F, 0.95F)
                            .eyeHeight(0.4F)
                            .clientTrackingRange(10)
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Alterna.MODID, "honeypot_ant"))));

    public static final DeferredHolder<EntityType<?>, EntityType<com.huwng.alterna.entity.fly.RiftDarterEntity>> RIFT_DARTER =
            ENTITY_TYPES.register("rift_darter",
                    () -> EntityType.Builder.<com.huwng.alterna.entity.fly.RiftDarterEntity>of(com.huwng.alterna.entity.fly.RiftDarterEntity::new, MobCategory.AMBIENT)
                            .sized(0.55F, 0.4F)
                            .eyeHeight(0.25F)
                            .clientTrackingRange(10)
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Alterna.MODID, "rift_darter"))));

    public static final DeferredHolder<EntityType<?>, EntityType<com.huwng.alterna.entity.fly.AtomicDragonflyEntity>> ATOMIC_DRAGONFLY =
            ENTITY_TYPES.register("atomic_dragonfly",
                    () -> EntityType.Builder.<com.huwng.alterna.entity.fly.AtomicDragonflyEntity>of(com.huwng.alterna.entity.fly.AtomicDragonflyEntity::new, MobCategory.CREATURE)
                            .sized(1.1F, 1.3F)
                            .eyeHeight(0.75F)
                            .clientTrackingRange(10)
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Alterna.MODID, "atomic_dragonfly"))));

    // ---- the crabs of the rift
    public static final DeferredHolder<EntityType<?>, EntityType<com.huwng.alterna.entity.crab.RimeclawEntity>> RIMECLAW =
            ENTITY_TYPES.register("rimeclaw",
                    () -> EntityType.Builder.<com.huwng.alterna.entity.crab.RimeclawEntity>of(com.huwng.alterna.entity.crab.RimeclawEntity::new, MobCategory.MONSTER)
                            .sized(2.6F, 4.3F)
                            .eyeHeight(3.0F)
                            .clientTrackingRange(12)
                            .notInPeaceful()
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Alterna.MODID, "rimeclaw"))));

    public static final DeferredHolder<EntityType<?>, EntityType<com.huwng.alterna.entity.crab.StonelodgerEntity>> STONELODGER =
            ENTITY_TYPES.register("stonelodger",
                    () -> EntityType.Builder.<com.huwng.alterna.entity.crab.StonelodgerEntity>of(com.huwng.alterna.entity.crab.StonelodgerEntity::new, MobCategory.MONSTER)
                            .sized(2.0F, 3.3F)
                            .eyeHeight(1.7F)
                            .clientTrackingRange(10)
                            .notInPeaceful()
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Alterna.MODID, "stonelodger"))));

    public static final DeferredHolder<EntityType<?>, EntityType<com.huwng.alterna.entity.crab.MarblebackEntity>> MARBLEBACK =
            ENTITY_TYPES.register("marbleback",
                    () -> EntityType.Builder.<com.huwng.alterna.entity.crab.MarblebackEntity>of(com.huwng.alterna.entity.crab.MarblebackEntity::new, MobCategory.CREATURE)
                            .sized(2.5F, 1.9F)
                            .eyeHeight(1.4F)
                            .clientTrackingRange(10)
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Alterna.MODID, "marbleback"))));

    public static final DeferredHolder<EntityType<?>, EntityType<com.huwng.alterna.entity.crab.StiltcrabEntity>> STILTCRAB =
            ENTITY_TYPES.register("stiltcrab",
                    () -> EntityType.Builder.<com.huwng.alterna.entity.crab.StiltcrabEntity>of(com.huwng.alterna.entity.crab.StiltcrabEntity::new, MobCategory.CREATURE)
                            .sized(1.5F, 3.2F)
                            .eyeHeight(2.8F)
                            .clientTrackingRange(10)
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Alterna.MODID, "stiltcrab"))));

    public static final DeferredHolder<EntityType<?>, EntityType<com.huwng.alterna.entity.crab.HermitCrabEntity>> HERMIT_CRAB =
            ENTITY_TYPES.register("hermit_crab",
                    () -> EntityType.Builder.<com.huwng.alterna.entity.crab.HermitCrabEntity>of(com.huwng.alterna.entity.crab.HermitCrabEntity::new, MobCategory.CREATURE)
                            .sized(0.75F, 0.8F)
                            .eyeHeight(0.35F)
                            .clientTrackingRange(8)
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Alterna.MODID, "hermit_crab"))));

    /** The herd in the wall of the sinkhole. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.huwng.alterna.entity.burrow.CavyEntity>> CAVY =
            ENTITY_TYPES.register("cavy",
                    () -> EntityType.Builder.<com.huwng.alterna.entity.burrow.CavyEntity>of(com.huwng.alterna.entity.burrow.CavyEntity::new, MobCategory.CREATURE)
                            .sized(0.5F, 0.42F)
                            .eyeHeight(0.3F)
                            .clientTrackingRange(8)
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Alterna.MODID, "cavy"))));

    /** Small enough to live in the grass. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.huwng.alterna.entity.burrow.GrasshopperEntity>> GRASSHOPPER =
            ENTITY_TYPES.register("grasshopper",
                    () -> EntityType.Builder.<com.huwng.alterna.entity.burrow.GrasshopperEntity>of(com.huwng.alterna.entity.burrow.GrasshopperEntity::new, MobCategory.AMBIENT)
                            .sized(0.35F, 0.25F)
                            .eyeHeight(0.18F)
                            .clientTrackingRange(8)
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Alterna.MODID, "grasshopper"))));

    /** The same animal, as long as a player is tall. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.huwng.alterna.entity.burrow.GrasshopperEntity>> GIANT_GRASSHOPPER =
            ENTITY_TYPES.register("giant_grasshopper",
                    () -> EntityType.Builder.<com.huwng.alterna.entity.burrow.GrasshopperEntity>of(com.huwng.alterna.entity.burrow.GrasshopperEntity::new, MobCategory.CREATURE)
                            .sized(1.0F, 0.8F)
                            .eyeHeight(0.6F)
                            .clientTrackingRange(8)
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Alterna.MODID, "giant_grasshopper"))));

    /** The big spider of the dens in the crack. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.huwng.alterna.entity.spider.SilkbackEntity>> SILKBACK =
            ENTITY_TYPES.register("silkback",
                    () -> EntityType.Builder.<com.huwng.alterna.entity.spider.SilkbackEntity>of(com.huwng.alterna.entity.spider.SilkbackEntity::new, MobCategory.MONSTER)
                            .sized(2.3F, 1.7F)
                            .eyeHeight(1.1F)
                            .clientTrackingRange(8)
                            .notInPeaceful()
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Alterna.MODID, "silkback"))));

    /** What hatches from its cocoons. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.huwng.alterna.entity.spider.SpiderlingEntity>> SPIDERLING =
            ENTITY_TYPES.register("silkback_spiderling",
                    () -> EntityType.Builder.<com.huwng.alterna.entity.spider.SpiderlingEntity>of(com.huwng.alterna.entity.spider.SpiderlingEntity::new, MobCategory.MONSTER)
                            .sized(1.0F, 0.7F)
                            .eyeHeight(0.45F)
                            .clientTrackingRange(8)
                            .notInPeaceful()
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Alterna.MODID, "silkback_spiderling"))));

    /** A wad of silk it spits. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.huwng.alterna.entity.spider.SilkShotEntity>> SILK_SHOT =
            ENTITY_TYPES.register("silk_shot",
                    () -> EntityType.Builder.<com.huwng.alterna.entity.spider.SilkShotEntity>of(com.huwng.alterna.entity.spider.SilkShotEntity::new, MobCategory.MISC)
                            .sized(0.4F, 0.4F)
                            .clientTrackingRange(4)
                            .updateInterval(2)
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Alterna.MODID, "silk_shot"))));

    // ---- more animals of the rift
    public static final DeferredHolder<EntityType<?>, EntityType<com.huwng.alterna.entity.wild.SilkmawEntity>> SILKMAW =
            ENTITY_TYPES.register("silkmaw",
                    () -> EntityType.Builder.<com.huwng.alterna.entity.wild.SilkmawEntity>of(com.huwng.alterna.entity.wild.SilkmawEntity::new, MobCategory.MONSTER)
                            .sized(1.0F, 0.6F)
                            .eyeHeight(0.4F)
                            .clientTrackingRange(10)
                            .notInPeaceful()
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Alterna.MODID, "silkmaw"))));

    public static final DeferredHolder<EntityType<?>, EntityType<com.huwng.alterna.entity.wild.CinderhuskEntity>> CINDERHUSK =
            ENTITY_TYPES.register("cinderhusk",
                    () -> EntityType.Builder.<com.huwng.alterna.entity.wild.CinderhuskEntity>of(com.huwng.alterna.entity.wild.CinderhuskEntity::new, MobCategory.CREATURE)
                            .sized(1.6F, 2.5F)
                            .eyeHeight(1.3F)
                            .clientTrackingRange(10)
                            .fireImmune()
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Alterna.MODID, "cinderhusk"))));

    public static final DeferredHolder<EntityType<?>, EntityType<com.huwng.alterna.entity.wild.WaterStriderEntity>> WATER_STRIDER =
            ENTITY_TYPES.register("water_strider",
                    () -> EntityType.Builder.<com.huwng.alterna.entity.wild.WaterStriderEntity>of(com.huwng.alterna.entity.wild.WaterStriderEntity::new, MobCategory.CREATURE)
                            .sized(1.4F, 0.95F)
                            .eyeHeight(0.7F)
                            .clientTrackingRange(10)
                            .passengerAttachments(new net.minecraft.world.phys.Vec3(0.0, 1.05, 0.1))
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Alterna.MODID, "water_strider"))));

    public static final DeferredHolder<EntityType<?>, EntityType<com.huwng.alterna.entity.wild.LobsterEntity>> LOBSTER =
            ENTITY_TYPES.register("lobster",
                    () -> EntityType.Builder.<com.huwng.alterna.entity.wild.LobsterEntity>of(com.huwng.alterna.entity.wild.LobsterEntity::new, MobCategory.CREATURE)
                            .sized(0.8F, 0.5F)
                            .eyeHeight(0.3F)
                            .clientTrackingRange(8)
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Alterna.MODID, "lobster"))));

    public static final DeferredHolder<EntityType<?>, EntityType<com.huwng.alterna.entity.wild.FrondlingEntity>> FRONDLING =
            ENTITY_TYPES.register("frondling",
                    () -> EntityType.Builder.<com.huwng.alterna.entity.wild.FrondlingEntity>of(com.huwng.alterna.entity.wild.FrondlingEntity::new, MobCategory.CREATURE)
                            .sized(0.8F, 2.3F)
                            .eyeHeight(1.9F)
                            .clientTrackingRange(10)
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Alterna.MODID, "frondling"))));

    public static void register(IEventBus eventBus) {
        ENTITY_TYPES.register(eventBus);
    }
}
