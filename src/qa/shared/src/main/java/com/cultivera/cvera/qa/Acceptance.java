package com.cultivera.cvera.qa;

import com.cultivera.cvera.Content;
import com.cultivera.cvera.machine.FarmChecks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.*;

/** Verifies the two hard-dependency paths in an isolated server world. */
public final class Acceptance {
    private Acceptance() {}

    /** Runs machine checks with fresh positions, including server-side food returns. */
    public static void run(ServerLevel level, BlockPos origin) {
        level.setDayTime(6000L);
        level.setWeatherParameters(2000, 0, false, false);
        // The development GameTest server may reopen its previous test world.
        for (var pos : BlockPos.betweenClosed(origin, origin.offset(14, 15, 14))) {
            if (!level.isEmptyBlock(pos))
                level.setBlock(
                        pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
        }
        var player = WorkshopProbe.player(level);
        var food = player.getFoodData();
        food.setFoodLevel(14);
        food.setSaturation(5);
        var bottle = new ItemStack(Content.item("bottle/juice/cvera/grape"));
        var glass = bottle.finishUsingItem(level, player);
        check(
                glass.is(Items.GLASS_BOTTLE)
                        && glass.getCount() == 1
                        && food.getFoodLevel() == 18
                        && Math.abs(food.getSaturationLevel() - 7.4) < .001,
                "Grape juice consumption");
        food.setFoodLevel(20);
        food.setSaturation(2);
        var can = new ItemStack(Content.item("can/minecraft/golden_carrot"));
        var empty = can.finishUsingItem(level, player);
        check(
                empty.is(Content.item("empty_can"))
                        && Math.abs(food.getSaturationLevel() - 16.4) < .001,
                "Golden carrot at full hunger");
        com.mojang.logging.LogUtils.getLogger()
                .info(
                        "CVERA FOOD OK grape juice 14/5 to 18/7.4, carrot 20/2 to 20/16.4; returned glass and can");
        FarmChecks.check(level, origin);
        FarmChecks.chestLoot(level, origin, player);
        ProductionChecks.run(level, origin.above(6).south(6));
        com.cultivera.cvera.machine.LineChecks.check(
                level, origin.offset(10, 2, 0), WorkshopProbe.player(level));
        WorkshopChecks.run(level, origin.offset(5, 0, 5));
        com.cultivera.cvera.machine.KitchenChecks.run(level, origin.above(12));
        com.cultivera.cvera.machine.MachineChecks.run(level, origin.above(8));
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new IllegalStateException(message);
    }
}
