package com.cultivera.cvera;

import com.cultivera.cvera.catalog.CatalogEvents;
import com.cultivera.cvera.catalog.Catalogs;
import com.cultivera.cvera.integration.machinera.CanningBridge;
import com.cultivera.cvera.machine.Machines;
import java.util.TreeMap;
import net.minecraft.SharedConstants;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/** Forge entry point. Only required modules are linked from the constructor. */
@Mod("cvera")
public final class Cultivera {
    /** Schedules content before registry freeze and binds the data reload listeners. */
    public Cultivera(FMLJavaModLoadingContext context) {
        IEventBus bus = context.getModEventBus();
        CanningBridge.requireApi();
        var versions = new TreeMap<String, String>();
        ModList.get()
                .getMods()
                .forEach(info -> versions.put(info.getModId(), info.getVersion().toString()));
        Catalogs.bootstrap(SharedConstants.getCurrentVersion().getName(), versions);
        DeferredRegister<Item> items = DeferredRegister.create(ForgeRegistries.ITEMS, "cvera");
        DeferredRegister<Block> blocks = DeferredRegister.create(ForgeRegistries.BLOCKS, "cvera");
        DeferredRegister<net.minecraft.sounds.SoundEvent> sounds =
                DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, "cvera");
        KitchenSounds.register(
                key ->
                        sounds.register(
                                key,
                                () ->
                                        com.machinera.mhera.forge.ForgeVersion.soundEvent(
                                                net.minecraft.resources.ResourceLocation.tryParse(
                                                        "cvera:" + key))));
        sounds.register(bus);
        Content.define(
                (path, factory) -> items.register(path, factory),
                (path, factory) -> blocks.register(path, factory));
        if (Catalogs.modules().enabled("farmersdelight"))
            com.cultivera.cvera.kitchen.KitchenRecipes.register();
        blocks.register(bus);
        items.register(bus);
        Ingredients.register(bus);
        com.cultivera.cvera.food.MealPlatform.register(bus);
        Machines.register(bus);
        com.cultivera.cvera.assembly.SafeAssembly.register(bus);
        com.cultivera.cvera.agriculture.TradePlatform.install(context);
        Market.register(bus);
        CatalogEvents.register(bus);
        bus.addListener(
                (net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent event) ->
                        event.enqueueWork(Content::ready));
    }
}
