package com.cultivera.cvera.assembly;

import com.cultivera.cvera.machine.MachineInput;
import com.machinera.mhera.logistics.CellPlatform;
import net.minecraft.world.item.ItemStack;

/** A crafting operation must not consume a concealed inventory, stored batch or filled cell. */
public final class AssemblyChecks {
    private AssemblyChecks() {}

    /**
     * Full default-stack comparison includes components, compound tags, damage and enchantments.
     */
    public static boolean valid(ItemStack input) {
        if (input.isEmpty()) return true;
        if (!MachineInput.standard(input)) return false;
        return !CellPlatform.isCell(input)
                || !CellPlatform.containsFluid(input) && !CellPlatform.hasEncodedFluid(input);
    }
}
