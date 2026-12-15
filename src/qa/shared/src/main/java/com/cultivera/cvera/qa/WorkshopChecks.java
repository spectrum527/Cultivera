package com.cultivera.cvera.qa;

import com.machinera.mhera.industrial.WorkshopMenu;
import com.machinera.mhera.industrial.WorkshopNode;
import com.machinera.mhera.industrial.WorkshopPlatform;
import com.machinera.mhera.logistics.CellPlatform;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * Game-only integration fixture. Runs real host tickers synchronously in an isolated test world.
 */
public final class WorkshopChecks {
    private static final String JUICE = "cvera:juice/cvera/grape";
    private static final String GLASS = "minecraft:glass_bottle";
    private static final String BOTTLE = "cvera:bottle/juice/cvera/grape";
    private static final String CARROT = "minecraft:golden_carrot";
    private static final String EMPTY = "cvera:empty_can";
    private static final String CANNED = "cvera:can/minecraft/golden_carrot";
    private static final int OUTPUT = 9;
    private final ServerLevel level;
    private final BlockPos origin;
    private final ServerPlayer player;
    private int index;

    private WorkshopChecks(ServerLevel level, BlockPos origin) {
        this.level = level;
        this.origin = origin;
        player = WorkshopProbe.player(level);
    }

    /** Occupies a 7 by 7 square of test-world air at origin. Run on the server thread. */
    public static void run(ServerLevel level, BlockPos origin) {
        var checks = new WorkshopChecks(level, origin);
        checks.bottle("canner");
        checks.bottle("fluid_bottler");
        checks.can("canner", false);
        checks.can("classic_canner", false);
        checks.can("solid_canner", true);
        checks.legacy();
        com.cultivera.cvera.machine.WorkshopAdapterChecks.check(
                level, origin.offset(0, 0, 6), checks.player);
        LogUtils.getLogger().info("Cultivera workshop checks passed at {}", origin);
    }

    private BlockEntity place(String machine) {
        var pos = origin.offset(2 * (index % 4), 0, 2 * (index / 4));
        index++;
        var block = ((BlockItem) stack("mhera:" + machine, 1).getItem()).getBlock();
        check(level.isEmptyBlock(pos), "test location occupied " + pos);
        level.setBlockAndUpdate(pos, block.defaultBlockState());
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() - 1);
        return level.getBlockEntity(pos);
    }

    private WorkshopNode machine(String path, int mode) {
        var node = (WorkshopNode) place(path);
        node.receive(1600);
        var menu = menu(node);
        for (int i = 0; i < mode; i++) check(menu.clickMenuButton(player, 0), "mode " + mode);
        return node;
    }

    private WorkshopMenu menu(WorkshopNode node) {
        return (WorkshopMenu) node.createMenu(1, player.getInventory(), player);
    }

    private void bottle(String path) {
        boolean combined = path.equals("canner");
        int cost = combined ? 400 : 800;
        var node = machine(path, combined ? 1 : 0);
        var menu = menu(node);
        var glass = stack(GLASS, 2);
        check(menu.getSlot(0).mayPlace(glass), path + " manual glass");
        check(!menu.getSlot(0).mayPlace(WorkshopProbe.custom(glass)), "custom glass");
        var items = WorkshopProbe.items(node, Direction.UP);
        check(
                items.insertItem(0, glass.copy(), true).isEmpty() && !menu.getSlot(0).hasItem(),
                "simulate glass");
        check(items.insertItem(0, glass.copy(), false).isEmpty(), "insert glass");
        check(
                WorkshopProbe.fill(node, JUICE, 249, true) == 249
                        && node.fluidContents().get(0).amount() == 0,
                "simulate juice");
        check(WorkshopProbe.fill(node, JUICE, 249, false) == 249, "fill 249");
        tick(node, 101);
        check(
                menu.energy() == 1600
                        && !menu.getSlot(OUTPUT).hasItem()
                        && menu.getSlot(0).getItem().getCount() == 2,
                "249 blocked");
        check(WorkshopProbe.fill(node, JUICE, 251, false) == 251, "500 total");
        menu.getSlot(OUTPUT).set(new ItemStack(Items.STONE, 64));
        tick(node, 101);
        check(
                menu.energy() == 1600 && WorkshopProbe.contains(node, 0, JUICE, 500),
                "output blocked");
        menu.getSlot(OUTPUT).set(ItemStack.EMPTY);
        if (combined) {
            check(menu.clickMenuButton(player, 0), "switch to drain");
            tick(node, 4);
            check(
                    menu.energy() == 1600 && WorkshopProbe.contains(node, 0, JUICE, 500),
                    "wrong mode");
            for (int i = 0; i < 3; i++) check(menu.clickMenuButton(player, 0), "restore filling");
        }
        tick(node, 50);
        WorkshopProbe.reload(node);
        tick(node, 50);
        check(
                menu.energy() == 1600 - cost && WorkshopProbe.contains(node, 0, JUICE, 250),
                "250 debit");
        expect(menu.getSlot(OUTPUT).getItem(), BOTTLE, 1);
        var first = menu.getSlot(OUTPUT).remove(1);
        tick(node, 100);
        check(
                menu.energy() == 1600 - 2 * cost && node.fluidContents().get(0).amount() == 0,
                "500 debit");
        expect(menu.getSlot(OUTPUT).getItem(), BOTTLE, 1);
        menu.getSlot(OUTPUT).remove(1);
        if (combined) check(menu.clickMenuButton(player, 0), "drain mode");
        int slot = combined ? 0 : 1;
        check(menu.getSlot(slot).mayPlace(first), "accept filled bottle");
        check(
                !menu.getSlot(slot).mayPlace(WorkshopProbe.custom(first)),
                "reject custom filled bottle");
        check(
                WorkshopProbe.items(node, Direction.UP).insertItem(slot, first, false).isEmpty(),
                "pipe filled bottle");
        node.receive(cost);
        tick(node, 100);
        expect(menu.getSlot(OUTPUT).getItem(), GLASS, 1);
        check(WorkshopProbe.contains(node, combined ? 1 : 0, JUICE, 250), "recover 250");
        LogUtils.getLogger()
                .info("Cultivera {} 249/250/500 mB, blockage, reload, recovery passed", path);
    }

    private void can(String path, boolean reversed) {
        var node = machine(path, 0);
        var menu = menu(node);
        int shell = reversed ? 1 : 0;
        int food = 1 - shell;
        var items = WorkshopProbe.items(node, Direction.UP);
        check(
                items.insertItem(shell, stack(EMPTY, 1), false).isEmpty(),
                "insert empty can " + path);
        var custom = WorkshopProbe.custom(stack(CARROT, 1));
        check(!menu.getSlot(food).mayPlace(custom), "custom food manual " + path);
        check(!items.insertItem(food, custom.copy(), true).isEmpty(), "custom food pipe " + path);
        menu.getSlot(food).set(custom);
        tick(node, 101);
        check(
                menu.energy() == 1600 && !menu.getSlot(OUTPUT).hasItem(),
                "guard on execution " + path);
        menu.getSlot(food).set(ItemStack.EMPTY);
        check(items.insertItem(food, stack(CARROT, 1), false).isEmpty(), "default carrot");
        tick(node, 100);
        expect(menu.getSlot(OUTPUT).getItem(), CANNED, 1);
        check(
                menu.energy() == 1200
                        && !menu.getSlot(food).hasItem()
                        && !menu.getSlot(shell).hasItem(),
                "one can cost");
        menu.getSlot(OUTPUT).remove(1);
        if (path.equals("classic_canner")) {
            menu.getSlot(food).set(stack(CANNED, 1));
            check(
                    !menu.getSlot(shell).mayPlace(stack("mhera:tin_can", 6)),
                    "tin after packed food");
            menu.getSlot(food).set(ItemStack.EMPTY);
        }
        check(items.insertItem(shell, stack("mhera:tin_can", 6), false).isEmpty(), "insert tin");
        for (var id :
                java.util.List.of(
                        CANNED,
                        "cvera:bottle/juice/cvera/grape",
                        "cvera:bottle/sauce/minecraft/apple",
                        "cvera:bowl/corn_porridge",
                        "cvera:tomato_noodles")) {
            var packed = stack(id, 1);
            check(
                    !packed.isEmpty()
                            && !menu.getSlot(food).mayPlace(packed)
                            && !items.insertItem(food, packed, true).isEmpty(),
                    "re-canning " + id + " in " + path);
        }
        // Simulate a pair from an existing save, bypassing both current admission checks.
        menu.getSlot(food).set(stack(CANNED, 1));
        tick(node, 101);
        check(
                menu.energy() == 1200 && !menu.getSlot(OUTPUT).hasItem(),
                "re-canning from save " + path);
        expect(menu.getSlot(food).getItem(), CANNED, 1);
        expect(menu.getSlot(shell).getItem(), "mhera:tin_can", 6);
        menu.getSlot(food).set(ItemStack.EMPTY);
        check(items.insertItem(food, stack(CARROT, 1), false).isEmpty(), "insert tin food");
        tick(node, 100);
        expect(menu.getSlot(OUTPUT).getItem(), "mhera:filled_tin_can", 6);
        check(
                menu.energy() == 800
                        && !menu.getSlot(food).hasItem()
                        && !menu.getSlot(shell).hasItem(),
                "six tin cost");
        LogUtils.getLogger()
                .info("Cultivera {} default stack / custom stack / 1 can / 6 tin passed", path);
    }

    private void legacy() {
        var node = machine("canner", 3);
        check(WorkshopProbe.fill(node, "minecraft:water", 1000, false) == 1000, "water");
        check(
                WorkshopProbe.items(node, Direction.UP)
                        .insertItem(1, stack("mhera:lapis_dust", 8), false)
                        .isEmpty(),
                "lapis");
        tick(node, 100);
        check(WorkshopProbe.contains(node, 1, "mhera:coolant", 1000), "coolant");
        var half = machine("fluid_bottler", 0);
        check(WorkshopProbe.fill(half, "minecraft:water", 500, false) == 500, "native half water");
        var nativeCell =
                CellPlatform.withContents(stack("mhera:fluid_cell", 1), "minecraft:water", 500);
        check(
                WorkshopProbe.items(half, Direction.UP).insertItem(0, nativeCell, false).isEmpty(),
                "half cell");
        tick(half, 100);
        check(
                CellPlatform.contents(menu(half).getSlot(OUTPUT).getItem()).amount() == 1000,
                "full cell");
        var mill = place("macerator");
        WorkshopProbe.powerMill(mill);
        check(
                WorkshopProbe.items(mill, Direction.UP)
                        .insertItem(0, new ItemStack(Items.WHEAT, 8), false)
                        .isEmpty(),
                "wheat");
        tick(mill, 300);
        expect(
                WorkshopProbe.items(mill, Direction.DOWN).extractItem(0, 1, true),
                "mhera:bio_chaff",
                1);
        LogUtils.getLogger()
                .info("Cultivera 8 wheat / 1 chaff, coolant and partial native cell passed");
    }

    @SuppressWarnings("unchecked")
    private <T extends BlockEntity> void tick(T node, int count) {
        var ticker = node.getBlockState().getTicker(level, (BlockEntityType<T>) node.getType());
        for (int i = 0; i < count; i++)
            ticker.tick(level, node.getBlockPos(), node.getBlockState(), node);
    }

    private static ItemStack stack(String id, int count) {
        var item = WorkshopPlatform.itemStack(id, count);
        check(!item.isEmpty(), "missing " + id);
        return item;
    }

    private static void expect(ItemStack item, String id, int count) {
        check(
                item.is(stack(id, 1).getItem()) && item.getCount() == count,
                "expected " + count + " " + id + ", got " + item);
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new IllegalStateException("Workshop QA failed: " + message);
    }
}
