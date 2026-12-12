package com.cultivera.cvera.compat.curios;

import java.util.function.BiPredicate;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Linked only from the optional Curios branch. Never inspects cosmetic or generic slots. */
public final class HeadFeeding {
    private HeadFeeding() {}

    /** Runs after normal equipment ticks and stops after the first successful consumption. */
    public static void tick(ServerPlayer player, BiPredicate<ServerPlayer, ItemStack> feed) {
        if (player.tickCount % 10 != 0
                || !player.isAlive()
                || player.isSpectator()
                || player.isUsingItem()
                || player.getFoodData().getFoodLevel() >= 20) return;
        var inventory = CuriosSlots.inventory(player);
        if (inventory == null) return;
        var heads = inventory.getStacksHandler("head").orElse(null);
        if (heads == null) return;
        var equipped = heads.getStacks();
        for (int i = 0; i < equipped.getSlots(); i++) {
            if (!CuriosSlots.active(inventory, i)) continue;
            var stack = equipped.getStackInSlot(i);
            if (stack.getCount() != 1 || !feed.test(player, stack)) continue;
            // Curios compares its own previous-stack snapshot on the next tick.
            equipped.setStackInSlot(i, stack);
            player.containerMenu.broadcastChanges();
            return;
        }
    }
}
