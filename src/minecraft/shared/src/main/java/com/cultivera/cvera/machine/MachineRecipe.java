package com.cultivera.cvera.machine;

import net.minecraft.world.item.ItemStack;

/** Pure resolver on the logical server. Never modify the world or roll probabilities here. */
@FunctionalInterface
public interface MachineRecipe {
    /** Returns the complete cost and maximum yield, or null if this request cannot run. */
    MachinePlan resolve(MachineInput in);

    /** Physical admission check. The default accepts ordinary, unmodified input stacks only. */
    default boolean accepts(String role, ItemStack stack) {
        return MachineInput.standard(stack);
    }

    /** Allows native recipe predicates to inspect a level, a slot and the selected recipe. */
    default boolean accepts(MachineInput in, int slot, String role, ItemStack stack) {
        return accepts(role, stack);
    }

    /**
     * Maximum total stack in this material slot, taking other ingredients and batch size into
     * account.
     */
    default int inputLimit(MachineInput in, int slot, String role, ItemStack stack) {
        return stack.getMaxStackSize();
    }

    /** Admission applies to input tanks only. Unknown fluids fail closed. */
    default boolean acceptsFluid(String role, String id) {
        return role.equals("water") && id.equals("minecraft:water");
    }

    /** Override this to provide the player with a precise missing-resource hint. */
    default String missing(MachineInput in) {
        return "idle";
    }
}
