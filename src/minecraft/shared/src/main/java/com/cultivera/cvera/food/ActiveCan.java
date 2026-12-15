package com.cultivera.cvera.food;

import com.cultivera.cvera.catalog.Catalogs;
import net.minecraft.world.level.storage.loot.LootContext;

/** Restrict this chest entry to the current server food catalog, including after reload. */
record ActiveCan(String item) implements CanCondition {
    @Override
    public boolean test(LootContext context) {
        return Catalogs.server().cans().containsKey(item);
    }
}
