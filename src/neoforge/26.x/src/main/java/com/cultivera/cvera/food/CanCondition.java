package com.cultivera.cvera.food;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

interface CanCondition extends LootItemCondition {
    MapCodec<ActiveCan> ACTIVE_CAN =
            Codec.STRING.fieldOf("item").xmap(ActiveCan::new, ActiveCan::item);

    static void register(IEventBus bus) {
        var types = DeferredRegister.create(Registries.LOOT_CONDITION_TYPE, "cvera");
        types.register("active_can", () -> ACTIVE_CAN);
        types.register(bus);
    }

    @Override
    default MapCodec<ActiveCan> codec() {
        return ACTIVE_CAN;
    }
}
