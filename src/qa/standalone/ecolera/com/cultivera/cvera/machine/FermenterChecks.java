package com.cultivera.cvera.machine;

import static com.cultivera.cvera.machine.FarmChecks.test;

import com.cultivera.cvera.Content;
import com.cultivera.cvera.catalog.Catalogs;
import com.ecolera.ecera.common.gas.GasProcessMachine;
import com.ecolera.ecera.common.gas.GasProcessRecipe;
import com.ecolera.ecera.common.gas.GasProcessRegistry;
import com.ecolera.ecera.gas.OrganicFermenterBlockEntity;
import com.machinera.mhera.industrial.WorkshopPlatform;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Exercises Ecolera's real menu and block ticker using default server settings. */
final class FermenterChecks {
    private FermenterChecks() {}

    @SuppressWarnings("unchecked")
    static void run(ServerLevel world, BlockPos pos, Player player) {
        var data = Catalogs.server();
        var block = (BlockItem) WorkshopPlatform.itemStack("ecera:organic_fermenter", 1).getItem();
        world.setBlockAndUpdate(pos, block.getBlock().defaultBlockState());
        var machine = (OrganicFermenterBlockEntity) world.getBlockEntity(pos);
        var menu = machine.createMenu(5, player.getInventory(), player);
        var ticker =
                machine.getBlockState()
                        .getTicker(
                                world,
                                (BlockEntityType<OrganicFermenterBlockEntity>) machine.getType());
        test(ticker != null, "Missing organic fermenter ticker");
        Runnable tick = () -> ticker.tick(world, pos, machine.getBlockState(), machine);
        try {
            var input = menu.getSlot(0);
            for (var wine : data.wines().values()) {
                var bottle = WorkshopPlatform.itemStack(wine.bottle(), 1);
                test(
                        !bottle.isEmpty() && !input.mayPlace(bottle),
                        "Fermentable wine " + wine.bottle());
            }
            for (String id : new String[] {"empty_can", "meal_flask"}) {
                test(!input.mayPlace(new ItemStack(Content.item(id))), "Fermentable " + id);
            }
            for (var liquid : data.liquids().values()) {
                var shell = liquid.type().equals("porridge") ? Items.BOWL : Items.GLASS_BOTTLE;
                check(machine, menu, player, tick, liquid.filled(), liquid.hunger(), shell);
            }
            for (var can : data.cans().values()) {
                check(
                        machine,
                        menu,
                        player,
                        tick,
                        can.can(),
                        can.hunger(),
                        Content.item("empty_can"));
            }
            check(machine, menu, player, tick, "cvera:tomato_noodles", 8, Items.BOWL);
            if (!Catalogs.modules().minecraftVersion().startsWith("26.")) {
                try {
                    ServingChecks.changeAppleNutrition();
                    check(
                            machine,
                            menu,
                            player,
                            tick,
                            "cvera:bottle/sauce/minecraft/apple",
                            7,
                            Items.GLASS_BOTTLE);
                } finally {
                    Catalogs.reload(java.util.Map.of(), Catalogs.registry());
                }
            }
            checkBatch(machine, menu, tick);
            LogUtils.getLogger()
                    .info(
                            "CVERA FERMENTER PASS {} liquids, {} cans, tomato noodles, 800 FE, 50 mB medium, 30 mB biogas per hunger",
                            data.liquids().size(),
                            data.cans().size());
        } finally {
            world.removeBlock(pos, false);
        }
    }

    private static void checkBatch(
            OrganicFermenterBlockEntity machine, AbstractContainerMenu menu, Runnable tick) {
        String food = "cvera:bottle/sauce/minecraft/apple";
        var recipe =
                new GasProcessRecipe(
                        "cvera_qa:batch",
                        GasProcessMachine.ORGANIC_FERMENTER,
                        food,
                        3,
                        GasProcessRegistry.DEFAULT_ORGANIC_FERMENTER.inputFluidOrTag(),
                        50,
                        "mhera:biogas",
                        220,
                        800,
                        100,
                        0,
                        "");
        var engine = machine.engine();
        var input = menu.getSlot(0);
        var output = menu.getSlot(1);
        GasProcessRegistry.DEFAULT.registerAddon(recipe);
        try {
            input.set(WorkshopPlatform.itemStack(food, 3));
            output.set(new ItemStack(Items.GLASS_BOTTLE, 62));
            test(engine.fillCulture(50, false) == 50 && engine.injectFe(800) == 0, "Batch supply");
            tick.run();
            test(
                    engine.storedFe() == 800
                            && engine.cultureMb() == 50
                            && engine.progress() == 0
                            && input.getItem().getCount() == 3
                            && output.getItem().getCount() == 62,
                    "A partially blocked batch must not consume anything");
            output.set(new ItemStack(Items.GLASS_BOTTLE, 61));
            for (int i = 0; i < 100; i++) tick.run();
            test(
                    engine.storedFe() == 0
                            && engine.cultureMb() == 0
                            && engine.biogasMb() == 220
                            && !input.hasItem()
                            && output.getItem().is(Items.GLASS_BOTTLE)
                            && output.getItem().getCount() == 64,
                    "The batch must return all three bottles exactly once");
            LogUtils.getLogger().info("CVERA BATCH PASS three bottles, full and blocked returns");
        } finally {
            GasProcessRegistry.DEFAULT.unregisterAddon(recipe.id());
            input.set(ItemStack.EMPTY);
            output.set(ItemStack.EMPTY);
            engine.drainBiogas(engine.biogasMb(), false);
        }
    }

    private static void check(
            OrganicFermenterBlockEntity machine,
            AbstractContainerMenu menu,
            Player player,
            Runnable tick,
            String id,
            int hunger,
            Item shell) {
        var food = WorkshopPlatform.itemStack(id, 1);
        var input = menu.getSlot(0);
        var output = menu.getSlot(1);
        test(!food.isEmpty() && input.mayPlace(food), "Rejected food " + id);
        int count = Math.min(2, food.getMaxStackSize());
        int source = menu.slots.size() - 1;
        test(!menu.getSlot(source).hasItem(), "Expected a free hotbar slot");
        menu.getSlot(source).set(new ItemStack(food.getItem(), count));
        test(
                !menu.quickMoveStack(player, source).isEmpty()
                        && !menu.getSlot(source).hasItem()
                        && input.getItem().is(food.getItem())
                        && input.getItem().getCount() == count,
                "Shift-click failed for " + id);

        var engine = machine.engine();
        test(engine.fillCulture(50, false) == 50 && engine.injectFe(800) == 0, "Supply " + id);
        output.set(new ItemStack(Items.STONE, 64));
        tick.run();
        test(
                engine.progress() == 0
                        && engine.storedFe() == 800
                        && engine.cultureMb() == 50
                        && engine.biogasMb() == 0
                        && input.getItem().getCount() == count
                        && output.getItem().is(Items.STONE)
                        && output.getItem().getCount() == 64,
                "Blocked return slot consumed resources for " + id);
        output.set(ItemStack.EMPTY);
        for (int i = 0; i < 99; i++) tick.run();
        test(
                engine.progress() == 99
                        && engine.storedFe() == 8
                        && engine.cultureMb() == 50
                        && engine.biogasMb() == 0
                        && input.getItem().getCount() == count
                        && !output.hasItem(),
                "Early fermentation or unexpected cost for " + id);
        tick.run();
        test(
                engine.progress() == 0
                        && engine.storedFe() == 0
                        && engine.cultureMb() == 0
                        && engine.outputFluidId().equals("mhera:biogas")
                        && engine.biogasMb() == hunger * 30,
                "Wrong gas yield or resource cost for " + id);
        test(
                input.getItem().getCount() == count - 1
                        && (count == 1 || input.getItem().is(food.getItem()))
                        && output.getItem().is(shell)
                        && output.getItem().getCount() == 1,
                "Wrong consumption or returned container for " + id);
        engine.drainBiogas(engine.biogasMb(), false);
        input.set(ItemStack.EMPTY);
        output.set(ItemStack.EMPTY);
    }
}
