package com.cultivera.cvera.food;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;

/** Native tooltip signature. The serving data is always read from the active catalog. */
abstract class ServingItem extends Item {
    ServingItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(
            ItemStack stack,
            TooltipContext context,
            net.minecraft.world.item.component.TooltipDisplay display,
            java.util.function.Consumer<Component> sink,
            TooltipFlag flag) {
        var lines = new java.util.ArrayList<Component>();
        ((Serving) this).describe(lines);
        lines.forEach(sink);
    }
}
