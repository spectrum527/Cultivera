package com.cultivera.cvera.food;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.Serializer;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;

interface CanCondition extends LootItemCondition {
    LootItemConditionType TYPE =
            new LootItemConditionType(
                    new Serializer<ActiveCan>() {
                        @Override
                        public void serialize(
                                JsonObject json, ActiveCan can, JsonSerializationContext context) {
                            json.addProperty("item", can.item());
                        }

                        @Override
                        public ActiveCan deserialize(
                                JsonObject json, JsonDeserializationContext context) {
                            return new ActiveCan(
                                    net.minecraft.util.GsonHelper.getAsString(json, "item"));
                        }
                    });

    static void register(IEventBus bus) {
        DeferredRegister<LootItemConditionType> types =
                DeferredRegister.create(
                        ResourceLocation.tryParse("minecraft:loot_condition_type"), "cvera");
        types.register("active_can", () -> TYPE);
        types.register(bus);
    }

    @Override
    default LootItemConditionType getType() {
        return TYPE;
    }
}
