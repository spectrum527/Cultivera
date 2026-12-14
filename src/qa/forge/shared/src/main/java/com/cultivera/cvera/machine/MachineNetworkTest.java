package com.cultivera.cvera.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** A live world-clock test for addon ports, conveyors and the FE graph. */
@GameTestHolder("cvera")
@PrefixGameTestTemplate(false)
public final class MachineNetworkTest {
    private MachineNetworkTest() {}

    static Block machine(String path) {
        return net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(
                ResourceLocation.parse("mhera:" + path));
    }

    /** Leaves the normal block tickers and level-end energy settlement in charge. */
    @GameTest(template = "farm", timeoutTicks = 220)
    public static void energyAndPipes(GameTestHelper helper) {
        var start = helper.absolutePos(BlockPos.ZERO);
        var anchor = new BlockPos((start.getX() & ~15) + 5, 184, (start.getZ() & ~15) + 5);
        MachineNetworkChecks.arrange(helper, anchor);
    }
}
