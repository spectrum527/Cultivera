package com.cultivera.cvera.qa;

import com.cultivera.cvera.catalog.Catalogs;
import com.cultivera.cvera.compat.curios.HeadProbe;
import com.cultivera.cvera.compat.optional.Quarantine;
import com.machinera.mhera.content.ChemicalReactionRecipes;
import com.mojang.logging.LogUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;

/**
 * Asserts actual registration and effective recipe counts, with each optional module independent.
 */
final class OptionalChecks {
    private OptionalChecks() {}

    static void run(ServerLevel level) {
        var catalog = Catalogs.server();
        var mods = Catalogs.modules();
        var registry = Catalogs.registry();
        LogUtils.getLogger().info("CVERA TEST MODULES {}", mods.versions());
        check(
                Catalogs.extensions().containers().containsKey("minecraft:sponge"),
                "provider discovery");
        enabled("top", "theoneprobe");
        enabled("jade", "jade");
        enabled("wthit", "wthit");
        int kitchen = enabled("cookery", "kaleidoscope_cookery"),
                tavern = enabled("tavern", "kaleidoscope_tavern");
        int curios = enabled("curios", "curios"), eco = enabled("ecolera", "ecera");
        int base = mods.minecraftVersion().equals("1.19.2") ? 40 : 42;
        check(
                catalog.samples().size() == base + 12 * kitchen + 5 * tavern,
                "samples " + catalog.samples().size());
        check(
                catalog.cans().size() == 45 + 21 * kitchen + 4 * tavern,
                "cans " + catalog.cans().size());
        check(
                catalog.liquids().size() == 80 + 39 * kitchen + 10 * tavern,
                "fluids " + catalog.liquids().size());
        check(
                catalog.wines().size() == 24 + 3 * kitchen + 3 * tavern,
                "wines " + catalog.wines().size());
        check(
                catalog.boosterMb("cvera:organic_chamber", "ecera:culture_medium") == eco * 100,
                "culture medium");
        check(
                catalog.boosterMb("cvera:organic_chamber", "mhera:fertilizer_slurry") == 100,
                "slurry");
        long pool =
                ChemicalReactionRecipes.all().stream()
                        .filter(r -> r.id().startsWith("cvera:"))
                        .count();
        check(pool == 6 + kitchen, "reaction pool " + pool);
        for (String id : catalog.cans().keySet()) check(registry.item(id), "missing " + id);
        for (var liquid : catalog.liquids().values())
            check(
                    registry.fluid(liquid.fluid()) && registry.item(liquid.filled()),
                    "missing " + liquid.fluid());
        for (var wine : catalog.wines().values())
            check(
                    registry.fluid(wine.fluid()) && registry.item(wine.bottle()),
                    "missing " + wine.fluid());
        check(
                registry.item("cvera:can/kaleidoscope_cookery/tomato") == (kitchen == 1),
                "cookery registration");
        check(
                registry.item("cvera:can/kaleidoscope_tavern/grape") == (tavern == 1),
                "tavern registration");
        check(
                (catalog.liquid("porridge", "kaleidoscope_cookery:rice") != null) == (kitchen == 1),
                "rice substitution");
        check(
                (catalog.liquid("juice", "kaleidoscope_tavern:grape") != null) == (tavern == 1),
                "grape pressing");
        check(
                registry.itemsInTag("curios:head").contains("cvera:meal_flask") == (curios == 1),
                "conditional head tag");
        for (String key :
                new String[] {
                    "minecraft:apple",
                    "kaleidoscope_cookery:tomato",
                    "kaleidoscope_tavern:grape",
                    "unknown:unregistered"
                }) {
            var raw = new CompoundTag();
            raw.putString("id", key);
            raw.putInt("count", 3);
            var carried = new CompoundTag();
            carried.put("holding", raw);
            var before = carried.copy();
            check(
                    Quarantine.unavailable(carried) != registry.item(key) && before.equals(carried),
                    "quarantine " + key);
        }
        if (Boolean.getBoolean("cvera.expect.wthit")
                || Boolean.getBoolean("cvera.expect.jade")
                || Boolean.getBoolean("cvera.expect.top"))
            com.cultivera.cvera.machine.RemovalCheck.probe(level);
        com.cultivera.cvera.machine.RemovalCheck.verify(level);
        if (curios == 1) HeadProbe.run(WorkshopProbe.player(level));
        LogUtils.getLogger()
                .info(
                        "CVERA OPTIONAL PASS {} samples, {} cans, {} meal fluids, {} wines, {} pool, curios={}, kitchen={}, tavern={}, ecolera={}",
                        catalog.samples().size(),
                        catalog.cans().size(),
                        catalog.liquids().size(),
                        catalog.wines().size(),
                        pool,
                        curios,
                        kitchen,
                        tavern,
                        eco);
    }

    private static int enabled(String flag, String mod) {
        boolean expected = Boolean.getBoolean("cvera.expect." + flag);
        check(Catalogs.modules().enabled(mod) == expected, mod + " expected=" + expected);
        return expected ? 1 : 0;
    }

    private static void check(boolean test, String message) {
        if (!test) throw new IllegalStateException(message);
    }
}
