package com.cultivera.cvera.integration.machinera;

import com.machinera.mhera.industrial.WorkshopPlatform;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/** Converts fixed-volume containers only when the whole operation can commit. */
public final class ContainerBridge {
    private ContainerBridge() {}

    static boolean same(ItemStack a, ItemStack b) {
        return ItemStack.isSameItemSameComponents(a, b);
    }

    /** Exchange a held serving through the same permission-checked sided port used by pipes. */
    public static boolean exchange(
            Player player,
            InteractionHand hand,
            boolean client,
            ResourceHandler<FluidResource> tanks) {
        var held = player.getItemInHand(hand);
        if (player.isSpectator() || !ContainerTransfers.applicable(held)) return false;
        if (client) return true;
        for (int i = 0; i < tanks.size(); i++) {
            var stored = tanks.getResource(i);
            int amount = (int) tanks.getAmountAsLong(i);
            int room = (int) tanks.getCapacityAsLong(i, stored) - amount;
            var out = ContainerTransfers.drain(held, room);
            if (out.isPresent()) {
                var result = out.get();
                var resource = FluidResource.of(WorkshopPlatform.fluid(result.fluid(), 1));
                try (var tx = Transaction.openRoot()) {
                    if (tanks.insert(i, resource, result.amountMb(), tx) != result.amountMb())
                        continue;
                    tx.commit();
                }
                ContainerTransfers.replaceHeld(player, hand, result.replacement());
                return true;
            }
            if (stored.isEmpty() || !stored.toStack(1).getComponentsPatch().isEmpty()) continue;
            var in =
                    ContainerTransfers.fill(
                            held,
                            BuiltInRegistries.FLUID.getKey(stored.getFluid()).toString(),
                            amount);
            if (in.isEmpty()) continue;
            var result = in.get();
            try (var tx = Transaction.openRoot()) {
                if (tanks.extract(i, stored, result.amountMb(), tx) != result.amountMb()) continue;
                tx.commit();
            }
            ContainerTransfers.replaceHeld(player, hand, result.replacement());
            return true;
        }
        return false;
    }
}
