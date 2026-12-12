package com.cultivera.cvera.kitchen;

import com.cultivera.cvera.catalog.Catalogs;
import com.cultivera.cvera.machine.MachineInput;
import com.cultivera.cvera.machine.MachinePlan;
import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

/** Provider order follows the registry's sorted qualified IDs, after native recipe resolution. */
final class KitchenExtensions {
    private KitchenExtensions() {}

    static boolean accepts(MachineInput in, int slot, String role, ItemStack stack) {
        if (!role.equals("ingredient") && !role.equals("tool") && !role.equals("dish"))
            return false;
        for (var entry : Catalogs.extensions().kitchens().entrySet()) {
            if (!in.filter().isEmpty() && !entry.getKey().equals(in.filter())) continue;
            if (entry.getValue() instanceof ItemStackKitchenAdapter adapter
                    && in.layout().path().equals(adapter.machine())
                    && adapter.accepts(slot, stack.copy())) return true;
        }
        return false;
    }

    static MachinePlan resolve(MachineInput in, String selection, int power) {
        var recipes = Catalogs.extensions().kitchens();
        if (recipes.isEmpty()) return null;
        String machine = in.layout().path();
        boolean pot = machine.equals("electric_pot");
        boolean board = machine.equals("electric_board");
        int count = pot ? 6 : board ? 2 : 1;
        var inputs = new ArrayList<ItemStack>(count);
        for (int i = 0; i < count; i++) {
            var stack = in.item(i);
            if (!stack.isEmpty()) stack.setCount(1);
            inputs.add(stack);
        }
        if (inputs.stream().allMatch(ItemStack::isEmpty)
                || board && inputs.stream().anyMatch(ItemStack::isEmpty)) return null;
        for (var entry : recipes.entrySet()) {
            if (!selection.isEmpty() && !selection.equals(entry.getKey())) continue;
            if (!(entry.getValue() instanceof ItemStackKitchenAdapter adapter)
                    || !machine.equals(adapter.machine())) continue;
            if (!adapter.matches(copy(inputs))) continue;
            var plan = MachinePlan.of(entry.getKey(), adapter.ticks(), power);
            for (int i = 0; i < (board ? 1 : count); i++)
                if (!inputs.get(i).isEmpty()) plan.take(i, 1);
            if (pot) plan.serve(adapter.dish(copy(inputs)));
            var maxima = copy(adapter.maximumOutputs(copy(inputs)));
            if (maxima.isEmpty() || maxima.size() > (board ? 4 : 1)) return null;
            for (var item : maxima) plan.give(pot ? "holding" : "output", item);
            for (var item : adapter.remainders(copy(inputs)))
                if (!item.isEmpty()) plan.give("remainder", item);
            var level = (ServerLevel) in.level();
            Supplier<List<ItemStack>> roll =
                    () ->
                            checked(
                                    maxima,
                                    adapter.assemble(
                                            copy(inputs),
                                            new SplittableRandom(level.getRandom().nextLong())));
            return board
                    ? plan.cut(1, roll, tool -> KitchenPlatform.damage(level, tool))
                    : plan.roll(roll);
        }
        return null;
    }

    private static List<ItemStack> copy(List<ItemStack> stacks) {
        return stacks.stream().map(ItemStack::copy).toList();
    }

    private static List<ItemStack> checked(List<ItemStack> maxima, List<ItemStack> actual) {
        var budget = copy(maxima);
        for (var product : actual) {
            int remaining = product.getCount();
            for (var ceiling : budget) {
                if (ceiling.isEmpty() || !KitchenPlatform.same(product, ceiling)) continue;
                int used = Math.min(ceiling.getCount(), remaining);
                ceiling.shrink(used);
                remaining -= used;
            }
            if (remaining > 0)
                throw new IllegalArgumentException("Kitchen adapter exceeded its reserved output");
        }
        return copy(actual);
    }
}
