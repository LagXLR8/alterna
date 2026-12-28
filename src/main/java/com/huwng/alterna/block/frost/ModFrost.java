package com.huwng.alterna.block.frost;

import com.huwng.alterna.Alterna;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType;
import com.huwng.alterna.entity.ModEntities;
import com.huwng.alterna.AlternaParticles;
import com.huwng.alterna.block.ModBlocks;
import com.huwng.alterna.climb.WarmClothes;
import com.huwng.alterna.effect.ModMobEffects;
import com.huwng.alterna.item.ModItems;
import com.huwng.alterna.sound.ModSounds;
import com.huwng.alterna.worldgen.FrostlaceShelf;
import java.util.function.Function;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PlaceOnWaterBlockItem;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.GlowLichenBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/** Everything registered for the Frostlace Shelf, and the cold of its water. */
@EventBusSubscriber(modid = Alterna.MODID)
public final class ModFrost {
    private ModFrost() {}

    // ---- ice
    public static final DeferredBlock<Block> DEEP_ICE = block("deep_ice", Block::new, ice(MapColor.COLOR_BLUE));
    public static final DeferredBlock<RotatedPillarBlock> GLACIER_ICE = block("glacier_ice", RotatedPillarBlock::new, ice(MapColor.COLOR_CYAN));
    /** Ground frozen since the ice came: takes longer to dig through than obsidian. */
    public static final DeferredBlock<Block> PERMAFROST = block("permafrost", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_GRAY).strength(65.0F, 1200.0F).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE));
    /** See-through like plain ice, but it never melts. */
    public static final DeferredBlock<TransparentBlock> CLEAR_ICE = block("clear_ice", TransparentBlock::new,
            ice(MapColor.ICE).noOcclusion().isValidSpawn((s, l, p, t) -> false).isRedstoneConductor((s, l, p) -> false).isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false));
    public static final DeferredBlock<Block> MOSSY_ICE = block("mossy_ice", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.GRASS).strength(0.6F).sound(SoundType.MOSS));
    public static final DeferredBlock<FrostBlocks.Lace> FROSTLACE = floating("frostlace", FrostBlocks.Lace::new, ice(MapColor.ICE).instabreak().noOcclusion().pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<FrostBlocks.Icicle> ICICLE = block("icicle", FrostBlocks.Icicle::new,
            ice(MapColor.ICE).strength(0.2F).noOcclusion().dynamicShape().pushReaction(PushReaction.DESTROY));

    // ---- plants
    public static final DeferredBlock<FrostBlocks.Foam> SNOW_FOAM = block("snow_foam", FrostBlocks.Foam::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).instabreak().sound(SoundType.SNOW).noCollision().noOcclusion().pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<FrostBlocks.Plant> FROST_SEDGE = block("frost_sedge", p -> new FrostBlocks.Plant(12, 13, p),
            plant(MapColor.PLANT).offsetType(BlockBehaviour.OffsetType.XZ).replaceable());
    public static final DeferredBlock<FrostBlocks.Plant> RIME_FERN = block("rime_fern", p -> new FrostBlocks.Plant(12, 14, p), plant(MapColor.PLANT).offsetType(BlockBehaviour.OffsetType.XZ));
    public static final DeferredBlock<FrostBlocks.Plant> STAR_BLOSSOM = block("star_blossom", p -> new FrostBlocks.Plant(16, 3, p), plant(MapColor.COLOR_YELLOW));
    public static final DeferredBlock<FrostBlocks.Afloat> DRIFT_BLOSSOM = floating("drift_blossom", FrostBlocks.Afloat::new, plant(MapColor.COLOR_LIGHT_BLUE));
    public static final DeferredBlock<FrostBlocks.Plant> ICE_ORCHID = block("ice_orchid", p -> new FrostBlocks.Plant(10, 15, p), plant(MapColor.PLANT).lightLevel(s -> 7));
    public static final DeferredBlock<GlowLichenBlock> FROST_IVY = block("frost_ivy", GlowLichenBlock::new, plant(MapColor.PLANT).replaceable().ignitedByLava());
    public static final DeferredBlock<FrostBlocks.Plant> FROSTCUP = block("frostcup", p -> new FrostBlocks.Plant(12, 16, p),
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(0.4F).sound(SoundType.GLASS).noOcclusion().lightLevel(s -> 6).pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<FrostBlocks.CoralShelf> COLD_CORAL_SHELF = block("cold_coral_shelf", FrostBlocks.CoralShelf::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).instabreak().sound(SoundType.CORAL_BLOCK).noCollision().noOcclusion().pushReaction(PushReaction.DESTROY));

    // ---- Rime Root
    public static final DeferredBlock<FrostBlocks.RimeRoot> RIME_ROOT_CROP = ModBlocks.BLOCKS.registerBlock("rime_root_crop", FrostBlocks.RimeRoot::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollision().randomTicks().instabreak().sound(SoundType.CROP).pushReaction(PushReaction.DESTROY));
    public static final DeferredHolder<MobEffect, MobEffect> WARMTH = ModMobEffects.MOB_EFFECTS.register("warmth", () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0xF09A3C) {});
    public static final DeferredItem<BlockItem> RIME_ROOT_SEEDS = ModItems.ITEMS.registerItem("rime_root_seeds", p -> new BlockItem(RIME_ROOT_CROP.get(), p.useItemDescriptionPrefix()));
    public static final DeferredItem<Item> RIME_ROOT = ModItems.ITEMS.registerItem("rime_root", Item::new, p -> p.food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.4F).build()));
    public static final DeferredItem<Item> RIME_ROOT_STEW = ModItems.ITEMS.registerItem("rime_root_stew", Item::new, p -> p.stacksTo(1).usingConvertsTo(Items.BOWL)
            .food(new FoodProperties.Builder().nutrition(8).saturationModifier(0.7F).build(),
                    Consumables.defaultFood().onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(WARMTH, 20 * 240))).build()));

    /** The storm around the mountain, and the two kinds of snow it carries. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BLIZZARD_LOOP = ModSounds.SOUND_EVENTS.register("ambient.blizzard", () -> SoundEvent.createVariableRangeEvent(Alterna.id("ambient.blizzard")));
    public static final DeferredHolder<SoundEvent, SoundEvent> GUST = sound("ambient.blizzard_gust"), BOULDER_ROLL = sound("entity.snow_boulder.roll"), BOULDER_BREAK = sound("entity.snow_boulder.break");
    public static final DeferredHolder<EntityType<?>, EntityType<SnowBoulder>> SNOW_BOULDER = ModEntities.ENTITY_TYPES.register("snow_boulder", () -> EntityType.Builder.<SnowBoulder>of(SnowBoulder::new, MobCategory.MISC)
            .sized(1.8F, 1.8F).clientTrackingRange(8).updateInterval(1).build(ResourceKey.create(Registries.ENTITY_TYPE, Alterna.id("snow_boulder"))));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> BLIZZARD_FLAKE = AlternaParticles.PARTICLE_TYPES.register("blizzard_flake", () -> new SimpleParticleType(false));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> BLIZZARD_GUST = AlternaParticles.PARTICLE_TYPES.register("blizzard_gust", () -> new SimpleParticleType(true));

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return ModSounds.SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(Alterna.id(name)));
    }

    /** Only has to be called early enough for the fields above to exist before the registries fill. */
    public static void init() {
        // has to be known before the registries are filled
        Tumble.STATE.getId();
        StormCave.STATE.getId();
        FrostFlora.init();
    }

    private static BlockBehaviour.Properties ice(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(0.5F).friction(0.98F).sound(SoundType.GLASS);
    }

    private static BlockBehaviour.Properties plant(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).noCollision().instabreak().sound(SoundType.GRASS).pushReaction(PushReaction.DESTROY);
    }

    private static <B extends Block> DeferredBlock<B> block(String name, Function<BlockBehaviour.Properties, B> factory, BlockBehaviour.Properties properties) {
        DeferredBlock<B> block = ModBlocks.BLOCKS.registerBlock(name, factory, () -> properties);
        ModItems.ITEMS.registerSimpleBlockItem(block);
        return block;
    }

    private static <B extends FrostBlocks.Afloat> DeferredBlock<B> floating(String name, Function<BlockBehaviour.Properties, B> factory, BlockBehaviour.Properties properties) {
        DeferredBlock<B> block = ModBlocks.BLOCKS.registerBlock(name, factory, () -> properties);
        ModItems.ITEMS.registerItem(name, p -> new PlaceOnWaterBlockItem(block.get(), p.useBlockDescriptionPrefix()));
        return block;
    }

    // ------------------------------------------------------------------ cold water
    /** Extra frozen ticks once every so many ticks in the water; the game's own thaw of 2 a tick is made up for on top. */
    private static final int CHILL_EVERY = 6;

    /** The water of the shelf slowly freezes whoever stays in it: after about 40 seconds it starts to hurt. */
    @SubscribeEvent
    public static void chill(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || player.isCreative() || player.isSpectator()) return;
        if (player.hasEffect(WARMTH) || !player.level().getBiome(player.blockPosition()).is(FrostlaceShelf.BIOME)) return;
        // warm clothes keep the storm out altogether, the water only for a while; leather is worth half as much
        float warm = WarmClothes.warmth(player);
        int more;
        if (player.isInWater()) more = 2 + (player.tickCount % Math.round(CHILL_EVERY * (1.0F + 2.0F * warm)) == 0 ? 1 : 0);
        else {
            // out in the storm: slower than the water at its foot, faster than it near the summit
            float storm = Blizzard.exposure(player);
            if (storm < 0.15F || warm >= 1.0F) return;
            more = 2 + (player.getRandom().nextFloat() < (0.03F + 0.30F * storm * storm) * (1.0F - warm) ? 1 : 0);
        }
        player.setTicksFrozen(Math.min(player.getTicksRequiredToFreeze() + 10, player.getTicksFrozen() + more));
        // the game does not hurt anyone who wears a piece of leather
        if (player instanceof ServerPlayer frozen && !player.canFreeze() && player.isFullyFrozen() && player.tickCount % 40 == 0) player.hurtServer(frozen.level(), player.damageSources().freeze(), 1.0F);
    }

    /** Warmth also keeps powder snow from biting. */
    @SubscribeEvent
    public static void thaw(PlayerTickEvent.Post event) {
        LivingEntity player = event.getEntity();
        if (player.level().isClientSide() || player.getTicksFrozen() <= 0) return;
        if (player.hasEffect(WARMTH)) player.setTicksFrozen(0);
        else if (player.isInPowderSnow && player.getRandom().nextFloat() < WarmClothes.warmth(player)) player.setTicksFrozen(player.getTicksFrozen() - 1);
    }
}
