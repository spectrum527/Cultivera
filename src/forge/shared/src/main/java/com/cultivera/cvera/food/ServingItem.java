package com.cultivera.cvera.food;

import java.util.List;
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
            net.minecraft.world.level.Level world,
            List<Component> lines,
            TooltipFlag flag) {
        ((Serving) this).describe(lines);
    }
}
