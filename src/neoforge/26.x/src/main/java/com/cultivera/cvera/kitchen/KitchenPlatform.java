package com.cultivera.cvera.kitchen;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

final class KitchenPlatform {
    private KitchenPlatform() {}

    static boolean same(ItemStack a, ItemStack b) {
        return ItemStack.isSameItemSameComponents(a, b);
    }

    static ItemStack damage(ServerLevel level, ItemStack stack) {
        if (stack.isDamageableItem()) stack.hurtAndBreak(1, level, null, ignored -> {});
        return stack;
    }
}
