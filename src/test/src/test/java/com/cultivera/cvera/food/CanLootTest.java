package com.cultivera.cvera.food;

import static org.junit.jupiter.api.Assertions.*;

import com.cultivera.cvera.catalog.Catalogs;
import com.cultivera.cvera.compat.optional.Modules;
import java.lang.reflect.Constructor;
import java.util.*;
import org.junit.jupiter.api.Test;

class CanLootTest {
    private static final String COOKERY = "kaleidoscope_cookery";
    private static final String TAVERN = "kaleidoscope_tavern";
    private static final String ENCHANTED_APPLE_CAN = "cvera:can/minecraft/enchanted_golden_apple";

    private static Set<String> cansFor(String mc, Map<String, String> versions) throws Exception {
        Class<?> compilerClass = Class.forName("com.cultivera.cvera.catalog.CatalogCompiler");
        Constructor<?> ctor = compilerClass.getDeclaredConstructor(Modules.class, Iterable.class);
        ctor.setAccessible(true);
        Object compiler = ctor.newInstance(new Modules(mc, versions), List.of());
        var planField = compilerClass.getDeclaredField("plan");
        planField.setAccessible(true);
        var plan = (com.cultivera.cvera.catalog.CatalogSnapshot) planField.get(compiler);
        return plan.cans().keySet();
    }

    @Test
    void everyBuiltInCanAppearsInAtLeastOneChestAndNoInvalidIdsExist() throws Exception {
        var fullCans =
                cansFor(
                        "1.20.1",
                        Map.of(
                                "farmersdelight",
                                "1.3.4",
                                COOKERY,
                                "1.7.0-forge+mc1.20.1",
                                TAVERN,
                                "1.2.0-forge+mc1.20.1"));
        assertEquals(70, fullCans.size());
        assertEquals(fullCans, CanLoot.knownCans());

        var reachable = new TreeSet<String>();
        for (String chest : CanLoot.chests()) {
            var pools = CanLoot.poolsFor(chest, fullCans);
            assertFalse(pools.isEmpty(), "Empty pools for " + chest);
            var poolNames = new HashSet<String>();
            for (var pool : pools) {
                assertTrue(poolNames.add(pool.name()), "Duplicate pool name in " + chest);
                assertTrue(pool.chance() > 0f && pool.chance() <= 1f, chest);
                assertTrue(pool.minRolls() >= 1 && pool.maxRolls() >= pool.minRolls(), chest);
                assertFalse(pool.entries().isEmpty(), chest + ":" + pool.name());
                var seen = new HashSet<String>();
                for (var entry : pool.entries()) {
                    assertTrue(fullCans.contains(entry.itemId()), "Unknown can " + entry.itemId());
                    assertTrue(seen.add(entry.itemId()), "Duplicate entry in " + chest);
                    assertTrue(entry.weight() > 0);
                    assertTrue(entry.minCount() >= 1 && entry.maxCount() <= 16);
                    assertTrue(entry.minCount() <= entry.maxCount());
                    reachable.add(entry.itemId());
                }
            }
        }
        assertEquals(fullCans, reachable);
        assertEquals(47, CanLoot.chests().size());
    }

    @Test
    void everyModCombinationFiltersInactiveCansCleanly() throws Exception {
        List<Map<String, String>> combos =
                List.of(
                        Map.of(),
                        Map.of("farmersdelight", "1.3.4"),
                        Map.of(COOKERY, "1.7.0-forge+mc1.20.1"),
                        Map.of(TAVERN, "1.2.0-forge+mc1.20.1"),
                        Map.of(COOKERY, "1.7.0-forge+mc1.20.1", TAVERN, "1.2.0-forge+mc1.20.1"),
                        Map.of("farmersdelight", "1.3.4", COOKERY, "1.7.0-forge+mc1.20.1"),
                        Map.of("farmersdelight", "1.3.4", TAVERN, "1.2.0-forge+mc1.20.1"),
                        Map.of(
                                "farmersdelight",
                                "1.3.4",
                                COOKERY,
                                "1.7.0-forge+mc1.20.1",
                                TAVERN,
                                "1.2.0-forge+mc1.20.1"));
        for (var mods : combos) {
            var active = cansFor("1.20.1", mods);
            var reachable = new TreeSet<String>();
            for (String chest : CanLoot.chests()) {
                var pools = CanLoot.poolsFor(chest, active);
                assertFalse(pools.isEmpty(), "Chest " + chest + " empty for mods " + mods);
                for (var pool : pools) {
                    for (var entry : pool.entries()) {
                        assertTrue(
                                active.contains(entry.itemId()),
                                "Leaked inactive can " + entry.itemId() + " in " + chest);
                        reachable.add(entry.itemId());
                    }
                }
            }
            assertEquals(active, reachable, "Unreachable cans for mods " + mods);
        }
    }

    @Test
    void enchantedGoldenAppleCanStaysRareAndRestrictedToVanillaNotchChests() throws Exception {
        var standalone = cansFor("1.20.1", Map.of());
        var expectedChests =
                Set.of(
                        "minecraft:chests/simple_dungeon",
                        "minecraft:chests/abandoned_mineshaft",
                        "minecraft:chests/desert_pyramid",
                        "minecraft:chests/bastion_treasure",
                        "minecraft:chests/ancient_city",
                        "minecraft:chests/ruined_portal",
                        "minecraft:chests/woodland_mansion");
        var actualChests = new HashSet<String>();
        for (String chest : CanLoot.chests()) {
            for (var pool : CanLoot.poolsFor(chest, standalone)) {
                int totalWeight = pool.entries().stream().mapToInt(CanLoot.Entry::weight).sum();
                for (var entry : pool.entries()) {
                    if (entry.itemId().equals(ENCHANTED_APPLE_CAN)) {
                        actualChests.add(chest);
                        assertEquals(CanLoot.RARE_POOL, pool.name(), chest);
                        assertEquals(1, entry.minCount(), chest);
                        assertEquals(1, entry.maxCount(), chest);
                        double effectiveChance = pool.chance() * entry.weight() / totalWeight;
                        assertTrue(
                                effectiveChance < 0.02,
                                "Enchanted golden apple can too common in "
                                        + chest
                                        + ": "
                                        + effectiveChance);
                    }
                }
            }
        }
        assertEquals(expectedChests, actualChests);
    }

    @Test
    void excludedTablesAndDisabledOrCustomCansBehaveProperly() throws Exception {
        var standalone = cansFor("1.20.1", Map.of());
        for (String ignored :
                List.of(
                        "minecraft:chests/jungle_temple_dispenser",
                        "minecraft:chests/trial_chambers/reward",
                        "minecraft:chests/trial_chambers/reward_ominous_unique",
                        "minecraft:entities/zombie",
                        "minecraft:blocks/stone")) {
            assertTrue(CanLoot.poolsFor(ignored, standalone).isEmpty(), ignored);
        }
        assertTrue(CanLoot.poolsFor("minecraft:chests/simple_dungeon", Set.of()).isEmpty());

        var withoutApple = new TreeSet<>(standalone);
        withoutApple.remove("cvera:can/minecraft/apple");
        for (String chest : CanLoot.chests()) {
            for (var pool : CanLoot.poolsFor(chest, withoutApple)) {
                assertTrue(
                        pool.entries().stream()
                                .noneMatch(e -> e.itemId().equals("cvera:can/minecraft/apple")),
                        chest);
            }
        }

        var withAddon = new TreeSet<>(standalone);
        withAddon.add("orchard:pear_can");
        assertTrue(
                CanLoot.poolsFor("minecraft:chests/shipwreck_supply", withAddon)
                        .get(0)
                        .entries()
                        .stream()
                        .anyMatch(e -> e.itemId().equals("orchard:pear_can")));
        assertTrue(
                CanLoot.poolsFor("minecraft:chests/end_city_treasure", withAddon).stream()
                        .flatMap(p -> p.entries().stream())
                        .noneMatch(e -> e.itemId().equals("orchard:pear_can")));
        assertNotNull(Catalogs.Side.SERVER);
    }
}
