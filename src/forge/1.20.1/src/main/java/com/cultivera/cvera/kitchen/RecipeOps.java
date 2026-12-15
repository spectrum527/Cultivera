package com.cultivera.cvera.kitchen;

import java.util.List;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraftforge.items.wrapper.RecipeWrapper;
import vectorwing.farmersdelight.common.crafting.CuttingBoardRecipe;

final class RecipeOps {
    private RecipeOps() {}

    static ItemStack preview(Recipe<?> recipe, Level level) {
        return recipe.getResultItem(level.registryAccess());
    }

    static <I extends Container> ItemStack assemble(Recipe<I> recipe, I input, Level level) {
        return recipe.assemble(input, level.registryAccess());
    }

    static List<ItemStack> roll(
            CuttingBoardRecipe recipe, RecipeWrapper input, Level level, ItemStack tool) {
        var fortune = EnchantmentHelper.getTagEnchantmentLevel(Enchantments.BLOCK_FORTUNE, tool);
        return recipe.rollResults(level.getRandom(), fortune, input);
    }
}
