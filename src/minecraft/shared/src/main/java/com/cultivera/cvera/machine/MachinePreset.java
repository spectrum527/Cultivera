package com.cultivera.cvera.machine;

import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;
import net.minecraft.world.item.ItemStack;

/**
 * An ordered ingredient list for a recipe with an unordered input buffer. Declare one part per
 * unit, including repeated ingredients. The normal resolver receives one matching stack per part in
 * layout order. All output, remainders, costs and component checks still come from its plan.
 */
public record MachinePreset(List<Part> parts, ItemStack result, ItemStack vessel) {
    /** A representative icon and the authoritative matcher, which may accept tags or components. */
    public record Part(ItemStack example, Predicate<ItemStack> accepts) {
        /** Takes a snapshot of the icon. The predicate must be pure. */
        public Part {
            if (example.isEmpty()) throw new IllegalArgumentException("Empty ingredient");
            example = example.copy();
            Objects.requireNonNull(accepts);
        }

        @Override
        public ItemStack example() {
            return example.copy();
        }
    }

    /** The result includes its serving count. An empty vessel means direct output. */
    public MachinePreset {
        parts = List.copyOf(parts);
        if (parts.isEmpty() || result.isEmpty()) throw new IllegalArgumentException("Empty preset");
        result = result.copy();
        vessel = vessel.copy();
    }

    @Override
    public ItemStack result() {
        return result.copy();
    }

    @Override
    public ItemStack vessel() {
        return vessel.copy();
    }

    boolean accepts(MachineNode node, int slot, ItemStack stack) {
        String role = node.layout.slots().get(slot).role();
        if (role.equals("dish")) return !vessel.isEmpty() && MachineHost.same(vessel, stack);
        if (!role.equals("ingredient")) return false;
        // Avoid filling every empty input with the first ingredient arriving from a pipe.
        var unit = stack.copy();
        unit.setCount(1);
        int matches = 0;
        for (var part : parts) if (part.accepts.test(unit.copy())) matches++;
        for (int other : node.ingredients) {
            if (slot != other && MachineHost.same(node.inventory.getItem(other), stack)) matches--;
        }
        return matches > 0;
    }

    MachinePlan resolve(MachineNode node, MachineRecipe resolver) {
        var slots = node.ingredients;
        var arranged = new ItemStack[node.layout.materials()];
        int[] available = new int[slots.size()];
        boolean[][] matches = new boolean[parts.size()][slots.size()];
        for (int i = 0; i < slots.size(); i++) {
            int slot = slots.get(i);
            var stack = node.item(slot);
            arranged[slot] = ItemStack.EMPTY;
            if (stack.isEmpty()) continue;
            // Refills during a paid batch must not redirect it to a different physical stack.
            available[i] = node.batch.busy() ? node.batch.reserved(slot) : stack.getCount();
            stack.setCount(1);
            for (int j = 0; j < parts.size(); j++)
                matches[j][i] = parts.get(j).accepts.test(stack.copy());
        }
        int[] source = new int[parts.size()];
        if (!assign(0, matches, available, source)) return null;
        for (int i = 0; i < source.length; i++) {
            var stack = node.item(slots.get(source[i]));
            stack.setCount(1);
            arranged[slots.get(i)] = stack;
        }
        var plan = resolver.resolve(new MachineInput(node, arranged));
        if (plan == null
                || !plan.id.equals(node.filter)
                || plan.tool >= 0
                || !plan.dish.isEmpty() && node.vesselSlot < 0
                || (!vessel.isEmpty() || !plan.dish.isEmpty())
                        && !MachineHost.same(vessel, plan.dish)
                || plan.inputs.size() != source.length) return null;
        for (int i = 0; i < source.length; i++)
            if (plan.inputs.getOrDefault(slots.get(i), 0) != 1) return null;
        plan.inputs.clear();
        for (int i : source) plan.inputs.merge(slots.get(i), 1, Integer::sum);
        return plan;
    }

    // Backtrack across overlapping tags, e.g. vegetables + a specific tomato. Pot size bounds
    // the search, and each slot contributes at most its real quantity.
    private static boolean assign(int part, boolean[][] matches, int[] available, int[] source) {
        if (part == source.length) return true;
        for (int i = 0; i < available.length; i++) {
            if (available[i] <= 0 || !matches[part][i]) continue;
            available[i]--;
            source[part] = i;
            if (assign(part + 1, matches, available, source)) return true;
            available[i]++;
        }
        return false;
    }
}
