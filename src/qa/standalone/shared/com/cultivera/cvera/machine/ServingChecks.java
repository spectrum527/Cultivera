package com.cultivera.cvera.machine;

import static com.cultivera.cvera.machine.FarmChecks.test;

import com.cultivera.cvera.Content;
import com.cultivera.cvera.catalog.Catalogs;
import com.google.gson.JsonParser;
import com.machinera.mhera.industrial.ContainerFillingProvider;
import com.machinera.mhera.industrial.WorkshopPlatform;
import com.mojang.logging.LogUtils;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Native nutrition, canning exclusions and survival/creative consumption on all five platforms. */
final class ServingChecks {
    private ServingChecks() {}

    @FunctionalInterface
    interface Query {
        void verify(ItemStack stack, int hunger, int tenths, boolean always);
    }

    static int verifyAll(Query query) {
        var data = Catalogs.server();
        for (var l : data.liquids().values())
            query.verify(
                    WorkshopPlatform.itemStack(l.filled(), 1),
                    l.hunger(),
                    l.saturationTenths(),
                    false);
        for (var c : data.cans().values())
            query.verify(
                    WorkshopPlatform.itemStack(c.can(), 1), c.hunger(), c.saturationTenths(), true);
        query.verify(new ItemStack(Content.item("tomato_noodles")), 8, 60, false);
        return data.liquids().size() + data.cans().size() + 1;
    }

    static void run(ServerLevel level, BlockPos pos, Player player) {
        int total =
                verifyAll(
                        (stack, hunger, tenths, always) -> {
                            BaseTests.nutrition(stack, hunger, tenths, always);
                            test(
                                    WorkshopPlatform.tagged(
                                            stack, "mhera:exclude_from_food_canning"),
                                    "Missing canning exclusion " + stack);
                        });
        test(
                !WorkshopPlatform.tagged(
                        new ItemStack(Content.item("grape")), "mhera:exclude_from_food_canning"),
                "Raw grape excluded");
        check(level, player, "bottle/juice/cvera/grape", Items.GLASS_BOTTLE, 4, 24);
        check(level, player, "bottle/sauce/minecraft/apple", Items.GLASS_BOTTLE, 4, 24);
        check(level, player, "bowl/corn_porridge", Items.BOWL, 4, 40);
        check(level, player, "can/minecraft/golden_carrot", Content.item("empty_can"), 6, 144);
        check(level, player, "tomato_noodles", Items.BOWL, 8, 60);
        reload(level, pos, player);
        LogUtils.getLogger()
                .info(
                        "CVERA SERVINGS PASS {} native foods, single, stacked and creative returns",
                        total);
    }

    static void changeAppleNutrition() {
        var key = "cvera:food/minecraft/apple";
        var apple = JsonParser.parseString(Catalogs.server().profiles().get(key)).getAsJsonObject();
        var nutrition = apple.getAsJsonObject("nutrition");
        nutrition.addProperty("hunger", 7);
        nutrition.addProperty("saturation_tenths", 35);
        Catalogs.reload(Map.of("apple", apple.toString()), Catalogs.registry());
    }

    private static void reload(ServerLevel level, BlockPos pos, Player player) {
        var registry = Catalogs.registry();
        var original = Catalogs.server();
        var owner = "fixture:water";
        try {
            changeAppleNutrition();
            check(level, player, "bottle/sauce/minecraft/apple", Items.GLASS_BOTTLE, 7, 35);
            var current = Catalogs.server();
            var packet = Catalogs.packet(true);
            var delta = Catalogs.packet(false);
            ContainerFillingProvider.replace(
                    owner,
                    List.of(
                            new ContainerFillingProvider.Mapping(
                                    "minecraft:paper",
                                    "minecraft:stick",
                                    "minecraft:water",
                                    250,
                                    false)));
            var mappings = ContainerFillingProvider.mappings();
            try {
                Catalogs.reload(
                        Map.of(
                                "test",
                                """
                        {"schema":1,"kind":"container","id":"fixture:conflict","requires":[],
                         "empty":"minecraft:paper","filled":"minecraft:book","fluid":"minecraft:water",
                         "amount_mb":250,"reversible":false}
                        """),
                        registry);
                throw new AssertionError("Published a conflicting container");
            } catch (IllegalArgumentException expected) {
                test(
                        expected.getMessage().contains("Ambiguous packaging")
                                && Catalogs.server() == current
                                && mappings.equals(ContainerFillingProvider.mappings())
                                && Arrays.equals(packet, Catalogs.packet(true))
                                && Arrays.equals(delta, Catalogs.packet(false)),
                        "Inconsistent catalog after packaging conflict: " + expected);
            }
            Catalogs.reload(
                    Map.of(
                            "apple",
                            """
                    {"schema":1,"id":"cvera:food/minecraft/apple","enabled":false}
                    """),
                    registry);
            var retained = new ItemStack(Content.item("can/minecraft/apple"));
            player.getFoodData().setFoodLevel(10);
            test(
                    retained.finishUsingItem(level, player) == retained
                            && retained.getCount() == 1
                            && player.getFoodData().getFoodLevel() == 10,
                    "A disabled serving could still be eaten");
            FarmChecks.chestLoot(level, pos, player);
        } finally {
            ContainerFillingProvider.replace(owner, List.of());
            Catalogs.reload(Map.of(), registry);
        }
        test(
                Catalogs.server().profiles().equals(original.profiles()),
                "Failed to restore food profiles");
        LogUtils.getLogger()
                .info(
                        "CVERA RELOAD PASS custom nutrition, conflicting container, disabled serving, restore");
    }

    private static void check(
            ServerLevel level, Player player, String path, Item shell, int hunger, int tenths) {
        var item = Content.item(path);
        var food = player.getFoodData();
        var inventory = player.getInventory();
        int before = inventory.countItem(shell);
        for (int count = 1;
                count <= Math.min(2, item.getDefaultInstance().getMaxStackSize());
                count++) {
            int start = path.startsWith("can/") ? 20 : 10;
            food.setFoodLevel(start);
            food.setSaturation(0);
            var result = new ItemStack(item, count).finishUsingItem(level, player);
            test(
                    result.is(count == 1 ? shell : item)
                            && result.getCount() == 1
                            && inventory.countItem(shell) == before + count - 1,
                    "Wrong shell for "
                            + count
                            + "x "
                            + path
                            + ": "
                            + result
                            + ", inventory "
                            + inventory.countItem(shell));
            test(
                    food.getFoodLevel() == Math.min(20, start + hunger)
                            && Math.abs(food.getSaturationLevel() - tenths / 10f) < .001,
                    "Wrong recovery "
                            + path
                            + ": "
                            + food.getFoodLevel()
                            + "/"
                            + food.getSaturationLevel());
        }
        before = inventory.countItem(shell);
        player.getAbilities().instabuild = true;
        try {
            food.setFoodLevel(10);
            var result = new ItemStack(item).finishUsingItem(level, player);
            test(
                    result.is(item)
                            && result.getCount() == 1
                            && inventory.countItem(shell) == before,
                    "Creative returned a shell " + path);
        } finally {
            player.getAbilities().instabuild = false;
        }
    }
}
