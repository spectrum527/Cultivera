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
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(
            Level world, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown() && Catalogs.modules().enabled("curios")) {
            if (world instanceof ServerLevel) {
                var tag = read(stack);
                tag.putBoolean("disabled", !SaveTags.getBoolean(tag, "disabled"));
                write(stack, tag);
                player.displayClientMessage(
                        Component.translatable(
                                "message.cvera.auto." + !SaveTags.getBoolean(tag, "disabled")),
                        true);
            }
            return InteractionResultHolder.sidedSuccess(stack, world.isClientSide);
        }
        if (MealFlask.needed(player, stack, true) <= 0) return InteractionResultHolder.fail(stack);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }
}
