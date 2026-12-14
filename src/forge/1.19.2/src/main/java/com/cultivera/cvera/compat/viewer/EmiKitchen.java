package com.cultivera.cvera.compat.viewer;

import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import vectorwing.farmersdelight.common.registry.ModRecipeTypes;

/** Farmer's Delight 1.2.4 has no EMI plugin. Read the two native recipe types directly. */
final class EmiKitchen {
    private EmiKitchen() {}

    static void register(EmiRegistry registry) {
        var pot = CultiveraEmi.category("electric_pot");
        var board = CultiveraEmi.category("electric_board");
        registry.addCategory(pot);
        registry.addCategory(board);
        CultiveraEmi.kitchen(registry, pot, "electric_pot");
        CultiveraEmi.kitchen(registry, board, "electric_board");
        for (var recipe :
                registry.getRecipeManager().getAllRecipesFor(ModRecipeTypes.COOKING.get())) {
            var inputs = recipe.getIngredients().stream().map(EmiIngredient::of).toList();
            if (inputs.isEmpty()
                    || inputs.stream().anyMatch(EmiIngredient::isEmpty)
                    || recipe.getResultItem().isEmpty()) continue;
            registry.addRecipe(
                    new NativeDish(
                            pot,
                            recipe.getId(),
                            inputs,
                            EmiStack.of(recipe.getOutputContainer()),
                            List.of(EmiStack.of(recipe.getResultItem())),
                            recipe.getCookTime(),
                            power("electric_pot")));
        }
        for (var recipe :
                registry.getRecipeManager().getAllRecipesFor(ModRecipeTypes.CUTTING.get())) {
            var input = EmiIngredient.of(recipe.getIngredients().get(0));
            var tool = EmiIngredient.of(recipe.getTool());
            if (input.isEmpty() || tool.isEmpty()) continue;
            var results =
                    recipe.getRollableResults().stream()
                            .map(r -> EmiStack.of(r.getStack()).setChance(r.getChance()))
                            .toList();
            registry.addRecipe(
                    new NativeDish(
                            board,
                            recipe.getId(),
                            List.of(input),
                            tool,
                            results,
                            40,
                            power("electric_board")));
        }
    }

    private static int power(String path) {
        return com.cultivera.cvera.catalog.Catalogs.active()
                .machines()
                .get("cvera:" + path)
                .fePerTick();
    }

    private static final class NativeDish extends BasicEmiRecipe {
        private final int ticks;
        private final int power;

        NativeDish(
                EmiRecipeCategory category,
                ResourceLocation recipe,
                List<EmiIngredient> ingredients,
                EmiIngredient extra,
                List<EmiStack> products,
                int ticks,
                int power) {
            super(
                    category,
                    ResourceLocation.tryParse(
                            "cvera:/kitchen/" + recipe.toString().replace(':', '/')),
                    166,
                    66);
            inputs.addAll(ingredients);
            if (!extra.isEmpty()) catalysts.add(extra);
            outputs.addAll(products);
            this.ticks = ticks;
            this.power = power;
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {
            int i = 0;
            for (var input : inputs) {
                widgets.addSlot(input, 2 + i % 3 * 19, 2 + i / 3 * 19);
                i++;
            }
            if (!catalysts.isEmpty()) widgets.addSlot(catalysts.get(0), 72, 24);
            widgets.addFillingArrow(68, 4, Math.min(6000, ticks * 50));
            i = 0;
            for (var out : outputs) {
                widgets.addSlot(out, 111 + i % 2 * 19, 2 + i / 2 * 19).recipeContext(this);
                i++;
            }
            widgets.addText(
                    Component.literal(power + " FE/t  ·  " + ticks + " t"),
                    3,
                    51,
                    0xff555555,
                    false);
        }
    }
}
