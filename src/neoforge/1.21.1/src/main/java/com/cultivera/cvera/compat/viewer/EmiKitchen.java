package com.cultivera.cvera.compat.viewer;

import dev.emi.emi.api.EmiRegistry;
import vectorwing.farmersdelight.integration.emi.FDRecipeCategories;

final class EmiKitchen {
    private EmiKitchen() {}

    static void register(EmiRegistry registry) {
        CultiveraEmi.kitchen(registry, FDRecipeCategories.COOKING, "electric_pot");
        CultiveraEmi.kitchen(registry, FDRecipeCategories.CUTTING, "electric_board");
    }
}
