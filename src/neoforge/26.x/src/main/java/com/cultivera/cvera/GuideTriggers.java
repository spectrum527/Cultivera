package com.cultivera.cvera;

import com.machinera.mhera.world.MachineAutomation;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Advancement earned by taking the cooked result, not by carrying sauce from another source. */
public final class GuideTriggers {
    private GuideTriggers() {}

    /** Invoked on successful extraction from an electric pot's served output. */
    public static void meal(Player player, ItemStack stack) {
        if (player instanceof ServerPlayer sp
                && MachineAutomation.id(stack).equals("farmersdelight:tomato_sauce")) {
            var entry =
                    sp.level()
                            .getServer()
                            .getAdvancements()
                            .get(Identifier.tryParse("cvera:first_meal"));
            if (entry != null) sp.getAdvancements().award(entry, "meal");
        }
    }
}
