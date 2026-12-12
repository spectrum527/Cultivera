package com.cultivera.cvera;

import com.cultivera.cvera.catalog.CatalogEvents;
import com.cultivera.cvera.catalog.Catalogs;
import com.cultivera.cvera.integration.machinera.CanningBridge;
import com.cultivera.cvera.machine.Machines;
import java.util.TreeMap;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredRegister;

/** NeoForge entry point. Only required modules are linked from the constructor. */
@Mod("cvera")
public final class Cultivera {
    /** Schedules content before registry freeze and binds the data reload listeners. */
    public Cultivera(IEventBus bus, net.neoforged.fml.ModContainer container) {

        CanningBridge.requireApi();
        var versions = new TreeMap<String, String>();
        ModList.get()
                .getMods()
                .forEach(info -> versions.put(info.getModId(), info.getVersion().toString()));
        Catalogs.bootstrap(SharedConstants.getCurrentVersion().getName(), versions);
        DeferredRegister<Item> items = DeferredRegister.create(Registries.ITEM, "cvera");
        DeferredRegister<Block> blocks = DeferredRegister.create(Registries.BLOCK, "cvera");
        DeferredRegister<net.minecraft.sounds.SoundEvent> sounds =
                DeferredRegister.create(Registries.SOUND_EVENT, "cvera");
        KitchenSounds.register(
                key ->
                        sounds.register(
                                key,
                                () ->
                                        net.minecraft.sounds.SoundEvent.createVariableRangeEvent(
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
        com.cultivera.cvera.agriculture.TradePlatform.install(container);
        Market.register(bus);
        com.cultivera.cvera.flask.MealFlask.install(bus);
        CatalogEvents.register(bus);
        bus.addListener(
                (net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent event) ->
                        event.enqueueWork(Content::ready));
    }
}
