package com.cultivera.cvera.machine;

import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

/** Pure resolver on the logical server. Never modify the world or roll probabilities here. */
@FunctionalInterface
public interface MachineRecipe {
    /** Returns the complete cost and maximum yield, or null if this request cannot run. */
    MachinePlan resolve(MachineInput in);

    /**
     * Recipes available before materials arrive, keyed by the same IDs returned by resolve. The
     * server rebuilds the list on recipe reload or provider changes. A preset supplies matching and
     * display data only. The normal resolver remains authoritative at commit.
     */
    default Map<String, MachinePreset> presets(ServerLevel level) {
        return Map.of();
    }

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

    /**
     * Report a missing resource when no plan matches. Return need_water, need_boost, need_tool,
     * need_dish or no_power for a related recipe and idle for an unrelated input.
     */
    default String missing(MachineInput in) {
        return "idle";
    }
}
