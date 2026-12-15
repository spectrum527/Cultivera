package com.cultivera.cvera.food;

import com.mojang.serialization.Codec;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

interface CanCondition extends LootItemCondition {
    LootItemConditionType TYPE =
            new LootItemConditionType(
                    Codec.STRING.fieldOf("item").xmap(ActiveCan::new, ActiveCan::item));

    static void register(IEventBus bus) {
        var types = DeferredRegister.create(Registries.LOOT_CONDITION_TYPE, "cvera");
        types.register("active_can", () -> TYPE);
        types.register(bus);
    }

    @Override
    default LootItemConditionType getType() {
        return TYPE;
    }
}
