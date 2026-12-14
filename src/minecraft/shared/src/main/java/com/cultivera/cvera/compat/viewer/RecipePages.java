package com.cultivera.cvera.compat.viewer;

import com.cultivera.cvera.catalog.CatalogSnapshot;
import com.cultivera.cvera.catalog.Catalogs;
import com.cultivera.cvera.catalog.Profiles;
import com.cultivera.cvera.catalog.Profiles.Fluid;
import com.cultivera.cvera.catalog.Profiles.Ingredient;
import com.machinera.mhera.industrial.WorkshopPlatform;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Immutable recipe presentation shared by all optional viewers. Does not load any viewer classes.
 */
public final class RecipePages {
    private static final String WATER = "minecraft:water";
    private static final String DIRT = "minecraft:dirt";
    static final List<String> CATEGORIES =
            List.of(
                    "organic_chamber",
                    "soil_enricher",
                    "juicer",
                    "food_processor",
                    "can_shaper",
                    "porridge_cooker",
                    "barrel",
                    "iron_barrel",
                    "distiller",
                    "rectifier");
    private static volatile RecipePages current;

    /** A choice of stack IDs for one physical slot. A negative slot denotes manual handling. */
    public record Part(List<String> ids, int count, int slot, boolean retained) {
        /** Defensively copies the alternatives. */
        public Part {
            ids = List.copyOf(ids);
            if (count < 1) throw new IllegalArgumentException("Nonpositive part count");
        }

        /** Registered example stacks, independent of viewer and inventory state. */
        public List<ItemStack> stacks() {
            return ids.stream()
                    .map(id -> WorkshopPlatform.itemStack(id, count))
                    .filter(s -> !s.isEmpty())
                    .toList();
        }
    }

    /** Quantities are per recipe execution, excluding a retained sample and its soil. */
    public record Page(
            String machine,
            String key,
            List<Part> inputs,
            List<Fluid> drains,
            List<Part> outputs,
            List<Fluid> fills,
            int ticks,
            int power,
            String note) {
        /** Prevents subscribers from editing the registered page data. */
        public Page {
            inputs = List.copyOf(inputs);
            outputs = List.copyOf(outputs);
            drains = List.copyOf(drains);
            fills = List.copyOf(fills);
        }

        /** Compact numeric footer, also usable for language-independent displays. */
        public String cost() {
            if (ticks == 0) return note;
            return (power > 0 ? power + " FE/t · " : "")
                    + ticks
                    + " t"
                    + (power > 0 ? " · " + (long) power * ticks + " FE" : "");
        }

        /** Secondary line for quantities, mode and retained materials. */
        public String details() {
            if (key.startsWith("mill/"))
                return Component.translatable("viewer.cvera.milling").getString();
            if (key.startsWith("brew/"))
                return Component.translatable(note).getString()
                        + "   ·   "
                        + fills.get(0).amountMb()
                        + " mB";
            if (!note.isEmpty()) return ticks == 0 ? "" : note;
            String in =
                    drains.stream()
                            .map(f -> f.amountMb() + " mB")
                            .collect(java.util.stream.Collectors.joining(" + "));
            String out =
                    fills.stream()
                            .map(f -> f.amountMb() + " mB")
                            .collect(java.util.stream.Collectors.joining(" + "));
            return in + (in.isEmpty() || out.isEmpty() ? "" : " → ") + out;
        }

        boolean hasItemsToTransfer() {
            return !inputs.isEmpty() && inputs.stream().allMatch(p -> p.slot() >= 0);
        }

        boolean available() {
            return java.util.stream.Stream.concat(inputs.stream(), outputs.stream())
                            .allMatch(p -> !p.stacks().isEmpty())
                    && java.util.stream.Stream.concat(drains.stream(), fills.stream())
                            .allMatch(
                                    f ->
                                            !WorkshopPlatform.fluid(f.fluid(), f.amountMb())
                                                    .isEmpty());
        }
    }

    private final CatalogSnapshot catalog;
    private final List<Page> pages;

    private RecipePages(CatalogSnapshot snapshot) {
        catalog = snapshot;
        ArrayList<Page> entries = new ArrayList<>();
        cultivation(entries);
        food(entries);
        cellar(entries);
        processes(entries);
        packaging(entries);
        pages = entries.stream().filter(Page::available).toList();
    }

    /** Returns a stable generation and releases the previous list after a catalog swap. */
    public static List<Page> active() {
        var snapshot = Catalogs.active();
        var old = current;
        if (old == null || old.catalog != snapshot) {
            old = new RecipePages(snapshot);
            current = old;
        }
        return old.pages;
    }

    private static Part one(String id, int count, int slot) {
        return new Part(List.of(id), count, slot, false);
    }

    private static Part product(String id, int count) {
        return one(id, count, -1);
    }

    private Part choice(String recipe, Ingredient ingredient, int slot) {
        var options = catalog.candidates(recipe, ingredient).stream().sorted().toList();
        return new Part(options, ingredient.count(), slot, false);
    }

    private Part tag(String id, int slot) {
        return new Part(
                catalog.tags().getOrDefault(id, Set.of()).stream().sorted().toList(),
                1,
                slot,
                false);
    }

    private Profiles.Machine spec(String path) {
        return catalog.machines().get("cvera:" + path);
    }

    private void add(
            List<Page> pages,
            String path,
            String key,
            List<Part> inputs,
            List<Fluid> drains,
            List<Part> outputs,
            List<Fluid> fills) {
        var cost = spec(path);
        pages.add(
                new Page(
                        path,
                        key,
                        inputs,
                        drains,
                        outputs,
                        fills,
                        cost.ticks(),
                        cost.fePerTick(),
                        ""));
    }

    private void cultivation(List<Page> pages) {
        for (var sample : catalog.samples().values()) {
            var required =
                    List.of(
                            new Part(List.of(sample.input()), 1, 0, true),
                            new Part(List.of(DIRT), 1, 1, true));
            var water = new Fluid(WATER, sample.waterMb());
            String key = "grow/" + sample.input();
            pages.add(
                    new Page(
                            "organic_chamber",
                            key,
                            required,
                            List.of(water),
                            List.of(product(sample.input(), sample.normal())),
                            List.of(),
                            sample.ticks(),
                            sample.fePerTickPerCopy() * sample.normal(),
                            ""));
            catalog.boosters()
                    .getOrDefault("cvera:organic_chamber", java.util.Map.of())
                    .forEach(
                            (fluid, dose) -> {
                                var booster =
                                        new Fluid(fluid, dose == 100 ? sample.boosterMb() : dose);
                                pages.add(
                                        new Page(
                                                "organic_chamber",
                                                key + "/" + fluid,
                                                required,
                                                List.of(water, booster),
                                                List.of(product(sample.input(), sample.boosted())),
                                                List.of(),
                                                sample.ticks(),
                                                sample.fePerTickPerCopy() * sample.boosted(),
                                                ""));
                            });
        }
        if (!Catalogs.modules().enabled("farmersdelight")) return;
        var enrich = List.of(one(DIRT, 1, 0), tag("cvera:soil_nutrients", 1));
        add(
                pages,
                "soil_enricher",
                "soil",
                enrich,
                List.of(),
                List.of(product("farmersdelight:rich_soil", 1)),
                List.of());
        catalog.boosters()
                .getOrDefault("cvera:soil_enricher", java.util.Map.of())
                .forEach(
                        (id, dose) ->
                                add(
                                        pages,
                                        "soil_enricher",
                                        "soil/" + id,
                                        enrich,
                                        List.of(new Fluid(id, dose)),
                                        List.of(product("farmersdelight:rich_soil", 2)),
                                        List.of()));
    }

    private void food(List<Page> pages) {
        add(
                pages,
                "can_shaper",
                "can",
                List.of(tag("cvera:can_casings", 0)),
                List.of(),
                List.of(product("cvera:empty_can", 1)),
                List.of());
        for (var crop : List.of("wheat", "sorghum")) {
            add(
                    pages,
                    "food_processor",
                    "mill/" + crop,
                    List.of(tag("cvera:milling/" + crop, 0)),
                    List.of(),
                    List.of(product("cvera:" + crop + "_flour", 1)),
                    List.of());
        }
        for (var food : catalog.liquids().values()) {
            if (food.source().isEmpty()) continue;
            String machine =
                    switch (food.type()) {
                        case "juice" -> "juicer";
                        case "sauce" -> "food_processor";
                        case "porridge" -> "porridge_cooker";
                        default -> "";
                    };
            if (machine.isEmpty()) continue;
            var grain =
                    new Ingredient(
                            food.source().replaceFirst("^#", ""),
                            food.count(),
                            food.source().startsWith("#"));
            List<Fluid> water =
                    food.waterMb() > 0 ? List.of(new Fluid(WATER, food.waterMb())) : List.of();
            List<Part> remainders =
                    food.remainder().isEmpty()
                            ? List.of()
                            : List.of(product(food.remainder(), food.count()));
            add(
                    pages,
                    machine,
                    "food/" + food.fluid(),
                    List.of(choice(food.fluid(), grain, 0)),
                    water,
                    remainders,
                    List.of(new Fluid(food.fluid(), food.amountMb())));
            if (food.type().equals("porridge"))
                pages.add(
                        new Page(
                                machine,
                                "bowl/" + food.fluid(),
                                List.of(one("minecraft:bowl", 1, -1)),
                                List.of(new Fluid(food.fluid(), 250)),
                                List.of(product(food.filled(), 1)),
                                List.of(),
                                0,
                                0,
                                "250 mB"));
        }
    }

    private void cellar(List<Page> pages) {
        for (var brew : catalog.brews().values()) {
            var parts = new ArrayList<Part>();
            for (var i : brew.ingredients()) parts.add(choice(brew.id(), i, parts.size()));
            for (String path : List.of("barrel", "iron_barrel")) {
                for (int grade = 0; grade < brew.grades().size(); grade++) {
                    String product = brew.grades().get(grade);
                    pages.add(
                            new Page(
                                    path,
                                    "brew/" + product,
                                    parts,
                                    List.of(new Fluid(WATER, brew.waterMb())),
                                    List.of(),
                                    List.of(new Fluid(product, brew.outputMb())),
                                    spec(path).ticks() * (grade + 1),
                                    0,
                                    "grade.cvera." + (grade + 1)));
                }
            }
        }
        for (var still : catalog.stills().values())
            pages.add(
                    new Page(
                            "distiller",
                            "still/" + still.input(),
                            List.of(),
                            List.of(new Fluid(still.input(), still.inputMb())),
                            List.of(),
                            List.of(new Fluid(still.output(), still.outputMb())),
                            still.ticks(),
                            still.fePerTick(),
                            still.inputMb() + " mB → " + still.outputMb() + " mB"));
        var cost = spec("rectifier");
        for (var wine : catalog.wines().values())
            pages.add(
                    new Page(
                            "rectifier",
                            "ethanol/" + wine.fluid(),
                            List.of(),
                            List.of(new Fluid(wine.fluid(), 250)),
                            List.of(),
                            List.of(new Fluid("cvera:ethanol", wine.ethanolMbPer250())),
                            cost.ticks(),
                            cost.fePerTick(),
                            wine.ethanolMbPer250()
                                    + " mB × 96 FE/mB = "
                                    + wine.ethanolMbPer250() * 96
                                    + " FE"));
    }

    private void processes(List<Page> pages) {
        catalog.processes()
                .forEach(
                        (machine, recipes) -> {
                            if (!machine.startsWith("cvera:")
                                    || !CATEGORIES.contains(machine.substring(6))) return;
                            for (var process : recipes) {
                                var parts = new ArrayList<Part>();
                                for (var i : process.inputs())
                                    parts.add(choice(process.id(), i, parts.size()));
                                pages.add(
                                        new Page(
                                                machine.substring(6),
                                                "addon/" + process.id(),
                                                parts,
                                                process.fluids(),
                                                process.outputs().stream()
                                                        .map(o -> product(o.key(), o.count()))
                                                        .toList(),
                                                process.fluidOutputs(),
                                                process.ticks(),
                                                process.fePerTick(),
                                                ""));
                            }
                        });
    }

    // JEI and EMI display the host's own filling category. Wikiera additionally needs these
    // lookups.
    private void packaging(List<Page> pages) {
        for (var bottle : catalog.containers().values()) {
            var fluid = List.of(new Fluid(bottle.fluid(), bottle.amountMb()));
            pages.add(
                    new Page(
                            "mhera:fluid_bottler",
                            "fill/" + bottle.filled(),
                            List.of(product(bottle.empty(), 1)),
                            fluid,
                            List.of(product(bottle.filled(), 1)),
                            List.of(),
                            100,
                            8,
                            ""));
            if (bottle.reversible())
                pages.add(
                        new Page(
                                "mhera:fluid_bottler",
                                "empty/" + bottle.filled(),
                                List.of(product(bottle.filled(), 1)),
                                List.of(),
                                List.of(product(bottle.empty(), 1)),
                                fluid,
                                100,
                                8,
                                ""));
        }
    }
}
