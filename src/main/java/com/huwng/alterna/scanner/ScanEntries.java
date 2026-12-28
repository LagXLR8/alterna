package com.huwng.alterna.scanner;

import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The scanner's databank: which creatures and plants can be scanned, what they map to,
 * and how long each narrated entry lasts. Titles/descriptions live in the lang files
 * ("scanner.alterna.<id>.title" / ".text"); narration in assets/alterna/sounds/scanner/<id>.ogg.
 * (Generated from the databank sheet together with the voice lines.)
 */
public final class ScanEntries {
    public enum Category { FAUNA, FLORA }

    /** @param voiceSeconds length of the narration, used to pace the on-screen text */
    public record Entry(String id, Category category, Identifier icon, float voiceSeconds) {
        public String titleKey() { return "scanner.alterna." + this.id + ".title"; }
        public String textKey() { return "scanner.alterna." + this.id + ".text"; }
    }

    private static final Map<String, Entry> BY_ID = new LinkedHashMap<>();
    private static final Map<Identifier, Entry> BY_ENTITY = new HashMap<>();
    private static final Map<Identifier, Entry> BY_BLOCK = new HashMap<>();

    static {
        add("cragback", Category.FAUNA, "alterna:cragback_spawn_egg", 19.21F, new String[]{"alterna:cragback"}, new String[]{});
        add("tetra", Category.FAUNA, "alterna:tetra_spawn_egg", 18.75F, new String[]{"alterna:tetra"}, new String[]{});
        add("tetra_nest", Category.FAUNA, "alterna:tetra_nest", 14.46F, new String[]{}, new String[]{"alterna:tetra_nest"});
        add("climbing_zombie", Category.FAUNA, "alterna:climbing_zombie_spawn_egg", 12.24F, new String[]{"alterna:climbing_zombie"}, new String[]{});
        add("armor_overlord", Category.FAUNA, "alterna:armor_overlord_spawn_egg", 31.77F, new String[]{"alterna:armor_overlord"}, new String[]{});
        add("weavecap", Category.FLORA, "alterna:weavecap_cap", 15.03F, new String[]{}, new String[]{"alterna:weavecap_log", "alterna:weavecap_wood", "alterna:weavecap_cap", "alterna:weavecap_gills", "alterna:weavecap_sprout"});
        add("lichen_grass", Category.FLORA, "alterna:lichen_grass", 14.35F, new String[]{}, new String[]{"alterna:lichen_grass", "alterna:tall_lichen_grass", "alterna:lichen_turf"});
        add("ember_cap", Category.FLORA, "alterna:ember_cap", 12.52F, new String[]{}, new String[]{"alterna:ember_cap"});
        add("violet_bush", Category.FLORA, "alterna:violet_bush", 10.70F, new String[]{}, new String[]{"alterna:violet_bush", "alterna:violet_leaves"});
        add("white_currant", Category.FLORA, "alterna:white_currant_berries", 10.70F, new String[]{}, new String[]{"alterna:white_currant_berry_bush"});
        add("star_lily", Category.FLORA, "alterna:star_lily", 14.67F, new String[]{}, new String[]{"alterna:star_lily", "alterna:star_lily_vine", "alterna:hanging_star_lily", "alterna:hanging_star_lily_plant"});
        add("canopra", Category.FLORA, "alterna:canopra_sapling", 12.20F, new String[]{}, new String[]{"alterna:canopra_log", "alterna:canopra_leaves", "alterna:canopra_sapling"});
        add("goblet_tree", Category.FLORA, "alterna:goblet_log", 13.56F, new String[]{}, new String[]{"alterna:goblet_log", "alterna:goblet_wood", "alterna:goblet_membrane"});
        add("rootshroom", Category.FLORA, "alterna:rootshroom_fungus", 13.22F, new String[]{}, new String[]{"alterna:rootshroom_stem", "alterna:rootshroom_leaves", "alterna:rootshroom_light", "alterna:rootshroom_fungus"});
        add("enoki", Category.FLORA, "alterna:enoki_mushroom", 11.66F, new String[]{}, new String[]{"alterna:enoki_mushroom", "alterna:enoki_mushroom_wall"});
        add("cloudberry", Category.FLORA, "alterna:cloud_berries", 10.34F, new String[]{}, new String[]{"alterna:cloudberry_vines", "alterna:cloudberry_vines_plant"});
        add("daze", Category.FLORA, "alterna:short_daze", 10.36F, new String[]{}, new String[]{"alterna:short_daze", "alterna:tall_daze"});
        add("wild_moss", Category.FLORA, "alterna:wild_moss_block", 10.57F, new String[]{}, new String[]{"alterna:wild_moss_block", "alterna:wild_moss_carpet", "alterna:wild_hanging_moss"});
        add("purple_sugar_cane", Category.FLORA, "alterna:purple_sugar_cane", 8.97F, new String[]{}, new String[]{"alterna:purple_sugar_cane"});
        add("vitalroot", Category.FLORA, "alterna:vitalroot", 9.21F, new String[]{}, new String[]{"alterna:vitalroot", "alterna:vitalroot_block"});
        add("ribbonfin", Category.FAUNA, "alterna:ribbonfin_spawn_egg", 14.0F, new String[]{"alterna:ribbonfin"}, new String[]{});
        add("starglider", Category.FAUNA, "alterna:starglider_spawn_egg", 14.0F, new String[]{"alterna:starglider"}, new String[]{});
        add("spinehorn", Category.FAUNA, "alterna:spinehorn_spawn_egg", 14.0F, new String[]{"alterna:spinehorn"}, new String[]{});
        add("reefback", Category.FAUNA, "alterna:reefback_spawn_egg", 30.0F, new String[]{"alterna:reefback"}, new String[]{});
        add("shadowray", Category.FAUNA, "alterna:shadowray_spawn_egg", 14.0F, new String[]{"alterna:shadowray"}, new String[]{});
        add("lanternmaw", Category.FAUNA, "alterna:lanternmaw_spawn_egg", 14.0F, new String[]{"alterna:lanternmaw"}, new String[]{});
        add("featherfin_eel", Category.FAUNA, "alterna:featherfin_eel_spawn_egg", 14.0F, new String[]{"alterna:featherfin_eel"}, new String[]{});
        add("glimmergut", Category.FAUNA, "alterna:glimmergut_spawn_egg", 22.0F, new String[]{"alterna:glimmergut"}, new String[]{});
        add("vinewyrm", Category.FAUNA, "alterna:vinewyrm_spawn_egg", 32.71F, new String[]{"alterna:vinewyrm"}, new String[]{});
        add("scuttleraft", Category.FAUNA, "alterna:scuttleraft_spawn_egg", 26.0F, new String[]{"alterna:scuttleraft"}, new String[]{});
        add("emberquill", Category.FAUNA, "alterna:emberquill_spawn_egg", 16.0F, new String[]{"alterna:emberquill"}, new String[]{"alterna:emberquill_nest"});
        add("honeypot_ant", Category.FAUNA, "alterna:honeypot_ant_spawn_egg", 16.0F, new String[]{"alterna:honeypot_ant"}, new String[]{"alterna:honeypot_nest"});
        add("rift_darter", Category.FAUNA, "alterna:rift_darter_spawn_egg", 13.0F, new String[]{"alterna:rift_darter"}, new String[]{"alterna:darter_jar"});
        add("atomic_dragonfly", Category.FAUNA, "alterna:atomic_dragonfly_spawn_egg", 16.0F, new String[]{"alterna:atomic_dragonfly"}, new String[]{"alterna:atomic_egg"});
        add("silkmaw", Category.FAUNA, "alterna:silkmaw_spawn_egg", 20.0F, new String[]{"alterna:silkmaw"}, new String[]{});
        add("cinderhusk", Category.FAUNA, "alterna:cinderhusk_spawn_egg", 17.0F, new String[]{"alterna:cinderhusk"}, new String[]{});
        add("water_strider", Category.FAUNA, "alterna:water_strider_spawn_egg", 15.0F, new String[]{"alterna:water_strider"}, new String[]{});
        add("lobster", Category.FAUNA, "alterna:lobster_spawn_egg", 13.0F, new String[]{"alterna:lobster"}, new String[]{});
        add("frondling", Category.FAUNA, "alterna:frondling_spawn_egg", 17.0F, new String[]{"alterna:frondling"}, new String[]{});
        add("rimeclaw", Category.FAUNA, "alterna:rimeclaw_spawn_egg", 24.0F, new String[]{"alterna:rimeclaw"}, new String[]{});
        add("stonelodger", Category.FAUNA, "alterna:stonelodger_spawn_egg", 18.0F, new String[]{"alterna:stonelodger"}, new String[]{});
        add("marbleback", Category.FAUNA, "alterna:marbleback_spawn_egg", 18.0F, new String[]{"alterna:marbleback"}, new String[]{});
        add("stiltcrab", Category.FAUNA, "alterna:stiltcrab_spawn_egg", 15.0F, new String[]{"alterna:stiltcrab"}, new String[]{});
        add("hermit_crab", Category.FAUNA, "alterna:hermit_crab_spawn_egg", 13.0F, new String[]{"alterna:hermit_crab"}, new String[]{});
        add("cavy", Category.FAUNA, "alterna:cavy_spawn_egg", 14.0F, new String[]{"alterna:cavy"}, new String[]{});
        add("grasshopper", Category.FAUNA, "alterna:grasshopper_spawn_egg", 13.0F, new String[]{"alterna:grasshopper", "alterna:giant_grasshopper"}, new String[]{});
        add("snail", Category.FAUNA, "alterna:snail", 12.0F, new String[]{}, new String[]{"alterna:snail"});
        add("silkback", Category.FAUNA, "alterna:silkback_spawn_egg", 20.0F, new String[]{"alterna:silkback", "alterna:silkback_spiderling"}, new String[]{"alterna:spider_cocoon", "alterna:silk_veil", "alterna:silk_block"});
        add("creamshelf", Category.FLORA, "alterna:creamshelf", 13.0F, new String[]{}, new String[]{"alterna:creamshelf", "alterna:creamshelf_block", "alterna:creamshelf_slab", "alterna:creamcap"});
        add("scuttler", Category.FAUNA, "alterna:scuttler_spawn_egg", 15.0F, new String[]{"alterna:scuttler"}, new String[]{});
        add("abyss_lily", Category.FAUNA, "alterna:abyss_lily_spawn_egg", 20.0F, new String[]{"alterna:abyss_lily"}, new String[]{});
        add("colossal_kelp", Category.FLORA, "alterna:kelp_fruit", 12.0F, new String[]{}, new String[]{"alterna:colossal_kelp", "alterna:golden_colossal_kelp", "alterna:kelp_fruit"});
    }

    private static void add(String id, Category category, String icon, float seconds, String[] entities, String[] blocks) {
        Entry e = new Entry(id, category, Identifier.parse(icon), seconds);
        BY_ID.put(id, e);
        for (String s : entities) BY_ENTITY.put(Identifier.parse(s), e);
        for (String s : blocks) BY_BLOCK.put(Identifier.parse(s), e);
    }

    private ScanEntries() {}

    public static @Nullable Entry forEntity(Identifier type) {
        return BY_ENTITY.get(type);
    }

    public static @Nullable Entry forBlock(Identifier block) {
        return BY_BLOCK.get(block);
    }

    public static Iterable<Entry> all() {
        return BY_ID.values();
    }
}
