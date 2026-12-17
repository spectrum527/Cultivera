package com.cultivera.cvera.machine;

import com.cultivera.cvera.ports.FaceRoutes.Channel;
import com.machinera.mhera.industrial.WorkshopPlatform;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Runs real block entities in a reserved test-world position, with synthetic sequential ticks. */
public final class MachineChecks {
    private static final String GRAPE = "cvera:grape",
            WATER = "minecraft:water",
            BOOST = "mhera:fertilizer_slurry";
    private final BlockPos pos;
    private final ServerLevel level;
    private long time = 1;
    private MachineNode node;

    private MachineChecks(ServerLevel level, BlockPos pos) {
        this.level = level;
        this.pos = pos;
    }

    /** Exercises sided admission, energy, snapshot restoration, blocking and wine preservation. */
    public static void run(ServerLevel level, BlockPos pos) {
        var checks = new MachineChecks(level, pos);
        check(level.isEmptyBlock(pos), "machine test needs air");
        try {
            checks.chamber();
            checks.power();
            checks.juice();
            checks.cellar();
            LogUtils.getLogger()
                    .info(
                            "Cultivera machine checks passed at {}. 249/250 water, 99/100 booster, 19200/57600 FE, blocked outputs, split stacks, overflow, reload, juice and three vintages",
                            pos);
        } finally {
            checks.clear();
        }
    }

    private static void check(boolean result, String message) {
        if (!result) throw new IllegalStateException("Cultivera machine check failed: " + message);
    }

    private void clear() {
        if (node != null && level.getBlockEntity(pos) == node) {
            node.inventory.clearContent();
            level.removeBlock(pos, false);
        }
    }

    private void place(String path) {
        clear();
        check(
                level.setBlockAndUpdate(pos, Machines.block(path).defaultBlockState()),
                "place " + path);
        node = (MachineNode) level.getBlockEntity(pos);
    }

    private void put(int slot, String id, int n) {
        var stack = WorkshopPlatform.itemStack(id, n);
        check(!stack.isEmpty() && node.put(slot, stack).isEmpty(), "put " + id + " in " + slot);
    }

    private void tick(int ticks) {
        for (int i = 0; i < ticks; i++) node.advance(level, time++);
    }

    private void reload() {
        var data = node.saveMachine(node::encode);
        node.loadMachine(data, node::decode);
    }

    private void power(int cost) {
        while (cost > 0) {
            int amount = Math.min(cost, Math.toIntExact(node.maxReceive()));
            check(
                    node.receiveFe(amount, false) == amount,
                    "accept " + amount + " FE at " + node.bufferedEu());
            cost -= amount;
        }
    }

    private void chamber() {
        place("organic_chamber");
        check(
                !node.itemPort(Direction.UP, 0, true) && !node.itemPort(Direction.DOWN, 1, false),
                "template isolation");
        check(
                node.fluidPort(Direction.EAST, 0)
                        && node.fluidPort(Direction.WEST, 1)
                        && !node.fluidPort(null, 0),
                "local faces");
        check(
                node.fill(0, WATER, 250, true) == 250
                        && node.amount(0) == 0
                        && node.fill(0, BOOST, 100, false) == 0,
                "fluid simulation");
        put(0, GRAPE, 1);
        put(1, "minecraft:dirt", 1);
        power(19200);
        check(
                node.fill(0, WATER, 249, false) == 249 && node.fill(1, BOOST, 99, false) == 99,
                "prime reservoirs");
        tick(2);
        check(node.progress() == 0 && node.energy.stored() == 19200, "underfilled water");
        node.fill(0, WATER, 1, false);
        tick(1);
        node.advance(level, time - 1);
        check(node.progress() == 1 && node.energy.stored() == 19136, "duplicate tick");
        node.fill(1, BOOST, 1, false);
        tick(297);
        reload();
        check(
                node.progress() == 298 && node.batch.draw == 64 && node.batch.duration == 300,
                "reload plain batch");
        node.inventory.setItem(2, new ItemStack(Items.STONE, 64));
        node.inventory.setItem(3, new ItemStack(Items.STONE, 64));
        tick(4);
        check(node.progress() == 298 && node.energy.stored() == 128, "blocked progress");
        node.inventory.setItem(2, ItemStack.EMPTY);
        node.inventory.setItem(3, ItemStack.EMPTY);
        tick(2);
        check(
                node.item(2).getCount() == 1
                        && node.amount(1) == 100
                        && node.amount(0) == 0
                        && node.energy.stored() == 0,
                "plain locked at start");
        check(node.item(0).getCount() == 1 && node.item(1).getCount() == 1, "retained sample");
        node.fill(0, WATER, 250, false);
        node.inventory.setItem(2, WorkshopPlatform.itemStack(GRAPE, 63));
        node.inventory.setItem(3, WorkshopPlatform.itemStack(GRAPE, 63));
        power(57600);
        tick(3);
        check(node.progress() == 0 && node.energy.stored() == 57600, "insufficient split space");
        node.inventory.setItem(3, WorkshopPlatform.itemStack(GRAPE, 62));
        tick(299);
        put(5, "mhera:overclocker_upgrade", 1);
        tick(1);
        check(
                node.energy.stored() == 0
                        && node.item(2).getCount() == 64
                        && node.item(3).getCount() == 64
                        && node.amount(0) + node.amount(1) == 0,
                "boosted commit after overclock change");
        node.inventory.setItem(2, ItemStack.EMPTY);
        node.fill(0, WATER, 250, false);
        tick(1);
        check(
                node.batch.duration == 210 && node.batch.draw == 102 && node.progress() == 0,
                "new parameters and no power");
        power(102);
        tick(1);
        node.inventory.setItem(0, new ItemStack(Items.PUMPKIN));
        tick(1);
        check(
                !node.batch.busy() && node.progress() == 0 && node.amount(0) == 250,
                "changed template");
    }

    private void power() {
        place("organic_chamber");
        put(0, "minecraft:pumpkin", 1);
        put(1, "minecraft:dirt", 1);
        node.fill(0, WATER, 250, false);
        node.fill(1, BOOST, 100, false);
        tick(1);
        int boostedDraw = 1344 * 3;
        int reserve = 128_000;
        int capacity = reserve + 300 * boostedDraw;
        check(
                node.capacity() == capacity
                        && node.batch.draw == boostedDraw
                        && node.receiveFe(513, true) == 513
                        && node.energy.stored() == 0
                        && node.maxReceive() == 64L * boostedDraw,
                "pumpkin capacity and lossless FE simulation");
        for (int v : new int[] {32767, 32768, 65535, 65536, 1_164_800, capacity}) {
            node.energy.restore(v);
            reload();
            check(node.energy.stored() == v, "FE persistence " + v);
        }
        put(5, "mhera:energy_storage_upgrade", 1);
        power(40000);
        node.inventory.setItem(5, ItemStack.EMPTY);
        check(
                node.capacity() == capacity
                        && node.energy.stored() == capacity + 40_000
                        && node.receive(1) == 0,
                "storage upgrade removal");
        tick(300);
        check(node.energy.stored() == 168000 && node.item(2).getCount() == 3, "pumpkin charge");
        node.inventory.setItem(0, WorkshopPlatform.itemStack(GRAPE, 1));
        check(node.receive(1) == 0 && node.energy.stored() == 168000, "lower-capacity recipe");
    }

    private void juice() {
        place("juicer");
        var stack = WorkshopPlatform.itemStack(GRAPE, 2);
        var input = new NativeItems(node, Direction.UP);
        check(
                input.insertItem(0, stack, true).isEmpty() && node.item(0).isEmpty(),
                "item simulation");
        node.routes.set(Channel.ITEM, 0, 0);
        check(input.insertItem(0, stack, false).getCount() == 2, "retained handler rejected");
        node.routes.set(Channel.ITEM, 0, 1);
        check(input.insertItem(0, stack, false).isEmpty(), "insert grape");
        power(1280);
        tick(79);
        reload();
        tick(1);
        check(
                node.item(0).isEmpty()
                        && node.fluid(1).equals("cvera:juice/cvera/grape")
                        && node.amount(1) == 250
                        && node.energy.stored() == 0,
                "juicer");
    }

    static void testExtension(ServerLevel level, BlockPos pos) {
        var checks = new MachineChecks(level, pos);
        check(level.isEmptyBlock(pos), "extension test needs air");
        try {
            checks.extension();
        } finally {
            checks.clear();
        }
    }

    private void extension() {
        place("can_shaper");
        var flint = new ItemStack(Items.FLINT);
        var input = new NativeItems(node, Direction.UP);
        check(!input.insertItem(0, flint, true).isEmpty(), "unknown casing");
        var plugin = new Fixture();
        try (var registration =
                MachineRecipes.contribute("can_shaper", "fixture:flint", 5, plugin)) {
            tick(1);
            check(node.status() == MachineStatus.NEED_TOOL, "missing extension hint");
            plugin.hint = "running";
            tick(1);
            check(node.status() == MachineStatus.IDLE, "invalid extension status");
            check(
                    input.insertItem(0, flint, true).isEmpty() && node.item(0).isEmpty(),
                    "addon simulation");
            check(
                    !new NativeItems(node, Direction.DOWN).insertItem(0, flint, true).isEmpty(),
                    "addon side lock");
            check(input.insertItem(0, flint, false).isEmpty(), "addon input");
            tick(2);
            check(plugin.started == 0 && plugin.finished == 0, "addon idle callbacks");
            power(96);
            tick(1);
            check(
                    plugin.started == 1
                            && plugin.finished == 0
                            && node.energy.stored() == 96
                            && node.progress() == 0,
                    "veto before charge");
            plugin.allow = true;
            node.changed();
            tick(1);
            reload();
            tick(2);
            check(
                    plugin.started == 2
                            && plugin.finished == 1
                            && plugin.readOnly
                            && node.item(1).is(Items.STONE_BUTTON)
                            && node.energy.stored() == 48,
                    "one read-only commit");
            node.extract(1, 1, false);
            node.put(0, flint);
            tick(1);
            check(node.progress() == 1, "extension reservation");
        } catch (Exception error) {
            throw new IllegalStateException("Machine extension fixture", error);
        }
        tick(2);
        check(
                node.progress() == 0
                        && node.item(0).is(Items.FLINT)
                        && node.item(1).isEmpty()
                        && plugin.finished == 1,
                "unregistered addon still active");
        check(!input.insertItem(0, flint, true).isEmpty(), "cached addon admission after close");
        LogUtils.getLogger()
                .info(
                        "CVERA MACHINE SPI OK admission, simulation, veto, read-only commit, reload and removal");
    }

    private static final class Fixture implements MachineRecipes.Extension {
        private int started, finished;
        private boolean allow, readOnly;
        private String hint = "need_tool";

        @Override
        public String missing(MachineInput in) {
            return hint;
        }

        @Override
        public Spec spec() {
            return new Spec(
                    1,
                    1,
                    0,
                    0,
                    Supply.DIRECT,
                    java.util.Set.of("casing", "output"),
                    java.util.Set.of());
        }

        @Override
        public boolean accepts(String role, ItemStack stack) {
            return "casing".equals(role) && stack.is(Items.FLINT) && MachineInput.standard(stack);
        }

        @Override
        public MachinePlan resolve(MachineInput in) {
            return accepts("casing", in.item(0))
                    ? MachinePlan.of("fixture:button", 3, 16)
                            .take(0, 1)
                            .give("output", new ItemStack(Items.STONE_BUTTON))
                    : null;
        }

        @Override
        public boolean beforeStart(com.cultivera.cvera.catalog.Profiles.Process process) {
            started++;
            return allow;
        }

        @Override
        public void committed(com.cultivera.cvera.catalog.Profiles.Process process) {
            finished++;
            try {
                process.outputs().clear();
            } catch (UnsupportedOperationException expected) {
                readOnly = process.outputs().size() == 1;
            }
        }
    }

    private void cellar() {
        place("barrel");
        put(0, GRAPE, 4);
        node.fill(0, WATER, 1000, false);
        node.mode = 2;
        tick(6000);
        check(
                node.item(0).isEmpty() && node.batch.grade() == 1 && !node.canDrain(1, false),
                "sealed wine");
        String first = node.fluid(1);
        tick(5999);
        reload();
        tick(1);
        check(
                node.batch.grade() == 2 && !node.fluid(1).equals(first) && node.amount(1) == 1000,
                "second vintage");
        var carried = new ItemStack(Machines.block("barrel"));
        node.writeCarry(carried);
        place("barrel");
        node.restoreCarry(carried);
        tick(6000);
        check(
                node.batch.grade() == 3 && node.amount(1) == 1000 && node.canDrain(1, false),
                "third vintage after placement");
        node.drain(1, 250, false);
        tick(1);
        check(
                node.batch.opened()
                        && node.amount(1) == 750
                        && node.fill(0, WATER, 1000, false) == 0,
                "fixed grade");
        node.drain(1, 750, false);
        check(!node.batch.busy(), "barrel cleared");
    }
}
