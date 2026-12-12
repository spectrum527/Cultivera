package com.cultivera.cvera.compat.viewer;

import com.cultivera.cvera.catalog.CatalogSnapshot;
import com.cultivera.cvera.catalog.Catalogs;
import com.cultivera.cvera.catalog.Profiles.Fluid;
import com.cultivera.cvera.compat.viewer.RecipePages.Page;
import com.cultivera.cvera.compat.viewer.RecipePages.Part;
import com.cultivera.cvera.machine.MachineMenu;
import com.cultivera.cvera.machine.Machines;
import com.machinera.mhera.industrial.WorkshopPlatform;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.recipe.VanillaEmiRecipeCategories;
import dev.emi.emi.api.recipe.handler.EmiCraftContext;
import dev.emi.emi.api.recipe.handler.StandardRecipeHandler;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import dev.emi.emi.runtime.EmiReloadManager;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.Slot;

/** Loaded by EMI only. Registration rebuilds all categories from the current catalog generation. */
@EmiEntrypoint
public final class CultiveraEmi implements EmiPlugin {
    private static volatile CatalogSnapshot registered;
    private static boolean watching;

    @Override
    public void register(EmiRegistry registry) {
        registered = Catalogs.active();
        var pages = RecipePages.active();
        for (String path : RecipePages.CATEGORIES) {
            var entries = pages.stream().filter(p -> p.machine().equals(path)).toList();
            if (entries.isEmpty()) continue;
            var category = category(path);
            registry.addCategory(category);
            registry.addWorkstation(category, icon(path));
            for (var page : entries) registry.addRecipe(new Display(category, page));
        }
        kitchen(registry, VanillaEmiRecipeCategories.CAMPFIRE_COOKING, "electric_skillet");
        EmiKitchen.register(registry);
        registry.addRecipeHandler(Machines.menu(), new Transfer());
        watch();
    }

    private static synchronized void watch() {
        if (watching) return;
        watching = true;
        Catalogs.watch(
                (side, snapshot) -> {
                    if (side != Catalogs.Side.CLIENT) return;
                    Minecraft.getInstance()
                            .execute(
                                    () -> {
                                        if (Minecraft.getInstance().level == null) {
                                            registered = null;
                                            return;
                                        }
                                        if (registered != Catalogs.active()
                                                && EmiReloadManager.isLoaded())
                                            EmiReloadManager.reload();
                                    });
                });
    }

    private static EmiStack icon(String path) {
        return EmiStack.of(WorkshopPlatform.itemStack("cvera:" + path, 1));
    }

    static EmiRecipeCategory category(String path) {
        return new EmiRecipeCategory(ResourceLocation.tryParse("cvera:" + path), icon(path)) {
            @Override
            public Component getName() {
                return WorkshopPlatform.itemStack("cvera:" + path, 1).getHoverName();
            }
        };
    }

    static void kitchen(EmiRegistry registry, EmiRecipeCategory type, String machine) {
        registry.addWorkstation(type, icon(machine));
        registry.addWorkstation(type, icon("kitchen_base"));
    }

    private static EmiIngredient ingredient(Part part) {
        var choices = part.stacks().stream().map(EmiStack::of).toList();
        return choices.size() == 1 ? choices.get(0) : EmiIngredient.of(choices, part.count());
    }

    private static EmiStack fluid(Fluid f) {
        return EmiStack.of(
                WorkshopPlatform.fluid(f.fluid(), f.amountMb()).getFluid(), f.amountMb());
    }

    private static final class Display extends BasicEmiRecipe {
        private final Page page;
        private final List<EmiIngredient> solids = new ArrayList<>();

        Display(EmiRecipeCategory category, Page page) {
            super(
                    category,
                    ResourceLocation.tryParse(
                            "cvera:/" + page.machine() + "/" + page.key().replace(':', '/')),
                    166,
                    54);
            this.page = page;
            for (var part : page.inputs()) {
                var stack = ingredient(part);
                solids.add(stack);
                if (part.retained()) catalysts.add(stack);
                else inputs.add(stack);
            }
            for (var f : page.drains()) inputs.add(fluid(f));
            for (var part : page.outputs()) outputs.add(EmiStack.of(part.stacks().get(0)));
            for (var f : page.fills()) outputs.add(fluid(f));
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {
            int n = 0;
            for (var stack : solids) {
                var slot = widgets.addSlot(stack, 2 + n * 19, 4);
                if (page.inputs().get(n).retained())
                    slot.appendTooltip(Component.translatable("viewer.cvera.retained"));
                n++;
            }
            for (var f : page.drains()) {
                widgets.addTank(fluid(f), 2 + n * 19, 4, 18, 18, f.amountMb())
                        .appendTooltip(Component.translatable("viewer.cvera.manual_fluid"));
                n++;
            }
            widgets.addFillingArrow(83, 5, Math.max(500, Math.min(6000, page.ticks() * 50)));
            n = 0;
            for (var part : page.outputs()) {
                widgets.addSlot(outputs.get(n), 114 + n * 19, 4).recipeContext(this);
                n++;
            }
            for (var f : page.fills()) {
                widgets.addTank(outputs.get(n), 114 + n * 19, 4, 18, 18, f.amountMb())
                        .recipeContext(this);
                n++;
            }
            widgets.addText(Component.literal(page.cost()), 3, 29, 0xff414141, false);
            widgets.addText(Component.literal(page.details()), 3, 41, 0xff5b5b5b, false);
        }
    }

    // The EMI handler receives only solids. The registered display recipe retains true fluid costs.
    private static final class TransferView extends BasicEmiRecipe {
        TransferView(Display display) {
            super(
                    display.getCategory(),
                    display.getId(),
                    display.getDisplayWidth(),
                    display.getDisplayHeight());
            inputs.addAll(display.solids);
            outputs.addAll(display.getOutputs());
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {}
    }

    private static final class Transfer implements StandardRecipeHandler<MachineMenu> {
        private static String target(EmiRecipe recipe) {
            if (recipe instanceof Display display) return display.page.machine();
            if (recipe.getCategory() == VanillaEmiRecipeCategories.CAMPFIRE_COOKING)
                return "electric_skillet";
            return switch (recipe.getCategory().getId().toString()) {
                case "farmersdelight:cooking", "cvera:electric_pot" -> "electric_pot";
                case "farmersdelight:cutting", "cvera:electric_board" -> "electric_board";
                default -> "";
            };
        }

        @Override
        public boolean supportsRecipe(EmiRecipe recipe) {
            return recipe instanceof Display display
                    ? display.page.hasItemsToTransfer()
                    : !target(recipe).isEmpty();
        }

        @Override
        public List<Slot> getInputSources(MachineMenu menu) {
            var result = new ArrayList<>(RecipeTransfer.inventory(menu));
            result.addAll(getCraftingSlots(menu));
            return result;
        }

        @Override
        public List<Slot> getCraftingSlots(MachineMenu menu) {
            return RecipeTransfer.inputs(menu, false);
        }

        private static boolean accepts(EmiRecipe recipe, EmiCraftContext<MachineMenu> ctx) {
            return RecipeTransfer.accepts(
                    ctx.getScreenHandler(),
                    target(recipe),
                    recipe instanceof Display d ? d.page : null);
        }

        private static EmiRecipe physical(EmiRecipe recipe) {
            return recipe instanceof Display d ? new TransferView(d) : recipe;
        }

        @Override
        public boolean canCraft(EmiRecipe recipe, EmiCraftContext<MachineMenu> context) {
            return accepts(recipe, context)
                    && StandardRecipeHandler.super.canCraft(physical(recipe), context);
        }

        @Override
        public boolean craft(EmiRecipe recipe, EmiCraftContext<MachineMenu> context) {
            return accepts(recipe, context)
                    && StandardRecipeHandler.super.craft(physical(recipe), context);
        }
    }
}
