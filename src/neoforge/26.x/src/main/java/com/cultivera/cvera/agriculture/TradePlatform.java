package com.cultivera.cvera.agriculture;

import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.*;
import net.minecraft.world.item.trading.*;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Registers a configurable, server-owned repair path for already generated worlds. */
public final class TradePlatform {
    private TradePlatform() {}

    private static final ModConfigSpec.Builder CONFIG = new ModConfigSpec.Builder();
    private static final ModConfigSpec.BooleanValue ENABLED =
            CONFIG.define("apprenticeSeedOffers", true);

    /** Registers once in the mod constructor. */
    public static void install(net.neoforged.fml.ModContainer container) {
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.SERVER, CONFIG.build());
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (PlayerInteractEvent.EntityInteract event) -> {
                    if (event.getTarget() instanceof Villager trader) FarmTrades.visit(trader);
                });
    }

    static boolean enabled() {
        return ENABLED.get();
    }

    static MerchantOffer offer(ItemStack stack) {
        return new MerchantOffer(new ItemCost(Items.EMERALD, 2), stack, 8, 1, 0f);
    }
}
