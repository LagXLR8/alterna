package com.huwng.alterna.event;

import com.huwng.alterna.entity.ClimbingZombieEntity;
import com.huwng.alterna.entity.ModEntities;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;

public class ModEntityEvents {

    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.CLIMBING_ZOMBIE.get(), ClimbingZombieEntity.createAttributes().build());
        event.put(ModEntities.CRAGBACK.get(), com.huwng.alterna.entity.CragbackEntity.createAttributes().build());
        event.put(ModEntities.TETRA.get(), com.huwng.alterna.entity.TetraEntity.createAttributes().build());
        event.put(ModEntities.ARMOR_OVERLORD.get(), com.huwng.alterna.entity.ArmorOverlordEntity.createAttributes().build());
        event.put(ModEntities.REEFBACK.get(), com.huwng.alterna.entity.ReefbackEntity.createAttributes().build());
        event.put(ModEntities.RIBBONFIN.get(), com.huwng.alterna.entity.fish.RibbonfinEntity.createAttributes().build());
        event.put(ModEntities.STARGLIDER.get(), com.huwng.alterna.entity.fish.StargliderEntity.createAttributes().build());
        event.put(ModEntities.SHADOWRAY.get(), com.huwng.alterna.entity.fish.ShadowrayEntity.createAttributes().build());
        event.put(ModEntities.LANTERNMAW.get(), com.huwng.alterna.entity.fish.LanternmawEntity.createAttributes().build());
        event.put(ModEntities.FEATHERFIN_EEL.get(), com.huwng.alterna.entity.fish.FeatherfinEelEntity.createAttributes().build());
        event.put(ModEntities.ABYSS_LILY.get(), com.huwng.alterna.entity.lily.AbyssLilyEntity.createAttributes().build());
        event.put(ModEntities.GLIMMERGUT.get(), com.huwng.alterna.entity.worm.GlimmergutEntity.createAttributes().build());
        event.put(ModEntities.SCUTTLERAFT.get(), com.huwng.alterna.entity.crab.ScuttleraftEntity.createAttributes().build());
        event.put(ModEntities.SCUTTLER.get(), com.huwng.alterna.entity.crab.ScuttlerEntity.createAttributes().build());
        event.put(ModEntities.EMBERQUILL.get(), com.huwng.alterna.entity.raptor.EmberquillEntity.createAttributes().build());
        event.put(ModEntities.CAVY.get(), com.huwng.alterna.entity.burrow.CavyEntity.createAttributes().build());
        event.put(ModEntities.GRASSHOPPER.get(), com.huwng.alterna.entity.burrow.GrasshopperEntity.createAttributes(3.0, 1.0).build());
        event.put(ModEntities.GIANT_GRASSHOPPER.get(), com.huwng.alterna.entity.burrow.GrasshopperEntity.createAttributes(18.0, 4.0).build());
        event.put(ModEntities.SILKBACK.get(), com.huwng.alterna.entity.spider.SilkbackEntity.createAttributes().build());
        event.put(ModEntities.SPIDERLING.get(), com.huwng.alterna.entity.spider.SpiderlingEntity.createAttributes().build());
        event.put(ModEntities.HONEYPOT_ANT.get(), com.huwng.alterna.entity.ant.HoneypotAntEntity.createAttributes().build());
        event.put(ModEntities.SILKMAW.get(), com.huwng.alterna.entity.wild.SilkmawEntity.createAttributes().build());
        event.put(ModEntities.CINDERHUSK.get(), com.huwng.alterna.entity.wild.CinderhuskEntity.createAttributes().build());
        event.put(ModEntities.WATER_STRIDER.get(), com.huwng.alterna.entity.wild.WaterStriderEntity.createAttributes().build());
        event.put(ModEntities.LOBSTER.get(), com.huwng.alterna.entity.wild.LobsterEntity.createAttributes().build());
        event.put(ModEntities.FRONDLING.get(), com.huwng.alterna.entity.wild.FrondlingEntity.createAttributes().build());
        event.put(ModEntities.RIMECLAW.get(), com.huwng.alterna.entity.crab.RimeclawEntity.createAttributes().build());
        event.put(ModEntities.STONELODGER.get(), com.huwng.alterna.entity.crab.StonelodgerEntity.createAttributes().build());
        event.put(ModEntities.MARBLEBACK.get(), com.huwng.alterna.entity.crab.MarblebackEntity.createAttributes().build());
        event.put(ModEntities.STILTCRAB.get(), com.huwng.alterna.entity.crab.StiltcrabEntity.createAttributes().build());
        event.put(ModEntities.HERMIT_CRAB.get(), com.huwng.alterna.entity.crab.HermitCrabEntity.createAttributes().build());
        event.put(ModEntities.RIFT_DARTER.get(), com.huwng.alterna.entity.fly.RiftDarterEntity.createAttributes().build());
        event.put(ModEntities.ATOMIC_DRAGONFLY.get(), com.huwng.alterna.entity.fly.AtomicDragonflyEntity.createAttributes().build());
        event.put(ModEntities.VINEWYRM.get(), com.huwng.alterna.entity.wyrm.VinewyrmEntity.createAttributes().build());
        event.put(ModEntities.SPINEHORN.get(), net.minecraft.world.entity.animal.fish.AbstractFish.createAttributes().build());
    }

    public static void registerSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(ModEntities.CLIMBING_ZOMBIE.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.HONEYPOT_ANT.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.huwng.alterna.entity.ant.HoneypotAntEntity::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.GRASSHOPPER.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.huwng.alterna.entity.burrow.GrasshopperEntity::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.GIANT_GRASSHOPPER.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.huwng.alterna.entity.burrow.GrasshopperEntity::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.RIFT_DARTER.get(), SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.huwng.alterna.entity.fly.RiftDarterEntity::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.ATOMIC_DRAGONFLY.get(), SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.huwng.alterna.entity.fly.AtomicDragonflyEntity::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.CRAGBACK.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.huwng.alterna.entity.CragbackEntity::checkCragbackSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.TETRA.get(),
                SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.huwng.alterna.entity.TetraEntity::checkTetraSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.RIBBONFIN.get(),
                SpawnPlacementTypes.IN_WATER,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.huwng.alterna.entity.fish.BayFish::checkBayWaterSpawn,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.STARGLIDER.get(),
                SpawnPlacementTypes.IN_WATER,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.huwng.alterna.entity.fish.BayFish::checkBayWaterSpawn,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.SPINEHORN.get(),
                SpawnPlacementTypes.IN_WATER,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.huwng.alterna.entity.fish.BayFish::checkBayWaterSpawn,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.SHADOWRAY.get(),
                SpawnPlacementTypes.IN_WATER,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.huwng.alterna.entity.fish.BayFish::checkBayWaterSpawn,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.LANTERNMAW.get(),
                SpawnPlacementTypes.IN_WATER,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.huwng.alterna.entity.fish.BayFish::checkBayWaterSpawn,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.FEATHERFIN_EEL.get(),
                SpawnPlacementTypes.IN_WATER,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.huwng.alterna.entity.fish.BayFish::checkBayWaterSpawn,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }
}
