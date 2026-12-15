package com.cultivera.cvera.food;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;

/** Native food, consumption and tooltip hooks for this platform. */
abstract class ServingItem extends Item {
    ServingItem(Properties properties) {
        super(properties);
    }

    static FoodProperties food(Serving.Portion portion, Serving.Kind kind) {
        var builder =
                new FoodProperties.Builder()
                        .nutrition(portion.hunger())
                        .saturationModifier(portion.saturation() / (2 * portion.hunger()))
                        .usingConvertsTo(kind.shell());
        if (kind == Serving.Kind.CAN) builder.alwaysEdible();
        return builder.build();
    }

    static Properties packaged(Properties props, FoodProperties food, Serving.Kind kind) {
        return props.food(food);
    }

    ItemStack consumeMeal(ItemStack stack, ServerLevel level, Player player) {
        return super.finishUsingItem(stack, level, player);
    }

    @Override
    public void appendHoverText(
            ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        ((Serving) this).describe(lines);
    }
}
