package com.cultivera.cvera.machine;

import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import squeek.appleskin.helpers.FoodHelper;

/** Opt-in integration test using the real mod's food query API. */
@GameTestHolder("cvera")
@PrefixGameTestTemplate(false)
public final class AppleSkinChecks {
    private AppleSkinChecks() {}

    /** Check the mod's values, including fractional saturation, against the effective catalog. */
    @GameTest(template = "farm")
    public static void appleSkin(GameTestHelper helper) {
        var player =
                FakePlayerFactory.get(
                        helper.getLevel(), new GameProfile(UUID.randomUUID(), "FoodTester"));
        int count =
                ServingChecks.verifyAll(
                        (stack, hunger, tenths, always) -> {
                            FarmChecks.test(
                                    FoodHelper.isFood(stack, player), "AppleSkin missed " + stack);
                            var values = FoodHelper.query(stack, player).modifiedFoodProperties;
                            FarmChecks.test(
                                    values != null
                                            && values.nutrition() == hunger
                                            && Math.abs(values.saturation() - tenths / 10f) < .001
                                            && values.canAlwaysEat() == always,
                                    "AppleSkin values " + stack);
                        });
        LogUtils.getLogger().info("CVERA APPLESKIN PASS {} foods", count);
        helper.succeed();
    }
}
