package com.cultivera.cvera.compat.viewer;

import com.cultivera.cvera.compat.viewer.RecipePages.Page;
import java.util.LinkedHashMap;
import java.util.Map;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

/** Adapts the platform's JEI identifier and workstation API. */
abstract class JeiPlatform implements IModPlugin {
    final Map<String, IRecipeType<Page>> types = new LinkedHashMap<>();

    static IRecipeType<Page> type(String path) {
        return IRecipeType.create("cvera", path, Page.class);
    }

    record Category(IGuiHelper gui, IRecipeType<Page> getRecipeType, String path)
            implements JeiDrawing {}

    record Transfer<R>(IRecipeType<R> getRecipeType, String path)
            implements CultiveraJei.MachineTransfer<R> {}

    static void fluid(IRecipeSlotBuilder slot, Fluid fluid, int amount) {
        slot.add(fluid, amount);
    }

    @Override
    public Identifier getPluginUid() {
        return Identifier.tryParse("cvera:machines");
    }

    static void station(
            IRecipeCatalystRegistration registration, ItemStack item, IRecipeType<Page> type) {
        registration.addCraftingStation(type, item);
    }
}
