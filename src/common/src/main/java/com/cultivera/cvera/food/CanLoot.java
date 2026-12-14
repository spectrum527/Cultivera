package com.cultivera.cvera.food;

import java.util.*;

/**
 * Pure chest-loot distribution for Cultivera cans across vanilla structures.
 *
 * <p>Every pool is filtered against the active catalog snapshot so optional-mod cans only appear
 * when their source mod and food profile are active, while custom addon cans join general supply
 * and adventure chests automatically.
 */
public final class CanLoot {
    /** Primary canned-ration pool name appended to supported vanilla chest tables. */
    public static final String PRIMARY_POOL = "cvera_canned_food";

    /** Rare delicacy/treasure pool name appended to dungeon, temple, and endgame chest tables. */
    public static final String RARE_POOL = "cvera_canned_rare";

    /** One weighted canned-food entry inside a generated chest loot pool. */
    public record Entry(String itemId, int weight, int minCount, int maxCount) {
        /** Validates item ID, weight, and stack count bounds (cans stack to 16). */
        public Entry {
            if (itemId == null || !itemId.contains(":"))
                throw new IllegalArgumentException("Invalid loot item ID: " + itemId);
            if (weight <= 0)
                throw new IllegalArgumentException("Weight must be positive: " + weight);
            if (minCount < 1 || maxCount < minCount || maxCount > 16)
                throw new IllegalArgumentException(
                        "Invalid stack range [" + minCount + ", " + maxCount + "] for " + itemId);
        }
    }

    /** One self-contained loot pool appended onto a vanilla chest table. */
    public record Pool(String name, float chance, int minRolls, int maxRolls, List<Entry> entries) {
        /** Validates pool parameters and makes an unmodifiable copy of entries. */
        public Pool {
            if (name == null || name.isBlank())
                throw new IllegalArgumentException("Pool name must not be blank");
            if (!(chance > 0f && chance <= 1f))
                throw new IllegalArgumentException("Pool chance out of range (0, 1]: " + chance);
            if (minRolls < 1 || maxRolls < minRolls)
                throw new IllegalArgumentException(
                        "Invalid roll range [" + minRolls + ", " + maxRolls + "] for " + name);
            entries = List.copyOf(entries);
        }
    }

    private record PoolSpec(
            String name,
            float chance,
            int minRolls,
            int maxRolls,
            boolean includeCustom,
            List<Entry> entries) {}

    // Vanilla cans (23)
    private static final String APPLE = can("minecraft", "apple");
    private static final String BREAD = can("minecraft", "bread");
    private static final String GOLDEN_APPLE = can("minecraft", "golden_apple");
    private static final String ENCHANTED_GOLDEN_APPLE = can("minecraft", "enchanted_golden_apple");
    private static final String COOKIE = can("minecraft", "cookie");
    private static final String MELON_SLICE = can("minecraft", "melon_slice");
    private static final String DRIED_KELP = can("minecraft", "dried_kelp");
    private static final String CARROT = can("minecraft", "carrot");
    private static final String POTATO = can("minecraft", "potato");
    private static final String BAKED_POTATO = can("minecraft", "baked_potato");
    private static final String POISONOUS_POTATO = can("minecraft", "poisonous_potato");
    private static final String GOLDEN_CARROT = can("minecraft", "golden_carrot");
    private static final String CHORUS_FRUIT = can("minecraft", "chorus_fruit");
    private static final String BEETROOT = can("minecraft", "beetroot");
    private static final String SWEET_BERRIES = can("minecraft", "sweet_berries");
    private static final String GLOW_BERRIES = can("minecraft", "glow_berries");
    private static final String COOKED_BEEF = can("minecraft", "cooked_beef");
    private static final String COOKED_PORKCHOP = can("minecraft", "cooked_porkchop");
    private static final String COOKED_MUTTON = can("minecraft", "cooked_mutton");
    private static final String COOKED_CHICKEN = can("minecraft", "cooked_chicken");
    private static final String COOKED_RABBIT = can("minecraft", "cooked_rabbit");
    private static final String COOKED_COD = can("minecraft", "cooked_cod");
    private static final String COOKED_SALMON = can("minecraft", "cooked_salmon");

    // Cultivera cans (4)
    private static final String GRAPE = can("cvera", "grape");
    private static final String CORN = can("cvera", "corn");
    private static final String ROASTED_CORN = can("cvera", "roasted_corn");
    private static final String SORGHUM_FLATBREAD = can("cvera", "sorghum_flatbread");

    // Farmer's Delight cans (18)
    private static final String FD_CABBAGE = can("farmersdelight", "cabbage");
    private static final String FD_TOMATO = can("farmersdelight", "tomato");
    private static final String FD_ONION = can("farmersdelight", "onion");
    private static final String FD_TOMATO_SAUCE = can("farmersdelight", "tomato_sauce");
    private static final String FD_WHEAT_DOUGH = can("farmersdelight", "wheat_dough");
    private static final String FD_RAW_PASTA = can("farmersdelight", "raw_pasta");
    private static final String FD_PUMPKIN_SLICE = can("farmersdelight", "pumpkin_slice");
    private static final String FD_CABBAGE_LEAF = can("farmersdelight", "cabbage_leaf");
    private static final String FD_SWEET_BERRY_COOKIE = can("farmersdelight", "sweet_berry_cookie");
    private static final String FD_MELON_POPSICLE = can("farmersdelight", "melon_popsicle");
    private static final String FD_COOKED_RICE = can("farmersdelight", "cooked_rice");
    private static final String FD_BEEF_PATTY = can("farmersdelight", "beef_patty");
    private static final String FD_COOKED_CHICKEN_CUTS =
            can("farmersdelight", "cooked_chicken_cuts");
    private static final String FD_COOKED_BACON = can("farmersdelight", "cooked_bacon");
    private static final String FD_COOKED_COD_SLICE = can("farmersdelight", "cooked_cod_slice");
    private static final String FD_COOKED_SALMON_SLICE =
            can("farmersdelight", "cooked_salmon_slice");
    private static final String FD_COOKED_MUTTON_CHOPS =
            can("farmersdelight", "cooked_mutton_chops");
    private static final String FD_SMOKED_HAM = can("farmersdelight", "smoked_ham");

    // Kaleidoscope Cookery cans (21)
    private static final String KC_TOMATO = can("kaleidoscope_cookery", "tomato");
    private static final String KC_LETTUCE = can("kaleidoscope_cookery", "lettuce");
    private static final String KC_RED_CHILI = can("kaleidoscope_cookery", "red_chili");
    private static final String KC_GREEN_CHILI = can("kaleidoscope_cookery", "green_chili");
    private static final String KC_GLOW_BERRY_SKEWER =
            can("kaleidoscope_cookery", "glow_berry_skewer");
    private static final String KC_SWEET_BERRY_SKEWER =
            can("kaleidoscope_cookery", "sweet_berry_skewer");
    private static final String KC_CHORUS_FRUIT_SKEWER =
            can("kaleidoscope_cookery", "chorus_fruit_skewer");
    private static final String KC_APPLE_SKEWER = can("kaleidoscope_cookery", "apple_skewer");
    private static final String KC_CANDIED_GLOW_BERRY_SKEWER =
            can("kaleidoscope_cookery", "candied_glow_berry_skewer");
    private static final String KC_CANDIED_SWEET_BERRY_SKEWER =
            can("kaleidoscope_cookery", "candied_sweet_berry_skewer");
    private static final String KC_CANDIED_CHORUS_FRUIT_SKEWER =
            can("kaleidoscope_cookery", "candied_chorus_fruit_skewer");
    private static final String KC_CANDIED_APPLE_SKEWER =
            can("kaleidoscope_cookery", "candied_apple_skewer");
    private static final String KC_MANTOU = can("kaleidoscope_cookery", "mantou");
    private static final String KC_STICKY_RICE_CAKE =
            can("kaleidoscope_cookery", "sticky_rice_cake");
    private static final String KC_ZONGZI = can("kaleidoscope_cookery", "zongzi");
    private static final String KC_COOKED_RICE = can("kaleidoscope_cookery", "cooked_rice");
    private static final String KC_COOKED_LAMB_CHOPS =
            can("kaleidoscope_cookery", "cooked_lamb_chops");
    private static final String KC_COOKED_COW_OFFAL =
            can("kaleidoscope_cookery", "cooked_cow_offal");
    private static final String KC_COOKED_PORK_BELLY =
            can("kaleidoscope_cookery", "cooked_pork_belly");
    private static final String KC_COOKED_CUT_SMALL_MEATS =
            can("kaleidoscope_cookery", "cooked_cut_small_meats");
    private static final String KC_COOKED_MEATBALL = can("kaleidoscope_cookery", "cooked_meatball");

    // Kaleidoscope Tavern cans (4)
    private static final String KT_GRAPE = can("kaleidoscope_tavern", "grape");
    private static final String KT_ICE_GRAPE = can("kaleidoscope_tavern", "ice_grape");
    private static final String KT_GREEN_GRAPE = can("kaleidoscope_tavern", "green_grape");
    private static final String KT_GOLD_GRAPE = can("kaleidoscope_tavern", "gold_grape");

    private static final Map<String, List<PoolSpec>> TABLES;
    private static final Set<String> KNOWN_CANS;

    static {
        var map = new LinkedHashMap<String, List<PoolSpec>>();

        // Starter bonus chest
        chest(
                map,
                "spawn_bonus_chest",
                primary(
                        0.80f,
                        1,
                        2,
                        true,
                        e(BREAD, 10, 1, 2),
                        e(APPLE, 10, 1, 2),
                        e(CARROT, 8, 1, 2),
                        e(POTATO, 7, 1, 2),
                        e(BAKED_POTATO, 8, 1, 2),
                        e(COOKIE, 6, 1, 2),
                        e(MELON_SLICE, 6, 1, 2),
                        e(BEETROOT, 6, 1, 2),
                        e(CORN, 7, 1, 2),
                        e(ROASTED_CORN, 8, 1, 2),
                        e(SORGHUM_FLATBREAD, 8, 1, 2),
                        e(GRAPE, 7, 1, 2),
                        e(FD_CABBAGE, 7, 1, 2),
                        e(FD_CABBAGE_LEAF, 6, 1, 2),
                        e(FD_TOMATO, 7, 1, 2),
                        e(FD_ONION, 6, 1, 2),
                        e(FD_COOKED_RICE, 7, 1, 2),
                        e(KC_TOMATO, 6, 1, 2),
                        e(KC_LETTUCE, 6, 1, 2),
                        e(KC_MANTOU, 8, 1, 2),
                        e(KC_COOKED_RICE, 7, 1, 2),
                        e(KT_GRAPE, 6, 1, 2),
                        e(KT_GREEN_GRAPE, 6, 1, 2)));

        // Village houses
        chest(
                map,
                "village/village_plains_house",
                primary(
                        0.65f,
                        1,
                        2,
                        true,
                        e(BREAD, 10, 1, 2),
                        e(APPLE, 9, 1, 2),
                        e(CARROT, 8, 1, 2),
                        e(POTATO, 7, 1, 2),
                        e(BAKED_POTATO, 8, 1, 2),
                        e(COOKIE, 6, 1, 2),
                        e(CORN, 8, 1, 2),
                        e(ROASTED_CORN, 9, 1, 2),
                        e(GRAPE, 8, 1, 2),
                        e(FD_CABBAGE, 8, 1, 2),
                        e(FD_CABBAGE_LEAF, 6, 1, 2),
                        e(FD_TOMATO, 8, 1, 2),
                        e(FD_ONION, 7, 1, 2),
                        e(FD_TOMATO_SAUCE, 6, 1, 2),
                        e(FD_WHEAT_DOUGH, 3, 1, 1),
                        e(FD_RAW_PASTA, 3, 1, 1),
                        e(FD_PUMPKIN_SLICE, 6, 1, 2),
                        e(FD_COOKED_RICE, 8, 1, 2),
                        e(KC_TOMATO, 7, 1, 2),
                        e(KC_LETTUCE, 7, 1, 2),
                        e(KC_APPLE_SKEWER, 5, 1, 2),
                        e(KC_MANTOU, 9, 1, 2),
                        e(KC_STICKY_RICE_CAKE, 5, 1, 2),
                        e(KC_ZONGZI, 4, 1, 1),
                        e(KC_COOKED_RICE, 7, 1, 2),
                        e(KT_GRAPE, 7, 1, 2),
                        e(KT_GREEN_GRAPE, 7, 1, 2)));

        chest(
                map,
                "village/village_savanna_house",
                primary(
                        0.65f,
                        1,
                        2,
                        true,
                        e(SORGHUM_FLATBREAD, 12, 1, 2),
                        e(BREAD, 9, 1, 2),
                        e(MELON_SLICE, 9, 1, 2),
                        e(CORN, 9, 1, 2),
                        e(ROASTED_CORN, 10, 1, 2),
                        e(CARROT, 7, 1, 2),
                        e(BAKED_POTATO, 7, 1, 2),
                        e(GRAPE, 6, 1, 2),
                        e(FD_TOMATO, 8, 1, 2),
                        e(FD_ONION, 7, 1, 2),
                        e(FD_PUMPKIN_SLICE, 6, 1, 2),
                        e(FD_MELON_POPSICLE, 6, 1, 2),
                        e(FD_COOKED_RICE, 7, 1, 2),
                        e(KC_TOMATO, 8, 1, 2),
                        e(KC_RED_CHILI, 3, 1, 1),
                        e(KC_GREEN_CHILI, 3, 1, 1),
                        e(KC_MANTOU, 8, 1, 2),
                        e(KC_COOKED_RICE, 7, 1, 2),
                        e(KT_GRAPE, 7, 1, 2),
                        e(KT_GREEN_GRAPE, 7, 1, 2)));

        chest(
                map,
                "village/village_desert_house",
                primary(
                        0.65f,
                        1,
                        2,
                        true,
                        e(BREAD, 10, 1, 2),
                        e(SORGHUM_FLATBREAD, 12, 1, 2),
                        e(MELON_SLICE, 8, 1, 2),
                        e(BAKED_POTATO, 7, 1, 2),
                        e(CARROT, 7, 1, 2),
                        e(DRIED_KELP, 6, 1, 2),
                        e(ROASTED_CORN, 8, 1, 2),
                        e(COOKED_RABBIT, 6, 1, 2),
                        e(FD_MELON_POPSICLE, 8, 1, 2),
                        e(FD_TOMATO, 7, 1, 2),
                        e(FD_ONION, 6, 1, 2),
                        e(FD_COOKED_RICE, 7, 1, 2),
                        e(KC_TOMATO, 7, 1, 2),
                        e(KC_RED_CHILI, 3, 1, 1),
                        e(KC_GREEN_CHILI, 3, 1, 1),
                        e(KC_MANTOU, 8, 1, 2),
                        e(KC_STICKY_RICE_CAKE, 6, 1, 2),
                        e(KT_GRAPE, 6, 1, 2),
                        e(KT_GREEN_GRAPE, 6, 1, 2)));

        chest(
                map,
                "village/village_snowy_house",
                primary(
                        0.65f,
                        1,
                        2,
                        true,
                        e(BAKED_POTATO, 10, 1, 2),
                        e(BREAD, 9, 1, 2),
                        e(BEETROOT, 9, 1, 2),
                        e(CARROT, 8, 1, 2),
                        e(SWEET_BERRIES, 8, 1, 2),
                        e(COOKED_COD, 7, 1, 2),
                        e(COOKED_SALMON, 7, 1, 2),
                        e(COOKED_MUTTON, 6, 1, 2),
                        e(FD_CABBAGE, 8, 1, 2),
                        e(FD_ONION, 8, 1, 2),
                        e(FD_SWEET_BERRY_COOKIE, 7, 1, 2),
                        e(FD_COOKED_RICE, 7, 1, 2),
                        e(FD_COOKED_MUTTON_CHOPS, 6, 1, 2),
                        e(KC_SWEET_BERRY_SKEWER, 6, 1, 2),
                        e(KC_MANTOU, 8, 1, 2),
                        e(KC_ZONGZI, 4, 1, 1),
                        e(KC_COOKED_RICE, 7, 1, 2),
                        e(KC_COOKED_LAMB_CHOPS, 6, 1, 2),
                        e(KT_ICE_GRAPE, 9, 1, 2)));

        chest(
                map,
                "village/village_taiga_house",
                primary(
                        0.65f,
                        1,
                        2,
                        true,
                        e(SWEET_BERRIES, 10, 1, 2),
                        e(BREAD, 9, 1, 2),
                        e(BAKED_POTATO, 9, 1, 2),
                        e(POTATO, 8, 1, 2),
                        e(BEETROOT, 8, 1, 2),
                        e(COOKED_SALMON, 8, 1, 2),
                        e(COOKED_RABBIT, 7, 1, 2),
                        e(FD_SWEET_BERRY_COOKIE, 8, 1, 2),
                        e(FD_CABBAGE, 7, 1, 2),
                        e(FD_ONION, 7, 1, 2),
                        e(FD_PUMPKIN_SLICE, 7, 1, 2),
                        e(FD_COOKED_SALMON_SLICE, 7, 1, 2),
                        e(KC_SWEET_BERRY_SKEWER, 7, 1, 2),
                        e(KC_CANDIED_SWEET_BERRY_SKEWER, 3, 1, 1),
                        e(KC_MANTOU, 8, 1, 2),
                        e(KC_ZONGZI, 4, 1, 1),
                        e(KT_ICE_GRAPE, 8, 1, 2),
                        e(KT_GRAPE, 6, 1, 2)));

        // Village specialist shops
        chest(
                map,
                "village/village_butcher",
                primary(
                        0.80f,
                        1,
                        2,
                        false,
                        e(COOKED_BEEF, 10, 1, 3),
                        e(COOKED_PORKCHOP, 10, 1, 3),
                        e(COOKED_MUTTON, 9, 1, 3),
                        e(COOKED_CHICKEN, 9, 1, 3),
                        e(COOKED_RABBIT, 7, 1, 2),
                        e(FD_BEEF_PATTY, 9, 1, 3),
                        e(FD_COOKED_CHICKEN_CUTS, 8, 1, 3),
                        e(FD_COOKED_BACON, 9, 1, 3),
                        e(FD_COOKED_MUTTON_CHOPS, 8, 1, 3),
                        e(FD_SMOKED_HAM, 4, 1, 1),
                        e(KC_COOKED_LAMB_CHOPS, 8, 1, 2),
                        e(KC_COOKED_COW_OFFAL, 8, 1, 2),
                        e(KC_COOKED_PORK_BELLY, 8, 1, 2),
                        e(KC_COOKED_CUT_SMALL_MEATS, 8, 1, 3),
                        e(KC_COOKED_MEATBALL, 7, 1, 2)));

        chest(
                map,
                "village/village_fisher",
                primary(
                        0.80f,
                        1,
                        2,
                        false,
                        e(COOKED_COD, 12, 1, 3),
                        e(COOKED_SALMON, 12, 1, 3),
                        e(DRIED_KELP, 10, 1, 3),
                        e(BREAD, 6, 1, 2),
                        e(BAKED_POTATO, 6, 1, 2),
                        e(FD_COOKED_COD_SLICE, 11, 1, 3),
                        e(FD_COOKED_SALMON_SLICE, 11, 1, 3),
                        e(FD_COOKED_RICE, 6, 1, 2),
                        e(KC_COOKED_RICE, 6, 1, 2)));

        chest(
                map,
                "village/village_shepherd",
                primary(
                        0.55f,
                        1,
                        2,
                        false,
                        e(COOKED_MUTTON, 10, 1, 2),
                        e(BREAD, 9, 1, 2),
                        e(APPLE, 8, 1, 2),
                        e(CARROT, 7, 1, 2),
                        e(ROASTED_CORN, 8, 1, 2),
                        e(SORGHUM_FLATBREAD, 8, 1, 2),
                        e(FD_COOKED_MUTTON_CHOPS, 9, 1, 2),
                        e(FD_CABBAGE, 7, 1, 2),
                        e(KC_COOKED_LAMB_CHOPS, 9, 1, 2),
                        e(KC_MANTOU, 7, 1, 2)));

        chest(
                map,
                "village/village_tannery",
                primary(
                        0.55f,
                        1,
                        2,
                        false,
                        e(COOKED_BEEF, 10, 1, 2),
                        e(COOKED_RABBIT, 7, 1, 2),
                        e(BREAD, 8, 1, 2),
                        e(BAKED_POTATO, 8, 1, 2),
                        e(ROASTED_CORN, 7, 1, 2),
                        e(FD_BEEF_PATTY, 9, 1, 2),
                        e(FD_COOKED_BACON, 7, 1, 2),
                        e(KC_COOKED_COW_OFFAL, 8, 1, 2),
                        e(KC_COOKED_CUT_SMALL_MEATS, 7, 1, 2),
                        e(KC_MANTOU, 6, 1, 2)));

        chest(
                map,
                "village/village_temple",
                primary(
                        0.55f,
                        1,
                        1,
                        false,
                        e(APPLE, 10, 1, 2),
                        e(BREAD, 10, 1, 2),
                        e(GRAPE, 9, 1, 2),
                        e(COOKIE, 7, 1, 2),
                        e(MELON_SLICE, 7, 1, 2),
                        e(FD_TOMATO_SAUCE, 6, 1, 2),
                        e(FD_COOKED_RICE, 7, 1, 2),
                        e(FD_SWEET_BERRY_COOKIE, 7, 1, 2),
                        e(KC_APPLE_SKEWER, 7, 1, 2),
                        e(KC_STICKY_RICE_CAKE, 7, 1, 2),
                        e(KC_ZONGZI, 6, 1, 1),
                        e(KT_GRAPE, 8, 1, 2),
                        e(KT_GREEN_GRAPE, 7, 1, 2)),
                rare(
                        0.10f,
                        e(GOLDEN_CARROT, 8, 1, 1),
                        e(GOLDEN_APPLE, 4, 1, 1),
                        e(KT_GOLD_GRAPE, 6, 1, 1),
                        e(KC_CANDIED_APPLE_SKEWER, 4, 1, 1)));

        // Village craftsman workshops
        var craftsmanPool =
                primary(
                        0.40f,
                        1,
                        1,
                        false,
                        e(BREAD, 10, 1, 2),
                        e(BAKED_POTATO, 9, 1, 2),
                        e(APPLE, 8, 1, 2),
                        e(COOKIE, 6, 1, 2),
                        e(ROASTED_CORN, 9, 1, 2),
                        e(SORGHUM_FLATBREAD, 8, 1, 2),
                        e(COOKED_BEEF, 7, 1, 2),
                        e(COOKED_PORKCHOP, 7, 1, 2),
                        e(COOKED_CHICKEN, 7, 1, 2),
                        e(FD_BEEF_PATTY, 7, 1, 2),
                        e(FD_COOKED_BACON, 7, 1, 2),
                        e(FD_COOKED_RICE, 7, 1, 2),
                        e(FD_WHEAT_DOUGH, 3, 1, 1),
                        e(FD_RAW_PASTA, 3, 1, 1),
                        e(KC_MANTOU, 8, 1, 2),
                        e(KC_COOKED_PORK_BELLY, 6, 1, 2),
                        e(KC_COOKED_MEATBALL, 6, 1, 2),
                        e(KC_COOKED_CUT_SMALL_MEATS, 6, 1, 2),
                        e(KC_LETTUCE, 5, 1, 2));
        for (String shop :
                List.of(
                        "village/village_armorer",
                        "village/village_cartographer",
                        "village/village_fletcher",
                        "village/village_mason",
                        "village/village_toolsmith",
                        "village/village_weaponsmith")) {
            chest(map, shop, craftsmanPool);
        }

        // Shipwrecks, underwater ruins, and buried treasure
        chest(
                map,
                "shipwreck_supply",
                primary(
                        0.85f,
                        1,
                        3,
                        true,
                        e(DRIED_KELP, 10, 1, 3),
                        e(COOKED_COD, 10, 1, 2),
                        e(COOKED_SALMON, 9, 1, 2),
                        e(BREAD, 10, 1, 3),
                        e(POTATO, 8, 1, 2),
                        e(BAKED_POTATO, 9, 1, 2),
                        e(CARROT, 8, 1, 2),
                        e(BEETROOT, 7, 1, 2),
                        e(APPLE, 7, 1, 2),
                        e(COOKIE, 6, 1, 2),
                        e(POISONOUS_POTATO, 3, 1, 1),
                        e(ROASTED_CORN, 8, 1, 2),
                        e(SORGHUM_FLATBREAD, 9, 1, 2),
                        e(GRAPE, 6, 1, 2),
                        e(FD_COOKED_COD_SLICE, 9, 1, 2),
                        e(FD_COOKED_SALMON_SLICE, 8, 1, 2),
                        e(FD_CABBAGE, 8, 1, 2),
                        e(FD_CABBAGE_LEAF, 6, 1, 2),
                        e(FD_ONION, 8, 1, 2),
                        e(FD_TOMATO, 7, 1, 2),
                        e(FD_TOMATO_SAUCE, 7, 1, 2),
                        e(FD_WHEAT_DOUGH, 3, 1, 1),
                        e(FD_RAW_PASTA, 3, 1, 1),
                        e(FD_COOKED_RICE, 8, 1, 2),
                        e(FD_COOKED_BACON, 7, 1, 2),
                        e(KC_TOMATO, 6, 1, 2),
                        e(KC_LETTUCE, 6, 1, 2),
                        e(KC_MANTOU, 8, 1, 2),
                        e(KC_COOKED_RICE, 8, 1, 2),
                        e(KC_ZONGZI, 4, 1, 1),
                        e(KC_COOKED_PORK_BELLY, 6, 1, 2),
                        e(KC_COOKED_CUT_SMALL_MEATS, 6, 1, 2),
                        e(KT_GRAPE, 6, 1, 2),
                        e(KT_GREEN_GRAPE, 6, 1, 2)));

        chest(
                map,
                "shipwreck_map",
                primary(
                        0.45f,
                        1,
                        1,
                        false,
                        e(DRIED_KELP, 9, 1, 2),
                        e(COOKED_COD, 9, 1, 2),
                        e(COOKED_SALMON, 8, 1, 2),
                        e(BREAD, 9, 1, 2),
                        e(BAKED_POTATO, 7, 1, 2),
                        e(SORGHUM_FLATBREAD, 7, 1, 2),
                        e(FD_COOKED_COD_SLICE, 8, 1, 2),
                        e(FD_COOKED_SALMON_SLICE, 7, 1, 2),
                        e(KC_MANTOU, 7, 1, 2)));

        chest(
                map,
                "shipwreck_treasure",
                primary(
                        0.65f,
                        1,
                        2,
                        false,
                        e(COOKED_SALMON, 10, 1, 2),
                        e(COOKED_COD, 9, 1, 2),
                        e(COOKED_BEEF, 9, 1, 2),
                        e(COOKED_PORKCHOP, 9, 1, 2),
                        e(DRIED_KELP, 7, 1, 2),
                        e(BREAD, 7, 1, 2),
                        e(GRAPE, 6, 1, 2),
                        e(FD_COOKED_SALMON_SLICE, 8, 1, 2),
                        e(FD_COOKED_COD_SLICE, 8, 1, 2),
                        e(FD_SMOKED_HAM, 6, 1, 1),
                        e(FD_COOKED_RICE, 7, 1, 2),
                        e(KC_ZONGZI, 6, 1, 1),
                        e(KC_STICKY_RICE_CAKE, 6, 1, 2),
                        e(KC_COOKED_MEATBALL, 7, 1, 2),
                        e(KT_GRAPE, 6, 1, 2),
                        e(KT_GREEN_GRAPE, 6, 1, 2)),
                rare(
                        0.16f,
                        e(GOLDEN_CARROT, 10, 1, 1),
                        e(GOLDEN_APPLE, 5, 1, 1),
                        e(KT_GOLD_GRAPE, 8, 1, 1),
                        e(KC_CANDIED_APPLE_SKEWER, 4, 1, 1),
                        e(KC_CANDIED_SWEET_BERRY_SKEWER, 4, 1, 1)));

        var ruinEntries =
                List.of(
                        e(DRIED_KELP, 11, 1, 2),
                        e(COOKED_COD, 10, 1, 2),
                        e(COOKED_SALMON, 10, 1, 2),
                        e(BREAD, 8, 1, 2),
                        e(BAKED_POTATO, 7, 1, 2),
                        e(CARROT, 7, 1, 2),
                        e(FD_COOKED_COD_SLICE, 9, 1, 2),
                        e(FD_COOKED_SALMON_SLICE, 9, 1, 2),
                        e(FD_CABBAGE, 6, 1, 2),
                        e(FD_COOKED_RICE, 7, 1, 2),
                        e(KC_MANTOU, 7, 1, 2),
                        e(KC_STICKY_RICE_CAKE, 6, 1, 2),
                        e(KC_COOKED_RICE, 7, 1, 2),
                        e(KT_ICE_GRAPE, 6, 1, 2),
                        e(KT_GREEN_GRAPE, 6, 1, 2));
        chest(
                map,
                "underwater_ruin_small",
                new PoolSpec(PRIMARY_POOL, 0.55f, 1, 1, false, ruinEntries));
        chest(
                map,
                "underwater_ruin_big",
                new PoolSpec(PRIMARY_POOL, 0.65f, 1, 2, false, ruinEntries),
                rare(
                        0.10f,
                        e(GOLDEN_CARROT, 9, 1, 1),
                        e(GOLDEN_APPLE, 4, 1, 1),
                        e(KT_GOLD_GRAPE, 7, 1, 1)));

        chest(
                map,
                "buried_treasure",
                primary(
                        0.75f,
                        1,
                        2,
                        false,
                        e(COOKED_COD, 10, 1, 2),
                        e(COOKED_SALMON, 10, 1, 2),
                        e(COOKED_BEEF, 9, 1, 2),
                        e(COOKED_PORKCHOP, 9, 1, 2),
                        e(DRIED_KELP, 7, 1, 2),
                        e(ROASTED_CORN, 7, 1, 2),
                        e(SORGHUM_FLATBREAD, 7, 1, 2),
                        e(FD_SMOKED_HAM, 7, 1, 1),
                        e(FD_COOKED_SALMON_SLICE, 8, 1, 2),
                        e(FD_COOKED_COD_SLICE, 8, 1, 2),
                        e(KC_COOKED_MEATBALL, 7, 1, 2),
                        e(KC_ZONGZI, 6, 1, 1),
                        e(KC_STICKY_RICE_CAKE, 6, 1, 2)),
                rare(
                        0.20f,
                        e(GOLDEN_CARROT, 10, 1, 2),
                        e(GOLDEN_APPLE, 6, 1, 1),
                        e(KT_GOLD_GRAPE, 8, 1, 1),
                        e(KC_CANDIED_APPLE_SKEWER, 5, 1, 1),
                        e(KC_CANDIED_GLOW_BERRY_SKEWER, 4, 1, 1)));

        // Underground and Deep Dark
        chest(
                map,
                "abandoned_mineshaft",
                primary(
                        0.70f,
                        1,
                        2,
                        true,
                        e(BREAD, 10, 1, 2),
                        e(BAKED_POTATO, 10, 1, 2),
                        e(COOKED_BEEF, 9, 1, 2),
                        e(COOKED_PORKCHOP, 9, 1, 2),
                        e(COOKED_CHICKEN, 8, 1, 2),
                        e(GLOW_BERRIES, 10, 1, 2),
                        e(APPLE, 7, 1, 2),
                        e(ROASTED_CORN, 8, 1, 2),
                        e(SORGHUM_FLATBREAD, 8, 1, 2),
                        e(POISONOUS_POTATO, 3, 1, 1),
                        e(FD_BEEF_PATTY, 8, 1, 2),
                        e(FD_COOKED_BACON, 8, 1, 2),
                        e(FD_COOKED_RICE, 8, 1, 2),
                        e(FD_TOMATO_SAUCE, 6, 1, 2),
                        e(FD_ONION, 6, 1, 2),
                        e(FD_CABBAGE, 6, 1, 2),
                        e(FD_SMOKED_HAM, 4, 1, 1),
                        e(KC_GLOW_BERRY_SKEWER, 8, 1, 2),
                        e(KC_MANTOU, 8, 1, 2),
                        e(KC_COOKED_PORK_BELLY, 7, 1, 2),
                        e(KC_COOKED_MEATBALL, 7, 1, 2),
                        e(KC_COOKED_COW_OFFAL, 6, 1, 2),
                        e(KC_RED_CHILI, 3, 1, 1),
                        e(KC_GREEN_CHILI, 3, 1, 1),
                        e(KT_GRAPE, 6, 1, 2),
                        e(KT_ICE_GRAPE, 6, 1, 2)),
                rare(
                        0.12f,
                        e(GOLDEN_CARROT, 12, 1, 1),
                        e(GOLDEN_APPLE, 6, 1, 1),
                        e(ENCHANTED_GOLDEN_APPLE, 1, 1, 1),
                        e(KT_GOLD_GRAPE, 6, 1, 1),
                        e(KC_CANDIED_GLOW_BERRY_SKEWER, 6, 1, 1)));

        chest(
                map,
                "simple_dungeon",
                primary(
                        0.70f,
                        1,
                        2,
                        true,
                        e(BREAD, 10, 1, 2),
                        e(COOKED_BEEF, 9, 1, 2),
                        e(COOKED_PORKCHOP, 9, 1, 2),
                        e(COOKED_MUTTON, 8, 1, 2),
                        e(COOKED_CHICKEN, 8, 1, 2),
                        e(COOKED_RABBIT, 7, 1, 2),
                        e(APPLE, 8, 1, 2),
                        e(BAKED_POTATO, 9, 1, 2),
                        e(GLOW_BERRIES, 7, 1, 2),
                        e(POISONOUS_POTATO, 3, 1, 1),
                        e(ROASTED_CORN, 8, 1, 2),
                        e(SORGHUM_FLATBREAD, 7, 1, 2),
                        e(FD_BEEF_PATTY, 8, 1, 2),
                        e(FD_COOKED_BACON, 8, 1, 2),
                        e(FD_COOKED_CHICKEN_CUTS, 7, 1, 2),
                        e(FD_COOKED_MUTTON_CHOPS, 7, 1, 2),
                        e(FD_SMOKED_HAM, 5, 1, 1),
                        e(FD_COOKED_RICE, 7, 1, 2),
                        e(FD_TOMATO_SAUCE, 6, 1, 2),
                        e(KC_COOKED_MEATBALL, 8, 1, 2),
                        e(KC_COOKED_PORK_BELLY, 7, 1, 2),
                        e(KC_COOKED_LAMB_CHOPS, 7, 1, 2),
                        e(KC_COOKED_CUT_SMALL_MEATS, 7, 1, 2),
                        e(KC_ZONGZI, 5, 1, 1),
                        e(KC_MANTOU, 7, 1, 2)),
                rare(
                        0.14f,
                        e(GOLDEN_CARROT, 12, 1, 1),
                        e(GOLDEN_APPLE, 7, 1, 1),
                        e(ENCHANTED_GOLDEN_APPLE, 1, 1, 1),
                        e(KT_GOLD_GRAPE, 6, 1, 1),
                        e(KC_CANDIED_APPLE_SKEWER, 5, 1, 1)));

        chest(
                map,
                "ancient_city_ice_box",
                primary(
                        0.85f,
                        1,
                        3,
                        true,
                        e(GLOW_BERRIES, 10, 1, 2),
                        e(BAKED_POTATO, 9, 1, 2),
                        e(COOKED_BEEF, 9, 1, 2),
                        e(COOKED_PORKCHOP, 9, 1, 2),
                        e(COOKED_SALMON, 9, 1, 2),
                        e(COOKED_COD, 8, 1, 2),
                        e(APPLE, 8, 1, 2),
                        e(MELON_SLICE, 7, 1, 2),
                        e(SWEET_BERRIES, 8, 1, 2),
                        e(FD_MELON_POPSICLE, 9, 1, 2),
                        e(FD_COOKED_RICE, 8, 1, 2),
                        e(FD_SMOKED_HAM, 6, 1, 1),
                        e(FD_COOKED_SALMON_SLICE, 8, 1, 2),
                        e(FD_SWEET_BERRY_COOKIE, 7, 1, 2),
                        e(KC_GLOW_BERRY_SKEWER, 8, 1, 2),
                        e(KC_SWEET_BERRY_SKEWER, 7, 1, 2),
                        e(KC_APPLE_SKEWER, 7, 1, 2),
                        e(KC_ZONGZI, 6, 1, 1),
                        e(KC_STICKY_RICE_CAKE, 7, 1, 2),
                        e(KT_ICE_GRAPE, 10, 1, 2)),
                rare(
                        0.18f,
                        e(GOLDEN_CARROT, 12, 1, 2),
                        e(GOLDEN_APPLE, 6, 1, 1),
                        e(KT_GOLD_GRAPE, 7, 1, 1),
                        e(KC_CANDIED_GLOW_BERRY_SKEWER, 8, 1, 1),
                        e(KC_CANDIED_SWEET_BERRY_SKEWER, 6, 1, 1),
                        e(KC_CANDIED_APPLE_SKEWER, 6, 1, 1)));

        chest(
                map,
                "ancient_city",
                primary(
                        0.65f,
                        1,
                        2,
                        false,
                        e(GLOW_BERRIES, 10, 1, 2),
                        e(COOKED_BEEF, 10, 1, 2),
                        e(COOKED_PORKCHOP, 10, 1, 2),
                        e(BAKED_POTATO, 8, 1, 2),
                        e(ROASTED_CORN, 7, 1, 2),
                        e(SORGHUM_FLATBREAD, 7, 1, 2),
                        e(FD_SMOKED_HAM, 7, 1, 1),
                        e(FD_BEEF_PATTY, 8, 1, 2),
                        e(FD_COOKED_RICE, 7, 1, 2),
                        e(KC_GLOW_BERRY_SKEWER, 9, 1, 2),
                        e(KC_ZONGZI, 6, 1, 1),
                        e(KC_COOKED_MEATBALL, 7, 1, 2),
                        e(KT_ICE_GRAPE, 7, 1, 2)),
                rare(
                        0.20f,
                        e(GOLDEN_CARROT, 12, 1, 2),
                        e(GOLDEN_APPLE, 8, 1, 1),
                        e(ENCHANTED_GOLDEN_APPLE, 1, 1, 1),
                        e(KT_GOLD_GRAPE, 7, 1, 1),
                        e(KC_CANDIED_GLOW_BERRY_SKEWER, 7, 1, 1),
                        e(KC_CANDIED_APPLE_SKEWER, 5, 1, 1)));

        // Wilderness structures
        chest(
                map,
                "igloo_chest",
                primary(
                        0.75f,
                        1,
                        2,
                        false,
                        e(COOKED_SALMON, 10, 1, 2),
                        e(COOKED_COD, 9, 1, 2),
                        e(BAKED_POTATO, 9, 1, 2),
                        e(BREAD, 8, 1, 2),
                        e(SWEET_BERRIES, 9, 1, 2),
                        e(COOKED_MUTTON, 8, 1, 2),
                        e(COOKED_RABBIT, 7, 1, 2),
                        e(FD_COOKED_SALMON_SLICE, 9, 1, 2),
                        e(FD_COOKED_COD_SLICE, 8, 1, 2),
                        e(FD_SWEET_BERRY_COOKIE, 7, 1, 2),
                        e(FD_CABBAGE, 7, 1, 2),
                        e(FD_ONION, 7, 1, 2),
                        e(KC_SWEET_BERRY_SKEWER, 8, 1, 2),
                        e(KC_MANTOU, 7, 1, 2),
                        e(KC_ZONGZI, 5, 1, 1),
                        e(KC_COOKED_LAMB_CHOPS, 8, 1, 2),
                        e(KT_ICE_GRAPE, 10, 1, 2)),
                rare(
                        0.16f,
                        e(GOLDEN_APPLE, 10, 1, 1),
                        e(GOLDEN_CARROT, 8, 1, 1),
                        e(KC_CANDIED_SWEET_BERRY_SKEWER, 6, 1, 1)));

        chest(
                map,
                "pillager_outpost",
                primary(
                        0.70f,
                        1,
                        2,
                        true,
                        e(BREAD, 10, 1, 2),
                        e(COOKED_BEEF, 10, 1, 2),
                        e(COOKED_PORKCHOP, 10, 1, 2),
                        e(COOKED_MUTTON, 9, 1, 2),
                        e(COOKED_CHICKEN, 9, 1, 2),
                        e(BAKED_POTATO, 8, 1, 2),
                        e(CARROT, 8, 1, 2),
                        e(POTATO, 7, 1, 2),
                        e(ROASTED_CORN, 9, 1, 2),
                        e(SORGHUM_FLATBREAD, 8, 1, 2),
                        e(FD_BEEF_PATTY, 9, 1, 2),
                        e(FD_COOKED_BACON, 9, 1, 2),
                        e(FD_COOKED_CHICKEN_CUTS, 8, 1, 2),
                        e(FD_COOKED_MUTTON_CHOPS, 8, 1, 2),
                        e(FD_SMOKED_HAM, 5, 1, 1),
                        e(FD_ONION, 6, 1, 2),
                        e(FD_CABBAGE, 6, 1, 2),
                        e(KC_COOKED_PORK_BELLY, 8, 1, 2),
                        e(KC_COOKED_LAMB_CHOPS, 8, 1, 2),
                        e(KC_COOKED_CUT_SMALL_MEATS, 8, 1, 2),
                        e(KC_COOKED_MEATBALL, 8, 1, 2),
                        e(KC_COOKED_COW_OFFAL, 7, 1, 2),
                        e(KC_RED_CHILI, 3, 1, 1),
                        e(KC_GREEN_CHILI, 3, 1, 1),
                        e(KC_MANTOU, 7, 1, 2)));

        chest(
                map,
                "woodland_mansion",
                primary(
                        0.70f,
                        1,
                        2,
                        true,
                        e(COOKED_BEEF, 10, 1, 2),
                        e(COOKED_PORKCHOP, 10, 1, 2),
                        e(COOKED_MUTTON, 8, 1, 2),
                        e(COOKED_CHICKEN, 8, 1, 2),
                        e(COOKED_RABBIT, 7, 1, 2),
                        e(APPLE, 8, 1, 2),
                        e(BREAD, 8, 1, 2),
                        e(COOKIE, 7, 1, 2),
                        e(MELON_SLICE, 7, 1, 2),
                        e(GRAPE, 8, 1, 2),
                        e(POISONOUS_POTATO, 2, 1, 1),
                        e(FD_SMOKED_HAM, 7, 1, 1),
                        e(FD_BEEF_PATTY, 8, 1, 2),
                        e(FD_COOKED_BACON, 8, 1, 2),
                        e(FD_TOMATO_SAUCE, 7, 1, 2),
                        e(FD_PUMPKIN_SLICE, 7, 1, 2),
                        e(FD_SWEET_BERRY_COOKIE, 7, 1, 2),
                        e(FD_COOKED_RICE, 7, 1, 2),
                        e(KC_COOKED_MEATBALL, 8, 1, 2),
                        e(KC_COOKED_PORK_BELLY, 8, 1, 2),
                        e(KC_COOKED_COW_OFFAL, 7, 1, 2),
                        e(KC_APPLE_SKEWER, 7, 1, 2),
                        e(KC_ZONGZI, 6, 1, 1),
                        e(KC_STICKY_RICE_CAKE, 7, 1, 2),
                        e(KC_RED_CHILI, 3, 1, 1),
                        e(KC_GREEN_CHILI, 3, 1, 1),
                        e(KT_GRAPE, 8, 1, 2),
                        e(KT_GREEN_GRAPE, 7, 1, 2)),
                rare(
                        0.16f,
                        e(GOLDEN_CARROT, 12, 1, 1),
                        e(GOLDEN_APPLE, 7, 1, 1),
                        e(ENCHANTED_GOLDEN_APPLE, 1, 1, 1),
                        e(KT_GOLD_GRAPE, 7, 1, 1),
                        e(KC_CANDIED_APPLE_SKEWER, 6, 1, 1),
                        e(KC_CANDIED_SWEET_BERRY_SKEWER, 5, 1, 1)));

        // Temples and Strongholds
        chest(
                map,
                "desert_pyramid",
                primary(
                        0.65f,
                        1,
                        2,
                        false,
                        e(BREAD, 9, 1, 2),
                        e(SORGHUM_FLATBREAD, 11, 1, 2),
                        e(ROASTED_CORN, 9, 1, 2),
                        e(COOKED_BEEF, 8, 1, 2),
                        e(COOKED_RABBIT, 8, 1, 2),
                        e(MELON_SLICE, 8, 1, 2),
                        e(DRIED_KELP, 7, 1, 2),
                        e(FD_MELON_POPSICLE, 8, 1, 2),
                        e(FD_COOKED_RICE, 7, 1, 2),
                        e(FD_BEEF_PATTY, 7, 1, 2),
                        e(FD_SMOKED_HAM, 5, 1, 1),
                        e(KC_RED_CHILI, 4, 1, 1),
                        e(KC_GREEN_CHILI, 4, 1, 1),
                        e(KC_STICKY_RICE_CAKE, 7, 1, 2),
                        e(KC_MANTOU, 7, 1, 2),
                        e(KC_COOKED_MEATBALL, 7, 1, 2),
                        e(KT_GRAPE, 6, 1, 2),
                        e(KT_GREEN_GRAPE, 6, 1, 2)),
                rare(
                        0.14f,
                        e(GOLDEN_CARROT, 12, 1, 1),
                        e(GOLDEN_APPLE, 7, 1, 1),
                        e(ENCHANTED_GOLDEN_APPLE, 1, 1, 1),
                        e(KT_GOLD_GRAPE, 7, 1, 1),
                        e(KC_CANDIED_APPLE_SKEWER, 5, 1, 1)));

        chest(
                map,
                "jungle_temple",
                primary(
                        0.65f,
                        1,
                        2,
                        false,
                        e(MELON_SLICE, 11, 1, 2),
                        e(APPLE, 9, 1, 2),
                        e(GRAPE, 9, 1, 2),
                        e(CORN, 8, 1, 2),
                        e(ROASTED_CORN, 9, 1, 2),
                        e(COOKED_CHICKEN, 9, 1, 2),
                        e(COOKED_PORKCHOP, 8, 1, 2),
                        e(COOKIE, 7, 1, 2),
                        e(FD_MELON_POPSICLE, 9, 1, 2),
                        e(FD_PUMPKIN_SLICE, 7, 1, 2),
                        e(FD_TOMATO, 7, 1, 2),
                        e(FD_COOKED_CHICKEN_CUTS, 8, 1, 2),
                        e(FD_SMOKED_HAM, 5, 1, 1),
                        e(KC_APPLE_SKEWER, 8, 1, 2),
                        e(KC_RED_CHILI, 4, 1, 1),
                        e(KC_GREEN_CHILI, 4, 1, 1),
                        e(KC_ZONGZI, 6, 1, 1),
                        e(KC_TOMATO, 7, 1, 2),
                        e(KC_LETTUCE, 7, 1, 2),
                        e(KT_GRAPE, 8, 1, 2),
                        e(KT_GREEN_GRAPE, 8, 1, 2)),
                rare(
                        0.14f,
                        e(GOLDEN_CARROT, 11, 1, 1),
                        e(GOLDEN_APPLE, 6, 1, 1),
                        e(KT_GOLD_GRAPE, 7, 1, 1),
                        e(KC_CANDIED_APPLE_SKEWER, 6, 1, 1)));

        var strongholdEntries =
                List.of(
                        e(BREAD, 10, 1, 2),
                        e(APPLE, 10, 1, 2),
                        e(COOKED_BEEF, 9, 1, 2),
                        e(COOKED_PORKCHOP, 9, 1, 2),
                        e(BAKED_POTATO, 8, 1, 2),
                        e(COOKED_CHICKEN, 8, 1, 2),
                        e(ROASTED_CORN, 8, 1, 2),
                        e(SORGHUM_FLATBREAD, 8, 1, 2),
                        e(CHORUS_FRUIT, 4, 1, 1),
                        e(FD_SMOKED_HAM, 6, 1, 1),
                        e(FD_BEEF_PATTY, 8, 1, 2),
                        e(FD_COOKED_RICE, 8, 1, 2),
                        e(FD_TOMATO_SAUCE, 6, 1, 2),
                        e(FD_COOKED_BACON, 7, 1, 2),
                        e(KC_ZONGZI, 6, 1, 1),
                        e(KC_COOKED_MEATBALL, 7, 1, 2),
                        e(KC_COOKED_PORK_BELLY, 7, 1, 2),
                        e(KC_CHORUS_FRUIT_SKEWER, 4, 1, 1),
                        e(KC_APPLE_SKEWER, 6, 1, 2),
                        e(KT_GRAPE, 6, 1, 2));
        var strongholdRareEntries =
                List.of(
                        e(GOLDEN_CARROT, 11, 1, 1),
                        e(GOLDEN_APPLE, 7, 1, 1),
                        e(KT_GOLD_GRAPE, 7, 1, 1),
                        e(KC_CANDIED_APPLE_SKEWER, 5, 1, 1),
                        e(KC_CANDIED_CHORUS_FRUIT_SKEWER, 3, 1, 1));
        chest(
                map,
                "stronghold_crossing",
                new PoolSpec(PRIMARY_POOL, 0.75f, 1, 2, true, strongholdEntries),
                new PoolSpec(RARE_POOL, 0.14f, 1, 1, false, strongholdRareEntries));
        chest(
                map,
                "stronghold_corridor",
                new PoolSpec(PRIMARY_POOL, 0.65f, 1, 2, false, strongholdEntries),
                new PoolSpec(RARE_POOL, 0.14f, 1, 1, false, strongholdRareEntries));
        chest(
                map,
                "stronghold_library",
                new PoolSpec(PRIMARY_POOL, 0.40f, 1, 1, false, strongholdEntries),
                new PoolSpec(RARE_POOL, 0.10f, 1, 1, false, strongholdRareEntries));

        // Nether and Ruined Portals
        chest(
                map,
                "ruined_portal",
                primary(
                        0.60f,
                        1,
                        2,
                        false,
                        e(BREAD, 9, 1, 2),
                        e(COOKED_PORKCHOP, 9, 1, 2),
                        e(COOKED_BEEF, 9, 1, 2),
                        e(ROASTED_CORN, 8, 1, 2),
                        e(SORGHUM_FLATBREAD, 8, 1, 2),
                        e(APPLE, 7, 1, 2),
                        e(FD_SMOKED_HAM, 6, 1, 1),
                        e(FD_COOKED_BACON, 8, 1, 2),
                        e(FD_MELON_POPSICLE, 7, 1, 2),
                        e(KC_RED_CHILI, 4, 1, 1),
                        e(KC_GREEN_CHILI, 4, 1, 1),
                        e(KC_COOKED_PORK_BELLY, 7, 1, 2)),
                rare(
                        0.16f,
                        e(GOLDEN_CARROT, 12, 1, 1),
                        e(GOLDEN_APPLE, 8, 1, 1),
                        e(ENCHANTED_GOLDEN_APPLE, 1, 1, 1),
                        e(KT_GOLD_GRAPE, 8, 1, 1),
                        e(KC_CANDIED_APPLE_SKEWER, 5, 1, 1)));

        chest(
                map,
                "nether_bridge",
                primary(
                        0.60f,
                        1,
                        2,
                        false,
                        e(COOKED_PORKCHOP, 10, 1, 2),
                        e(COOKED_BEEF, 10, 1, 2),
                        e(ROASTED_CORN, 8, 1, 2),
                        e(SORGHUM_FLATBREAD, 8, 1, 2),
                        e(BREAD, 7, 1, 2),
                        e(FD_COOKED_BACON, 9, 1, 2),
                        e(FD_SMOKED_HAM, 6, 1, 1),
                        e(FD_MELON_POPSICLE, 7, 1, 2),
                        e(KC_RED_CHILI, 5, 1, 1),
                        e(KC_GREEN_CHILI, 5, 1, 1),
                        e(KC_COOKED_PORK_BELLY, 8, 1, 2),
                        e(KC_COOKED_MEATBALL, 7, 1, 2)),
                rare(
                        0.14f,
                        e(GOLDEN_CARROT, 12, 1, 1),
                        e(GOLDEN_APPLE, 6, 1, 1),
                        e(KT_GOLD_GRAPE, 8, 1, 1)));

        chest(
                map,
                "bastion_hoglin_stable",
                primary(
                        0.70f,
                        1,
                        2,
                        false,
                        e(COOKED_PORKCHOP, 14, 1, 3),
                        e(COOKED_BEEF, 8, 1, 2),
                        e(ROASTED_CORN, 6, 1, 2),
                        e(FD_COOKED_BACON, 12, 1, 2),
                        e(FD_SMOKED_HAM, 9, 1, 2),
                        e(FD_BEEF_PATTY, 7, 1, 2),
                        e(KC_COOKED_PORK_BELLY, 12, 1, 2),
                        e(KC_COOKED_MEATBALL, 8, 1, 2),
                        e(KC_COOKED_COW_OFFAL, 7, 1, 2),
                        e(KC_RED_CHILI, 4, 1, 1)),
                rare(
                        0.16f,
                        e(GOLDEN_CARROT, 12, 1, 2),
                        e(GOLDEN_APPLE, 6, 1, 1),
                        e(KT_GOLD_GRAPE, 7, 1, 1)));

        var bastionGarrison =
                primary(
                        0.65f,
                        1,
                        2,
                        false,
                        e(COOKED_PORKCHOP, 12, 1, 2),
                        e(COOKED_BEEF, 9, 1, 2),
                        e(BREAD, 7, 1, 2),
                        e(ROASTED_CORN, 7, 1, 2),
                        e(SORGHUM_FLATBREAD, 7, 1, 2),
                        e(FD_COOKED_BACON, 10, 1, 2),
                        e(FD_SMOKED_HAM, 7, 1, 1),
                        e(FD_BEEF_PATTY, 8, 1, 2),
                        e(KC_COOKED_PORK_BELLY, 9, 1, 2),
                        e(KC_COOKED_MEATBALL, 8, 1, 2),
                        e(KC_RED_CHILI, 4, 1, 1),
                        e(KC_GREEN_CHILI, 4, 1, 1));
        var bastionRare =
                rare(
                        0.16f,
                        e(GOLDEN_CARROT, 12, 1, 2),
                        e(GOLDEN_APPLE, 7, 1, 1),
                        e(KT_GOLD_GRAPE, 8, 1, 1));
        chest(map, "bastion_other", bastionGarrison, bastionRare);
        chest(map, "bastion_bridge", bastionGarrison, bastionRare);

        chest(
                map,
                "bastion_treasure",
                primary(
                        0.75f,
                        1,
                        2,
                        false,
                        e(COOKED_PORKCHOP, 12, 1, 2),
                        e(COOKED_BEEF, 10, 1, 2),
                        e(GOLDEN_CARROT, 8, 1, 2),
                        e(FD_SMOKED_HAM, 10, 1, 2),
                        e(FD_COOKED_BACON, 9, 1, 2),
                        e(KC_COOKED_MEATBALL, 9, 1, 2),
                        e(KC_COOKED_PORK_BELLY, 9, 1, 2),
                        e(KC_ZONGZI, 7, 1, 1)),
                rare(
                        0.25f,
                        e(GOLDEN_CARROT, 12, 1, 2),
                        e(GOLDEN_APPLE, 9, 1, 1),
                        e(ENCHANTED_GOLDEN_APPLE, 1, 1, 1),
                        e(KT_GOLD_GRAPE, 9, 1, 1),
                        e(KC_CANDIED_APPLE_SKEWER, 6, 1, 1),
                        e(KC_CANDIED_GLOW_BERRY_SKEWER, 5, 1, 1)));

        // End City
        chest(
                map,
                "end_city_treasure",
                primary(
                        0.75f,
                        1,
                        2,
                        false,
                        e(CHORUS_FRUIT, 12, 1, 2),
                        e(COOKED_BEEF, 10, 1, 2),
                        e(COOKED_PORKCHOP, 10, 1, 2),
                        e(GOLDEN_CARROT, 7, 1, 2),
                        e(FD_SMOKED_HAM, 9, 1, 2),
                        e(FD_COOKED_RICE, 8, 1, 2),
                        e(KC_CHORUS_FRUIT_SKEWER, 10, 1, 2),
                        e(KC_ZONGZI, 8, 1, 1),
                        e(KC_COOKED_MEATBALL, 8, 1, 2)),
                rare(
                        0.22f,
                        e(GOLDEN_CARROT, 12, 1, 2),
                        e(GOLDEN_APPLE, 8, 1, 1),
                        e(KT_GOLD_GRAPE, 8, 1, 1),
                        e(KC_CANDIED_CHORUS_FRUIT_SKEWER, 9, 1, 1),
                        e(KC_CANDIED_APPLE_SKEWER, 6, 1, 1)));

        // Trial Chambers (1.21+ / 26.x; unused on 1.19.2 and 1.20.1 where these tables do not
        // exist)
        chest(
                map,
                "trial_chambers/supply",
                primary(
                        0.80f,
                        1,
                        2,
                        true,
                        e(BREAD, 10, 1, 2),
                        e(BAKED_POTATO, 10, 1, 2),
                        e(COOKED_BEEF, 9, 1, 2),
                        e(COOKED_PORKCHOP, 9, 1, 2),
                        e(COOKED_CHICKEN, 8, 1, 2),
                        e(APPLE, 8, 1, 2),
                        e(GLOW_BERRIES, 9, 1, 2),
                        e(ROASTED_CORN, 8, 1, 2),
                        e(SORGHUM_FLATBREAD, 8, 1, 2),
                        e(FD_BEEF_PATTY, 8, 1, 2),
                        e(FD_COOKED_BACON, 8, 1, 2),
                        e(FD_COOKED_RICE, 8, 1, 2),
                        e(FD_SMOKED_HAM, 5, 1, 1),
                        e(FD_TOMATO_SAUCE, 6, 1, 2),
                        e(KC_MANTOU, 8, 1, 2),
                        e(KC_ZONGZI, 6, 1, 1),
                        e(KC_COOKED_MEATBALL, 8, 1, 2),
                        e(KC_GLOW_BERRY_SKEWER, 8, 1, 2),
                        e(KT_GRAPE, 6, 1, 2),
                        e(KT_GREEN_GRAPE, 6, 1, 2)),
                rare(
                        0.12f,
                        e(GOLDEN_CARROT, 12, 1, 1),
                        e(GOLDEN_APPLE, 6, 1, 1),
                        e(KT_GOLD_GRAPE, 6, 1, 1),
                        e(KC_CANDIED_GLOW_BERRY_SKEWER, 7, 1, 1)));

        var trialCommon =
                primary(
                        0.55f,
                        1,
                        2,
                        false,
                        e(BREAD, 10, 1, 2),
                        e(BAKED_POTATO, 9, 1, 2),
                        e(COOKED_BEEF, 8, 1, 2),
                        e(COOKED_PORKCHOP, 8, 1, 2),
                        e(COOKED_CHICKEN, 8, 1, 2),
                        e(APPLE, 8, 1, 2),
                        e(GLOW_BERRIES, 8, 1, 2),
                        e(ROASTED_CORN, 8, 1, 2),
                        e(SORGHUM_FLATBREAD, 8, 1, 2),
                        e(FD_BEEF_PATTY, 7, 1, 2),
                        e(FD_COOKED_BACON, 7, 1, 2),
                        e(FD_COOKED_RICE, 7, 1, 2),
                        e(KC_MANTOU, 8, 1, 2),
                        e(KC_ZONGZI, 5, 1, 1),
                        e(KC_COOKED_MEATBALL, 7, 1, 2),
                        e(KC_GLOW_BERRY_SKEWER, 7, 1, 2),
                        e(KT_GRAPE, 6, 1, 2));
        for (String room :
                List.of(
                        "trial_chambers/corridor",
                        "trial_chambers/entrance",
                        "trial_chambers/intersection",
                        "trial_chambers/intersection_barrel")) {
            chest(map, room, trialCommon);
        }

        TABLES = Collections.unmodifiableMap(map);
        var known = new TreeSet<String>();
        map.values()
                .forEach(
                        pools ->
                                pools.forEach(
                                        pool ->
                                                pool.entries()
                                                        .forEach(
                                                                entry ->
                                                                        known.add(
                                                                                entry.itemId()))));
        KNOWN_CANS = Collections.unmodifiableSet(known);
    }

    private CanLoot() {}

    private static String can(String namespace, String path) {
        return "cvera:can/" + namespace + "/" + path;
    }

    private static Entry e(String itemId, int weight, int minCount, int maxCount) {
        return new Entry(itemId, weight, minCount, maxCount);
    }

    private static PoolSpec primary(
            float chance, int minRolls, int maxRolls, boolean includeCustom, Entry... entries) {
        return new PoolSpec(
                PRIMARY_POOL, chance, minRolls, maxRolls, includeCustom, validateEntries(entries));
    }

    private static PoolSpec rare(float chance, Entry... entries) {
        return new PoolSpec(RARE_POOL, chance, 1, 1, false, validateEntries(entries));
    }

    private static List<Entry> validateEntries(Entry... entries) {
        var seen = new HashSet<String>();
        for (var entry : entries) {
            if (!seen.add(entry.itemId()))
                throw new IllegalStateException("Duplicate loot entry: " + entry.itemId());
        }
        return List.of(entries);
    }

    private static void chest(Map<String, List<PoolSpec>> target, String path, PoolSpec... pools) {
        String id = "minecraft:chests/" + path;
        var names = new HashSet<String>();
        for (var pool : pools) {
            if (!names.add(pool.name()))
                throw new IllegalStateException("Duplicate pool " + pool.name() + " in " + id);
        }
        if (target.putIfAbsent(id, List.of(pools)) != null)
            throw new IllegalStateException("Duplicate chest loot table: " + id);
    }

    /** All supported vanilla chest loot table IDs. */
    public static Set<String> chests() {
        return TABLES.keySet();
    }

    /** All built-in canned-food IDs covered across the chest loot tables. */
    public static Set<String> knownCans() {
        return KNOWN_CANS;
    }

    /**
     * Resolves the canned-food pools for {@code lootTableId}, keeping only active cans and adding
     * any custom extension cans to general supply and adventure chests.
     */
    public static List<Pool> poolsFor(String lootTableId, Set<String> activeCans) {
        var specs = TABLES.get(lootTableId);
        if (specs == null || activeCans == null || activeCans.isEmpty()) return List.of();
        List<String> custom = null;
        var result = new ArrayList<Pool>(specs.size());
        for (var spec : specs) {
            var filtered = new ArrayList<Entry>(spec.entries().size());
            var seen = new HashSet<String>();
            for (var entry : spec.entries()) {
                if (activeCans.contains(entry.itemId()) && seen.add(entry.itemId())) {
                    filtered.add(entry);
                }
            }
            if (spec.includeCustom()) {
                if (custom == null) {
                    custom = new ArrayList<>();
                    for (String id : activeCans) {
                        if (!KNOWN_CANS.contains(id)) custom.add(id);
                    }
                    Collections.sort(custom);
                }
                for (String id : custom) {
                    if (seen.add(id)) filtered.add(new Entry(id, 4, 1, 2));
                }
            }
            if (!filtered.isEmpty()) {
                result.add(
                        new Pool(
                                spec.name(),
                                spec.chance(),
                                spec.minRolls(),
                                spec.maxRolls(),
                                filtered));
            }
        }
        return List.copyOf(result);
    }
}
