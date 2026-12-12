package com.cultivera.cvera.qa;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Optional compatibility fixture for an isolated, fresh game-test server. */
@GameTestHolder("cvera")
@PrefixGameTestTemplate(false)
public final class OptionalRoute {
    private OptionalRoute() {}

    /** Uses actual frozen registries and a loader-created test player. */
    @GameTest(template = "farm", timeoutTicks = 100)
    public static void optionalDependencies(GameTestHelper test) {
        try {
            OptionalChecks.run(test.getLevel());
            test.succeed();
        } catch (Throwable failure) {
            com.mojang.logging.LogUtils.getLogger()
                    .error("Cultivera optional check failed", failure);
            test.fail(failure.toString());
        }
    }
}
