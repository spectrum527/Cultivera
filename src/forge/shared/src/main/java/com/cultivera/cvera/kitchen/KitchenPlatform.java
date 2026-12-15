package com.cultivera.cvera.kitchen;

import com.cultivera.cvera.kitchen.KitchenRecipes.Cut;
import com.cultivera.cvera.kitchen.KitchenRecipes.Entry;
import com.cultivera.cvera.kitchen.KitchenRecipes.Fried;
import com.cultivera.cvera.kitchen.KitchenRecipes.Meal;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.wrapper.RecipeWrapper;
import vectorwing.farmersdelight.common.registry.ModRecipeTypes;

final class KitchenPlatform {
    private KitchenPlatform() {}

    static ItemStack preview(Recipe<?> recipe, Level level) {
        return RecipeOps.preview(recipe, level);
    }

    static boolean same(ItemStack a, ItemStack b) {
        return ItemStack.isSameItemSameTags(a, b) && a.areCapsCompatible(b);
    }

    static <I extends Container, T extends Recipe<I>> List<Entry<T>> all(
            Level level, RecipeType<T> type) {
        return level.getRecipeManager().getAllRecipesFor(type).stream()
                .map(r -> new Entry<>(r.getId().toString(), r))
                .toList();
    }

    private static <I extends Container, T extends Recipe<I>> T find(
            Level level, RecipeType<T> type, I input, String filter) {
        if (filter.isEmpty())
            return level.getRecipeManager().getRecipeFor(type, input, level).orElse(null);
        for (var candidate : all(level, type)) {
            if (candidate.selected(filter) && candidate.recipe().matches(input, level))
                return candidate.recipe();
        }
        return null;
    }

    static Meal cook(Level level, List<ItemStack> ingredients, String filter) {
        var handler = new ItemStackHandler(9);
        for (int i = 0; i < ingredients.size(); i++)
            handler.setStackInSlot(i, ingredients.get(i).copy());
        var input = new RecipeWrapper(handler);
        var recipe = find(level, ModRecipeTypes.COOKING.get(), input, filter);
        return recipe == null
                ? null
                : new Meal(
                        recipe.getId().toString(),
                        recipe,
                        RecipeOps.assemble(recipe, input, level));
    }

    static Cut cut(Level level, ItemStack ingredient, ItemStack tool, String filter) {
        var handler = new ItemStackHandler(1);
        handler.setStackInSlot(0, ingredient.copy());
        var input = new RecipeWrapper(handler);
        // Forge exposes all recipes for the ingredient. The chosen tool disambiguates them.
        for (var recipe :
                level.getRecipeManager()
                        .getRecipesFor(ModRecipeTypes.CUTTING.get(), input, level)) {
            var id = recipe.getId().toString();
            if ((!filter.isEmpty() && !filter.equals(id)) || !recipe.getTool().test(tool)) continue;
            return new Cut(id, recipe, () -> RecipeOps.roll(recipe, input, level, tool));
        }
        return null;
    }

    static ItemStack damage(ServerLevel level, ItemStack stack) {
        if (stack.isDamageableItem() && stack.hurt(1, level.getRandom(), null)) stack.shrink(1);
        return stack;
    }

    static Fried fry(Level level, ItemStack ingredient, String filter) {
        var input = new SimpleContainer(ingredient.copy());
        var recipe = find(level, RecipeType.CAMPFIRE_COOKING, input, filter);
        return recipe == null
                ? null
                : new Fried(
                        recipe.getId().toString(),
                        recipe.getCookingTime(),
                        RecipeOps.assemble(recipe, input, level));
    }
}
