package com.huwng.alterna.item;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.block.ModBlocks;
import net.minecraft.core.Direction;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Function;

public class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Alterna.MODID);

    public static final DeferredItem<RiftDetectorItem> RIFT_DETECTOR = registerItem("rift_detector",
            RiftDetectorItem::new, new Item.Properties().stacksTo(1));

    public static final DeferredItem<BlankRiftMapItem> BLANK_RIFT_MAP = registerItem("blank_rift_map",
            BlankRiftMapItem::new, new Item.Properties().stacksTo(64));

    public static final DeferredItem<Item> VINE_ROPE = registerItem("vine_rope",
            Item::new, new Item.Properties().stacksTo(16));

    public static final DeferredItem<BlockItem> PURPLE_SUGAR_CANE = registerItem("purple_sugar_cane",
            p -> new BlockItem(ModBlocks.PURPLE_SUGAR_CANE.get(), p),
            new Item.Properties());

    public static final DeferredItem<BlockItem> CLOUD_BERRIES = registerItem("cloud_berries",
            p -> new BlockItem(ModBlocks.CLOUDBERRY_VINES.get(), p),
            new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.4F).build()));

    public static final DeferredItem<BlockItem> WHITE_CURRANT_BERRIES = registerItem("white_currant_berries",
            p -> new BlockItem(ModBlocks.WHITE_CURRANT_BERRY_BUSH.get(), p),
            new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.4F).build()));

    public static final DeferredItem<StandingAndWallBlockItem> ENOKI_MUSHROOM = registerItem("enoki_mushroom",
            p -> new StandingAndWallBlockItem(ModBlocks.ENOKI_MUSHROOM.get(), ModBlocks.ENOKI_MUSHROOM_WALL.get(), Direction.DOWN, p),
            new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.3F).build()));

    public static final DeferredItem<BlockItem> VITALROOT = registerItem("vitalroot",
            p -> new BlockItem(ModBlocks.VITALROOT.get(), p),
            new Item.Properties().food(
                    new FoodProperties.Builder().nutrition(-3).saturationModifier(0.0F).alwaysEdible().build(),
                    Consumables.defaultFood()
                            .onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.POISON, 200, 0)))
                            .build()
            ));

    public static final DeferredItem<Item> COOKED_VITALROOT = registerItem("cooked_vitalroot",
            Item::new,
            new Item.Properties().food(
                    new FoodProperties.Builder().nutrition(10).saturationModifier(0.4F).build(),
                    Consumables.defaultFood()
                            .onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0)))
                            .build()
            ));

    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> CLIMBING_ZOMBIE_SPAWN_EGG = registerItem("climbing_zombie_spawn_egg",
            p -> new net.minecraft.world.item.SpawnEggItem(p.component(net.minecraft.core.component.DataComponents.ENTITY_DATA, net.minecraft.world.item.component.TypedEntityData.of(com.huwng.alterna.entity.ModEntities.CLIMBING_ZOMBIE.get(), new net.minecraft.nbt.CompoundTag()))),
            new Item.Properties());

    public static final DeferredItem<ChillingEnchantStoneItem> CHILLING_ENCHANT_STONE = registerItem("chilling_enchant_stone",
            ChillingEnchantStoneItem::new, new Item.Properties());

    public static final DeferredItem<ElasticEnchantStoneItem> ELASTIC_ENCHANT_STONE = registerItem("elastic_enchant_stone",
            ElasticEnchantStoneItem::new, new Item.Properties());

    public static final DeferredItem<GluttonyEnchantStoneItem> GLUTTONY_ENCHANT_STONE = registerItem("gluttony_enchant_stone",
            GluttonyEnchantStoneItem::new, new Item.Properties());

    public static final DeferredItem<VampirismEnchantStoneItem> VAMPIRISM_ENCHANT_STONE = registerItem("vampirism_enchant_stone",
            VampirismEnchantStoneItem::new, new Item.Properties());

    public static final DeferredItem<WildEnchantStoneItem> WILD_ENCHANT_STONE = registerItem("wild_enchant_stone",
            WildEnchantStoneItem::new, new Item.Properties());

    public static final DeferredItem<HeroismEnchantStoneItem> HEROISM_ENCHANT_STONE = registerItem("heroism_enchant_stone",
            HeroismEnchantStoneItem::new, new Item.Properties());

    public static final DeferredItem<DeferredEnchantStoneItem> DEFERRED_ENCHANT_STONE = registerItem("deferred_enchant_stone",
            DeferredEnchantStoneItem::new, new Item.Properties());

    public static final DeferredItem<DetonationEnchantStoneItem> DETONATION_ENCHANT_STONE = registerItem("detonation_enchant_stone",
            DetonationEnchantStoneItem::new, new Item.Properties());

    public static final DeferredItem<StormbreakerEnchantStoneItem> STORMBREAKER_ENCHANT_STONE = registerItem("stormbreaker_enchant_stone",
            StormbreakerEnchantStoneItem::new, new Item.Properties());

    public static final DeferredItem<CurseOfDrownedCaptainEnchantStoneItem> CURSE_OF_DROWNED_CAPTAIN_ENCHANT_STONE = registerItem("curse_of_drowned_captain_enchant_stone",
            CurseOfDrownedCaptainEnchantStoneItem::new, new Item.Properties());

    public static final DeferredItem<CurseOfRejectionEnchantStoneItem> CURSE_OF_REJECTION_ENCHANT_STONE = registerItem("curse_of_rejection_enchant_stone",
            CurseOfRejectionEnchantStoneItem::new, new Item.Properties());

    public static final DeferredItem<CurseOfBloodlustEnchantStoneItem> CURSE_OF_BLOODLUST_ENCHANT_STONE = registerItem("curse_of_bloodlust_enchant_stone",
            CurseOfBloodlustEnchantStoneItem::new, new Item.Properties());

    public static final DeferredItem<CurseOfTheNoLifeKingEnchantStoneItem> CURSE_OF_THE_NO_LIFE_KING_ENCHANT_STONE = registerItem("curse_of_the_no_life_king_enchant_stone",
            CurseOfTheNoLifeKingEnchantStoneItem::new, new Item.Properties());

    public static final DeferredItem<LunarTomeItem> LUNAR_TOME = registerItem("lunar_tome",
            LunarTomeItem::new, new Item.Properties());




    // =====================================================================
    // ---- LICHEN SAVANNA ----
    // =====================================================================
    /** Tiny glowing mushrooms: a snack that lets you see in the dark for a short while. */
    public static final DeferredItem<BlockItem> EMBER_CAP = registerItem("ember_cap",
            p -> new BlockItem(ModBlocks.EMBER_CAP.get(), p),
            new Item.Properties().food(
                    new FoodProperties.Builder().nutrition(2).saturationModifier(0.3F).alwaysEdible().build(),
                    Consumables.defaultFood()
                            .onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0)))
                            .build()));

    /** Shed by Cragbacks from time to time - their thick back armour. */
    public static final DeferredItem<Item> CRAG_PLATE = registerItem("crag_plate",
            Item::new, new Item.Properties());

    public static final DeferredItem<Item> RAW_CRAG_SHANK = registerItem("raw_crag_shank",
            Item::new, new Item.Properties().food(
                    new FoodProperties.Builder().nutrition(4).saturationModifier(0.3F).build()));

    public static final DeferredItem<Item> COOKED_CRAG_SHANK = registerItem("cooked_crag_shank",
            Item::new, new Item.Properties().food(
                    new FoodProperties.Builder().nutrition(9).saturationModifier(0.9F).build()));

    public static final DeferredItem<Item> TETRA_EGG = registerItem("tetra_egg",
            Item::new, new Item.Properties().stacksTo(16));

    public static final DeferredItem<Item> CRAGPLATE_HELMET = registerItem("cragplate_helmet",
            Item::new, () -> new Item.Properties().humanoidArmor(ModArmorMaterials.CRAGPLATE, net.minecraft.world.item.equipment.ArmorType.HELMET));
    public static final DeferredItem<Item> CRAGPLATE_CHESTPLATE = registerItem("cragplate_chestplate",
            Item::new, () -> new Item.Properties().humanoidArmor(ModArmorMaterials.CRAGPLATE, net.minecraft.world.item.equipment.ArmorType.CHESTPLATE));
    public static final DeferredItem<Item> CRAGPLATE_LEGGINGS = registerItem("cragplate_leggings",
            Item::new, () -> new Item.Properties().humanoidArmor(ModArmorMaterials.CRAGPLATE, net.minecraft.world.item.equipment.ArmorType.LEGGINGS));
    public static final DeferredItem<Item> CRAGPLATE_BOOTS = registerItem("cragplate_boots",
            Item::new, () -> new Item.Properties().humanoidArmor(ModArmorMaterials.CRAGPLATE, net.minecraft.world.item.equipment.ArmorType.BOOTS));

    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> CRAGBACK_SPAWN_EGG = registerItem("cragback_spawn_egg",
            p -> new net.minecraft.world.item.SpawnEggItem(p.component(net.minecraft.core.component.DataComponents.ENTITY_DATA, net.minecraft.world.item.component.TypedEntityData.of(com.huwng.alterna.entity.ModEntities.CRAGBACK.get(), new net.minecraft.nbt.CompoundTag()))),
            new Item.Properties());

    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> TETRA_SPAWN_EGG = registerItem("tetra_spawn_egg",
            p -> new net.minecraft.world.item.SpawnEggItem(p.component(net.minecraft.core.component.DataComponents.ENTITY_DATA, net.minecraft.world.item.component.TypedEntityData.of(com.huwng.alterna.entity.ModEntities.TETRA.get(), new net.minecraft.nbt.CompoundTag()))),
            new Item.Properties());

    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> ARMOR_OVERLORD_SPAWN_EGG = registerItem("armor_overlord_spawn_egg",
            p -> new net.minecraft.world.item.SpawnEggItem(p.component(net.minecraft.core.component.DataComponents.ENTITY_DATA, net.minecraft.world.item.component.TypedEntityData.of(com.huwng.alterna.entity.ModEntities.ARMOR_OVERLORD.get(), new net.minecraft.nbt.CompoundTag()))),
            new Item.Properties());

    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> REEFBACK_SPAWN_EGG = registerItem("reefback_spawn_egg",
            p -> new net.minecraft.world.item.SpawnEggItem(p.component(net.minecraft.core.component.DataComponents.ENTITY_DATA, net.minecraft.world.item.component.TypedEntityData.of(com.huwng.alterna.entity.ModEntities.REEFBACK.get(), new net.minecraft.nbt.CompoundTag()))),
            new Item.Properties());
    // ---- Reefback trophies
    /** The Reefback's heart: a glowing lump of living coral. */
    public static final DeferredItem<Item> CORAL_CORE = registerItem("coral_core", Item::new, new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE));
    /** A scale of the Reefback's coral armour. */
    public static final DeferredItem<Item> CORAL_PLATE = registerItem("coral_plate", Item::new, new Item.Properties());

    // ---- Armor Overlord trophies
    /** One of the Overlord's hooked blades. */
    public static final DeferredItem<Item> OVERLORD_HOOK = registerItem("overlord_hook", Item::new, new Item.Properties());
    /** A piece of the Overlord's mushroom-cap carapace. */
    public static final DeferredItem<Item> CAPSHELL_FRAGMENT = registerItem("capshell_fragment", Item::new, new Item.Properties());

    public static final DeferredItem<GrappleItem> OVERLORD_GRAPPLE = registerItem("overlord_grapple", GrappleItem::new,
            () -> new Item.Properties().durability(256).repairable(OVERLORD_HOOK.get()));

    /**
     * Capshell Shield: a shield cut from the Overlord's cap. Blocks like a shield but over a
     * wider arc against projectiles, wears more slowly and lasts much longer.
     */
    public static final DeferredItem<net.minecraft.world.item.ShieldItem> CAPSHELL_SHIELD = registerItem("capshell_shield",
            net.minecraft.world.item.ShieldItem::new,
            () -> new Item.Properties()
                    .durability(560)
                    .repairable(CAPSHELL_FRAGMENT.get())
                    .equippableUnswappable(net.minecraft.world.entity.EquipmentSlot.OFFHAND)
                    .delayedComponent(net.minecraft.core.component.DataComponents.BLOCKS_ATTACKS,
                            context -> new net.minecraft.world.item.component.BlocksAttacks(
                                    0.2F,
                                    0.6F,
                                    java.util.List.of(
                                            new net.minecraft.world.item.component.BlocksAttacks.DamageReduction(135.0F,
                                                    java.util.Optional.of(context.getOrThrow(net.minecraft.tags.DamageTypeTags.IS_PROJECTILE)), 0.0F, 1.0F),
                                            new net.minecraft.world.item.component.BlocksAttacks.DamageReduction(90.0F, java.util.Optional.empty(), 0.0F, 1.0F)),
                                    new net.minecraft.world.item.component.BlocksAttacks.ItemDamageFunction(3.0F, 1.0F, 0.6F),
                                    java.util.Optional.of(context.getOrThrow(net.minecraft.tags.DamageTypeTags.BYPASSES_SHIELD)),
                                    java.util.Optional.of(net.minecraft.sounds.SoundEvents.SHIELD_BLOCK),
                                    java.util.Optional.of(net.minecraft.sounds.SoundEvents.SHIELD_BREAK)))
                    .component(net.minecraft.core.component.DataComponents.BREAK_SOUND, net.minecraft.sounds.SoundEvents.SHIELD_BREAK));

    public static final DeferredItem<ScannerItem> SCANNER = registerItem("scanner", ScannerItem::new,
            new Item.Properties().stacksTo(1));

    public static final DeferredItem<FlashlightItem> FLASHLIGHT = registerItem("flashlight", FlashlightItem::new,
            new Item.Properties().stacksTo(1));

    public static final DeferredItem<RadioItem> RADIO = registerItem("radio", RadioItem::new,
            () -> new Item.Properties().stacksTo(1).component(ModDataComponents.RADIO_SETTINGS, com.huwng.alterna.radio.RadioSettings.DEFAULT)
                    .component(net.minecraft.core.component.DataComponents.USE_EFFECTS, new net.minecraft.world.item.component.UseEffects(true, false, 1.0F)));


    // ---- Fungite Bay fish
    public static final DeferredItem<net.minecraft.world.item.MobBucketItem> RIBBONFIN_BUCKET = registerItem("ribbonfin_bucket",
            p -> new net.minecraft.world.item.MobBucketItem(com.huwng.alterna.entity.ModEntities.RIBBONFIN.get(), net.minecraft.world.level.material.Fluids.WATER,
                    net.minecraft.sounds.SoundEvents.BUCKET_EMPTY_FISH, p),
            new Item.Properties().stacksTo(1).component(net.minecraft.core.component.DataComponents.BUCKET_ENTITY_DATA, net.minecraft.world.item.component.CustomData.EMPTY));
    public static final DeferredItem<net.minecraft.world.item.MobBucketItem> STARGLIDER_BUCKET = registerItem("starglider_bucket",
            p -> new net.minecraft.world.item.MobBucketItem(com.huwng.alterna.entity.ModEntities.STARGLIDER.get(), net.minecraft.world.level.material.Fluids.WATER,
                    net.minecraft.sounds.SoundEvents.BUCKET_EMPTY_FISH, p),
            new Item.Properties().stacksTo(1).component(net.minecraft.core.component.DataComponents.BUCKET_ENTITY_DATA, net.minecraft.world.item.component.CustomData.EMPTY));
    public static final DeferredItem<net.minecraft.world.item.MobBucketItem> SPINEHORN_BUCKET = registerItem("spinehorn_bucket",
            p -> new net.minecraft.world.item.MobBucketItem(com.huwng.alterna.entity.ModEntities.SPINEHORN.get(), net.minecraft.world.level.material.Fluids.WATER,
                    net.minecraft.sounds.SoundEvents.BUCKET_EMPTY_FISH, p),
            new Item.Properties().stacksTo(1).component(net.minecraft.core.component.DataComponents.BUCKET_ENTITY_DATA, net.minecraft.world.item.component.CustomData.EMPTY));
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> RIBBONFIN_SPAWN_EGG = registerItem("ribbonfin_spawn_egg",
            p -> new net.minecraft.world.item.SpawnEggItem(p.component(net.minecraft.core.component.DataComponents.ENTITY_DATA, net.minecraft.world.item.component.TypedEntityData.of(com.huwng.alterna.entity.ModEntities.RIBBONFIN.get(), new net.minecraft.nbt.CompoundTag()))),
            new Item.Properties());
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> STARGLIDER_SPAWN_EGG = registerItem("starglider_spawn_egg",
            p -> new net.minecraft.world.item.SpawnEggItem(p.component(net.minecraft.core.component.DataComponents.ENTITY_DATA, net.minecraft.world.item.component.TypedEntityData.of(com.huwng.alterna.entity.ModEntities.STARGLIDER.get(), new net.minecraft.nbt.CompoundTag()))),
            new Item.Properties());
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> SPINEHORN_SPAWN_EGG = registerItem("spinehorn_spawn_egg",
            p -> new net.minecraft.world.item.SpawnEggItem(p.component(net.minecraft.core.component.DataComponents.ENTITY_DATA, net.minecraft.world.item.component.TypedEntityData.of(com.huwng.alterna.entity.ModEntities.SPINEHORN.get(), new net.minecraft.nbt.CompoundTag()))),
            new Item.Properties());
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> SHADOWRAY_SPAWN_EGG = registerItem("shadowray_spawn_egg",
            p -> new net.minecraft.world.item.SpawnEggItem(p.component(net.minecraft.core.component.DataComponents.ENTITY_DATA, net.minecraft.world.item.component.TypedEntityData.of(com.huwng.alterna.entity.ModEntities.SHADOWRAY.get(), new net.minecraft.nbt.CompoundTag()))),
            new Item.Properties());
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> LANTERNMAW_SPAWN_EGG = registerItem("lanternmaw_spawn_egg",
            p -> new net.minecraft.world.item.SpawnEggItem(p.component(net.minecraft.core.component.DataComponents.ENTITY_DATA, net.minecraft.world.item.component.TypedEntityData.of(com.huwng.alterna.entity.ModEntities.LANTERNMAW.get(), new net.minecraft.nbt.CompoundTag()))),
            new Item.Properties());
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> ABYSS_LILY_SPAWN_EGG = registerItem("abyss_lily_spawn_egg",
            p -> new net.minecraft.world.item.SpawnEggItem(p.component(net.minecraft.core.component.DataComponents.ENTITY_DATA, net.minecraft.world.item.component.TypedEntityData.of(com.huwng.alterna.entity.ModEntities.ABYSS_LILY.get(), new net.minecraft.nbt.CompoundTag()))),
            new Item.Properties());

    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> GLIMMERGUT_SPAWN_EGG = registerItem("glimmergut_spawn_egg",
            p -> new net.minecraft.world.item.SpawnEggItem(p.component(net.minecraft.core.component.DataComponents.ENTITY_DATA, net.minecraft.world.item.component.TypedEntityData.of(com.huwng.alterna.entity.ModEntities.GLIMMERGUT.get(), new net.minecraft.nbt.CompoundTag()))),
            new Item.Properties());
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> FEATHERFIN_EEL_SPAWN_EGG = registerItem("featherfin_eel_spawn_egg",
            p -> new net.minecraft.world.item.SpawnEggItem(p.component(net.minecraft.core.component.DataComponents.ENTITY_DATA, net.minecraft.world.item.component.TypedEntityData.of(com.huwng.alterna.entity.ModEntities.FEATHERFIN_EEL.get(), new net.minecraft.nbt.CompoundTag()))),
            new Item.Properties());
    /** The meat of every fish of the mod. */
    public static final DeferredItem<Item> RAW_FISH = registerItem("raw_fish",
            Item::new, new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.1F).build()));
    public static final DeferredItem<Item> COOKED_FISH = registerItem("cooked_fish",
            Item::new, new Item.Properties().food(new FoodProperties.Builder().nutrition(6).saturationModifier(0.8F).build()));

    static {
        // each fish used to have a meat of its own; what players still have of it turns into the common one
        for (String old : new String[]{"raw_ribbonfin", "raw_starglider", "raw_featherfin_eel"}) ITEMS.addAlias(Alterna.id(old), Alterna.id("raw_fish"));
        for (String old : new String[]{"cooked_ribbonfin", "cooked_featherfin_eel"}) ITEMS.addAlias(Alterna.id(old), Alterna.id("cooked_fish"));
    }

    public static final DeferredItem<Item> STARGLIDER_FIN = registerItem("starglider_fin", Item::new, new Item.Properties());
    public static final DeferredItem<Item> SPINEHORN_SPINE = registerItem("spinehorn_spine", Item::new, new Item.Properties());
    public static final DeferredItem<Item> RAY_LEATHER = registerItem("ray_leather", Item::new, new Item.Properties());

    // ---- Vinewyrm
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> SCUTTLERAFT_SPAWN_EGG = registerItem("scuttleraft_spawn_egg",
            p -> new net.minecraft.world.item.SpawnEggItem(p.component(net.minecraft.core.component.DataComponents.ENTITY_DATA, net.minecraft.world.item.component.TypedEntityData.of(com.huwng.alterna.entity.ModEntities.SCUTTLERAFT.get(), new net.minecraft.nbt.CompoundTag()))),
            new Item.Properties());
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> SCUTTLER_SPAWN_EGG = registerItem("scuttler_spawn_egg",
            p -> new net.minecraft.world.item.SpawnEggItem(p.component(net.minecraft.core.component.DataComponents.ENTITY_DATA, net.minecraft.world.item.component.TypedEntityData.of(com.huwng.alterna.entity.ModEntities.SCUTTLER.get(), new net.minecraft.nbt.CompoundTag()))),
            new Item.Properties());
    public static final DeferredItem<Item> RAW_CRAB_LEG = registerItem("raw_crab_leg",
            Item::new, new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.1F).build()));
    public static final DeferredItem<Item> COOKED_CRAB_LEG = registerItem("cooked_crab_leg",
            Item::new, new Item.Properties().food(new FoodProperties.Builder().nutrition(6).saturationModifier(0.7F).build()));
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> VINEWYRM_SPAWN_EGG = registerItem("vinewyrm_spawn_egg",
            p -> new net.minecraft.world.item.SpawnEggItem(p.component(net.minecraft.core.component.DataComponents.ENTITY_DATA, net.minecraft.world.item.component.TypedEntityData.of(com.huwng.alterna.entity.ModEntities.VINEWYRM.get(), new net.minecraft.nbt.CompoundTag()))),
            new Item.Properties());
    // ---- Emberquill
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> EMBERQUILL_SPAWN_EGG = registerItem("emberquill_spawn_egg",
            p -> new net.minecraft.world.item.SpawnEggItem(p.component(net.minecraft.core.component.DataComponents.ENTITY_DATA, net.minecraft.world.item.component.TypedEntityData.of(com.huwng.alterna.entity.ModEntities.EMBERQUILL.get(), new net.minecraft.nbt.CompoundTag()))),
            new Item.Properties());
    public static final DeferredItem<Item> RAW_RAPTOR_MEAT = registerItem("raw_raptor_meat",
            Item::new, new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3F).build()));
    public static final DeferredItem<Item> COOKED_RAPTOR_MEAT = registerItem("cooked_raptor_meat",
            Item::new, new Item.Properties().food(new FoodProperties.Builder().nutrition(8).saturationModifier(0.8F).build()));
    public static final DeferredItem<Item> EMBER_FEATHER = registerItem("ember_feather", Item::new, new Item.Properties());

    /** Taken from a nest; put into a nest of one's own it hatches into a chick that knows its owner. */
    public static final DeferredItem<Item> RAPTOR_EGG = registerItem("raptor_egg", Item::new, new Item.Properties().stacksTo(16));
    /** A cap of Ember Feathers: hardly any armour, but lighter feet. */
    public static final DeferredItem<Item> FEATHER_CAP = registerItem("feather_cap",
            Item::new, () -> new Item.Properties().humanoidArmor(ModArmorMaterials.FEATHER, net.minecraft.world.item.equipment.ArmorType.HELMET)
                    .attributes(ModArmorMaterials.featherCap()));

    // ---- insects of the Rimstone Grove
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> CAVY_SPAWN_EGG = registerItem("cavy_spawn_egg",
            p -> new net.minecraft.world.item.SpawnEggItem(p.component(net.minecraft.core.component.DataComponents.ENTITY_DATA, net.minecraft.world.item.component.TypedEntityData.of(com.huwng.alterna.entity.ModEntities.CAVY.get(), new net.minecraft.nbt.CompoundTag()))),
            new Item.Properties());
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> GRASSHOPPER_SPAWN_EGG = registerItem("grasshopper_spawn_egg",
            p -> new net.minecraft.world.item.SpawnEggItem(p.component(net.minecraft.core.component.DataComponents.ENTITY_DATA, net.minecraft.world.item.component.TypedEntityData.of(com.huwng.alterna.entity.ModEntities.GRASSHOPPER.get(), new net.minecraft.nbt.CompoundTag()))),
            new Item.Properties());
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> GIANT_GRASSHOPPER_SPAWN_EGG = registerItem("giant_grasshopper_spawn_egg",
            p -> new net.minecraft.world.item.SpawnEggItem(p.component(net.minecraft.core.component.DataComponents.ENTITY_DATA, net.minecraft.world.item.component.TypedEntityData.of(com.huwng.alterna.entity.ModEntities.GIANT_GRASSHOPPER.get(), new net.minecraft.nbt.CompoundTag()))),
            new Item.Properties());
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> SILKBACK_SPAWN_EGG = registerItem("silkback_spawn_egg",
            p -> new net.minecraft.world.item.SpawnEggItem(p.component(net.minecraft.core.component.DataComponents.ENTITY_DATA, net.minecraft.world.item.component.TypedEntityData.of(com.huwng.alterna.entity.ModEntities.SILKBACK.get(), new net.minecraft.nbt.CompoundTag()))),
            new Item.Properties());
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> SPIDERLING_SPAWN_EGG = registerItem("silkback_spiderling_spawn_egg",
            p -> new net.minecraft.world.item.SpawnEggItem(p.component(net.minecraft.core.component.DataComponents.ENTITY_DATA, net.minecraft.world.item.component.TypedEntityData.of(com.huwng.alterna.entity.ModEntities.SPIDERLING.get(), new net.minecraft.nbt.CompoundTag()))),
            new Item.Properties());
    public static final DeferredItem<net.minecraft.world.item.BlockItem> SLEEPING_BAG = registerItem("sleeping_bag",
            p -> new net.minecraft.world.item.BlockItem(com.huwng.alterna.block.ModBlocks.SLEEPING_BAG.get(), p),
            () -> new Item.Properties().stacksTo(1).useBlockDescriptionPrefix());
    public static final DeferredItem<net.minecraft.world.item.PlaceOnWaterBlockItem> GIANT_LILY_PAD_2 = registerItem("giant_lily_pad_2x2",
            p -> new net.minecraft.world.item.PlaceOnWaterBlockItem(com.huwng.alterna.block.ModBlocks.GIANT_LILY_PAD_2.get(), p), () -> new Item.Properties().useBlockDescriptionPrefix());
    public static final DeferredItem<net.minecraft.world.item.PlaceOnWaterBlockItem> GIANT_LILY_PAD_3 = registerItem("giant_lily_pad_3x3",
            p -> new net.minecraft.world.item.PlaceOnWaterBlockItem(com.huwng.alterna.block.ModBlocks.GIANT_LILY_PAD_3.get(), p), () -> new Item.Properties().useBlockDescriptionPrefix());
    public static final DeferredItem<net.minecraft.world.item.PlaceOnWaterBlockItem> GIANT_LILY_PAD_4 = registerItem("giant_lily_pad_4x4",
            p -> new net.minecraft.world.item.PlaceOnWaterBlockItem(com.huwng.alterna.block.ModBlocks.GIANT_LILY_PAD_4.get(), p), () -> new Item.Properties().useBlockDescriptionPrefix());
    public static final DeferredItem<net.minecraft.world.item.PlaceOnWaterBlockItem> GIANT_LILY_PAD_5 = registerItem("giant_lily_pad_5x5",
            p -> new net.minecraft.world.item.PlaceOnWaterBlockItem(com.huwng.alterna.block.ModBlocks.GIANT_LILY_PAD_5.get(), p), () -> new Item.Properties().useBlockDescriptionPrefix());
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> HONEYPOT_ANT_SPAWN_EGG = registerItem("honeypot_ant_spawn_egg",
            p -> new net.minecraft.world.item.SpawnEggItem(p.component(net.minecraft.core.component.DataComponents.ENTITY_DATA, net.minecraft.world.item.component.TypedEntityData.of(com.huwng.alterna.entity.ModEntities.HONEYPOT_ANT.get(), new net.minecraft.nbt.CompoundTag()))),
            new Item.Properties());
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> RIFT_DARTER_SPAWN_EGG = registerItem("rift_darter_spawn_egg",
            p -> new net.minecraft.world.item.SpawnEggItem(p.component(net.minecraft.core.component.DataComponents.ENTITY_DATA, net.minecraft.world.item.component.TypedEntityData.of(com.huwng.alterna.entity.ModEntities.RIFT_DARTER.get(), new net.minecraft.nbt.CompoundTag()))),
            new Item.Properties());
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> ATOMIC_DRAGONFLY_SPAWN_EGG = registerItem("atomic_dragonfly_spawn_egg",
            p -> new net.minecraft.world.item.SpawnEggItem(p.component(net.minecraft.core.component.DataComponents.ENTITY_DATA, net.minecraft.world.item.component.TypedEntityData.of(com.huwng.alterna.entity.ModEntities.ATOMIC_DRAGONFLY.get(), new net.minecraft.nbt.CompoundTag()))),
            new Item.Properties());

    // ---- the crabs of the rift
    /** The long jaw of a Rimeclaw on a handle: slow, heavy, and it reaches far. */
    public static final DeferredItem<Item> RIMECLAW_PINCER = registerItem("rimeclaw_pincer", Item::new, () -> new Item.Properties().durability(620).component(net.minecraft.core.component.DataComponents.WEAPON, new net.minecraft.world.item.component.Weapon(1)).rarity(net.minecraft.world.item.Rarity.RARE).enchantable(14)
            .attributes(com.huwng.alterna.entity.crab.CrabItems.pincer()));
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> RIMECLAW_SPAWN_EGG = registerItem("rimeclaw_spawn_egg",
            p -> new net.minecraft.world.item.SpawnEggItem(p.component(net.minecraft.core.component.DataComponents.ENTITY_DATA, net.minecraft.world.item.component.TypedEntityData.of(com.huwng.alterna.entity.ModEntities.RIMECLAW.get(), new net.minecraft.nbt.CompoundTag()))),
            new Item.Properties());
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> STONELODGER_SPAWN_EGG = registerItem("stonelodger_spawn_egg",
            p -> new net.minecraft.world.item.SpawnEggItem(p.component(net.minecraft.core.component.DataComponents.ENTITY_DATA, net.minecraft.world.item.component.TypedEntityData.of(com.huwng.alterna.entity.ModEntities.STONELODGER.get(), new net.minecraft.nbt.CompoundTag()))),
            new Item.Properties());
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> MARBLEBACK_SPAWN_EGG = registerItem("marbleback_spawn_egg",
            p -> new net.minecraft.world.item.SpawnEggItem(p.component(net.minecraft.core.component.DataComponents.ENTITY_DATA, net.minecraft.world.item.component.TypedEntityData.of(com.huwng.alterna.entity.ModEntities.MARBLEBACK.get(), new net.minecraft.nbt.CompoundTag()))),
            new Item.Properties());
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> STILTCRAB_SPAWN_EGG = registerItem("stiltcrab_spawn_egg",
            p -> new net.minecraft.world.item.SpawnEggItem(p.component(net.minecraft.core.component.DataComponents.ENTITY_DATA, net.minecraft.world.item.component.TypedEntityData.of(com.huwng.alterna.entity.ModEntities.STILTCRAB.get(), new net.minecraft.nbt.CompoundTag()))),
            new Item.Properties());
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> HERMIT_CRAB_SPAWN_EGG = registerItem("hermit_crab_spawn_egg",
            p -> new net.minecraft.world.item.SpawnEggItem(p.component(net.minecraft.core.component.DataComponents.ENTITY_DATA, net.minecraft.world.item.component.TypedEntityData.of(com.huwng.alterna.entity.ModEntities.HERMIT_CRAB.get(), new net.minecraft.nbt.CompoundTag()))),
            new Item.Properties());

    // ---- more animals of the rift
    /** The claws of a lobster. */
    public static final DeferredItem<Item> RAW_LOBSTER = registerItem("raw_lobster",
            Item::new, new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.2F).build()));
    public static final DeferredItem<Item> COOKED_LOBSTER = registerItem("cooked_lobster",
            Item::new, new Item.Properties().food(new FoodProperties.Builder().nutrition(7).saturationModifier(0.8F).build()));
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> SILKMAW_SPAWN_EGG = registerItem("silkmaw_spawn_egg",
            p -> new net.minecraft.world.item.SpawnEggItem(p.component(net.minecraft.core.component.DataComponents.ENTITY_DATA, net.minecraft.world.item.component.TypedEntityData.of(com.huwng.alterna.entity.ModEntities.SILKMAW.get(), new net.minecraft.nbt.CompoundTag()))),
            new Item.Properties());
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> CINDERHUSK_SPAWN_EGG = registerItem("cinderhusk_spawn_egg",
            p -> new net.minecraft.world.item.SpawnEggItem(p.component(net.minecraft.core.component.DataComponents.ENTITY_DATA, net.minecraft.world.item.component.TypedEntityData.of(com.huwng.alterna.entity.ModEntities.CINDERHUSK.get(), new net.minecraft.nbt.CompoundTag()))),
            new Item.Properties());
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> WATER_STRIDER_SPAWN_EGG = registerItem("water_strider_spawn_egg",
            p -> new net.minecraft.world.item.SpawnEggItem(p.component(net.minecraft.core.component.DataComponents.ENTITY_DATA, net.minecraft.world.item.component.TypedEntityData.of(com.huwng.alterna.entity.ModEntities.WATER_STRIDER.get(), new net.minecraft.nbt.CompoundTag()))),
            new Item.Properties());
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> LOBSTER_SPAWN_EGG = registerItem("lobster_spawn_egg",
            p -> new net.minecraft.world.item.SpawnEggItem(p.component(net.minecraft.core.component.DataComponents.ENTITY_DATA, net.minecraft.world.item.component.TypedEntityData.of(com.huwng.alterna.entity.ModEntities.LOBSTER.get(), new net.minecraft.nbt.CompoundTag()))),
            new Item.Properties());
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> FRONDLING_SPAWN_EGG = registerItem("frondling_spawn_egg",
            p -> new net.minecraft.world.item.SpawnEggItem(p.component(net.minecraft.core.component.DataComponents.ENTITY_DATA, net.minecraft.world.item.component.TypedEntityData.of(com.huwng.alterna.entity.ModEntities.FRONDLING.get(), new net.minecraft.nbt.CompoundTag()))),
            new Item.Properties());

    /** The bladder a Vinewyrm keeps its smoke in. */
    public static final DeferredItem<Item> SMOKE_SAC = registerItem("smoke_sac", Item::new, new Item.Properties());
    public static final DeferredItem<SmokeBombItem> SMOKE_BOMB = registerItem("smoke_bomb", SmokeBombItem::new, new Item.Properties().stacksTo(16));

    private static <I extends Item> DeferredItem<I> registerItem(String name, Function<Item.Properties, I> factory, Item.Properties properties) {
        return ITEMS.registerItem(name, factory, () -> properties);
    }

    /**
     * Same as registerItem, but the properties are only built when the item is actually
     * registered. Needed for anything that looks up tags/registries while building its
     * properties (e.g. Item.Properties#humanoidArmor -> repairable(TagKey)), because the
     * item registry is frozen while mod classes are being initialised.
     */
    private static <I extends Item> DeferredItem<I> registerItem(String name, Function<Item.Properties, I> factory,
            java.util.function.Supplier<Item.Properties> properties) {
        return ITEMS.registerItem(name, factory, properties);
    }

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
