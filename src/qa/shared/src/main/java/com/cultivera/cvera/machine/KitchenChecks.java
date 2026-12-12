package com.cultivera.cvera.machine;

import static com.cultivera.cvera.machine.FarmChecks.charge;
import static com.cultivera.cvera.machine.FarmChecks.machine;
import static com.cultivera.cvera.machine.FarmChecks.test;

import com.machinera.mhera.industrial.WorkshopPlatform;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Server fixtures that resolve real Farmer's Delight recipes in loaded two-block kitchens. */
public final class KitchenChecks {
    private KitchenChecks() {}

    /** Uses an isolated air volume of 7 by 2 by 7. Never called in packaged game builds. */
    public static void run(ServerLevel level, BlockPos origin) {
        tomato(level, origin);
        board(level, origin.east(2));
        skillet(level, origin.east(4));
        var dumplings = new Pair(level, origin.south(2), "electric_pot");
        dumplings.put(0, "farmersdelight:wheat_dough");
        dumplings.put(1, "farmersdelight:cabbage");
        dumplings.put(2, "farmersdelight:onion");
        dumplings.put(3, "minecraft:brown_mushroom");
        dumplings.ticks(201);
        dumplings.expect(8, "farmersdelight:dumplings", 2);
        dumplings.spent(1200);
        var cider = new Pair(level, origin.offset(2, 0, 2), "electric_pot");
        cider.put(0, "minecraft:apple");
        cider.put(1, "minecraft:apple");
        cider.put(2, "minecraft:sugar");
        cider.ticks(200);
        cider.expect(6, "farmersdelight:apple_cider", 1);
        test(!cider.top.put(7, new ItemStack(Items.BOWL)).isEmpty(), "Cider accepted bowl");
        cider.put(7, "minecraft:glass_bottle");
        cider.ticks(1);
        cider.expect(8, "farmersdelight:apple_cider", 1);
        cider.spent(1200);
        var pumpkin = new Pair(level, origin.offset(4, 0, 2), "electric_pot");
        pumpkin.put(0, "farmersdelight:rice");
        pumpkin.put(1, "farmersdelight:onion");
        pumpkin.put(2, "minecraft:brown_mushroom");
        pumpkin.put(3, "minecraft:potato");
        pumpkin.put(4, "minecraft:sweet_berries");
        pumpkin.put(5, "minecraft:carrot");
        pumpkin.ticks(400);
        pumpkin.expect(6, "farmersdelight:stuffed_pumpkin_block", 1);
        pumpkin.put(7, "minecraft:pumpkin");
        pumpkin.ticks(1);
        pumpkin.expect(8, "farmersdelight:stuffed_pumpkin_block", 1);
        pumpkin.spent(2400);
        LogUtils.getLogger()
                .info(
                        "CVERA KITCHEN OK tomato sauce, dumplings, cider, stuffed pumpkin, rice, cabbage, worn tool, egg, ham");
    }

    private static void tomato(ServerLevel level, BlockPos pos) {
        var pair = new Pair(level, pos, "electric_pot");
        pair.top.filter = "farmersdelight:cooking/tomato_sauce";
        test(!pair.top.put(2, item("farmersdelight:tomato")).isEmpty(), "Extra tomato slot");
        pair.put(0, "farmersdelight:tomato");
        pair.ticks(3);
        pair.spent(0);
        pair.put(1, "farmersdelight:tomato");
        pair.ticks(99);
        test(pair.top.progress() == 99 && pair.top.item(6).isEmpty(), "Pot progress");
        pair.ticks(1);
        pair.expect(6, "farmersdelight:tomato_sauce", 1);
        test(
                pair.top.item(8).isEmpty() && !pair.base.itemPort(Direction.DOWN, 6, false),
                "Pot bypassed bowl");
        test(
                !pair.top.put(7, new ItemStack(Items.GLASS_BOTTLE)).isEmpty(),
                "Sauce accepted bottle");
        pair.put(7, "minecraft:bowl");
        pair.ticks(1);
        pair.expect(8, "farmersdelight:tomato_sauce", 1);
        test(
                pair.top.item(6).isEmpty() && pair.top.item(7).isEmpty(),
                "Pot duplicated meal or vessel");
        pair.spent(600);
    }

    private static void board(ServerLevel level, BlockPos pos) {
        var pair = new Pair(level, pos, "electric_board");
        pair.put(0, "farmersdelight:rice_panicle");
        test(!pair.top.put(1, new ItemStack(Items.WOODEN_PICKAXE)).isEmpty(), "Wrong board tool");
        pair.ticks(1);
        pair.spent(0);
        pair.put(1, "farmersdelight:iron_knife");
        pair.ticks(39);
        test(
                pair.top.item(1).getDamageValue() == 0 && pair.top.item(2).isEmpty(),
                "Premature board output");
        pair.ticks(1);
        pair.expect(2, "farmersdelight:rice", 1);
        pair.expect(3, "farmersdelight:straw", 1);
        test(pair.top.item(1).getDamageValue() == 1, "Knife durability");
        pair.spent(160);
        var knife = pair.top.extract(1, 1, false);
        knife.setDamageValue(knife.getMaxDamage() - 1);
        pair.put(0, "farmersdelight:cabbage");
        test(pair.top.put(1, knife).isEmpty(), "Worn knife rejected");
        pair.ticks(40);
        pair.expect(4, "farmersdelight:cabbage_leaf", 2);
        test(pair.top.item(1).isEmpty(), "Spent knife survived");
        pair.spent(320);
    }

    private static void skillet(ServerLevel level, BlockPos pos) {
        var pair = new Pair(level, pos, "electric_skillet");
        test(
                !pair.top.put(0, item("farmersdelight:ham")).isEmpty(),
                "A smoking-only recipe entered the skillet");
        pair.put(0, "minecraft:egg");
        pair.ticks(119);
        test(pair.top.item(1).isEmpty() && pair.top.progress() == 119, "Early egg");
        pair.ticks(1);
        pair.expect(1, "farmersdelight:fried_egg", 1);
        pair.spent(960);
    }

    private static ItemStack item(String id) {
        var stack = WorkshopPlatform.itemStack(id, 1);
        test(!stack.isEmpty(), "No test item " + id);
        return stack;
    }

    private static final class Pair {
        private final ServerLevel level;
        private final MachineNode base;
        private final MachineNode top;
        private long time;

        Pair(ServerLevel level, BlockPos pos, String path) {
            this.level = level;
            test(
                    level.isEmptyBlock(pos) && level.isEmptyBlock(pos.above()),
                    "Kitchen test position occupied");
            base = machine(level, pos, "kitchen_base");
            top = machine(level, pos.above(), path);
            test(base.partner() == top && top.partner() == base, "Unpaired kitchen");
            test(top.receive(32) == 0, "Kitchen tool received EU directly");
            charge(base, 3200);
        }

        void put(int slot, String id) {
            test(
                    top.put(slot, item(id)).isEmpty(),
                    "Cannot insert " + id + " in kitchen slot " + slot);
        }

        void ticks(int count) {
            for (int i = 0; i < count; i++) {
                base.advance(level, ++time);
                top.advance(level, time);
                base.advance(level, time);
            }
        }

        void expect(int slot, String id, int count) {
            var actual = top.item(slot);
            test(
                    actual.is(item(id).getItem()) && actual.getCount() == count,
                    "Expected "
                            + count
                            + " "
                            + id
                            + " in slot "
                            + slot
                            + ", got "
                            + actual
                            + " ("
                            + top.status
                            + ")");
        }

        void spent(int eu) {
            test(
                    base.bufferedEu().stored() == 3200 - eu,
                    "Expected kitchen expenditure "
                            + eu
                            + ", remaining "
                            + base.bufferedEu().stored());
        }
    }
}
