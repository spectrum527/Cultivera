package com.cultivera.cvera.catalog;

import static org.junit.jupiter.api.Assertions.*;

import com.cultivera.cvera.api.*;
import com.cultivera.cvera.compat.optional.Modules;
import com.cultivera.cvera.protocol.CatalogFrame;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class CatalogTest {
    private static final String COOKERY = "kaleidoscope_cookery", TAVERN = "kaleidoscope_tavern";
    private static final String DISABLE =
            "{\"schema\":1,\"id\":\"cvera:food/minecraft/apple\",\"enabled\":false}";

    private static final class Registry implements RegistryView {
        final Set<String> missing = new HashSet<>();
        final Set<String> queried = new HashSet<>();
        final Map<String, Set<String>> tags = new TreeMap<>();

        boolean available(String key) {
            queried.add(key);
            return !missing.contains(key);
        }

        @Override
        public boolean item(String key) {
            return available(key);
        }

        @Override
        public boolean fluid(String key) {
            return available(key);
        }

        @Override
        public boolean block(String key) {
            return available(key);
        }

        @Override
        public boolean effect(String key) {
            return available(key);
        }

        @Override
        public Set<String> itemsInTag(String key) {
            return tags.getOrDefault(key, Set.of());
        }
    }

    private static String example(String key) throws IOException {
        return Files.readString(Path.of("src/test/fixtures/addon/" + key + ".json"));
    }

    private static CatalogCompiler compiler(String mc, Map<String, String> versions) {
        return new CatalogCompiler(new Modules(mc, versions), List.of());
    }

    @Test
    void optionalPluginsLeaveTheBaseRegistryAndChannelUnchanged() {
        Map<String, String> versions =
                Map.of(
                        "1.19.2",
                        "1.19.2-5.1.6.4",
                        "1.20.1",
                        "1.20.1-5.14.1",
                        "1.21.1",
                        "9.6.0+1.21.1",
                        "26.1.2",
                        "15.0.0+26.1.2",
                        "26.2",
                        "16.0.0+26.2");
        versions.forEach(
                (mc, curios) -> {
                    var plain = compiler(mc, Map.of());
                    var installed =
                            compiler(
                                    mc,
                                    Map.of(
                                            "curios",
                                            curios,
                                            "jade",
                                            "1",
                                            "wthit",
                                            "1",
                                            "theoneprobe",
                                            "1",
                                            "jei",
                                            "1",
                                            "emi",
                                            "1",
                                            "wikiera",
                                            "4.0.0"));
                    for (String name : installed.modules.versions().keySet()) {
                        assertFalse(plain.modules.enabled(name));
                        assertTrue(installed.modules.enabled(name), mc + " " + name);
                    }
                    assertFalse(new Modules(mc, Map.of("curios", "99.0")).enabled("curios"));
                    for (var id : List.of("wikiera", "ecera")) {
                        assertFalse(new Modules(mc, Map.of(id, "3.9.9")).enabled(id));
                        assertFalse(new Modules(mc, Map.of(id, "5.0.0")).enabled(id));
                    }
                    assertEquals(plain.plan.products(), installed.plan.products());
                    assertEquals(
                            CatalogFrame.channel(plain.modules.contentBranches(), plain.plan),
                            CatalogFrame.channel(
                                    installed.modules.contentBranches(), installed.plan));
                });
    }

    @Test
    void curiosPatchUpdatesKeepTheHeadSlotOnlyOnTheMatchingGameVersion() {
        Map.of(
                        "1.19.2",
                        "1.19.2-5.1.6.5",
                        "1.20.1",
                        "5.14.2+1.20.1",
                        "26.1.2",
                        "15.0.1+26.1.2",
                        "26.2",
                        "16.0.1+26.2")
                .forEach(
                        (mc, version) ->
                                assertTrue(
                                        new Modules(mc, Map.of("curios", version))
                                                .enabled("curios"),
                                        version));
        for (String version : List.of("9.6.1+1.21.1", "9.6.1", "9.6.10-neoforge+mc1.21.1"))
            assertTrue(new Modules("1.21.1", Map.of("curios", version)).enabled("curios"), version);
        for (String version :
                List.of("9.6.1+1.21.4", "9.6.1-beta", "9.6.", "9.60.1", "10.0.0", "unknown"))
            assertFalse(
                    new Modules("1.21.1", Map.of("curios", version)).enabled("curios"), version);
    }

    @Test
    void independentCatalogDoesNotResolveAbsentFarmersDelight() {
        for (String mc : List.of("1.19.2", "1.20.1", "1.21.1", "26.1.2", "26.2")) {
            var base = compiler(mc, Map.of());
            var registry = new Registry();
            var live = base.reload(Map.of(), registry, 1);
            assertFalse(base.modules.enabled("farmersdelight"));
            assertTrue(registry.queried.stream().noneMatch(id -> id.contains("farmersdelight")));
            assertEquals(mc.equals("1.19.2") ? 33 : 35, live.samples().size());
            assertEquals(49, live.liquids().size());
            assertEquals(27, live.cans().size());
            assertEquals(21, live.wines().size());
            assertFalse(live.brews().containsKey("cvera:wine/rice_wine"));
            for (var grain : List.of("corn", "sorghum"))
                assertEquals("cvera:none", live.liquid("porridge", "cvera:" + grain).effect());
            assertNotNull(live.liquid("juice", "cvera:grape"));
            assertEquals(base.plan.products(), live.products());
            if (!mc.startsWith("26.")) {
                var with = compiler(mc, Map.of("farmersdelight", "1.3.4"));
                assertNotEquals(
                        CatalogFrame.channel(base.modules.contentBranches(), base.plan),
                        CatalogFrame.channel(with.modules.contentBranches(), with.plan));
            }
        }
    }

    @Test
    void cookeryWithoutFarmersDelightKeepsItsOtherFoods() {
        for (var mc : List.of("1.20.1", "1.21.1")) {
            var registry = new Registry();
            var cookery = compiler(mc, Map.of(COOKERY, "1.7.0", TAVERN, "1.2.0"));
            var view = cookery.reload(Map.of(), registry, 1);
            assertTrue(registry.queried.stream().noneMatch(id -> id.contains("farmersdelight")));
            assertTrue(view.brews().containsKey("cvera:wine/ice_wine"));
            assertFalse(view.brews().containsKey("cvera:wine/tea_rice_wine"));
            assertFalse(view.liquids().containsKey("cvera:porridge/rice"));
            assertEquals(52, view.cans().size());
        }
    }

    @Test
    void allInstallationProfilesAndInputIsolation() throws IOException {
        var rows = Files.readAllLines(Path.of("src/test/fixtures/installations.csv"));
        assertEquals(37, rows.size());
        for (var row : rows.subList(1, rows.size())) {
            var v = row.split(",");
            String mc = v[0];
            var mods = new TreeMap<String, String>();
            mods.put("farmersdelight", "1.3.4");
            String suffix = mc.equals("1.20.1") ? "-forge+mc1.20.1" : "-neoforge+mc1.21.1";
            if (v[1].equals("1")) mods.put(COOKERY, "1.7.0" + suffix);
            if (v[2].equals("1")) mods.put(TAVERN, "1.2.0" + suffix);
            if (v[3].equals("1"))
                mods.put(
                        "curios",
                        Map.of(
                                        "1.19.2",
                                        "1.19.2-5.1.6.4",
                                        "1.20.1",
                                        "5.14.1+1.20.1",
                                        "1.21.1",
                                        "9.6.0+1.21.1")
                                .get(mc));
            if (v[4].equals("1")) mods.put("ecera", "4.0.0");
            var runtime = compiler(mc, mods);
            var registry = new Registry();
            var live = runtime.reload(Map.of("uninstalled", example("pear")), registry, 1);
            assertEquals(Integer.parseInt(v[5]), live.samples().size(), row);
            assertEquals(Integer.parseInt(v[6]), live.cans().size(), row);
            assertEquals(Integer.parseInt(v[7]), live.liquids().size(), row);
            assertEquals(Integer.parseInt(v[9]), live.wines().size(), row);
            assertEquals(
                    Integer.parseInt(v[12]),
                    live.boosters().get("cvera:organic_chamber").size(),
                    row);
            assertEquals(v[11].equals("1"), runtime.modules.enabled("curios"));
            assertEquals(14, live.machines().size());
            assertEquals(live.liquids().size() - 3 + live.wines().size(), live.containers().size());
            assertFalse(live.samples().containsKey("minecraft:golden_carrot"));
            assertFalse(registry.queried.stream().anyMatch(id -> id.startsWith("orchard:")));
            for (var id : List.of(COOKERY, TAVERN, "ecera"))
                if (!mods.containsKey(id))
                    assertFalse(
                            registry.queried.stream().anyMatch(key -> key.startsWith(id + ":")));
            assertEquals(
                    mc.equals("1.19.2") ? "farmersdelight:comfort" : "farmersdelight:nourishment",
                    live.effects(live.foods().get("farmersdelight:cooked_rice").effect())
                            .get(0)
                            .id());
            var grape = live.liquid("juice", "cvera:grape");
            assertEquals(
                    new Profiles.Liquid(
                            "cvera:juice/cvera/grape",
                            "juice",
                            "cvera:grape",
                            2,
                            0,
                            250,
                            "cvera:bottle/juice/cvera/grape",
                            4,
                            24,
                            "cvera:none",
                            ""),
                    grape);
            assertEquals(144, live.foods().get("minecraft:golden_carrot").saturationTenths());
            assertEquals(
                    mods.containsKey(TAVERN),
                    live.accepts(
                            "cvera:wine/red_wine",
                            new Profiles.Ingredient("cvera:grape", 4, false),
                            TAVERN + ":grape"));
            assertFalse(
                    live.accepts(
                            "cvera:wine/red_wine",
                            new Profiles.Ingredient("cvera:grape", 4, false),
                            TAVERN + ":ice_grape"));
            assertNull(live.liquid("juice", ""));
            assertEquals(
                    mods.containsKey(COOKERY), live.liquid("porridge", COOKERY + ":rice") != null);
            assertThrows(UnsupportedOperationException.class, () -> live.cans().clear());
        }
    }

    @Test
    void matchingCookeryAndTavernPatchesKeepTheirIndependentCatalogs() {
        for (String mc : List.of("1.20.1", "1.21.1")) {
            String suffix = mc.equals("1.20.1") ? "-forge+mc1.20.1" : "-neoforge+mc1.21.1";
            var base = compiler(mc, Map.of(COOKERY, "1.7.0", TAVERN, "1.2.0"));
            var patched =
                    compiler(mc, Map.of(COOKERY, "1.7.1" + suffix, TAVERN, "1.2.10" + suffix));
            assertTrue(patched.modules.enabled(COOKERY));
            assertTrue(patched.modules.enabled(TAVERN));
            assertEquals(base.plan.products(), patched.plan.products());
            assertFalse(new Modules(mc, Map.of(COOKERY, "1.7.1-beta")).enabled(COOKERY));
            assertFalse(new Modules(mc, Map.of(TAVERN, "1.20.0")).enabled(TAVERN));
            assertFalse(new Modules(mc, Map.of(TAVERN, "1.2.2-forge+mc1.19.2")).enabled(TAVERN));
        }
    }

    @Test
    void brokenVersionsAndOneMissingEffectDoNotDropOtherBranches() {
        var reg = new Registry();
        var unknown =
                compiler(
                        "1.20.1",
                        Map.of(
                                "farmersdelight",
                                "1.3.4",
                                COOKERY,
                                "1.8.0",
                                TAVERN,
                                "1.2.0",
                                "curios",
                                "99"));
        var view = unknown.reload(Map.of(), reg, 1);
        assertFalse(unknown.modules.enabled("curios"));
        assertEquals(49, view.cans().size());
        assertFalse(reg.queried.contains(COOKERY + ":rice"));
        var supported =
                compiler(
                        "1.20.1",
                        Map.of("farmersdelight", "1.3.4", COOKERY, "1.7.0", TAVERN, "1.2.0"));
        reg.missing.add(COOKERY + ":sulfur");
        var filtered = supported.reload(Map.of(), reg, 2);
        assertEquals(70, filtered.cans().size());
        assertEquals(128, filtered.liquids().size());
        assertNull(filtered.liquid("sauce", COOKERY + ":tea_egg"));
        assertNotNull(filtered.liquid("sauce", COOKERY + ":fried_egg"));
        assertFalse(
                filtered.containers()
                        .containsKey("cvera:bottle/sauce/kaleidoscope_cookery/tea_egg"));
        assertEquals(6, filtered.foods().get(COOKERY + ":lettuce").saturationTenths());
        assertEquals(4, filtered.foods().get("minecraft:cookie").saturationTenths());
        reg.missing.clear();
        assertEquals(129, supported.reload(Map.of(), reg, 3).liquids().size());
        assertFalse(
                compiler(
                                "1.19.2",
                                Map.of(
                                        "farmersdelight",
                                        "1.3.4",
                                        COOKERY,
                                        "1.7.0",
                                        TAVERN,
                                        "1.2.0"))
                        .modules
                        .enabled(COOKERY));
    }

    @Test
    void allNineProfilesAreExecutableWithTheDeclaredProvider() throws IOException {
        var examples = new TreeMap<String, String>();
        try (var paths = Files.list(Path.of("src/test/fixtures/addon"))) {
            for (Path file : paths.filter(p -> p.toString().endsWith(".json")).toList())
                examples.put(file.toString(), Files.readString(file));
        }
        assertEquals(9, examples.size());
        var context = new AtomicReference<RegistrationContext>();
        var provider =
                new CultiveraExtensionProvider() {
                    @Override
                    public String ownerId() {
                        return "orchard:test";
                    }

                    @Override
                    public void register(RegistrationContext c) {
                        context.set(c);
                        c.effect(
                                "orchard:pear_swiftness",
                                (actor, portions) -> actor.status("minecraft:speed", 600, 0));
                        c.effect(
                                "orchard:pear_warmth",
                                (actor, portions) -> actor.status("minecraft:haste", 600, 0));
                        examples.values().forEach(c::profile);
                    }
                };
        var broken =
                new CultiveraExtensionProvider() {
                    @Override
                    public String ownerId() {
                        return "orchard:failure";
                    }

                    @Override
                    public void register(RegistrationContext c) {
                        c.effect("orchard:partial", (actor, portions) -> {});
                        throw new IllegalStateException("intentional provider failure");
                    }
                };
        var runtime =
                new CatalogCompiler(
                        new Modules("1.20.1", Map.of("orchard", "1")), List.of(broken, provider));
        assertThrows(IllegalStateException.class, () -> context.get().profile(DISABLE));
        assertFalse(runtime.extensions.effects().containsKey("orchard:partial"));
        var view = runtime.reload(Map.of(), new Registry(), 1);
        assertEquals(
                9, view.profiles().keySet().stream().filter(k -> k.startsWith("orchard:")).count());
        assertEquals(64, view.samples().get("orchard:pear").fePerTickPerCopy());
        assertTrue(view.crops().containsKey("orchard:switchgrass_crop"));
        assertTrue(view.cans().containsKey("orchard:pear_can"));
        assertEquals("orchard:pear_juice", view.liquid("juice", "orchard:pear").fluid());
        assertEquals(100, view.boosterMb("cvera:soil_enricher", "orchard:compost_tea"));
        assertEquals(
                "orchard:pear_brandy/reserve",
                view.stills().get("orchard:pear_wine/reserve").output());
        assertEquals(3, view.brews().get("orchard:pear_wine").grades().size());
        assertEquals(500, view.liquid("porridge", "orchard:millet").amountMb());
        assertEquals(
                "orchard:mulberry_juice",
                view.containers().get("orchard:mulberry_juice_bottle").fluid());
        assertEquals(1, view.processes("cvera:food_processor", "orchard:millet").size());
        for (var row : examples.entrySet()) {
            var invalid = Schema.parse(row.getValue());
            invalid.addProperty("unrecognized", 123);
            assertThrows(
                    IllegalArgumentException.class,
                    () -> runtime.reload(Map.of("broken", invalid.toString()), new Registry(), 2),
                    row.getKey());
        }
    }

    @Test
    void rejectsAmbiguousMappingsCyclesAndEmptyIngredients() throws IOException {
        var runtime = compiler("1.20.1", Map.of("orchard", "1"));
        var registry = new Registry();
        var bad = new ArrayList<String>();
        bad.add(example("pear_sample").replace("300", "0"));
        bad.add(example("pear_sample").replace("300", "3.5"));
        bad.add(example("pear").replace("cvera:none", "orchard:not_registered"));
        bad.add(
                example("mulberry_bottle")
                        .replace(
                                "orchard:mulberry_juice_bottle", "cvera:bottle/juice/cvera/grape"));
        bad.add(
                example("mulberry_bottle")
                        .replace("orchard:mulberry_juice\"", "cvera:juice/cvera/grape\""));
        var noItems = Schema.parse(example("millet_flour"));
        noItems.getAsJsonArray("inputs").remove(0);
        bad.add(noItems.toString());
        var cyclic = Schema.parse(example("pear_still"));
        cyclic.addProperty("buff", "cvera:buff/brandy");
        for (var grade : cyclic.getAsJsonArray("grades"))
            grade.getAsJsonObject()
                    .addProperty("output", grade.getAsJsonObject().get("input").getAsString());
        bad.add(cyclic.toString());
        bad.add(DISABLE.replace("\"schema\":1", "\"schema\":1,\"schema\":1"));
        bad.add("{".repeat(18000));
        for (String json : bad)
            assertThrows(
                    IllegalArgumentException.class,
                    () -> runtime.reload(Map.of("bad", json), registry, 2),
                    json.substring(0, Math.min(80, json.length())));
        assertThrows(
                IllegalArgumentException.class,
                () -> runtime.reload(Map.of("one", DISABLE, "two", DISABLE), registry, 2));
        var tagged =
                example("millet_flour")
                        .replace("\"item\": \"orchard:millet\"", "\"tag\": \"orchard:grain\"");
        assertThrows(
                IllegalArgumentException.class,
                () -> runtime.reload(Map.of("tag", tagged), registry, 2));
        registry.tags.put("orchard:grain", Set.of("orchard:millet", "orchard:millet_2"));
        var changed = Schema.parse(tagged);
        changed.addProperty("id", "orchard:priority");
        changed.addProperty("priority", 500);
        var selected =
                runtime.reload(
                        Map.of("tag", changed.toString(), "exact", example("millet_flour")),
                        registry,
                        3);
        assertEquals(
                "orchard:millet_flour",
                selected.processes("cvera:food_processor", "orchard:millet").get(0).id());
        assertEquals(
                "orchard:priority",
                selected.processes("cvera:food_processor", "orchard:millet_2").get(0).id());
        assertThrows(
                UnsupportedOperationException.class,
                () -> selected.tags().get("orchard:grain").clear());
    }

    @Test
    void joinDeltaRollbackAndWorldSwitchWorkAcrossEveryTarget() {
        for (String mc : List.of("1.19.2", "1.20.1", "1.21.1", "26.1.2", "26.2")) {
            var registry = new Registry();
            var runtime = compiler(mc, Map.of());
            var session = UUID.randomUUID();
            var first = runtime.reload(Map.of(), registry, 1);
            var channel = CatalogFrame.channel(Map.of(), runtime.plan);
            var other = CatalogFrame.channel(Map.of(COOKERY, "1.7.0"), runtime.plan);
            var initial = CatalogFrame.encode(channel, session, null, first);
            assertThrows(
                    IllegalArgumentException.class,
                    () -> CatalogFrame.decode(other, initial, null, null));
            assertThrows(
                    IllegalArgumentException.class,
                    () ->
                            CatalogFrame.decode(
                                    channel,
                                    Arrays.copyOf(initial, initial.length - 1),
                                    null,
                                    null));
            assertThrows(
                    IllegalArgumentException.class,
                    () ->
                            CatalogFrame.decode(
                                    channel, new byte[CatalogFrame.MAX_BYTES + 1], null, null));
            var joined =
                    runtime.synchronizedView(
                            CatalogFrame.decode(channel, initial, null, null), registry);
            assertEquals(first.cans(), joined.cans());
            var second = runtime.reload(Map.of("apple", DISABLE), registry, 2);
            var update = CatalogFrame.encode(channel, session, first, second);
            assertTrue(update.length < initial.length);
            var client =
                    runtime.synchronizedView(
                            CatalogFrame.decode(channel, update, session, joined), registry);
            assertFalse(client.foods().containsKey("minecraft:apple"));
            assertThrows(
                    IllegalArgumentException.class,
                    () -> CatalogFrame.decode(channel, update, session, client));
            assertThrows(
                    IllegalArgumentException.class,
                    () -> CatalogFrame.decode(channel, update, UUID.randomUUID(), joined));
            assertThrows(
                    IllegalArgumentException.class,
                    () -> CatalogFrame.decode(channel, update, null, null));
            var third = runtime.reload(Map.of(), registry, 3);
            var restore = CatalogFrame.encode(channel, session, second, third);
            assertEquals(
                    first.containers(),
                    runtime.synchronizedView(
                                    CatalogFrame.decode(channel, restore, session, client),
                                    registry)
                            .containers());
            var nextWorld = CatalogFrame.encode(channel, UUID.randomUUID(), null, first);
            assertEquals(1, CatalogFrame.decode(channel, nextWorld, null, null).generation());
            byte[] legacy = nextWorld.clone();
            legacy[3] = 1;
            assertThrows(
                    IllegalArgumentException.class,
                    () -> CatalogFrame.decode(channel, legacy, null, null));
        }
    }

    @Test
    void globalIntegratedServerIsNeverClearedByClientExit() throws Exception {
        Catalogs.bootstrap("1.20.1", Map.of());
        var registry = new Registry();
        Catalogs.bind(registry);
        var events = new ArrayList<Catalogs.Side>();
        try (var hook = Catalogs.watch((side, view) -> events.add(side))) {
            Catalogs.reload(Map.of(), registry);
            Catalogs.receive(Catalogs.packet(true), registry);
            Catalogs.reload(Map.of("apple", DISABLE), registry);
            Catalogs.receive(Catalogs.packet(false), registry);
            var current = Catalogs.server();
            assertThrows(
                    IllegalArgumentException.class,
                    () -> Catalogs.reload(Map.of("broken", "{}"), registry));
            assertSame(current, Catalogs.server());
            Catalogs.clear(Catalogs.Side.CLIENT);
            assertSame(current, Catalogs.active());
            assertFalse(Catalogs.visible("cvera:can/minecraft/apple"));
            Catalogs.reload(Map.of("apple", DISABLE), registry);
            assertEquals(0, Catalogs.packet(false).length);
            assertEquals(5, events.size());
        } finally {
            Catalogs.clear(Catalogs.Side.CLIENT);
            Catalogs.clear(Catalogs.Side.SERVER);
        }
    }

    @Test
    void addonTagBindingWaitsUntilActualServerTagsExist() throws IOException {
        var tagged =
                example("millet_flour")
                        .replace("\"item\": \"orchard:millet\"", "\"tag\": \"orchard:grain\"");
        var provider =
                new CultiveraExtensionProvider() {
                    @Override
                    public String ownerId() {
                        return "orchard:mill";
                    }

                    @Override
                    public void register(RegistrationContext context) {
                        context.profile(tagged);
                    }
                };
        var compiler =
                new CatalogCompiler(
                        new Modules("1.20.1", Map.of("orchard", "1")), List.of(provider));
        var registry = new Registry();
        assertTrue(compiler.plan.profiles().containsKey("orchard:millet_flour"));
        assertFalse(
                compiler.reload(Map.of(), registry, 0)
                        .profiles()
                        .containsKey("orchard:millet_flour"));
        assertFalse(
                compiler.reload(Map.of(), registry, 1)
                        .profiles()
                        .containsKey("orchard:millet_flour"));
        registry.tags.put("orchard:grain", Set.of("orchard:millet"));
        assertEquals(
                1,
                compiler.reload(Map.of(), registry, 2)
                        .processes("cvera:food_processor", "orchard:millet")
                        .size());
    }

    @Test
    void everyCultiveraFluidHasAnimatedStillAndFlowVisuals() {
        var full =
                compiler(
                                "1.20.1",
                                Map.of(
                                        "farmersdelight",
                                        "1.3.4",
                                        COOKERY,
                                        "1.7.0-forge+mc1.20.1",
                                        TAVERN,
                                        "1.2.0-forge+mc1.20.1"))
                        .plan;
        var expected = new TreeSet<String>();
        full.liquids()
                .keySet()
                .forEach(
                        id -> {
                            if (id.startsWith("cvera:")) expected.add(id.substring(6));
                        });
        full.wines()
                .values()
                .forEach(
                        wine -> {
                            if (wine.fluid().startsWith("cvera:"))
                                expected.add(wine.fluid().substring(6));
                            if (wine.barrelProduct().startsWith("cvera:"))
                                expected.add(wine.barrelProduct().substring(6));
                        });
        assertEquals(expected, FluidVisuals.all().keySet());
        assertFalse(FluidVisuals.all().containsKey("ethanol"));
        assertEquals(159, expected.size());
        for (var path : expected) {
            var visual = FluidVisuals.of(path);
            assertTrue(visual.still().endsWith("_still"), path);
            assertTrue(visual.flow().endsWith("_flow"), path);
            assertNotEquals(visual.still(), visual.flow(), path);
            assertEquals(0xFF, visual.tint() >>> 24, path);
        }
    }
}
