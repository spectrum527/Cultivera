package com.cultivera.cvera.machine;

import static com.cultivera.cvera.machine.FarmChecks.*;

import com.cultivera.cvera.Content;
import com.cultivera.cvera.catalog.Catalogs;
import com.cultivera.cvera.compat.viewer.RecipePages;
import com.machinera.mhera.industrial.WorkshopNode;
import com.machinera.mhera.industrial.WorkshopPlatform;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Tests only the base recipes, registry and machines. */
final class BaseChecks {
    private BaseChecks() {}

    static void ethanol(ServerLevel world, BlockPos pos, Player player) {
        var hand = InteractionHand.MAIN_HAND;
        var bucket = WorkshopPlatform.itemStack("mhera:ethanol_bucket", 1).getItem();
        var fuel = WorkshopPlatform.fluid("mhera:ethanol", 1000).getFluid();
        test(
                fuel.getBucket() == bucket && bucket.getDefaultInstance().getMaxStackSize() == 1,
                "Ethanol bucket registration");
        test(
                fuel.defaultFluidState().createLegacyBlock().getFluidState().getType() == fuel,
                "Ethanol bucket has no placeable source");
        var rectifier = machine(world, pos, "rectifier");
        player.setItemInHand(hand, new ItemStack(Items.BUCKET));
        test(
                rectifier.fill(0, "cvera:wine/red_wine/young", 1000, false) == 1000,
                "Wine input rejected");
        var legacy = rectifier.saveMachine(rectifier::encode);
        legacy.putString("fluid1", "cvera:ethanol");
        legacy.putInt("amount1", 999);
        rectifier.loadMachine(legacy, rectifier::decode);
        test(
                !rectifier.isolated()
                        && rectifier.fluid(1).equals("mhera:ethanol")
                        && rectifier.amount(1) == 999
                        && rectifier.amount(0) == 1000,
                "Legacy ethanol tank did not migrate intact");
        test(
                !rectifier.exchangeHeldFluid(player, hand, Direction.UP)
                        && player.getItemInHand(hand).is(Items.BUCKET)
                        && rectifier.amount(0) == 1000
                        && rectifier.amount(1) == 999,
                "Bucket took wine or a partial dose");
        rectifier.tanks[1].fill("mhera:ethanol", 1, false);
        test(
                rectifier.exchangeHeldFluid(player, hand, Direction.UP)
                        && player.getItemInHand(hand).is(bucket)
                        && rectifier.amount(0) == 1000
                        && rectifier.amount(1) == 0,
                "Bucket failed to collect ethanol with wine in the input");
        var generator =
                (BlockItem) WorkshopPlatform.itemStack("mhera:semifluid_generator", 1).getItem();
        world.setBlockAndUpdate(pos.east(), generator.getBlock().defaultBlockState());
        var node = (WorkshopNode) world.getBlockEntity(pos.east());
        test(
                node.exchangeHeldFluid(player, hand, Direction.UP)
                        && node.fluidContents().get(0).amount() == 1000
                        && player.getItemInHand(hand).is(Items.BUCKET),
                "Generator did not receive a full bucket or return the empty bucket");
        // A partially paid recipe must retain its energy and its exact output fingerprint.
        charge(rectifier, 1280);
        FarmChecks.run(world, rectifier, 1, 40);
        test(rectifier.progress() == 40, "Missing half-finished ethanol batch");
        var pending = rectifier.saveMachine(rectifier::encode);
        var signature = com.cultivera.cvera.SaveTags.getCompound(pending, "signature");
        test(
                com.cultivera.cvera.SaveTags.getString(signature, "output1")
                        .equals("mhera:ethanol"),
                "Wrong rectifier output ID");
        signature.putString("output1", "cvera:ethanol");
        pending.putString("fluid1", "cvera:ethanol");
        pending.putInt("amount1", 160);
        rectifier.loadMachine(pending, rectifier::decode);
        test(
                !rectifier.isolated() && rectifier.progress() == 40 && rectifier.feStored() == 640,
                "Saved rectifier progress was lost");
        FarmChecks.run(world, rectifier, 41, 40);
        test(
                rectifier.fluid(1).equals("mhera:ethanol")
                        && rectifier.amount(1) == 200
                        && rectifier.amount(0) == 750
                        && rectifier.feStored() == 0,
                "Legacy rectifier failed to finish exactly once");
        player.setItemInHand(hand, ItemStack.EMPTY);
        FarmChecks.chestLoot(world, pos, player);
        ServingChecks.run(world, pos, player);
        FermenterChecks.run(world, pos.south(), player);
        LogUtils.getLogger()
                .info(
                        "CVERA ETHANOL OK 999/1000 mB, retained wine, generator and empty bucket, legacy tank and batch");
    }

    private static void checkSingleUseBattery(ServerLevel world, BlockPos pos) {
        var cell = WorkshopPlatform.itemStack("mhera:single_use_battery", 2);
        for (int scenario = 0; scenario < 4; scenario++) {
            var node = machine(world, pos, "juicer");
            int slot = node.layout.battery();
            try {
                test(node.maxReceive() == 4096, "Juicer port allowance");
                test(
                        BaseTests.offerEnergy(node, true) == 4096 && node.feStored() == 0,
                        "Port preview");
                for (var side : Direction.values())
                    test(
                            !node.itemPort(side, slot, true) && !node.itemPort(side, slot, false),
                            "Material route exposed battery slot");
                if (scenario == 3) {
                    var battery = WorkshopPlatform.itemStack("mhera:re_battery", 1);
                    test(
                            com.machinera.mhera.power.FeItems.charge(battery, 400) == 400
                                    && node.put(slot, battery).isEmpty(),
                            "Charged battery insertion");
                    node.advance(world, 1);
                    test(
                            node.feStored() == 400
                                    && BaseTests.offerEnergy(node, false) == 3696
                                    && node.feStored() == 4096,
                            "Item and native port exceeded shared allowance");
                    continue;
                }
                if (scenario == 1) {
                    test(BaseTests.offerEnergy(node, false) == 4096, "Shared port limit");
                } else if (scenario == 2) {
                    node.energy.restore(node.feCapacity() - 4799);
                }
                long before = node.feStored();
                var remaining = node.put(slot, cell);
                test(
                        remaining.getCount() == 1 && node.item(slot).getCount() == 1,
                        "One cell per slot");
                node.advance(world, 1);
                if (scenario == 0) {
                    test(
                            node.feStored() == 4800 && node.item(slot).isEmpty(),
                            "Whole cell delivery");
                    test(BaseTests.offerEnergy(node, true) == 0, "Cell reserved the tick input");
                    test(node.put(slot, remaining).isEmpty(), "Second battery insertion");
                    node.advance(world, 1);
                    node.advance(world, 2);
                    test(
                            node.feStored() == 4800 && node.item(slot).getCount() == 1,
                            "Duplicate battery debit");
                } else {
                    test(
                            node.feStored() == before && node.item(slot).getCount() == 1,
                            "Rejected cell consumed");
                }
            } finally {
                node.inventory.clearContent();
                world.removeBlock(pos, false);
            }
        }
        LogUtils.getLogger()
                .info(
                        "CVERA CELL OK 4800 FE atomically, 400 + 3696 FE/t shared, 4799 FE room rejected");
    }

    static void run(GameTestHelper helper) {
        var world = helper.getLevel();
        var at = helper.absolutePos(BlockPos.ZERO);
        var pos = new BlockPos((at.getX() & ~15) + 2, 128, (at.getZ() & ~15) + 2);
        var data = Catalogs.active();
        test(!Catalogs.modules().enabled("farmersdelight"), "Unexpected kitchen dependency");
        boolean cookery = Catalogs.modules().enabled("kaleidoscope_cookery");
        test(
                data.cans().size() == (cookery ? 48 : 27)
                        && data.liquids().size() == (cookery ? 88 : 49)
                        && data.wines().size() == 21,
                "Unexpected standalone catalog");
        test(
                RecipePages.active().stream().noneMatch(p -> p.machine().equals("soil_enricher")),
                "Invisible recipe");
        for (var p : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(9, 6, 9)))
            if (!world.isEmptyBlock(p)) world.removeBlock(p, false);
        checkSingleUseBattery(world, pos);
        FarmChecks.check(world, pos);
        boolean culture = Catalogs.modules().enabled("ecera");
        test(
                data.boosterMb("cvera:organic_chamber", "ecera:culture_medium")
                        == (culture ? 100 : 0),
                "conditional culture medium");
        if (culture) {
            var grow = machine(world, pos.east(7).south(7), "organic_chamber");
            grow.put(0, new ItemStack(Content.item("grape")));
            grow.put(1, new ItemStack(net.minecraft.world.item.Items.DIRT));
            test(
                    grow.fill(0, "minecraft:water", 250, false) == 250
                            && grow.fill(1, "ecera:culture_medium", 100, false) == 100,
                    "culture medium input");
            charge(grow, 57600);
            FarmChecks.run(world, grow, 1, 300);
            test(
                    grow.amount(0) == 0
                            && grow.amount(1) == 0
                            && grow.item(2).getCount() == 3
                            && grow.feStored() == 0,
                    "culture medium batch");
            LogUtils.getLogger()
                    .info("CVERA CULTURE PASS 250 mB water, 100 mB medium, 57600 FE, 3 grapes");
        }
        int count = 0;
        var site = pos.east(3);
        for (var liquid : data.liquids().values()) {
            String path =
                    switch (liquid.type()) {
                        case "juice" -> "juicer";
                        case "sauce" -> "food_processor";
                        case "porridge" -> "porridge_cooker";
                        default -> throw new IllegalStateException(liquid.type());
                    };
            world.removeBlock(site, false);
            var node = machine(world, site, path);
            var input = WorkshopPlatform.itemStack(liquid.source(), liquid.count());
            test(!input.isEmpty() && node.put(0, input).isEmpty(), liquid.source());
            if (liquid.waterMb() > 0) node.fill(0, "minecraft:water", liquid.waterMb(), false);
            var spec = data.machines().get("cvera:" + path);
            charge(node, spec.ticks() * spec.fePerTick());
            FarmChecks.run(world, node, 1, spec.ticks());
            int t = node.tanks.length - 1;
            test(
                    node.fluid(t).equals(liquid.fluid()) && node.amount(t) == liquid.amountMb(),
                    liquid.fluid());
            count++;
        }
        var barrel = machine(world, pos.south(3), "barrel");
        barrel.put(0, new ItemStack(Content.item("grape"), 4));
        barrel.fill(0, "minecraft:water", 1000, false);
        FarmChecks.run(world, barrel, 1, 6000);
        test(
                barrel.grade() == 1
                        && barrel.amount(1) == 1000
                        && barrel.fluid(1).equals("cvera:wine/red_wine/young"),
                "Brewing");
        var retained = barrel.saveMachine(barrel::encode);
        var copy = machine(world, pos.south(4), "barrel");
        copy.loadMachine(retained, copy::decode);
        test(
                !copy.isolated() && copy.grade() == 1 && copy.amount(1) == 1000,
                "Saved grade or volume");
        var sample = (MachineNode) world.getBlockEntity(pos);
        var restored = machine(world, pos.south(5), "organic_chamber");
        restored.loadMachine(sample.saveMachine(sample::encode), restored::decode);
        test(
                !restored.isolated()
                        && restored.item(0).is(Content.item("grape"))
                        && restored.item(2).getCount() == 2,
                "Saved inventory");
        // Simulate a previous installation. Do not give missing IDs to the native stack codec.
        var old = sample.saveMachine(sample::encode);
        var inventory = com.cultivera.cvera.SaveTags.getCompound(old, "inventory");
        com.cultivera.cvera.SaveTags.getCompound(inventory, "0")
                .putString("id", "farmersdelight:tomato");
        var unavailable = machine(world, pos.south(6), "organic_chamber");
        unavailable.loadMachine(
                old,
                tag -> {
                    throw new AssertionError("decoded missing crop");
                });
        test(
                unavailable.isolated() && old.equals(unavailable.saveMachine(unavailable::encode)),
                "missing crop was not preserved");
        var oldJuice = machine(world, pos.south(7), "juicer");
        var saved = oldJuice.saveMachine(oldJuice::encode);
        saved.putString("fluid1", "cvera:juice/farmersdelight/tomato");
        saved.putInt("amount1", 250);
        oldJuice.loadMachine(saved, oldJuice::decode);
        test(
                oldJuice.isolated() && saved.equals(oldJuice.saveMachine(oldJuice::encode)),
                "unavailable juice was not preserved");
        BaseTests.platform(world, barrel, pos.east(6));
        LogUtils.getLogger()
                .info(
                        "CVERA BASE OK {} liquids, saved sample, barrel, food processor and porridge cooker",
                        count);
        helper.succeed();
    }
}
