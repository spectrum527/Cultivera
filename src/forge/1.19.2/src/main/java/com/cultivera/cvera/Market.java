package com.cultivera.cvera;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;

final class Market {
    private Market() {}

    static void register(IEventBus bus) {
        new CreativeModeTab("cvera") {
            @Override
            public ItemStack makeIcon() {
                return Content.item("grape").getDefaultInstance();
            }

            @Override
            public void fillItemList(NonNullList<ItemStack> list) {
                Content.display(item -> list.add(item.getDefaultInstance()));
            }
        };
    }
}
