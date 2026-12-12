package com.cultivera.cvera.machine;

import com.cultivera.cvera.Content;
import com.machinera.mhera.industrial.WorkshopPlatform;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;

/**
 * Dedicated world checks that execute actual machine transactions with a deterministic tick clock.
 */
public final class FarmChecks {
    private FarmChecks() {}

    static MachineNode machine(ServerLevel server, BlockPos pos, String path) {
        server.setBlockAndUpdate(pos, Machines.block(path).defaultBlockState());
        return (MachineNode) server.getBlockEntity(pos);
    }

    static void test(boolean ok, String message) {
        if (!ok) throw new IllegalStateException(message);
    }

    static void charge(MachineNode node, int amount) {
        for (int n = amount; n > 0; n -= 32)
            test(node.receive(Math.min(32, n)) == Math.min(32, n), "Unexpected EU capacity");
    }

    static void run(ServerLevel server, MachineNode node, int start, int time) {
        for (int i = start; i < start + time; i++) node.advance(server, i);
    }

    /** Tests retained samples, exact water boundaries, mode lock, juicing and casing tags. */
    public static void check(ServerLevel server, BlockPos pos) {
        var grape = Content.item("grape");
        var crop = ((BlockItem) Content.item("grape_seeds")).getBlock();
        var root = pos.above(4);
        server.setBlockAndUpdate(root.below(), Blocks.FARMLAND.defaultBlockState());
        server.setBlockAndUpdate(root, crop.defaultBlockState().setValue(CropBlock.AGE, 2));
        ((CropBlock) crop)
                .performBonemeal(server, server.getRandom(), root, server.getBlockState(root));
        test(server.getBlockState(root).getValue(CropBlock.AGE) <= 3, "Bone meal bypassed trellis");
        server.setBlockAndUpdate(root.east(), Blocks.OAK_FENCE.defaultBlockState());
        for (int i = 0; i < 4; i++)
            ((CropBlock) crop)
                    .performBonemeal(server, server.getRandom(), root, server.getBlockState(root));
        test(
                server.getBlockState(root).getValue(CropBlock.AGE) == 7,
                "Vine did not mature on trellis");
        var grow = machine(server, pos, "organic_chamber");
        test(grow.put(0, new ItemStack(grape)).isEmpty(), "Grape sample rejected");
        test(grow.put(1, new ItemStack(Items.DIRT)).isEmpty(), "Retained soil rejected");
        test(
                grow.fill(0, "minecraft:water", 249, true) == 249 && grow.amount(0) == 0,
                "Water simulation mutated tank");
        grow.fill(0, "minecraft:water", 249, false);
        grow.fill(1, "mhera:fertilizer_slurry", 99, false);
        charge(grow, 4800);
        run(server, grow, 1, 4);
        test(
                grow.progress() == 0 && grow.bufferedEu().stored() == 4800,
                "Underfilled tank charged EU");
        grow.fill(0, "minecraft:water", 1, false);
        run(server, grow, 5, 150);
        test(
                grow.amount(0) == 250 && grow.bufferedEu().stored() == 2400,
                "Invalid partial cultivation");
        grow.fill(1, "mhera:fertilizer_slurry", 1, false);
        run(server, grow, 155, 150);
        test(
                grow.item(2).getCount() == 1
                        && grow.item(2).is(grape)
                        && grow.amount(0) == 0
                        && grow.amount(1) == 100
                        && grow.bufferedEu().stored() == 0,
                "Late booster changed yield");
        grow.fill(0, "minecraft:water", 250, false);
        charge(grow, 14400);
        run(server, grow, 305, 300);
        test(
                grow.item(2).getCount() == 4
                        && grow.item(0).getCount() == 1
                        && grow.item(1).is(Items.DIRT)
                        && grow.amount(0) == 0
                        && grow.amount(1) == 0
                        && grow.bufferedEu().stored() == 0,
                "Boosted cultivation lost resources");
        var press = machine(server, pos.east(), "juicer");
        press.put(0, grow.extract(2, 2, false));
        charge(press, 320);
        run(server, press, 1, 80);
        test(
                press.item(0).isEmpty()
                        && press.amount(1) == 250
                        && press.fluid(1).equals("cvera:juice/cvera/grape")
                        && press.bufferedEu().stored() == 0,
                "Incorrect grape pressing");
        var shaper = machine(server, pos.south(), "can_shaper");
        test(
                shaper.put(0, WorkshopPlatform.itemStack("mhera:tin_casing", 1)).isEmpty(),
                "Tin casing not in tag");
        charge(shaper, 320);
        run(server, shaper, 1, 80);
        test(
                shaper.item(1).is(Content.item("empty_can")) && shaper.item(1).getCount() == 1,
                "Shaper output mismatch");
        com.mojang.logging.LogUtils.getLogger()
                .info(
                        "CVERA FARM OK water 249/250, booster 99/100, EU 4800/14400, juice 250 mB, shaper 1 can");
    }
}
