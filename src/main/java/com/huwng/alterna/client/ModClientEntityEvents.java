package com.huwng.alterna.client;

import com.huwng.alterna.client.model.CragbackModel;
import com.huwng.alterna.client.model.TetraModel;
import com.huwng.alterna.client.render.CragbackRenderer;
import com.huwng.alterna.client.render.TetraRenderer;
import com.huwng.alterna.entity.ModEntities;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public class ModClientEntityEvents {

    public static void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.CLIMBING_ZOMBIE.get(), ClimbingZombieRenderer::new);
        event.registerEntityRenderer(ModEntities.EMBERQUILL.get(), com.huwng.alterna.client.fauna.EmberquillRenderer::new);
        event.registerBlockEntityRenderer(com.huwng.alterna.block.entity.ModBlockEntities.DARTER_JAR.get(), com.huwng.alterna.client.fauna.DarterJarRenderer::new);
        event.registerBlockEntityRenderer(com.huwng.alterna.block.entity.ModBlockEntities.SEA_CRITTER.get(), com.huwng.alterna.client.fauna.SeaCritterRenderer::new);
        event.registerEntityRenderer(ModEntities.SILKMAW.get(), com.huwng.alterna.client.fauna.SilkmawRenderer::new);
        event.registerEntityRenderer(ModEntities.CINDERHUSK.get(), com.huwng.alterna.client.fauna.CrabRenderer::cinderhusk);
        event.registerEntityRenderer(ModEntities.WATER_STRIDER.get(), com.huwng.alterna.client.fauna.CrabRenderer::strider);
        event.registerEntityRenderer(ModEntities.LOBSTER.get(), com.huwng.alterna.client.fauna.CrabRenderer::lobster);
        event.registerEntityRenderer(ModEntities.FRONDLING.get(), com.huwng.alterna.client.fauna.CrabRenderer::frondling);
        event.registerEntityRenderer(ModEntities.RIMECLAW.get(), com.huwng.alterna.client.fauna.CrabRenderer::rimeclaw);
        event.registerEntityRenderer(ModEntities.STONELODGER.get(), com.huwng.alterna.client.fauna.CrabRenderer::stonelodger);
        event.registerEntityRenderer(ModEntities.MARBLEBACK.get(), com.huwng.alterna.client.fauna.CrabRenderer::marbleback);
        event.registerEntityRenderer(ModEntities.STILTCRAB.get(), com.huwng.alterna.client.fauna.CrabRenderer::stiltcrab);
        event.registerEntityRenderer(ModEntities.HERMIT_CRAB.get(), com.huwng.alterna.client.fauna.CrabRenderer::hermit);
        event.registerEntityRenderer(ModEntities.HONEYPOT_ANT.get(), com.huwng.alterna.client.fauna.HoneypotAntRenderer::new);
        event.registerEntityRenderer(ModEntities.RIFT_DARTER.get(), com.huwng.alterna.client.fauna.DragonflyRenderer::darter);
        event.registerEntityRenderer(ModEntities.ATOMIC_DRAGONFLY.get(), com.huwng.alterna.client.fauna.DragonflyRenderer::mother);
        event.registerBlockEntityRenderer(com.huwng.alterna.block.entity.ModBlockEntities.SNAIL.get(), com.huwng.alterna.client.fauna.SnailRenderer::new);
        event.registerEntityRenderer(ModEntities.CAVY.get(), com.huwng.alterna.client.fauna.CavyRenderer::new);
        event.registerEntityRenderer(ModEntities.GRASSHOPPER.get(), com.huwng.alterna.client.fauna.GrasshopperRenderer::small);
        event.registerEntityRenderer(ModEntities.GIANT_GRASSHOPPER.get(), com.huwng.alterna.client.fauna.GrasshopperRenderer::giant);
        event.registerEntityRenderer(ModEntities.SILKBACK.get(), com.huwng.alterna.client.fauna.SilkSpiderRenderer::grown);
        event.registerEntityRenderer(ModEntities.SPIDERLING.get(), com.huwng.alterna.client.fauna.SilkSpiderRenderer::young);
        event.registerEntityRenderer(ModEntities.SILK_SHOT.get(), ctx -> new net.minecraft.client.renderer.entity.ThrownItemRenderer<>(ctx, 1.4F, false));
        event.registerEntityRenderer(ModEntities.CRAGBACK.get(), CragbackRenderer::new);
        event.registerEntityRenderer(ModEntities.REEFBACK.get(), com.huwng.alterna.client.render.ReefbackRenderer::new);
        event.registerEntityRenderer(ModEntities.TETRA.get(), TetraRenderer::new);
        event.registerEntityRenderer(ModEntities.ABYSS_LILY.get(), com.huwng.alterna.client.lily.AbyssLilyRenderer::new);
        event.registerEntityRenderer(ModEntities.GLIMMERGUT.get(), com.huwng.alterna.client.worm.GlimmergutRenderer::new);
        event.registerEntityRenderer(ModEntities.SCUTTLERAFT.get(), com.huwng.alterna.client.crab.ScuttleraftRenderer::new);
        event.registerEntityRenderer(ModEntities.SCUTTLER.get(), com.huwng.alterna.client.crab.ScuttlerRenderer::new);
        event.registerEntityRenderer(ModEntities.VINEWYRM.get(), com.huwng.alterna.client.wyrm.VinewyrmRenderer::new);
        event.registerEntityRenderer(ModEntities.SMOKE_CLOUD.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerEntityRenderer(ModEntities.SMOKE_BOMB.get(), net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
        event.registerEntityRenderer(ModEntities.ARMOR_OVERLORD.get(), com.huwng.alterna.client.render.ArmorOverlordRenderer::new);
        event.registerEntityRenderer(ModEntities.GRAPPLE_HOOK.get(), com.huwng.alterna.client.render.GrappleHookRenderer::new);
        event.registerEntityRenderer(ModEntities.RIBBONFIN.get(), ctx -> new com.huwng.alterna.client.fish.BayFishRenderer<com.huwng.alterna.entity.fish.RibbonfinEntity>(ctx,
                new com.huwng.alterna.client.fish.RibbonfinModel(ctx.bakeLayer(ModModelLayers.RIBBONFIN)), com.huwng.alterna.Alterna.id("textures/entity/fish/ribbonfin.png"), null, 0.25F, 1.5F, null));
        event.registerEntityRenderer(ModEntities.STARGLIDER.get(), ctx -> new com.huwng.alterna.client.fish.BayFishRenderer<com.huwng.alterna.entity.fish.StargliderEntity>(ctx,
                new com.huwng.alterna.client.fish.StargliderModel(ctx.bakeLayer(ModModelLayers.STARGLIDER)), com.huwng.alterna.Alterna.id("textures/entity/fish/starglider.png"),
                com.huwng.alterna.Alterna.id("textures/entity/fish/starglider_glow.png"), 0.25F, 1.8F,
                f -> { f.state().gliding = f.entity().isGliding(); f.state().glowing = f.entity().level().isDarkOutside(); }));
        event.registerEntityRenderer(ModEntities.SPINEHORN.get(), ctx -> new com.huwng.alterna.client.fish.BayFishRenderer<com.huwng.alterna.entity.fish.SpinehornEntity>(ctx,
                new com.huwng.alterna.client.fish.SpinehornModel(ctx.bakeLayer(ModModelLayers.SPINEHORN)), com.huwng.alterna.Alterna.id("textures/entity/fish/spinehorn.png"), null, 0.3F, 1.0F,
                f -> f.state().puff = f.entity().getPuffState() / 2.0F));
        event.registerEntityRenderer(ModEntities.SHADOWRAY.get(), ctx -> new com.huwng.alterna.client.fish.BayFishRenderer<com.huwng.alterna.entity.fish.ShadowrayEntity>(ctx,
                new com.huwng.alterna.client.fish.ShadowrayModel(ctx.bakeLayer(ModModelLayers.SHADOWRAY)), com.huwng.alterna.Alterna.id("textures/entity/fish/shadowray.png"), null, 1.4F, 2.5F, null).withCull(2.2F));
        event.registerEntityRenderer(ModEntities.LANTERNMAW.get(), ctx -> new com.huwng.alterna.client.fish.BayFishRenderer<com.huwng.alterna.entity.fish.LanternmawEntity>(ctx,
                new com.huwng.alterna.client.fish.LanternmawModel(ctx.bakeLayer(ModModelLayers.LANTERNMAW)), com.huwng.alterna.Alterna.id("textures/entity/fish/lanternmaw.png"),
                com.huwng.alterna.Alterna.id("textures/entity/fish/lanternmaw_glow.png"), 0.9F, 0.5F,
                f -> f.state().jaw = f.entity().getSnap() / 10.0F).withCull(1.8F));
        event.registerEntityRenderer(ModEntities.FEATHERFIN_EEL.get(), ctx -> new com.huwng.alterna.client.fish.BayFishRenderer<com.huwng.alterna.entity.fish.FeatherfinEelEntity>(ctx,
                new com.huwng.alterna.client.fish.FeatherfinEelModel(ctx.bakeLayer(ModModelLayers.FEATHERFIN_EEL)), com.huwng.alterna.Alterna.id("textures/entity/fish/featherfin_eel.png"), null, 0.5F, 0.3F, null).withCull(3.8F));
    }

    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(ModModelLayers.EMBERQUILL, com.huwng.alterna.client.fauna.EmberquillModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.SILKMAW, com.huwng.alterna.client.fauna.SilkmawGeometry::create);
        event.registerLayerDefinition(ModModelLayers.CINDERHUSK, com.huwng.alterna.client.fauna.CinderhuskGeometry::create);
        event.registerLayerDefinition(ModModelLayers.WATER_STRIDER, com.huwng.alterna.client.fauna.WaterStriderGeometry::create);
        event.registerLayerDefinition(ModModelLayers.LOBSTER, com.huwng.alterna.client.fauna.LobsterGeometry::create);
        event.registerLayerDefinition(ModModelLayers.FRONDLING, com.huwng.alterna.client.fauna.FrondlingGeometry::create);
        event.registerLayerDefinition(ModModelLayers.RIMECLAW, com.huwng.alterna.client.fauna.RimeclawGeometry::create);
        event.registerLayerDefinition(ModModelLayers.STONELODGER, com.huwng.alterna.client.fauna.StonelodgerGeometry::create);
        event.registerLayerDefinition(ModModelLayers.MARBLEBACK, com.huwng.alterna.client.fauna.MarblebackGeometry::create);
        event.registerLayerDefinition(ModModelLayers.STILTCRAB, com.huwng.alterna.client.fauna.StiltcrabGeometry::create);
        event.registerLayerDefinition(ModModelLayers.HERMIT_CRAB, com.huwng.alterna.client.fauna.HermitCrabGeometry::create);
        event.registerLayerDefinition(ModModelLayers.HONEYPOT_ANT, com.huwng.alterna.client.fauna.HoneypotAntModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.RIFT_DARTER, com.huwng.alterna.client.fauna.DragonflyModel::createDarter);
        event.registerLayerDefinition(ModModelLayers.ATOMIC_DRAGONFLY, com.huwng.alterna.client.fauna.DragonflyModel::createMother);
        event.registerLayerDefinition(ModModelLayers.SNAIL, com.huwng.alterna.client.fauna.SnailRenderer::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.CAVY, com.huwng.alterna.client.fauna.CavyModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.GRASSHOPPER, com.huwng.alterna.client.fauna.GrasshopperModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.SILKBACK, com.huwng.alterna.client.fauna.SilkbackModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.CRAGBACK, CragbackModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.TETRA, TetraModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.CRAGBACK_BABY, CragbackModel::createBabyLayer);
        event.registerLayerDefinition(ModModelLayers.TETRA_BABY, TetraModel::createBabyLayer);
        event.registerLayerDefinition(ModModelLayers.ARMOR_OVERLORD, com.huwng.alterna.client.model.ArmorOverlordModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.VINEWYRM, com.huwng.alterna.client.wyrm.VinewyrmModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.REEFBACK, com.huwng.alterna.client.model.ReefbackModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.RIBBONFIN, com.huwng.alterna.client.fish.RibbonfinModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.STARGLIDER, com.huwng.alterna.client.fish.StargliderModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.SHADOWRAY, com.huwng.alterna.client.fish.ShadowrayModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.SPINEHORN, com.huwng.alterna.client.fish.SpinehornModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.LANTERNMAW, com.huwng.alterna.client.fish.LanternmawModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.FEATHERFIN_EEL, com.huwng.alterna.client.fish.FeatherfinEelModel::createBodyLayer);
    }
}
