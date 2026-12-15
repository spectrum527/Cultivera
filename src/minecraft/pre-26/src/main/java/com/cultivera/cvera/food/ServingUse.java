package com.cultivera.cvera.food;

import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

abstract class ServingUse extends ServingItem {
    ServingUse(Properties props) {
        super(props);
    }

    @Override
    public FoodProperties getFoodProperties(ItemStack stack, LivingEntity eater) {
        return ((Serving) this).activeFood(super.getFoodProperties(stack, eater));
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return ((Serving) this).drinkAnimation() ? UseAnim.DRINK : UseAnim.EAT;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(
            Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!((Serving) this).eligible(player)) return InteractionResultHolder.fail(stack);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }
}
