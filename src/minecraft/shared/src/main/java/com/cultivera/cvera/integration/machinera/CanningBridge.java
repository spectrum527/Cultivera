package com.cultivera.cvera.integration.machinera;

import com.cultivera.cvera.catalog.CatalogSnapshot;
import com.cultivera.cvera.catalog.Profiles;
import com.machinera.mhera.industrial.ContainerFillingProvider;
import com.machinera.mhera.industrial.WorkshopIngredient;
import com.machinera.mhera.industrial.WorkshopOutput;
import com.machinera.mhera.industrial.WorkshopRecipe;
import com.machinera.mhera.industrial.WorkshopRecipeRegistry;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Publishes the effective catalog to Machinera. In a shared JVM the integrated server owns the
 * process-wide tables. A remote client owns its own copy until disconnect.
 */
public final class CanningBridge {
    private static final String OWNER = "cvera:canning";
    private static final WorkshopIngredient EMPTY_CAN =
            new WorkshopIngredient("cvera:empty_can", 1);

    private CanningBridge() {}

    /** Checks the actual packaging API at mod construction. */
    public static void requireApi() {
        try {
            ContainerFillingProvider.mappings();
            if (!"mhera:ethanol"
                    .equals(
                            com.machinera.mhera.logistics.CellFamily.fluidForNamedCell(
                                    "mhera:ethanol_cell"))) {
                throw new IllegalStateException(
                        "Cultivera requires a matching Machinera build with built-in ethanol. "
                                + "请同时更新机电纪元和农厨纪元，机电纪元需要包含乙醇。");
            }
        } catch (NoClassDefFoundError | NoSuchMethodError missing) {
            throw new IllegalStateException(
                    "Cultivera needs Machinera with the ContainerFillingProvider API. "
                            + "Install Machinera 4.x. "
                            + "农厨纪元需要带定量装瓶接口的机电纪元，请安装 4.x。",
                    missing);
        }
    }

    /** Replace both tables on the game thread before publishing the matching catalog. */
    public static synchronized void install(CatalogSnapshot catalog) {
        var cans =
                catalog.cans().values().stream()
                        .sorted(Comparator.comparing(Profiles.Food::can))
                        .map(CanningBridge::recipe)
                        .toList();
        var containers =
                catalog.containers().values().stream()
                        .sorted(Comparator.comparing(Profiles.Container::filled))
                        .map(
                                c ->
                                        new ContainerFillingProvider.Mapping(
                                                c.empty(),
                                                c.filled(),
                                                c.fluid(),
                                                c.amountMb(),
                                                c.reversible()))
                        .toList();
        // Resolve ambiguous glass bottle pairs before publishing the solid table.
        ContainerFillingProvider.replace(OWNER, containers);
        WorkshopRecipeRegistry.replaceDynamicRecipes(
                OWNER, WorkshopRecipeRegistry.CANNER_BOTTLE, cans);
    }

    private static WorkshopRecipe recipe(Profiles.Food food) {
        return new WorkshopRecipe(
                "cvera:canning/" + food.can().replace(':', '/'),
                List.of(EMPTY_CAN, new WorkshopIngredient(food.input(), 1)),
                List.of(new WorkshopOutput(food.can(), 1)),
                Map.of(WorkshopRecipe.DEFAULT_CANNING_INPUTS, 3));
    }

    /** Withdraw both tables if a session cannot restore the baseline packaging on disconnect. */
    public static synchronized void clear() {
        ContainerFillingProvider.replace(OWNER, List.of());
        WorkshopRecipeRegistry.clearDynamicRecipes(OWNER);
    }
}
