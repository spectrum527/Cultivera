package com.cultivera.cvera.flask;

import com.cultivera.cvera.SaveTags;
import com.cultivera.cvera.catalog.Catalogs;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

abstract class MealFlaskUse extends FlaskBody {
    MealFlaskUse(Properties props) {
        super(props);
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.DRINK;
    }

    @Override
    public InteractionResult use(Level world, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown() && Catalogs.modules().enabled("curios")) {
            if (world instanceof ServerLevel) {
                var tag = read(stack);
                tag.putBoolean("disabled", !SaveTags.getBoolean(tag, "disabled"));
                write(stack, tag);
                com.cultivera.cvera.GameBindings.overlay(
                        player,
                        Component.translatable(
                                "message.cvera.auto." + !SaveTags.getBoolean(tag, "disabled")));
            }
            return InteractionResult.SUCCESS;
        }
        if (MealFlask.needed(player, stack, true) <= 0) return InteractionResult.FAIL;
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }
}
