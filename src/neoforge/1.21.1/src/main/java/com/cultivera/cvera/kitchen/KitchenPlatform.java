package com.cultivera.cvera.kitchen;

import com.cultivera.cvera.kitchen.KitchenRecipes.Cut;
import com.cultivera.cvera.kitchen.KitchenRecipes.Entry;
import com.cultivera.cvera.kitchen.KitchenRecipes.Fried;
import com.cultivera.cvera.kitchen.KitchenRecipes.Meal;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.wrapper.RecipeWrapper;
import vectorwing.farmersdelight.common.crafting.CuttingBoardRecipeInput;
import vectorwing.farmersdelight.common.registry.ModRecipeTypes;
import vectorwing.farmersdelight.common.utility.ItemUtils;

final class KitchenPlatform {
    private KitchenPlatform() {}

    static ItemStack preview(Recipe<?> recipe, Level level) {
        return recipe.getResultItem(level.registryAccess());
    }

    static boolean same(ItemStack a, ItemStack b) {
        return ItemStack.isSameItemSameComponents(a, b);
    }

    static <I extends RecipeInput, T extends Recipe<I>> List<Entry<T>> all(
            Level level, RecipeType<T> type) {
        return level.getRecipeManager().getAllRecipesFor(type).stream()
                .map(r -> new Entry<>(r.id().toString(), r.value()))
                .toList();
    }

    private static <I extends RecipeInput, T extends Recipe<I>> Entry<T> find(
            Level level, RecipeType<T> type, I input, String filter) {
        if (filter.isEmpty())
            return level.getRecipeManager()
                    .getRecipeFor(type, input, level)
                    .map(r -> new Entry<>(r.id().toString(), r.value()))
                    .orElse(null);
        for (var candidate : all(level, type)) {
            if (candidate.selected(filter) && candidate.recipe().matches(input, level))
                return candidate;
        }
        return null;
    }

    static Meal cook(Level level, List<ItemStack> ingredients, String filter) {
        var handler = new ItemStackHandler(9);
        for (int i = 0; i < ingredients.size(); i++)
            handler.setStackInSlot(i, ingredients.get(i).copy());
        var input = new RecipeWrapper(handler);
        var match = find(level, ModRecipeTypes.COOKING.get(), input, filter);
        return match == null
                ? null
                : new Meal(
                        match.id(),
                        match.recipe(),
                        match.recipe().assemble(input, level.registryAccess()));
    }

    static Cut cut(Level level, ItemStack ingredient, ItemStack tool, String filter) {
        var match =
                find(
                        level,
                        ModRecipeTypes.CUTTING.get(),
                        new CuttingBoardRecipeInput(ingredient.copy(), tool.copy()),
                        filter);
        if (match == null) return null;
        var inventory = new ItemStackHandler(1);
        inventory.setStackInSlot(0, ingredient.copy());
        var wrapper = new RecipeWrapper(inventory);
        return new Cut(
                match.id(),
                match.recipe(),
                () ->
                        match.recipe()
                                .rollResults(
                                        level.getRandom(),
                                        ItemUtils.getValidatedEnchantmentLevel(
                                                Enchantments.FORTUNE, level.registryAccess(), tool),
                                        wrapper));
    }

    static ItemStack damage(ServerLevel level, ItemStack stack) {
        if (stack.isDamageableItem()) stack.hurtAndBreak(1, level, null, ignored -> {});
        return stack;
    }

    static Fried fry(Level level, ItemStack ingredient, String filter) {
        var input = new SingleRecipeInput(ingredient.copy());
        var match = find(level, RecipeType.CAMPFIRE_COOKING, input, filter);
        return match == null
                ? null
                : new Fried(
                        match.id(),
                        match.recipe().getCookingTime(),
                        match.recipe().assemble(input, level.registryAccess()));
    }
}
