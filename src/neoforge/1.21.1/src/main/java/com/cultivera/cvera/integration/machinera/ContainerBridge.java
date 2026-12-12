package com.cultivera.cvera.integration.machinera;

import com.machinera.mhera.industrial.WorkshopPlatform;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

/** Local adapter for a side-filtered Cultivera tank. Native fluid-capable items keep priority. */
public final class ContainerBridge {
    private ContainerBridge() {}

    static boolean same(ItemStack a, ItemStack b) {
        return ItemStack.isSameItemSameComponents(a, b);
    }

    /** Handles one held item. The caller supplies its machine's authoritative sided tank view. */
    public static boolean exchange(
            Player player, InteractionHand hand, boolean client, IFluidHandler tanks) {
        var held = player.getItemInHand(hand);
        if (player.isSpectator() || !ContainerTransfers.applicable(held)) return false;
        if (client) return true;
        for (int index = 0; index < tanks.getTanks(); index++) {
            int capacity = tanks.getTankCapacity(index);
            if (capacity <= 0) continue;
            var stored = tanks.getFluidInTank(index);
            var out = ContainerTransfers.drain(held, capacity - stored.getAmount());
            if (out.isPresent()) {
                var result = out.get();
                var fluid = WorkshopPlatform.fluid(result.fluid(), result.amountMb());
                if (tanks.isFluidValid(index, fluid)
                        && tanks.fill(fluid, FluidAction.SIMULATE) == result.amountMb()) {
                    if (tanks.fill(fluid, FluidAction.EXECUTE) != result.amountMb()) return false;
                    ContainerTransfers.replaceHeld(player, hand, result.replacement());
                    return true;
                }
            }
            if (stored.isEmpty() || !stored.getComponentsPatch().isEmpty()) continue;
            var key = BuiltInRegistries.FLUID.getKey(stored.getFluid());
            if (key == null) continue;
            var in = ContainerTransfers.fill(held, key.toString(), stored.getAmount());
            if (in.isEmpty()) continue;
            var result = in.get();
            var request = WorkshopPlatform.fluid(result.fluid(), result.amountMb());
            if (tanks.drain(request, FluidAction.SIMULATE).getAmount() != result.amountMb())
                continue;
            if (tanks.drain(request, FluidAction.EXECUTE).getAmount() != result.amountMb())
                return false;
            ContainerTransfers.replaceHeld(player, hand, result.replacement());
            return true;
        }
        return false;
    }
}
