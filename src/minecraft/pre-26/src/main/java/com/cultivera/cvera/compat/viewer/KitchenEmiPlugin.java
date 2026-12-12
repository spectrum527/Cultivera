package com.cultivera.cvera.compat.viewer;

import com.cultivera.cvera.catalog.Catalogs;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.VanillaEmiRecipeCategories;

/** Additional kitchen workstations for game versions supporting Farmer's Delight. */
@EmiEntrypoint
public final class KitchenEmiPlugin implements EmiPlugin {
    @Override
    public void register(EmiRegistry registry) {
        if (Catalogs.modules().enabled("farmersdelight")) {
            CultiveraEmi.kitchen(
                    registry, VanillaEmiRecipeCategories.CAMPFIRE_COOKING, "electric_skillet");
            EmiKitchen.register(registry);
        }
    }
}
