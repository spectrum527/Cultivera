package com.cultivera.cvera.qa;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Excluded from distributable builds. */
@GameTestHolder("cvera")
@PrefixGameTestTemplate(false)
public final class RouteTest {
    private RouteTest() {}

    /** Runs against a fresh, loaded chunk above the structure. */
    @GameTest(template = "farm", timeoutTicks = 100)
    public static void hardDependencies(GameTestHelper test) {
        var start = test.absolutePos(BlockPos.ZERO);
        var origin = new BlockPos((start.getX() & ~15) + 1, 128, (start.getZ() & ~15) + 1);
        try {
            Acceptance.run(test.getLevel(), origin);
            test.succeed();
        } catch (Throwable error) {
            com.mojang.logging.LogUtils.getLogger().error("Cultivera acceptance failed", error);
            test.fail(error.toString());
        }
    }
}
