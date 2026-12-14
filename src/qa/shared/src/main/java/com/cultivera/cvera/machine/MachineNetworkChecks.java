package com.cultivera.cvera.machine;

import com.machinera.mhera.industrial.WorkshopPlatform;
import com.machinera.mhera.logistics.TransportNode;
import com.machinera.mhera.power.WorldPowerStorage;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Separate lines test passive transfer and active upgrades. All power must enter through cables.
 */
final class MachineNetworkChecks {
    private MachineNetworkChecks() {}

    static void arrange(GameTestHelper test, BlockPos initial) {
        var world = test.getLevel();
        BlockPos available = initial;
        while (!world.isEmptyBlock(available) && available.getY() < 250)
            available = available.above(5);
        final var pos = available;
        for (int dx = -2; dx <= 6; dx++)
            for (int dz = 0; dz <= 2; dz++)
                for (int dy = -1; dy <= 2; dy++)
                    if (!world.isEmptyBlock(pos.offset(dx, dy, dz))) {
                        test.fail("Network fixture collision");
                        return;
                    }
        MachineChecks.testExtension(world, pos);
        var hopperPos = pos.west(2);
        var hopperMachine = powered(world, hopperPos, "can_shaper");
        world.setBlockAndUpdate(hopperPos.above(), Blocks.HOPPER.defaultBlockState());
        world.setBlockAndUpdate(hopperPos.below(), Blocks.HOPPER.defaultBlockState());
        var hopperIn = (Container) world.getBlockEntity(hopperPos.above());
        var hopperOut = (Container) world.getBlockEntity(hopperPos.below());
        hopperIn.setItem(0, stack("mhera:tin_casing", 1));
        var shaper = powered(world, pos, "can_shaper");
        var pressPos = pos.east(4);
        var press = powered(world, pressPos, "juicer");
        var cabinet = container(world, pos.above());
        var output = container(world, pos.below());
        cabinet.setItem(0, stack("mhera:tin_casing", 1));
        install(shaper, 1, "pulling_upgrade");
        install(shaper, 2, "ejector_upgrade");

        var cropInput = container(world, pressPos.above(2));
        cropInput.setItem(0, stack("cvera:grape", 2));
        var itemPipe =
                MachineNetworkTest.machine("bronze_item_pipe_small")
                        .defaultBlockState()
                        .setValue(BlockStateProperties.FACING, Direction.DOWN);
        world.setBlockAndUpdate(pressPos.above(), itemPipe);
        world.setBlockAndUpdate(
                pressPos.west(2), MachineNetworkTest.machine("bronze_tank").defaultBlockState());
        world.setBlockAndUpdate(
                pressPos.west(),
                MachineNetworkTest.machine("bronze_fluid_pipe_small").defaultBlockState());
        install(press, 1, "fluid_ejector_upgrade");
        var tank = (TransportNode) world.getBlockEntity(pressPos.west(2));

        test.runAfterDelay(
                145,
                () -> {
                    int volume = tank.fluidContents().orElseThrow().amount();
                    String details =
                            "Shaper FE="
                                    + shaper.energy.stored()
                                    + ", input="
                                    + shaper.item(0)
                                    + ", output="
                                    + shaper.item(1)
                                    + ", cabinet="
                                    + cabinet.getItem(0)
                                    + ", out="
                                    + output.getItem(0)
                                    + ", juicer FE="
                                    + press.energy.stored()
                                    + ", input="
                                    + press.item(0)
                                    + ", grapes="
                                    + cropInput.getItem(0)
                                    + ", juice="
                                    + press.amount(1)
                                    + ", tank="
                                    + volume
                                    + ", hopper="
                                    + hopperOut.getItem(0);
                    LogUtils.getLogger().info("CVERA LIVE NETWORK {}", details);
                    if (!cabinet.isEmpty()
                            || !output.getItem(0).is(stack("cvera:empty_can", 1).getItem())
                            || output.getItem(0).getCount() != 1
                            || !shaper.item(1).isEmpty()
                            || shaper.energy.stored() <= 0) {
                        test.fail("Item upgrade or FE line failed " + details);
                        return;
                    }
                    if (!cropInput.isEmpty()
                            || !press.item(0).isEmpty()
                            || volume != 250
                            || press.amount(1) != 0
                            || press.energy.stored() <= 0) {
                        test.fail("Pipe line failed " + details);
                        return;
                    }
                    if (!hopperIn.isEmpty()
                            || !hopperOut.getItem(0).is(stack("cvera:empty_can", 1).getItem())
                            || hopperOut.getItem(0).getCount() != 1
                            || !hopperMachine.item(1).isEmpty()) {
                        test.fail("Hopper transfer failed " + details);
                        return;
                    }
                    for (int dx = -2; dx <= 6; dx++)
                        for (int dz = 0; dz <= 2; dz++)
                            for (int dy = -1; dy <= 2; dy++) {
                                var used = pos.offset(dx, dy, dz);
                                if (world.getBlockEntity(used) instanceof MachineNode old)
                                    old.inventory.clearContent();
                                if (world.getBlockEntity(used) instanceof Container container)
                                    container.clearContent();
                                if (!world.isEmptyBlock(used)) world.removeBlock(used, false);
                            }
                    test.succeed();
                });
    }

    private static MachineNode powered(ServerLevel level, BlockPos pos, String path) {
        level.setBlockAndUpdate(pos, Machines.block(path).defaultBlockState());
        level.setBlockAndUpdate(
                pos.south(2),
                MachineNetworkTest.machine("batbox")
                        .defaultBlockState()
                        .setValue(BlockStateProperties.FACING, Direction.NORTH));
        var box = (WorldPowerStorage) level.getBlockEntity(pos.south(2));
        if (!box.exchangeStoredEnergy(12000, false))
            throw new IllegalStateException("Cannot prime battery");
        level.setBlockAndUpdate(
                pos.south(),
                MachineNetworkTest.machine("insulated_copper_cable").defaultBlockState());
        var node = (MachineNode) level.getBlockEntity(pos);
        if (node.energy.stored() != 0) throw new IllegalStateException("Unexpected initial charge");
        return node;
    }

    private static Container container(ServerLevel level, BlockPos pos) {
        level.setBlockAndUpdate(pos, Blocks.BARREL.defaultBlockState());
        return (Container) level.getBlockEntity(pos);
    }

    private static void install(MachineNode node, int index, String name) {
        var stack = stack("mhera:" + name, 1);
        if (stack.isEmpty() || !node.put(node.layout.battery() + index, stack).isEmpty())
            throw new IllegalStateException("Upgrade rejected " + name);
    }

    private static ItemStack stack(String id, int count) {
        return WorkshopPlatform.itemStack(id, count);
    }
}
