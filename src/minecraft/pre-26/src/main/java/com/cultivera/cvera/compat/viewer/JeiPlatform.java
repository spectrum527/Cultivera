package com.cultivera.cvera.compat.viewer;

import com.cultivera.cvera.catalog.Catalogs;
import com.cultivera.cvera.compat.viewer.RecipePages.Page;
import java.util.LinkedHashMap;
import java.util.Map;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import vectorwing.farmersdelight.integration.jei.FDRecipeTypes;

/** Adapts the platform's JEI identifier and workstation API. */
abstract class JeiPlatform implements IModPlugin {
    final Map<String, RecipeType<Page>> types = new LinkedHashMap<>();

    static RecipeType<Page> type(String path) {
        return RecipeType.create("cvera", path, Page.class);
    }

    record Category(IGuiHelper gui, RecipeType<Page> getRecipeType, String path)
            implements JeiDrawing {}

    record Transfer<R>(RecipeType<R> getRecipeType, String path)
            implements CultiveraJei.MachineTransfer<R> {}

    static void fluid(IRecipeSlotBuilder slot, Fluid fluid, int amount) {
        slot.addFluidStack(fluid, amount);
    }

    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.tryParse("cvera:machines");
    }

    static void station(
            IRecipeCatalystRegistration registration, ItemStack item, RecipeType<Page> type) {
        registration.addRecipeCatalyst(item, type);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        if (!Catalogs.modules().enabled("farmersdelight")) return;
        registration.addRecipeCatalyst(CultiveraJei.icon("electric_pot"), FDRecipeTypes.COOKING);
        registration.addRecipeCatalyst(CultiveraJei.icon("electric_board"), FDRecipeTypes.CUTTING);
        registration.addRecipeCatalyst(
                CultiveraJei.icon("electric_skillet"), RecipeTypes.CAMPFIRE_COOKING);
        registration.addRecipeCatalyst(
                CultiveraJei.icon("kitchen_base"),
                FDRecipeTypes.COOKING,
                FDRecipeTypes.CUTTING,
                RecipeTypes.CAMPFIRE_COOKING);
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        if (!Catalogs.modules().enabled("farmersdelight")) return;
        registration.addRecipeTransferHandler(
                new Transfer<>(FDRecipeTypes.COOKING, "electric_pot"));
        registration.addRecipeTransferHandler(
                new Transfer<>(FDRecipeTypes.CUTTING, "electric_board"));
        registration.addRecipeTransferHandler(
                new Transfer<>(RecipeTypes.CAMPFIRE_COOKING, "electric_skillet"));
    }
}
