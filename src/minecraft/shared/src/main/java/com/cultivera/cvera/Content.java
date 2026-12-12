package com.cultivera.cvera;

import com.cultivera.cvera.agriculture.FarmRecipes;
import com.cultivera.cvera.agriculture.Fields;
import com.cultivera.cvera.catalog.Catalogs;
import com.cultivera.cvera.cellar.Cellar;
import com.cultivera.cvera.flask.MealFlask;
import com.cultivera.cvera.food.Processing;
import com.cultivera.cvera.food.Serving;
import com.cultivera.cvera.integration.machinera.CanningBridge;
import com.cultivera.cvera.kitchen.KitchenRecipes;
import com.cultivera.cvera.machine.Machines;
import com.machinera.mhera.content.FluidFuelRegistry;
import com.machinera.mhera.logistics.CellFamily;
import java.util.*;
import java.util.function.*;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/** Registration is driven by the launch catalog. Recipes may change after registry freeze. */
public final class Content {
    private static final Map<String, Supplier<? extends Item>> ITEMS = new LinkedHashMap<>();
    private static final Set<String> LIQUIDS = new TreeSet<>();

    private Content() {}

    /** Lookup only after loader registry events have completed. Accepts a local path. */
    public static Item item(String path) {
        return Objects.requireNonNull(ITEMS.get(path), path).get();
    }

    static Set<String> liquids() {
        return Collections.unmodifiableSet(LIQUIDS);
    }

    static void display(Consumer<Item> out) {
        Machines.items().forEach(out);
        ITEMS.forEach(
                (path, item) -> {
                    if (Catalogs.visible("cvera:" + path)) out.accept(item.get());
                });
    }

    static void define(
            BiFunction<String, Supplier<Item>, Supplier<? extends Item>> registrar,
            BiFunction<String, Supplier<Block>, Supplier<? extends Block>> blocks) {
        var plan = Catalogs.plan();
        BiConsumer<String, Supplier<Item>> add =
                (path, factory) -> {
                    if (ITEMS.containsKey(path))
                        throw new IllegalArgumentException("Duplicate Cultivera item " + path);
                    ITEMS.put(path, registrar.apply(path, factory));
                };
        Fields.install(add, blocks);
        for (String part :
                List.of(
                        "flax_fiber",
                        "linen_strap",
                        "empty_can",
                        "wheat_flour",
                        "sorghum_flour",
                        "sorghum_dough",
                        "tomato_noodle_mix",
                        "corn_beef_patty_mix",
                        "grape_roll_dough"))
            add.accept(part, () -> new Item(new Item.Properties()));
        add.accept("roasted_corn", () -> edible(5, 6));
        add.accept("sorghum_flatbread", () -> edible(5, 5));
        add.accept("corn_beef_patty", () -> edible(6, 7));
        add.accept("grape_roll", () -> edible(5, 4));
        add.accept(
                "tomato_noodles", () -> new Serving("cvera:tomato_noodles", Serving.Kind.NOODLES));
        add.accept("meal_flask", MealFlask::new);
        add.accept("ethanol_cell", EthanolCell::new);
        LIQUIDS.add("ethanol");
        plan.cans().keySet().forEach(key -> serving(add, key, Serving.Kind.CAN));
        plan.liquids()
                .forEach(
                        (key, liquid) -> {
                            fluid(key);
                            serving(
                                    add,
                                    liquid.filled(),
                                    liquid.type().equals("porridge")
                                            ? Serving.Kind.BOWL
                                            : Serving.Kind.BOTTLE);
                        });
        plan.wines()
                .forEach(
                        (key, wine) -> {
                            fluid(key);
                            fluid(wine.barrelProduct());
                            serving(add, wine.bottle(), Serving.Kind.WINE);
                        });
        CellFamily.registerNamedCell(CellFamily.UNIVERSAL, "cvera:ethanol_cell", "cvera:ethanol");
        FluidFuelRegistry.registerSemifluidFuel("cvera:ethanol", 24, 1);
        FarmRecipes.register();
        Processing.register();
        Cellar.register();
        KitchenRecipes.register();
        Catalogs.watch((side, snapshot) -> CanningBridge.install(Catalogs.active()));
    }

    private static void serving(
            BiConsumer<String, Supplier<Item>> add, String key, Serving.Kind kind) {
        if (key.startsWith("cvera:")) add.accept(key.substring(6), () -> new Serving(key, kind));
    }

    private static void fluid(String key) {
        if (key.startsWith("cvera:")) LIQUIDS.add(key.substring(6));
    }

    static void ready() {
        var catalog = Catalogs.active();
        CanningBridge.install(catalog);
        com.mojang.logging.LogUtils.getLogger()
                .info(
                        "Cultivera ready: {} samples, {} cans, {} meal fluids, {} vintages.",
                        catalog.samples().size(),
                        catalog.cans().size(),
                        catalog.liquids().size(),
                        catalog.wines().size());
    }

    /** Plain edible item. Packaged food uses custom consumption to prevent re-canning. */
    public static Item edible(int hunger, float saturation) {
        return new Item(new Item.Properties().food(Ingredients.food(hunger, saturation)));
    }
}
