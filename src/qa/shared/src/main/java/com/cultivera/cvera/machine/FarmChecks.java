package com.cultivera.cvera.machine;

import com.cultivera.cvera.Content;
import com.cultivera.cvera.catalog.Catalogs;
import com.machinera.mhera.content.ChemicalReactionRecipes;
import com.machinera.mhera.industrial.WorkshopPlatform;
import com.machinera.mhera.world.MachineAutomation;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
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
            test(node.receive(Math.min(32, n)) == Math.min(32, n), "Unexpected FE capacity");
    }

    static void run(ServerLevel server, MachineNode node, int start, int time) {
        for (int i = start; i < start + time; i++) node.advance(server, i);
    }

    /** Checks which recipes actually reached the live Machinera pool. */
    public static int checkReactions() {
        var expected = new TreeSet<>(Set.of("knead_sorghum"));
        var mods = Catalogs.modules();
        if (mods.enabled("farmersdelight")) {
            expected.addAll(
                    List.of(
                            "corn_beef",
                            "grape_roll",
                            "knead_wheat",
                            "tomato_noodles",
                            "tomato_sauce"));
        }
        if (mods.enabled("kaleidoscope_cookery")
                && Catalogs.registry().item("kaleidoscope_cookery:flour")
                && Catalogs.registry().item("kaleidoscope_cookery:raw_dough")) {
            expected.add("knead_cookery");
        }
        var actual = new TreeSet<String>();
        for (var recipe : ChemicalReactionRecipes.all()) {
            if (!recipe.id().startsWith("cvera:")) continue;
            var key = recipe.id().substring(recipe.id().lastIndexOf('/') + 1);
            test(actual.add(key), "Repeated reaction " + key);
            int cost = key.equals("corn_beef") || key.equals("tomato_sauce") ? 24 : 16;
            test(recipe.energyPerTick() == cost, "Reaction FE/t " + key);
        }
        test(expected.equals(actual), "Reactions " + actual + ", expected " + expected);
        com.mojang.logging.LogUtils.getLogger().info("CVERA REACTIONS OK {}", actual);
        return actual.size();
    }

    /** Tests retained samples, exact water boundaries, mode lock, juicing and casing tags. */
    public static void check(ServerLevel server, BlockPos pos) {
        checkReactions();
        cropGrowth(server, pos.above(4).south(2));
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
        cropEnergy(server, pos);
        var grow = machine(server, pos, "organic_chamber");
        test(grow.put(0, new ItemStack(grape)).isEmpty(), "Grape sample rejected");
        test(grow.put(1, new ItemStack(Items.DIRT)).isEmpty(), "Retained soil rejected");
        test(
                grow.fill(0, "minecraft:water", 249, true) == 249 && grow.amount(0) == 0,
                "Water simulation mutated tank");
        grow.fill(0, "minecraft:water", 249, false);
        grow.fill(1, "mhera:fertilizer_slurry", 99, false);
        charge(grow, 19200);
        run(server, grow, 1, 4);
        test(grow.progress() == 0 && grow.feStored() == 19200, "Underfilled tank charged FE");
        grow.fill(0, "minecraft:water", 1, false);
        run(server, grow, 5, 150);
        test(grow.amount(0) == 250 && grow.feStored() == 9600, "Invalid partial cultivation");
        grow.fill(1, "mhera:fertilizer_slurry", 1, false);
        run(server, grow, 155, 150);
        test(
                grow.item(2).getCount() == 1
                        && grow.item(2).is(grape)
                        && grow.amount(0) == 0
                        && grow.amount(1) == 100
                        && grow.feStored() == 0,
                "Late booster changed yield");
        grow.fill(0, "minecraft:water", 250, false);
        charge(grow, 57600);
        run(server, grow, 305, 300);
        test(
                grow.item(2).getCount() == 4
                        && grow.item(0).getCount() == 1
                        && grow.item(1).is(Items.DIRT)
                        && grow.amount(0) == 0
                        && grow.amount(1) == 0
                        && grow.feStored() == 0,
                "Boosted cultivation lost resources");
        var press = machine(server, pos.east(), "juicer");
        press.put(0, grow.extract(2, 2, false));
        charge(press, 1280);
        run(server, press, 1, 80);
        test(
                press.item(0).isEmpty()
                        && press.amount(1) == 250
                        && press.fluid(1).equals("cvera:juice/cvera/grape")
                        && press.feStored() == 0,
                "Incorrect grape pressing");
        var shaper = machine(server, pos.south(), "can_shaper");
        test(
                shaper.put(0, WorkshopPlatform.itemStack("mhera:tin_casing", 1)).isEmpty(),
                "Tin casing not in tag");
        charge(shaper, 1280);
        run(server, shaper, 1, 80);
        test(
                shaper.item(1).is(Content.item("empty_can")) && shaper.item(1).getCount() == 1,
                "Shaper output mismatch");
        com.mojang.logging.LogUtils.getLogger()
                .info(
                        "CVERA FARM OK water 249/250, booster 99/100, FE 19200/57600, juice 250 mB, shaper 1 can");
    }

    private static void cropEnergy(ServerLevel server, BlockPos pos) {
        var rates =
                java.util.Map.of(
                        Items.BEETROOT,
                        672,
                        Items.CARROT,
                        672,
                        Items.POTATO,
                        672,
                        Items.BEETROOT_SEEDS,
                        336,
                        Items.MELON_SEEDS,
                        336,
                        Items.PUMPKIN_SEEDS,
                        336,
                        Items.MELON_SLICE,
                        336,
                        Items.PUMPKIN,
                        1344);
        for (var entry : rates.entrySet()) {
            for (int count : new int[] {1, 3}) {
                var node = machine(server, pos, "organic_chamber");
                var sample = entry.getKey();
                test(node.put(0, new ItemStack(sample)).isEmpty(), "Rejected " + sample);
                test(node.put(1, new ItemStack(Items.DIRT)).isEmpty(), "Missing dirt");
                node.fill(0, "minecraft:water", 250, false);
                if (count == 3) node.fill(1, "mhera:fertilizer_slurry", 100, false);
                for (int i = 1; i <= 300; i++) {
                    charge(node, entry.getValue() * count);
                    node.advance(server, i);
                    test(node.feStored() == 0, "Incorrect cost for " + sample + " x" + count);
                }
                test(
                        node.item(0).is(sample)
                                && node.item(2).is(sample)
                                && node.item(2).getCount() == count
                                && node.amount(0) == 0
                                && node.amount(1) == 0,
                        "Incorrect yield for " + sample);
                server.removeBlock(pos, false);
            }
        }
        com.mojang.logging.LogUtils.getLogger()
                .info("CVERA CROP FE OK 8 samples, normal and boosted");
    }

    private static void cropGrowth(ServerLevel server, BlockPos root) {
        var corn = ((BlockItem) Content.item("corn_kernels")).getBlock();
        var start = corn.defaultBlockState().setValue(CropBlock.AGE, 3);
        var top = root.above();
        server.setBlockAndUpdate(root.below(), Blocks.FARMLAND.defaultBlockState());
        server.setBlockAndUpdate(root, start);
        try (var probe = new CropGrowthProbe(server, root)) {
            test(server.getRawBrightness(root, 0) >= 9, "Dark crop growth fixture");
            start.randomTick(server, root, RandomSource.create(320L));
            test(
                    probe.pre == 1 && probe.post == 0 && server.getBlockState(root) == start,
                    "Denied crop growth changed the root or fired a post event");
            probe.allow = true;
            server.setBlockAndUpdate(top, Blocks.STONE.defaultBlockState());
            start.randomTick(server, root, RandomSource.create(0L));
            test(
                    probe.pre == 1 && probe.post == 0 && server.getBlockState(top).is(Blocks.STONE),
                    "Forced growth bypassed an obstructed upper segment");
            server.removeBlock(top, false);
            start.randomTick(server, root, RandomSource.create(0L));
            var upper = server.getBlockState(top);
            test(
                    probe.pre == 2
                            && probe.post == 1
                            && probe.previous == start
                            && server.getBlockState(root).getValue(CropBlock.AGE) == 4
                            && upper.is(corn)
                            && upper.getValue(CropBlock.AGE) == 4,
                    "Forced growth did not mature both segments in one event pair");
            upper.randomTick(server, top, RandomSource.create(320L));
            test(
                    probe.pre == 2 && probe.post == 1 && server.getBlockState(top) == upper,
                    "Upper segment tick grew the crop twice");
        } finally {
            server.removeBlock(root, false);
            server.removeBlock(top, false);
            server.removeBlock(root.below(), false);
        }
    }

    /** Samples real vanilla chest loot tables to confirm active cans drop without breaking loot. */
    public static void chestLoot(ServerLevel server, BlockPos pos, Player player) {
        var active = Catalogs.server().cans().keySet();
        var chest = pos.east(2).above(2);
        server.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
        try {
            var targets =
                    new java.util.ArrayList<>(
                            List.of(
                                    "village/village_plains_house",
                                    "village/village_butcher",
                                    "shipwreck_supply",
                                    "abandoned_mineshaft",
                                    "simple_dungeon",
                                    "end_city_treasure",
                                    "jungle_temple_dispenser"));
            String mc = Catalogs.modules().minecraftVersion();
            if (!mc.equals("1.19.2") && !mc.equals("1.20.1")) {
                targets.add("trial_chambers/supply");
            }
            Set<String> seenCans = new TreeSet<>();
            int totalCans = 0;
            var source = server.getServer().createCommandSourceStack().withSuppressedOutput();
            for (String path : targets) {
                int cans = 0;
                int other = 0;
                for (int sample = 1; sample <= 64; sample++) {
                    String cmd =
                            String.format(
                                    Locale.ROOT,
                                    "data merge block %d %d %d {Items:[],LootTable:\"minecraft:chests/%s\",LootTableSeed:%dL}",
                                    chest.getX(),
                                    chest.getY(),
                                    chest.getZ(),
                                    path,
                                    sample * 419231L);
                    server.getServer().getCommands().performPrefixedCommand(source, cmd);
                    var menu =
                            ((MenuProvider) server.getBlockEntity(chest))
                                    .createMenu(4, player.getInventory(), player);
                    for (int slot = 0; slot < 27; slot++) {
                        var stack = menu.slots.get(slot).getItem();
                        if (stack.isEmpty()) continue;
                        String id = MachineAutomation.id(stack);
                        if (id.startsWith("cvera:can/")) {
                            test(
                                    active.contains(id) && stack.getCount() <= 16,
                                    "Unexpected can " + id + " in " + path);
                            cans += stack.getCount();
                            seenCans.add(id);
                        } else {
                            other++;
                        }
                    }
                }
                if (path.equals("jungle_temple_dispenser")) {
                    test(cans == 0 && other > 0, "Dispenser should not receive cans");
                } else {
                    test(
                            cans > 0 && other > 0,
                            "Chest loot mismatch for "
                                    + path
                                    + ": cans="
                                    + cans
                                    + " other="
                                    + other);
                    totalCans += cans;
                }
            }
            for (String mod :
                    List.of("farmersdelight", "kaleidoscope_cookery", "kaleidoscope_tavern")) {
                boolean enabled = Catalogs.modules().enabled(mod);
                boolean saw =
                        seenCans.stream().anyMatch(id -> id.startsWith("cvera:can/" + mod + "/"));
                test(
                        saw == enabled,
                        mod + " can presence mismatch: saw=" + saw + " enabled=" + enabled);
            }
            com.mojang.logging.LogUtils.getLogger()
                    .info(
                            "CVERA LOOT OK {} cans across {} distinct types in {} tables",
                            totalCans,
                            seenCans.size(),
                            targets.size() - 1);
        } finally {
            server.removeBlock(chest, false);
        }
    }
}
