package com.cultivera.cvera.kitchen;

import com.cultivera.cvera.api.KitchenRecipeAdapter;
import com.cultivera.cvera.machine.MachinePreset;
import java.util.List;
import net.minecraft.world.item.ItemStack;

/**
 * Game-facing specialization of the kitchen SPI. Register one recipe per qualified key via {@code
 * RegistrationContext.kitchen}. The active server catalog controls the machine's FE rate.
 *
 * <p>Each nonempty ingredient contributes exactly one item. Input lists have six pot ingredients,
 * one skillet ingredient, or one board ingredient followed by its tool. The board charges tool
 * durability separately. Free cooking accepts vessels after cooking. Presets check the full vessel
 * count before starting and consume it together with the ingredients at commit. Matching, maximum
 * yields, dish selection and remainders must be deterministic. Only {@link #assemble} may roll
 * probabilities, at commit, within the reserved maximum yields.
 */
public interface ItemStackKitchenAdapter extends KitchenRecipeAdapter<ItemStack> {
    /** Unqualified machine path: electric_pot, electric_board, or electric_skillet. */
    String machine();

    /** Base duration, in positive server ticks before overclocking. */
    int ticks();

    /** Optional ingredient predicates and display stacks for selecting this recipe in advance. */
    default MachinePreset preset() {
        return null;
    }

    /** Tests an incoming stack at a physical slot. Slot 7 is the pot vessel, 1 the board tool. */
    boolean accepts(int slot, ItemStack stack);

    /** One required serving vessel for each finished pot portion, or empty for direct serving. */
    default ItemStack dish(List<ItemStack> inputs) {
        return ItemStack.EMPTY;
    }
}
