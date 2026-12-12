package com.cultivera.cvera.machine;

import static com.cultivera.cvera.machine.FarmChecks.*;

import com.cultivera.cvera.Content;
import com.cultivera.cvera.catalog.Catalogs;
import com.cultivera.cvera.compat.viewer.RecipePages;
import com.machinera.mhera.industrial.WorkshopPlatform;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;

/** Tests only the base recipes, registry and machines. */
final class BaseChecks {
    private BaseChecks() {}

    static void run(GameTestHelper helper) {
        var world = helper.getLevel();
        var at = helper.absolutePos(BlockPos.ZERO);
        var pos = new BlockPos((at.getX() & ~15) + 2, 128, (at.getZ() & ~15) + 2);
        var data = Catalogs.active();
        test(!Catalogs.modules().enabled("farmersdelight"), "Unexpected kitchen dependency");
        test(
                data.cans().size() == 27
                        && data.liquids().size() == 49
                        && data.wines().size() == 21,
                "Unexpected standalone catalog");
        test(
                RecipePages.active().stream().noneMatch(p -> p.machine().equals("soil_enricher")),
                "Invisible recipe");
        for (var p : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(9, 6, 9)))
            if (!world.isEmptyBlock(p)) world.removeBlock(p, false);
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
            charge(grow, 14400);
            FarmChecks.run(world, grow, 1, 300);
            test(
                    grow.amount(0) == 0
                            && grow.amount(1) == 0
                            && grow.item(2).getCount() == 3
                            && grow.bufferedEu().stored() == 0,
                    "culture medium batch");
            LogUtils.getLogger()
                    .info("CVERA CULTURE PASS 250 mB water, 100 mB medium, 14400 EU, 3 grapes");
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
            charge(node, spec.ticks() * spec.euPerTick());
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
