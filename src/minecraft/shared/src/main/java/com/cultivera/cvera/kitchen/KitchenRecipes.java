package com.cultivera.cvera.kitchen;

import com.cultivera.cvera.catalog.Catalogs;
import com.cultivera.cvera.machine.MachineInput;
import com.cultivera.cvera.machine.MachinePlan;
import com.cultivera.cvera.machine.MachinePreset;
import com.cultivera.cvera.machine.MachineRecipe;
import com.cultivera.cvera.machine.MachineRecipes;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import vectorwing.farmersdelight.common.block.SkilletBlock;
import vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity;
import vectorwing.farmersdelight.common.crafting.CookingPotRecipe;
import vectorwing.farmersdelight.common.crafting.CuttingBoardRecipe;
import vectorwing.farmersdelight.common.registry.ModRecipeTypes;

/** Real recipe-manager integration. One recipe ID and one complete output stack per operation. */
public final class KitchenRecipes {
    private KitchenRecipes() {}

    /** Registers the three appliances once during common mod setup on either loader. */
    public static void register() {
        MachineRecipes.bind("electric_pot", new Pot());
        MachineRecipes.bind("electric_board", new Board());
        MachineRecipes.bind("electric_skillet", new Skillet());
    }

    record Entry<T>(String id, T recipe) {
        boolean selected(String filter) {
            return filter.isEmpty() || id.equals(filter);
        }
    }

    record Meal(String id, CookingPotRecipe recipe, ItemStack result) {}

    record Cut(String id, CuttingBoardRecipe recipe, Supplier<List<ItemStack>> roll) {}

    record Fried(String id, int campfireTicks, ItemStack result) {}

    private static String selection(MachineInput in) {
        return in.locked().isEmpty() ? in.filter() : in.locked();
    }

    private static ItemStack single(ItemStack input) {
        if (input.isEmpty()) return ItemStack.EMPTY;
        var copy = input.copy();
        copy.setCount(1);
        return copy;
    }

    private static void returnContainer(MachinePlan plan, ItemStack item, boolean cooking) {
        var remainder = item.getCraftingRemainingItem();
        if (remainder.isEmpty() && cooking) {
            var override = CookingPotBlockEntity.INGREDIENT_REMAINDER_OVERRIDES.get(item.getItem());
            if (override != null) remainder = override.getDefaultInstance();
        }
        if (!remainder.isEmpty()) plan.give("remainder", remainder);
    }

    private static int power(MachineInput in) {
        return Catalogs.active().machines().get("cvera:" + in.layout().path()).fePerTick();
    }

    private abstract static class Appliance implements MachineRecipe {
        abstract boolean acceptsNative(MachineInput in, int slot, String role, ItemStack stack);

        abstract MachinePlan nativePlan(MachineInput in);

        @Override
        public final boolean accepts(MachineInput in, int slot, String role, ItemStack stack) {
            if (in.level() == null || stack.isEmpty()) return false;
            return acceptsNative(in, slot, role, stack)
                    || KitchenExtensions.accepts(in, slot, role, stack);
        }

        @Override
        public final MachinePlan resolve(MachineInput in) {
            if (!(in.level() instanceof ServerLevel)) return null;
            var nativePlan = nativePlan(in);
            return nativePlan == null
                    ? KitchenExtensions.resolve(in, selection(in), power(in))
                    : nativePlan;
        }
    }

    private static final class Pot extends Appliance {
        private static ItemStack vessel(CookingPotRecipe recipe, ItemStack result) {
            var dish = recipe.getOutputContainer();
            return single(dish.isEmpty() ? result.getCraftingRemainingItem() : dish);
        }

        @Override
        public Map<String, MachinePreset> presets(ServerLevel level) {
            var entries = new TreeMap<String, MachinePreset>();
            for (var entry : KitchenPlatform.all(level, ModRecipeTypes.COOKING.get())) {
                try {
                    var recipe = entry.recipe();
                    var result = KitchenPlatform.preview(recipe, level);
                    if (result.isEmpty()) continue;
                    var parts = new ArrayList<MachinePreset.Part>();
                    for (var ingredient : recipe.getIngredients()) {
                        var options = ingredient.getItems();
                        if (options.length == 0) break;
                        parts.add(new MachinePreset.Part(options[0], ingredient::test));
                    }
                    if (!parts.isEmpty() && parts.size() == recipe.getIngredients().size())
                        entries.put(
                                entry.id(),
                                new MachinePreset(parts, result, vessel(recipe, result)));
                } catch (RuntimeException | LinkageError ex) {
                    MachineRecipes.failed(entry.id(), "cooking preview", ex);
                }
            }
            Catalogs.extensions()
                    .kitchens()
                    .forEach(
                            (id, handler) -> {
                                try {
                                    if (handler instanceof ItemStackKitchenAdapter adapter
                                            && adapter.machine().equals("electric_pot")) {
                                        var preset = adapter.preset();
                                        if (preset != null) entries.putIfAbsent(id, preset);
                                    }
                                } catch (RuntimeException | LinkageError ex) {
                                    MachineRecipes.failed(id, "kitchen preview", ex);
                                }
                            });
            return entries;
        }

        @Override
        boolean acceptsNative(MachineInput in, int slot, String role, ItemStack stack) {
            for (var candidate : KitchenPlatform.all(in.level(), ModRecipeTypes.COOKING.get())) {
                if (!candidate.selected(in.filter())) continue;
                var recipe = candidate.recipe();
                if (role.equals("dish")) {
                    var dish = vessel(recipe, KitchenPlatform.preview(recipe, in.level()));
                    if (!dish.isEmpty() && KitchenPlatform.same(stack, dish)) return true;
                } else if (role.equals("ingredient")) {
                    var ingredients = recipe.getIngredients();
                    if (!in.filter().isEmpty()) {
                        if (slot < ingredients.size() && ingredients.get(slot).test(stack))
                            return true;
                    } else if (ingredients.stream().anyMatch(i -> i.test(stack))) return true;
                }
            }
            return false;
        }

        @Override
        MachinePlan nativePlan(MachineInput in) {
            List<ItemStack> ingredients = new ArrayList<>(6);
            for (int i = 0; i < 6; i++) ingredients.add(single(in.item(i)));
            if (ingredients.stream().allMatch(ItemStack::isEmpty)) return null;
            var meal = KitchenPlatform.cook(in.level(), ingredients, selection(in));
            if (meal == null || meal.result().isEmpty()) return null;
            var plan =
                    MachinePlan.of(meal.id(), meal.recipe().getCookTime(), power(in))
                            .give("holding", meal.result())
                            .serve(vessel(meal.recipe(), meal.result()));
            for (int i = 0; i < 6; i++) {
                var item = ingredients.get(i);
                if (item.isEmpty()) continue;
                plan.take(i, 1);
                returnContainer(plan, item, true);
            }
            return plan;
        }
    }

    private static final class Board extends Appliance {
        @Override
        boolean acceptsNative(MachineInput in, int slot, String role, ItemStack stack) {
            if (!role.equals("tool") && !role.equals("ingredient")) return false;
            var ingredient = single(slot == 0 ? stack : in.item(0));
            var tool = single(slot == 1 ? stack : in.item(1));
            for (var candidate : KitchenPlatform.all(in.level(), ModRecipeTypes.CUTTING.get())) {
                if (!candidate.selected(in.filter())) continue;
                var recipe = candidate.recipe();
                if (!tool.isEmpty() && !recipe.getTool().test(tool)) continue;
                if (ingredient.isEmpty()
                        || recipe.getIngredients().stream().anyMatch(i -> i.test(ingredient)))
                    return true;
            }
            return false;
        }

        @Override
        MachinePlan nativePlan(MachineInput in) {
            var source = single(in.item(0));
            var tool = in.item(1);
            if (source.isEmpty() || tool.isEmpty()) return null;
            var cut = KitchenPlatform.cut(in.level(), source, tool, selection(in));
            if (cut == null) return null;
            var cost = Catalogs.active().machines().get("cvera:electric_board");
            var plan = MachinePlan.of(cut.id(), cost.ticks(), cost.fePerTick()).take(0, 1);
            for (var possible : cut.recipe().getResults()) {
                if (!possible.isEmpty()) plan.give("output", possible);
            }
            returnContainer(plan, source, false);
            return plan.cut(
                    1,
                    cut.roll(),
                    stack -> KitchenPlatform.damage((ServerLevel) in.level(), stack));
        }
    }

    private static final class Skillet extends Appliance {
        @Override
        boolean acceptsNative(MachineInput in, int slot, String role, ItemStack stack) {
            return role.equals("ingredient")
                    && KitchenPlatform.fry(in.level(), single(stack), in.filter()) != null;
        }

        @Override
        MachinePlan nativePlan(MachineInput in) {
            var source = single(in.item(0));
            if (source.isEmpty()) return null;
            var fried = KitchenPlatform.fry(in.level(), source, selection(in));
            if (fried == null || fried.result().isEmpty()) return null;
            int ticks = SkilletBlock.getSkilletCookingTime(fried.campfireTicks(), 0);
            var plan =
                    MachinePlan.of(fried.id(), ticks, power(in))
                            .take(0, 1)
                            .give("output", fried.result());
            returnContainer(plan, source, false);
            return plan;
        }
    }
}
