package com.cultivera.cvera.machine;

import com.cultivera.cvera.Content;
import com.cultivera.cvera.catalog.Catalogs;
import com.cultivera.cvera.compat.curios.HeadProbe;
import com.cultivera.cvera.compat.probe.ProcessTelemetry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/** Native test registration and transactional transfer checks on 26.x. */
@EventBusSubscriber(modid = "cvera")
public final class BaseTests {
    private BaseTests() {}

    private static final Identifier ID = Identifier.parse("cvera:standalone");

    /** Bind the server function before test data is decoded. */
    @SubscribeEvent
    public static void functions(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, ID, () -> BaseChecks::run);
    }

    /** Exercise the same machines as the older platforms. */
    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(ID);
        event.registerTest(
                ID,
                new FunctionGameTestInstance(
                        ResourceKey.create(Registries.TEST_FUNCTION, ID),
                        new TestData<>(environment, Identifier.parse("cvera:farm"), 150, 0, true)));
    }

    static void nutrition(
            net.minecraft.world.item.ItemStack stack, int hunger, int tenths, boolean always) {
        var p = stack.get(net.minecraft.core.component.DataComponents.FOOD);
        FarmChecks.test(
                p != null
                        && p.nutrition() == hunger
                        && Math.abs(p.saturation() - tenths / 10f) < .001
                        && p.canAlwaysEat() == always,
                "Food component " + stack);
        FarmChecks.test(
                stack.has(net.minecraft.core.component.DataComponents.CONSUMABLE)
                        && stack.has(net.minecraft.core.component.DataComponents.USE_REMAINDER),
                "Missing consumption components " + stack);
    }

    static int offerEnergy(MachineNode node, boolean simulate) {
        var side =
                net.minecraft.core.Direction.valueOf(
                        node.energyPorts().inputs().iterator().next().name());
        var port = com.machinera.mhera.access.MachinePorts.energy(node, side);
        try (var tx = Transaction.openRoot()) {
            int n = port.insert(10000, tx);
            if (!simulate) tx.commit();
            return n;
        }
    }

    static void platform(ServerLevel world, MachineNode barrel, BlockPos pos) {
        for (var path : java.util.List.of("porridge_cooker", "food_processor", "juicer")) {
            var recipe =
                    world.recipeAccess()
                            .byKey(
                                    ResourceKey.create(
                                            Registries.RECIPE, Identifier.parse("cvera:" + path)))
                            .orElseThrow()
                            .value();
            var shaped = (com.cultivera.cvera.assembly.SafeAssembly) recipe;
            var inputs =
                    shaped.getIngredients().stream()
                            .map(
                                    i ->
                                            i.isEmpty()
                                                    ? ItemStack.EMPTY
                                                    : new ItemStack(
                                                            i.get()
                                                                    .items()
                                                                    .findFirst()
                                                                    .orElseThrow()
                                                                    .value()))
                            .toList();
            var grid = net.minecraft.world.item.crafting.CraftingInput.of(3, 3, inputs);
            FarmChecks.test(
                    shaped.matches(grid, world)
                            && shaped.assemble(grid).is(Machines.block(path).asItem()),
                    "assembly " + path);
        }
        var tank = new NativeTanks(barrel, null, true);
        try (var tx = Transaction.openRoot()) {
            FarmChecks.test(
                    tank.extract(1, tank.getResource(1), 250, tx) == 250, "tank extraction");
        }
        FarmChecks.test(
                barrel.amount(1) == 1000 && !barrel.batch.opened(),
                "rolled back extraction opened the valve");
        try (var tx = Transaction.openRoot()) {
            FarmChecks.test(
                    tank.extract(1, tank.getResource(1), 250, tx) == 250, "committed extraction");
            tx.commit();
        }
        FarmChecks.test(
                barrel.amount(1) == 750 && barrel.batch.opened(),
                "committed extraction did not lock grade");
        var press = FarmChecks.machine(world, pos, "juicer");
        var items = new NativeItems(press, Direction.UP);
        try (var tx = Transaction.openRoot()) {
            FarmChecks.test(
                    items.insert(0, ItemResource.of(new ItemStack(Content.item("grape"))), 2, tx)
                            == 2,
                    "item insertion");
        }
        FarmChecks.test(press.item(0).isEmpty(), "aborted input leaked");
        try (var tx = Transaction.openRoot()) {
            FarmChecks.test(
                    items.insert(0, ItemResource.of(new ItemStack(Content.item("grape"))), 2, tx)
                            == 2,
                    "committed input");
            tx.commit();
        }
        FarmChecks.test(press.item(0).getCount() == 2, "item commit lost its input");
        FarmChecks.charge(press, 1280);
        FarmChecks.run(world, press, 1, 40);
        var state = new net.minecraft.nbt.CompoundTag();
        ProcessTelemetry.write(state, press);
        var lines = ProcessTelemetry.lines(state);
        FarmChecks.test(
                lines.size() == 1 && lines.get(0).getString().contains("50%"), "probe progress");
        FarmChecks.test(
                state.getCompoundOrEmpty("cvera_process")
                        .keySet()
                        .equals(java.util.Set.of("state", "elapsed", "duration", "grade")),
                "probe leaked machine contents");
        ProcessTelemetry.write(state, barrel);
        FarmChecks.test(ProcessTelemetry.lines(state).size() == 2, "wine grade omitted");
        com.mojang.logging.LogUtils.getLogger().info("CVERA PROBE OK 50% and wine grade");
        FarmChecks.test(
                Catalogs.registry().itemsInTag("curios:head").contains("cvera:meal_flask")
                        == Catalogs.modules().enabled("curios"),
                "conditional head tag");
        var player =
                net.neoforged.neoforge.common.util.FakePlayerFactory.get(
                        world,
                        new com.mojang.authlib.GameProfile(
                                java.util.UUID.randomUUID(), "CveraTester"));
        BaseChecks.ethanol(world, pos.south(2), player);
        if (Catalogs.modules().enabled("curios")) {
            // GameTest fake players never receive the Curios login event.
            var inventory =
                    top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player).orElseThrow();
            inventory.loadDatapacks();
            HeadProbe.run(player);
        }
    }
}
