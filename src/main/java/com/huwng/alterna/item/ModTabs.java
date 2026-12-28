package com.huwng.alterna.item;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.block.ModBlocks;
import com.huwng.alterna.block.SeaCritterBlock;
import com.huwng.alterna.climb.Climb;
import com.huwng.alterna.climb.FlagBlock;
import com.huwng.alterna.site.Site;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * The creative tabs: blocks and nature, gear and food, building site, spawn eggs. The order is the order of the names below.
 * Something new that nobody has put into a list yet still shows up, at the end of the tab it belongs to.
 */
public final class ModTabs {
    private static final List<String> BLOCKS = new ArrayList<>(), GEAR = new ArrayList<>(), EGGS = new ArrayList<>();

    private ModTabs() {}

    private static void add(List<String> tab, String names) {
        tab.addAll(List.of(names.trim().split("\\s+")));
    }

    static {
        // ---- blocks: stone first, then ground, wood, plants, the sea, what animals build
        for (String stone : new String[]{"gneiss", "marble", "serpentinite", "trench_stone"}) {
            for (String part : new String[]{stone, "polished_" + stone}) add(BLOCKS, part + " " + part + "_stairs " + part + "_slab " + part + "_wall");
            add(BLOCKS, stone + "_bricks " + stone + "_brick_stairs " + stone + "_brick_slab " + stone + "_brick_wall");
        }
        add(BLOCKS, "permafrost deep_ice glacier_ice blush_ice crimson_ice deep_crimson_ice crimson_glacier_ice clear_ice mossy_ice frostlace icicle crimson_icicle snow_foam");
        add(BLOCKS, "lichen_stone ember_rock gravity_core_block gravity_plating");
        add(BLOCKS, "lichen_turf wild_moss_block wild_moss_carpet wild_hanging_moss coral_sand trench_sand");
        for (String wood : new String[]{"goblet", "canopra", "weavecap"}) {
            add(BLOCKS, wood + "_log " + wood + "_wood " + (wood.equals("goblet") ? "goblet_stripped_log goblet_stripped_wood" : "stripped_" + wood + "_log stripped_" + wood + "_wood"));
            for (String part : new String[]{"planks", "stairs", "slab", "fence", "fence_gate", "door", "trapdoor", "pressure_plate", "button"}) BLOCKS.add(wood + "_" + part);
            add(BLOCKS, switch (wood) {
                case "goblet" -> "goblet_ladder goblet_membrane";
                case "canopra" -> "canopra_leaves canopra_sapling";
                default -> "weavecap_cap weavecap_gills weavecap_sprout";
            });
        }
        for (String wood : new String[]{"hoarwood", "sangfir"}) {
            add(BLOCKS, wood + "_log " + wood + "_wood stripped_" + wood + "_log stripped_" + wood + "_wood");
            for (String part : new String[]{"planks", "stairs", "slab", "fence", "fence_gate", "door", "trapdoor", "pressure_plate", "button"}) BLOCKS.add(wood + "_" + part);
        }
        add(BLOCKS, "hoarwood_leaves hoarwood_sapling hoar_twigs sangfir_needles snowy_sangfir_needles sangfir_sapling sangfir_shrub");
        add(BLOCKS, "rootshroom_stem rootshroom_leaves rootshroom_light rootshroom_fungus");
        add(BLOCKS, "red_maple_leaves orange_maple_leaves golden_maple_leaves violet_leaves violet_bush");
        add(BLOCKS, "lichen_grass tall_lichen_grass short_daze tall_daze star_lily star_lily_vine purple_sugar_cane vitalroot_block");
        add(BLOCKS, "frost_sedge rime_fern star_blossom ice_orchid drift_blossom frost_ivy frostcup cold_coral_shelf");
        add(BLOCKS, "enoki_mushroom springcap creamshelf creamshelf_slab creamshelf_block");
        add(BLOCKS, "giant_lily_pad_2x2 giant_lily_pad_3x3 giant_lily_pad_4x4 giant_lily_pad_5x5");
        add(BLOCKS, "colossal_kelp golden_colossal_kelp kelp_fruit giant_seagrass sunken_vines green_sunken_vines glimmer_coral reefcap stiltwood stilt_root golden_stilt_root pale_seagrass tall_pale_seagrass giant_pale_seagrass paddle_kelp giant_paddle_kelp");
        add(BLOCKS, "giant_clam scallops mussels vent_clams starfish sea_urchin hydrothermal_vent smoker_vent");
        add(BLOCKS, "snail tetra_nest emberquill_nest honeypot_nest atomic_egg darter_jar spider_cocoon silk_veil silk_block");

        // ---- gear: what one holds, what one wears, books and stones, food, what animals leave
        add(GEAR, "scanner flashlight radio rift_detector blank_rift_map vine_rope overlord_grapple ice_axe ice_screw climbing_rope summit_flag smoke_bomb sleeping_bag capshell_shield");
        add(GEAR, "ember_cap feather_cap fur_hood parka padded_trousers fur_boots cragplate_helmet cragplate_chestplate cragplate_leggings cragplate_boots");
        add(GEAR, "lunar_tome enchant_stone chilling_enchant_stone elastic_enchant_stone gluttony_enchant_stone vampirism_enchant_stone wild_enchant_stone heroism_enchant_stone "
                + "deferred_enchant_stone detonation_enchant_stone stormbreaker_enchant_stone");
        add(GEAR, "curse_of_drowned_captain_enchant_stone curse_of_rejection_enchant_stone curse_of_bloodlust_enchant_stone curse_of_the_no_life_king_enchant_stone");
        add(GEAR, "cloud_berries white_currant_berries creamcap vitalroot cooked_vitalroot rime_root_seeds rime_root rime_root_stew glow_honey_bottle raw_fish cooked_fish raw_crab_leg cooked_crab_leg raw_lobster cooked_lobster "
                + "raw_crag_shank cooked_crag_shank raw_raptor_meat cooked_raptor_meat");
        add(GEAR, "ribbonfin_bucket starglider_bucket spinehorn_bucket");
        add(GEAR, "crag_plate capshell_fragment overlord_hook coral_core coral_plate starglider_fin spinehorn_spine ray_leather ember_feather rimeclaw_pincer smoke_sac tetra_egg raptor_egg");

        // ---- eggs: from the surface down to the bottom of the sea
        for (String mob : ("climbing_zombie grasshopper giant_grasshopper cavy honeypot_ant rift_darter atomic_dragonfly emberquill tetra cragback armor_overlord vinewyrm silkback silkback_spiderling glimmergut "
                + "frondling cinderhusk marbleback rimeclaw stonelodger stiltcrab hermit_crab lobster scuttler scuttleraft reefback "
                + "ribbonfin starglider spinehorn featherfin_eel lanternmaw shadowray water_strider silkmaw abyss_lily").split(" ")) EGGS.add(mob + "_spawn_egg");
    }

    /** Everything of the mod that belongs into a tab, in order. */
    private static Collection<Item> sorted(List<String> tab) {
        Map<String, Item> all = new LinkedHashMap<>();
        for (DeferredHolder<Item, ? extends Item> item : ModItems.ITEMS.getEntries()) all.put(item.getId().getPath(), item.get());
        List<Item> out = new ArrayList<>();
        for (String name : tab) if (all.containsKey(name)) out.add(all.remove(name));
        for (List<String> other : List.of(BLOCKS, GEAR, EGGS)) all.keySet().removeAll(other);
        all.forEach((name, item) -> {
            if (tab == (name.endsWith("_spawn_egg") ? EGGS : item instanceof BlockItem ? BLOCKS : GEAR)) out.add(item);
        });
        return out;
    }

    private static void fill(CreativeModeTab.Output output, List<String> tab) {
        for (Item item : sorted(tab)) if (item == Climb.FLAG_ITEM.get()) for (DyeColor color : DyeColor.VALUES) output.accept(FlagBlock.of(color));
        else if (!SeaCritterBlock.addAll(item.getDefaultInstance(), output)) output.accept(item);
    }

    private static CreativeModeTab.Builder tab(String title, Supplier<? extends ItemLike> icon) {
        return CreativeModeTab.builder().title(Component.translatable("itemGroup.alterna" + title)).icon(() -> icon.get().asItem().getDefaultInstance());
    }

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> BLOCKS_TAB = Alterna.CREATIVE_MODE_TABS.register("alterna_tab",
            () -> tab(".blocks", ModBlocks.GOBLET_LOG).withTabsBefore(CreativeModeTabs.COMBAT).displayItems((parameters, output) -> fill(output, BLOCKS)).build());
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> GEAR_TAB = Alterna.CREATIVE_MODE_TABS.register("gear",
            () -> tab(".gear", ModItems.SCANNER).withTabsBefore(BLOCKS_TAB.getKey()).displayItems((parameters, output) -> fill(output, GEAR)).build());
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> SITE_TAB = Alterna.CREATIVE_MODE_TABS.register("site",
            () -> tab(".site", () -> Site.CRATES.values().iterator().next().get()).withTabsBefore(GEAR_TAB.getKey()).displayItems((parameters, output) -> Site.shown().forEach(output::accept)).build());
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> EGGS_TAB = Alterna.CREATIVE_MODE_TABS.register("eggs",
            () -> tab(".eggs", ModItems.EMBERQUILL_SPAWN_EGG).withTabsBefore(SITE_TAB.getKey()).displayItems((parameters, output) -> fill(output, EGGS)).build());

    /** Only has to be called early enough for the tabs above to exist before the registries fill. */
    public static void init() {}
}
