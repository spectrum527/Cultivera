package com.cultivera.cvera.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Base world tests without the optional kitchen mod. */
@GameTestHolder("cvera")
@PrefixGameTestTemplate(false)
public final class BaseTests {
    private BaseTests() {}

    /** Runs inside the test server's temporary structure. */
    @GameTest(template = "farm", timeoutTicks = 150)
    public static void standalone(GameTestHelper helper) {
        BaseChecks.run(helper);
    }

    static void nutrition(
            net.minecraft.world.item.ItemStack stack, int hunger, int tenths, boolean always) {
        var p = stack.getFoodProperties(null);
        FarmChecks.test(
                stack.isEdible()
                        && p != null
                        && p.getNutrition() == hunger
                        && Math.abs(p.getSaturationModifier() * hunger * 2 - tenths / 10f) < .001
                        && p.canAlwaysEat() == always,
                "Forge food properties " + stack);
    }

    static int offerEnergy(MachineNode node, boolean simulate) {
        var side =
                net.minecraft.core.Direction.valueOf(
                        node.energyPorts().inputs().iterator().next().name());
        var port = com.machinera.mhera.access.MachinePorts.energy(node, side);
        return port.receiveEnergy(10000, simulate);
    }

    static void platform(ServerLevel world, MachineNode barrel, BlockPos pos) {
        var player =
                net.minecraftforge.common.util.FakePlayerFactory.get(
                        world,
                        new com.mojang.authlib.GameProfile(
                                java.util.UUID.randomUUID(), "CveraTester"));
        BaseChecks.ethanol(world, pos.south(2), player);
        if (com.cultivera.cvera.catalog.Catalogs.modules().enabled("curios")) {
            com.cultivera.cvera.compat.curios.HeadProbe.run(player);
        }
        for (var path :
                java.util.List.of(
                        "food_processor_standalone", "porridge_cooker_standalone", "juicer"))
            FarmChecks.test(
                    world.getRecipeManager()
                            .byKey(
                                    net.minecraft.resources.ResourceLocation.tryParse(
                                            "cvera:" + path))
                            .isPresent(),
                    "Missing " + path);
        for (var path :
                java.util.List.of(
                        "electric_board",
                        "electric_pot",
                        "tomato_noodles",
                        "cut_flax",
                        "soil_enricher"))
            FarmChecks.test(
                    world.getRecipeManager()
                            .byKey(
                                    net.minecraft.resources.ResourceLocation.tryParse(
                                            "cvera:" + path))
                            .isEmpty(),
                    "Unexpected " + path);
    }
}
