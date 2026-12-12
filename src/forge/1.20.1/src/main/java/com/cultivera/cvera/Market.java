package com.cultivera.cvera;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;

final class Market {
    private Market() {}

    static void register(IEventBus bus) {
        DeferredRegister<CreativeModeTab> tabs =
                DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "cvera");
        tabs.register(
                "farm",
                () ->
                        CreativeModeTab.builder()
                                .title(Component.translatable("itemGroup.cvera"))
                                .icon(() -> Content.item("grape").getDefaultInstance())
                                .displayItems((parameters, out) -> Content.display(out::accept))
                                .build());
        tabs.register(bus);
    }
}
