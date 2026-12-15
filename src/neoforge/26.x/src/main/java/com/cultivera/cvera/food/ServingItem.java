package com.cultivera.cvera.food;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.Consumables;

/** Native food, consumption and tooltip hooks for this platform. */
abstract class ServingItem extends Item {
    ServingItem(Properties properties) {
        super(properties);
    }

    static FoodProperties food(Serving.Portion portion, Serving.Kind kind) {
        return new FoodProperties(portion.hunger(), portion.saturation(), kind == Serving.Kind.CAN);
    }

    static Properties packaged(Properties props, FoodProperties food, Serving.Kind kind) {
        props.usingConvertsTo(kind.shell());
        return kind == Serving.Kind.BOTTLE
                ? props.food(food, Consumables.defaultDrink().consumeSeconds(1.6f).build())
                : props.food(food);
    }

    ItemStack consumeMeal(ItemStack stack, ServerLevel level, Player player) {
        var original = stack.get(DataComponents.FOOD);
        var active = ((Serving) this).activeFood(original);
        if (active == original) return super.finishUsingItem(stack, level, player);
        // 26.x has no per-stack food query hook. Use the current nutrition for this bite only.
        var portion = stack.copyWithCount(1);
        portion.set(DataComponents.FOOD, active);
        super.finishUsingItem(portion, level, player);
        if (portion.isEmpty()) stack.shrink(1);
        return stack;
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
