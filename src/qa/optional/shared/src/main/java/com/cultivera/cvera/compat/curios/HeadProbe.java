package com.cultivera.cvera.compat.curios;

import com.cultivera.cvera.Content;
import com.cultivera.cvera.GameBindings;
import com.cultivera.cvera.flask.FlaskProbe;
import com.cultivera.cvera.flask.MealFlask;
import com.mojang.logging.LogUtils;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** Checks the real functional head inventory separately from cosmetics and the vanilla helmet. */
public final class HeadProbe {
    private HeadProbe() {}

    /** Equip the head slot supplied by the live server and let normal player ticks feed it. */
    public static void equip(ServerPlayer player) {
        var head = CuriosSlots.inventory(player).getStacksHandler("head").orElseThrow().getStacks();
        player.getFoodData().setFoodLevel(14);
        player.getFoodData().setSaturation(5);
        var flask = FlaskProbe.apple(2000);
        check(head.isItemValid(0, flask), "live slot rejected meal flask");
        check(head.insertItem(0, flask, false).isEmpty(), "live slot refused insertion");
    }

    /** Check natural feeding after the live server has had time to tick. */
    public static void verify(ServerPlayer player) {
        var head = CuriosSlots.inventory(player).getStacksHandler("head").orElseThrow().getStacks();
        check(
                FlaskProbe.amount(head.getStackInSlot(0)) == 437
                        && player.getFoodData().getFoodLevel() == 20,
                "automatic feeding on real server tick");
        LogUtils.getLogger().info("CVERA CURIOS PASS live player, 2000 -> 437 mB, hunger 14 -> 20");
    }

    /** Exercises the same handler installed at the end of the player tick. */
    public static void run(ServerPlayer player) {
        var inventory = CuriosSlots.inventory(player);
        check(inventory != null, "Curios inventory is absent");
        var heads =
                inventory
                        .getStacksHandler("head")
                        .orElseThrow(
                                () ->
                                        new IllegalStateException(
                                                "Missing head slots "
                                                        + inventory.getCurios().keySet()));
        var functional = heads.getStacks();
        check(functional.getSlots() >= 1, "No functional head slot");
        check(
                functional.isItemValid(0, new ItemStack(Content.item("meal_flask"))),
                "Curios rejected empty meal flask");
        var food = player.getFoodData();
        food.setFoodLevel(14);
        food.setSaturation(5);
        player.tickCount = 10;
        var helmet = FlaskProbe.apple(2000);
        player.setItemSlot(EquipmentSlot.HEAD, helmet);
        var cosmetic = FlaskProbe.apple(2000);
        if (heads.getCosmeticStacks().getSlots() > 0)
            heads.getCosmeticStacks().setStackInSlot(0, cosmetic);
        HeadFeeding.tick(player, MealFlask::autoFeed);
        check(
                food.getFoodLevel() == 14
                        && FlaskProbe.amount(helmet) == 2000
                        && FlaskProbe.amount(cosmetic) == 2000,
                "cosmetic or helmet");
        var disabled = FlaskProbe.apple(2000);
        player.setItemInHand(InteractionHand.MAIN_HAND, disabled);
        player.setShiftKeyDown(true);
        disabled.use(GameBindings.world(player), player, InteractionHand.MAIN_HAND);
        player.setShiftKeyDown(false);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        check(functional.insertItem(0, disabled, false).isEmpty(), "disabled flask insertion");
        HeadFeeding.tick(player, MealFlask::autoFeed);
        check(
                food.getFoodLevel() == 14
                        && FlaskProbe.amount(functional.extractItem(0, 1, false)) == 2000,
                "disabled flask consumed food");
        var shortDose = FlaskProbe.apple(1562);
        check(functional.isItemValid(0, shortDose), "Curios rejected filled meal flask");
        check(functional.insertItem(0, shortDose, false).isEmpty(), "head insertion failed");
        HeadFeeding.tick(player, MealFlask::autoFeed);
        check(
                food.getFoodLevel() == 14
                        && FlaskProbe.amount(functional.getStackInSlot(0)) == 1562,
                "partial dose");
        heads.addTransientModifier(HeadExpansion.modifier());
        heads.update();
        functional = heads.getStacks();
        check(functional.getSlots() >= 2, "head slot expansion");
        functional.setStackInSlot(1, FlaskProbe.apple(1563));
        player.tickCount = 11;
        HeadFeeding.tick(player, MealFlask::autoFeed);
        check(food.getFoodLevel() == 14, "premature tick");
        player.tickCount = 20;
        HeadFeeding.tick(player, MealFlask::autoFeed);
        check(
                food.getFoodLevel() == 20
                        && food.getSaturationLevel() == 20
                        && FlaskProbe.amount(functional.getStackInSlot(1)) == 0
                        && FlaskProbe.amount(functional.getStackInSlot(0)) == 1562,
                "functional dose");
        functional.setStackInSlot(0, FlaskProbe.apple(2000));
        functional.setStackInSlot(1, FlaskProbe.apple(2000));
        food.setSaturation(0);
        player.tickCount = 30;
        HeadFeeding.tick(player, MealFlask::autoFeed);
        check(FlaskProbe.amount(functional.getStackInSlot(0)) == 2000, "full hunger");
        food.setFoodLevel(14);
        food.setSaturation(5);
        HeadFeeding.tick(player, MealFlask::autoFeed);
        check(
                FlaskProbe.amount(functional.getStackInSlot(0)) == 437
                        && FlaskProbe.amount(functional.getStackInSlot(1)) == 2000,
                "priority");
        LogUtils.getLogger()
                .info(
                        "CVERA CURIOS PASS 1562/1563 mB, two functional slots, helmet and cosmetic separation, 10-tick schedule");
    }

    private static void check(boolean test, String message) {
        if (!test) throw new IllegalStateException(message);
    }
}
