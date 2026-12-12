package com.cultivera.cvera.agriculture;

import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.*;
import net.minecraft.world.item.trading.*;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

/** Registers a configurable, server-owned repair path for already generated worlds. */
public final class TradePlatform {
    private TradePlatform() {}

    private static final ForgeConfigSpec.Builder CONFIG = new ForgeConfigSpec.Builder();
    private static final ForgeConfigSpec.BooleanValue ENABLED =
            CONFIG.define("apprenticeSeedOffers", true);

    /** Registers once in the mod constructor. */
    public static void install(net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext context) {
        context.registerConfig(net.minecraftforge.fml.config.ModConfig.Type.SERVER, CONFIG.build());
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(
                (PlayerInteractEvent.EntityInteract event) -> {
                    if (event.getTarget() instanceof Villager trader) FarmTrades.visit(trader);
                });
    }

    static boolean enabled() {
        return ENABLED.get();
    }

    static MerchantOffer offer(ItemStack stack) {
        return new MerchantOffer(new ItemStack(Items.EMERALD, 2), stack, 8, 1, 0f);
    }
}
