package com.cultivera.cvera.qa;

import com.cultivera.cvera.Content;
import com.cultivera.cvera.agriculture.FarmTrades;
import com.cultivera.cvera.assembly.AssemblyChecks;
import com.cultivera.cvera.catalog.Catalogs;
import com.machinera.mhera.industrial.WorkshopNode;
import com.machinera.mhera.industrial.WorkshopPlatform;
import com.machinera.mhera.logistics.CellPlatform;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Server-only end-of-chain checks on loaded recipes, physical crops and generators. */
final class ProductionChecks {
    private ProductionChecks() {}

    private static void expect(boolean value, String message) {
        if (!value) throw new IllegalStateException(message);
    }

    private static ItemStack item(String id) {
        return WorkshopPlatform.itemStack(id, 1);
    }

    static void run(ServerLevel server, BlockPos origin) {
        for (var name : com.cultivera.cvera.machine.MachineLayout.all().keySet()) {
            expect(Harness.assembles(server, name, List.of()), "Uncraftable machine " + name);
        }
        var farmer = new Villager(EntityType.VILLAGER, server);
        farmer.setVillagerData(
                farmer.getVillagerData().setProfession(VillagerProfession.FARMER).setLevel(2));
        int old = farmer.getOffers().size();
        FarmTrades.visit(farmer);
        FarmTrades.visit(farmer);
        expect(farmer.getOffers().size() == old + 5, "Apprentice offers not unique");
        int i = 0;
        for (var spec : Catalogs.active().crops().values()) {
            if (!spec.block().startsWith("cvera:")) continue;
            var crop = (CropBlock) ((BlockItem) item(spec.seed()).getItem()).getBlock();
            var root = origin.east(2 * i++);

            var floor = Harness.block("farmersdelight:rich_soil_farmland");
            server.setBlockAndUpdate(root.below(), floor.defaultBlockState());
            var start = crop.defaultBlockState().setValue(CropBlock.AGE, 2);
            expect(start.canSurvive(server, root), "Invalid rich soil " + spec.seed());
            server.setBlockAndUpdate(root, start);
            boolean tall = spec.produce().endsWith("corn") || spec.produce().endsWith("sorghum");
            if (tall) {
                server.setBlockAndUpdate(root.above(), Blocks.STONE.defaultBlockState());
                crop.performBonemeal(server, server.random, root, start);
                expect(
                        server.getBlockState(root).getValue(CropBlock.AGE) <= 3
                                && server.getBlockState(root.above()).is(Blocks.STONE),
                        "Crop overwrote obstacle");
                server.removeBlock(root.above(), false);
            }
            server.setBlockAndUpdate(root.north(), Blocks.OAK_FENCE.defaultBlockState());
            for (int n = 0; n < 4; n++)
                crop.performBonemeal(server, server.random, root, server.getBlockState(root));
            var grown = server.getBlockState(root);
            expect(grown.getValue(CropBlock.AGE) == 7, "Crop failed to mature " + spec.seed());
            var drops = Block.getDrops(grown, server, root, null);
            int harvested =
                    drops.stream()
                            .filter(s -> s.is(item(spec.produce()).getItem()))
                            .mapToInt(ItemStack::getCount)
                            .sum();
            expect(
                    harvested >= spec.min() && harvested <= spec.max(),
                    "Wrong root yield " + spec.block() + " " + drops);
            if (tall) {
                var top = server.getBlockState(root.above());
                expect(
                        top.is(crop) && Block.getDrops(top, server, root.above(), null).isEmpty(),
                        "Top duplicated yield");
                server.destroyBlock(root.above(), true);
                expect(server.isEmptyBlock(root), "Orphan crop");
            }
        }
        expect(i == 5, "Active crop count " + i);
        var parts =
                new ArrayList<>(
                        List.of(
                                ItemStack.EMPTY,
                                item("cvera:linen_strap"),
                                ItemStack.EMPTY,
                                new ItemStack(Items.GLASS),
                                item("mhera:fluid_cell"),
                                new ItemStack(Items.GLASS),
                                item("mhera:tin_casing"),
                                item("mhera:circuit"),
                                item("mhera:tin_casing")));
        expect(Harness.assembles(server, "meal_flask", parts), "Default flask recipe");
        for (int size : new int[] {1, 999, 1000}) {
            var filled =
                    CellPlatform.withContents(item("mhera:fluid_cell"), "minecraft:water", size);
            parts.set(4, filled);
            expect(
                    !AssemblyChecks.valid(filled)
                            && !Harness.assembles(server, "meal_flask", parts),
                    "Crafted with liquid " + size);
        }
        for (var used :
                List.of("farmersdelight:cooking_pot", "farmersdelight:skillet", "cvera:barrel"))
            expect(
                    !AssemblyChecks.valid(WorkshopProbe.custom(item(used))),
                    "Consumed loaded appliance");
        var player = WorkshopProbe.player(server);
        var stack = new ItemStack(Content.item("meal_flask"));
        var hand = InteractionHand.MAIN_HAND;
        player.setItemInHand(hand, stack);
        var food = player.getFoodData();
        food.setFoodLevel(14);
        food.setSaturation(5);
        Harness.checkFlask(stack);
        stack.use(server, player, hand);
        stack.finishUsingItem(server, player);
        expect(
                food.getFoodLevel() == 14
                        && food.getSaturationLevel() == 5
                        && Harness.amount(stack) == 1562,
                "Short flask dose consumed");
        Harness.topUp(stack);
        stack.use(server, player, hand);
        stack.finishUsingItem(server, player);
        expect(
                food.getFoodLevel() == 20
                        && food.getSaturationLevel() == 20
                        && Harness.amount(stack) == 0,
                "Manual flask failed");
        player.stopUsingItem();
        Harness.topUp(stack);
        player.tickCount++;
        food.setSaturation(0);
        stack.finishUsingItem(server, player);
        expect(
                Harness.amount(stack) == 1 && food.getSaturationLevel() == 0,
                "Full hunger flask bypass");
        LogUtils.getLogger()
                .info(
                        "CVERA AGRONOMY OK 5 crops on rich soil, tall crops, 5 apprentice offers, guarded assembly 1/999/1000, manual flask 1562/1563 and full");
        fuel(server, origin.south(2));
    }

    @SuppressWarnings("unchecked")
    private static void fuel(ServerLevel level, BlockPos pos) {
        level.setBlockAndUpdate(
                pos, Harness.block("mhera:semifluid_generator").defaultBlockState());
        var node = (WorkshopNode) level.getBlockEntity(pos);
        var ticker =
                node.getBlockState()
                        .getTicker(level, (BlockEntityType<WorkshopNode>) node.getType());
        expect(
                WorkshopProbe.fill(node, "cvera:wine/red_wine/young", 250, true) == 0,
                "Wine burned directly");
        expect(WorkshopProbe.fill(node, "cvera:ethanol", 1000, true) == 1000, "Ethanol rejected");
        var fuel = item("cvera:ethanol_cell");
        expect(CellPlatform.contents(fuel).amount() == 1000, "Named cell amount");
        var port = WorkshopProbe.items(node, Direction.UP);
        expect(port.insertItem(0, fuel, false).isEmpty(), "Generator rejected named ethanol cell");
        for (int i = 0; i < 700; i++) ticker.tick(level, pos, node.getBlockState(), node);
        expect(
                node.bufferedEu().stored() == 15984
                        && WorkshopProbe.contains(node, 0, "cvera:ethanol", 334),
                "Generator burned through full buffer");
        double delivered = node.draw(15984);
        for (int i = 0; i < 334; i++) ticker.tick(level, pos, node.getBlockState(), node);
        delivered += node.draw(16000);
        expect(
                delivered == 24000 && node.fluidContents().get(0).amount() == 0,
                "Wrong EU " + delivered);
        expect(
                WorkshopProbe.items(node, Direction.DOWN)
                        .extractItem(0, 1, true)
                        .is(item("mhera:fluid_cell").getItem()),
                "Missing shell");
        LogUtils.getLogger()
                .info(
                        "CVERA ENERGY OK 1000 mB ethanol cell, buffer paused with 334 mB, returned shell, generated 24000 EU");
    }
}
