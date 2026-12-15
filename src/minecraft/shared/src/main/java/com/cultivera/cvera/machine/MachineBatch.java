package com.cultivera.cvera.machine;

import com.cultivera.cvera.SaveTags;
import com.cultivera.cvera.api.MachineProcess;
import com.cultivera.cvera.catalog.Catalogs;
import com.machinera.mhera.content.ProcessingUpgrades;
import com.machinera.mhera.industrial.WorkshopPlatform;
import com.mojang.logging.LogUtils;
import java.util.Arrays;
import java.util.function.Function;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

/** A material reservation has no world side effects until a staged change passes every check. */
final class MachineBatch {
    private final MachineNode node;
    private CompoundTag signature = new CompoundTag();
    private int slots;
    private int tanks;
    private long lastCue = -20;
    private long generation = -1;
    private boolean changed = true;
    private MachinePlan cached;
    private MachineRecipe registry;
    private boolean blocked;
    private int retry;
    private int operations = 1;
    private long extraCapacity;
    private int progress;
    int duration;
    long draw;
    int yield;
    int[] amounts = new int[2];
    ItemStack dish = ItemStack.EMPTY;
    private int grade;
    private boolean opened;
    private String[] vintages = {};

    MachineBatch(MachineNode node) {
        this.node = node;
    }

    boolean busy() {
        return !signature.isEmpty();
    }

    boolean sealed() {
        return vintages.length == 3;
    }

    int grade() {
        return grade;
    }

    boolean opened() {
        return opened;
    }

    String recipe() {
        return SaveTags.getString(signature, "recipe");
    }

    int progress() {
        return progress;
    }

    boolean locksItem(int slot) {
        return (slots & (1 << slot)) != 0;
    }

    int reserved(int slot) {
        return SaveTags.getInt(signature, "take" + slot);
    }

    boolean locksTank(int tank) {
        return (tanks & (1 << tank)) != 0;
    }

    void dirty() {
        changed = true;
        blocked = false;
        retry = 0;
    }

    long capacity(long base) {
        return busy() ? Math.max(draw, Math.addExact(base, extraCapacity)) : base;
    }

    int basePower(int fallback) {
        return busy() ? SaveTags.getInt(signature, "power") : fallback;
    }

    void cancel() {
        if (sealed()) return;
        signature = new CompoundTag();
        slots = 0;
        tanks = 0;
        operations = 1;
        progress = 0;
        extraCapacity = 0;
        yield = 0;
        duration = 0;
        draw = 0;
        Arrays.fill(amounts, 0);
        cached = null;
        dirty();
        node.setChanged();
    }

    private MachinePlan find(long current, boolean force) {
        if (!force && !changed && generation == current) return cached;
        generation = current;
        changed = false;
        registry = MachineRecipes.forLayout(node.layout);
        var selected = node.selectedPreset();
        var plan =
                !node.preset
                        ? registry.resolve(node.input)
                        : selected == null ? null : selected.resolve(node, registry);
        if (plan != null && !node.filter.isEmpty() && !node.filter.equals(plan.id)) plan = null;
        if (plan != null
                && (!requirements(plan) || node.layout.passive() != !plan.vintages.isEmpty()))
            plan = null;
        cached = plan;
        return plan;
    }

    private boolean requirements(MachinePlan plan) {
        if (plan.inputs.isEmpty() && plan.drains.isEmpty()) return false;
        if (plan.outputs.isEmpty()
                && plan.fills.isEmpty()
                && plan.vintages.isEmpty()
                && plan.roll == null) return false;
        if (plan.power == 0 && !node.layout.passive()) return false;
        for (var e : plan.inputs.entrySet()) {
            int slot = e.getKey();
            if (slot < 0 || slot >= node.layout.materials()) return false;
            var role = node.layout.slots().get(slot);
            if (role.output()
                    || role.role().equals("holding")
                    || node.inventory.getItem(slot).getCount() < Math.max(1, e.getValue()))
                return false;
        }
        for (var e : plan.drains.entrySet()) {
            int tank = e.getKey();
            if (tank >= node.tanks.length
                    || !node.layout.tanks().get(tank).input()
                    || node.amount(tank) < e.getValue()) return false;
        }
        for (var fill : plan.fills) {
            if (fill.tank() >= node.tanks.length
                    || node.layout.tanks().get(fill.tank()).input()
                    || WorkshopPlatform.fluid(fill.id(), 1).isEmpty()) return false;
        }
        return true;
    }

    private CompoundTag fingerprint(MachinePlan p) {
        var key = new CompoundTag();
        key.putString("recipe", p.id);
        if (node.preset) key.putBoolean("preset", true);
        if (!p.owner.isEmpty()) key.putString("provider", p.owner);
        key.putInt("ticks", p.ticks);
        key.putInt("power", p.power);
        key.putInt("tool", p.tool);
        if (!p.dish.isEmpty()) key.put("dish", node.encode(p.dish));
        p.inputs.forEach(
                (slot, count) -> {
                    var sample = node.item(slot);
                    sample.setCount(Math.max(1, count));
                    key.put("slot" + slot, node.encode(sample));
                    key.putInt("take" + slot, count);
                });
        p.drains.forEach(
                (tank, amount) -> {
                    key.putString("liquid" + tank, node.fluid(tank));
                    key.putInt("drain" + tank, amount);
                });
        int i = 0;
        for (var output : p.outputs) {
            key.put("yield" + i, node.encode(output.stack()));
            key.putString("role" + i++, output.role());
        }
        for (var f : p.fills) {
            key.putString("output" + f.tank(), f.id());
            key.putInt("fill" + f.tank(), f.mb());
        }
        for (int g = 0; g < p.vintages.size(); g++) key.putString("grade" + g, p.vintages.get(g));
        return key;
    }

    private void reserve(MachinePlan plan, ProcessingUpgrades.Stats stats, MachineNode power) {
        signature = fingerprint(plan);
        for (int slot : plan.inputs.keySet()) slots |= 1 << slot;
        if (node.preset && !plan.dish.isEmpty()) slots |= 1 << node.vesselSlot;
        for (int tank : plan.drains.keySet()) tanks |= 1 << tank;
        duration = stats.duration();
        draw = stats.energyPerTick();
        operations = Math.min(64, stats.operations());
        extraCapacity = power.batchCapacity(stats) - power.baseCapacity();
        yield =
                plan.outputs.stream()
                        .filter(o -> !o.role().equals("remainder"))
                        .mapToInt(o -> o.stack().getCount())
                        .sum();
        plan.drains.forEach((tank, mb) -> amounts[tank] = mb);
        for (var f : plan.fills) amounts[f.tank()] = f.mb();
        node.setChanged();
    }

    private MachineProcess policy(MachinePlan plan) {
        return plan.policy == null
                ? Catalogs.extensions().machines().get("cvera:" + node.layout.path())
                : plan.policy;
    }

    private boolean permit(MachinePlan plan) {
        var hook = policy(plan);
        if (hook == null) return true;
        try {
            return hook.beforeStart(MachineRecipes.describe(node.input, plan, plan.outputs));
        } catch (RuntimeException | LinkageError error) {
            MachineRecipes.failed(plan.id, "beforeStart", error);
            return false;
        }
    }

    private void commit(MachinePlan plan, Change result) {
        var hook = policy(plan);
        var receipt =
                hook == null
                        ? null
                        : MachineRecipes.describe(
                                node.input,
                                plan,
                                result.products == null ? plan.outputs : result.products);
        result.apply();
        var level = node.getLevel();
        if (level != null && level.getGameTime() - lastCue >= 10) {
            String sound =
                    switch (node.layout.path()) {
                        case "barrel" -> "seal";
                        case "iron_barrel" -> "seal_iron";
                        default -> "";
                    };
            if (!sound.isEmpty()) {
                lastCue = level.getGameTime();
                com.cultivera.cvera.KitchenSounds.play(level, node.getBlockPos(), sound);
            }
        }
        if (hook != null)
            try {
                hook.committed(receipt);
            } catch (RuntimeException | LinkageError error) {
                MachineRecipes.failed(plan.id, "committed", error);
            }
    }

    boolean run(MachineNode power, long current) {
        if (sealed()) return age();
        if (node.holdingSlot >= 0) serve();
        if (generation != current || registry != MachineRecipes.forLayout(node.layout)) dirty();
        if (blocked) {
            node.status = MachineStatus.BLOCKED;
            return false;
        }
        if (retry > 0) {
            retry--;
            node.status = MachineStatus.INVALID;
            return false;
        }
        try {
            boolean recheck =
                    changed || generation != current || busy() && progress + 1 >= duration;
            var plan = find(current, busy() && progress + 1 >= duration);
            if (busy() && (plan == null || recheck && !signature.equals(fingerprint(plan)))) {
                cancel();
                node.status = MachineStatus.INVALID;
                return false;
            }
            if (plan == null) {
                node.status = node.missing();
                return false;
            }
            if (!busy() || recheck) {
                if (node.preset && !plan.dish.isEmpty()) {
                    var vessel = node.inventory.getItem(node.vesselSlot);
                    int servings =
                            plan.outputs.stream()
                                    .filter(o -> o.role().equals("holding"))
                                    .mapToInt(o -> o.stack().getCount())
                                    .sum();
                    if (!MachineHost.same(vessel, plan.dish) || vessel.getCount() < servings) {
                        node.status = MachineStatus.NEED_DISH;
                        return false;
                    }
                }
                if (stage(plan, false) == null) {
                    blocked = true;
                    node.status = MachineStatus.BLOCKED;
                    return false;
                }
            }
            if (node.layout.passive()) return seal(plan);

            if (!busy()) reserve(plan, power.stats(plan.ticks, plan.power), power);
            if (progress == 0 && power.energy.stored() >= draw && !permit(plan)) {
                cancel();
                retry = 20;
                node.status = MachineStatus.INVALID;
                return false;
            }
            if (!power.energy.spend(draw)) {
                node.status = MachineStatus.NO_POWER;
                return false;
            }
            progress++;
            node.status = MachineStatus.RUNNING;
            power.setChanged();
            node.setChanged();
            if (progress >= duration) {
                int remaining = operations;
                var original = signature;
                do {
                    var result = stage(plan, true);
                    if (result == null) {
                        node.status = MachineStatus.INVALID;
                        break;
                    }
                    commit(plan, result);
                    if (--remaining == 0) break;
                    plan = find(current, true);
                    if (plan == null
                            || !original.equals(fingerprint(plan))
                            || stage(plan, false) == null
                            || !permit(plan)) break;
                } while (remaining > 0);
                cancel();
                if (node.holdingSlot >= 0) serve();
            }
            return true;
        } catch (RuntimeException | LinkageError error) {
            LogUtils.getLogger()
                    .warn("Discarded invalid Cultivera process at {}", node.getBlockPos(), error);
            cancel();
            cached = null;
            changed = false;
            generation = current;
            node.status = MachineStatus.INVALID;
            return false;
        }
    }

    private Change stage(MachinePlan plan, boolean commit) {
        var change = new Change();
        for (var e : plan.inputs.entrySet()) {
            var stack = change.items[e.getKey()];
            if (stack.isEmpty() || stack.getCount() < e.getValue()) return null;
            if (e.getValue() > 0) stack.shrink(e.getValue());
        }
        for (var e : plan.drains.entrySet()) {
            if (change.tanks[e.getKey()].drain(e.getValue(), false) != e.getValue()) return null;
        }
        for (var f : plan.fills) {
            if (change.tanks[f.tank()].fill(f.id(), f.mb(), false) != f.mb()) return null;
        }
        for (var out : plan.outputs) {
            if (out.role().equals("holding")) {
                if (node.holdingSlot < 0
                        || !change.items[node.holdingSlot].isEmpty() && !sameDish(dish, plan.dish))
                    return null;
                change.serving = plan.dish.copy();
            }
            if (commit
                    && plan.roll != null
                    && (out.role().equals("output") || out.role().equals("holding"))) continue;
            if (!change.add(out.role(), out.stack())) return null;
        }
        if (commit && plan.roll != null) {
            String role = node.holdingSlot >= 0 ? "holding" : "output";
            change.products = new java.util.ArrayList<>();
            for (var out : plan.outputs) if (!out.role().equals(role)) change.products.add(out);
            for (var product : plan.roll.get()) {
                if (product.isEmpty()) continue;
                if (!change.add(role, product)) return null;
                change.products.add(new MachinePlan.Output(role, product.copy()));
            }
            if (plan.tool >= 0)
                change.items[plan.tool] = plan.damage.apply(change.items[plan.tool]).copy();
        }
        // Presets reserve the complete order, including one vessel per actual serving. This
        // runs on the same staged copy as the ingredients, remainders and output capacity check.
        if (node.preset && node.holdingSlot >= 0) {
            if (!change.serve(plan.dish, change.items[node.holdingSlot].getCount())) return null;
        }
        return change;
    }

    private static boolean sameDish(ItemStack a, ItemStack b) {
        return a.isEmpty() && b.isEmpty() || MachineHost.same(a, b);
    }

    private void serve() {
        ItemStack meal = node.inventory.getItem(node.holdingSlot);
        if (meal.isEmpty()) return;
        var change = new Change();
        if (!dish.isEmpty() && !MachineHost.same(change.items[node.vesselSlot], dish)) {
            node.status = MachineStatus.NEED_DISH;
            return;
        }
        if (!change.serve(dish, 1)) {
            node.status = MachineStatus.BLOCKED;
            return;
        }
        change.apply();
    }

    private final class Change {
        final ItemStack[] items = new ItemStack[node.layout.materials()];
        final MachineTank[] tanks =
                Arrays.stream(node.tanks).map(MachineTank::copy).toArray(MachineTank[]::new);
        ItemStack serving = dish;
        java.util.List<MachinePlan.Output> products;

        Change() {
            Arrays.setAll(items, node::item);
        }

        boolean serve(ItemStack required, int count) {
            if (!required.isEmpty() && count > 0) {
                if (node.vesselSlot < 0) return false;
                var vessels = items[node.vesselSlot];
                if (!MachineHost.same(vessels, required) || vessels.getCount() < count)
                    return false;
                vessels.shrink(count);
            }
            var meal = items[node.holdingSlot];
            if (count > 0 && !add("output", meal.split(count))) return false;
            if (meal.isEmpty()) serving = ItemStack.EMPTY;
            return true;
        }

        boolean add(String role, ItemStack stack) {
            int left = stack.getCount();
            for (int pass = 0; pass < 2 && left > 0; pass++) {
                for (int slot = 0; slot < items.length && left > 0; slot++) {
                    var spec = node.layout.slots().get(slot);
                    if (!spec.role().equals(role) || !spec.output() && !role.equals("holding"))
                        continue;
                    var prior = items[slot];
                    if (prior.isEmpty() != (pass == 1)
                            || !prior.isEmpty() && !MachineHost.same(prior, stack)) continue;
                    int amount =
                            Math.min(
                                    left,
                                    Math.min(spec.limit(), stack.getMaxStackSize())
                                            - prior.getCount());
                    if (amount <= 0) continue;
                    if (prior.isEmpty()) {
                        items[slot] = stack.copy();
                        items[slot].setCount(amount);
                    } else prior.grow(amount);
                    left -= amount;
                }
            }
            return left == 0;
        }

        void apply() {
            for (int i = 0; i < items.length; i++) node.inventory.setItem(i, items[i]);
            for (int i = 0; i < tanks.length; i++) node.tanks[i].set(tanks[i]);
            dish = serving;
            node.changed();
        }
    }

    private boolean seal(MachinePlan p) {
        if (node.amount(1) > 0
                || p.vintages.size() != 3
                || p.vintages.stream().anyMatch(id -> WorkshopPlatform.fluid(id, 1).isEmpty()))
            return false;
        var staged = stage(p, false);
        if (staged == null) return false;
        if (!permit(p)) {
            retry = 20;
            node.status = MachineStatus.INVALID;
            return false;
        }
        signature = fingerprint(p);
        duration = p.ticks;
        grade = 0;
        opened = false;
        vintages = p.vintages.toArray(String[]::new);
        commit(p, staged);
        return age();
    }

    private boolean age() {
        if (Arrays.stream(vintages).anyMatch(id -> WorkshopPlatform.fluid(id, 1).isEmpty())) {
            node.status = MachineStatus.INVALID;
            return false;
        }
        if (opened || grade >= node.mode + 1) {
            node.status = MachineStatus.READY;
            return false;
        }
        if (++progress >= duration) {
            var output = node.tanks[1];
            output.drain(output.amount(), false);
            output.fill(vintages[grade++], 1000 * node.batches, false);
            progress = 0;
            if (grade >= node.mode + 1 && node.getLevel() != null) {
                com.cultivera.cvera.KitchenSounds.play(
                        node.getLevel(), node.getBlockPos(), "unseal");
            }
        }
        node.status = MachineStatus.RUNNING;
        node.setChanged();
        return true;
    }

    boolean canPour() {
        return grade > 0 && (opened || grade >= node.mode + 1);
    }

    void open() {
        if (!sealed() || grade == 0) return;
        boolean manualOpen = !opened && grade < node.mode + 1;
        opened = true;
        progress = 0;
        if (manualOpen && node.getLevel() != null) {
            com.cultivera.cvera.KitchenSounds.play(node.getLevel(), node.getBlockPos(), "unseal");
        }
        if (node.amount(1) == 0) {
            vintages = new String[0];
            grade = 0;
            opened = false;
            cancel();
        }
        node.setChanged();
    }

    void save(CompoundTag data, Function<ItemStack, CompoundTag> encode) {
        if (!dish.isEmpty()) data.put("serving", encode.apply(dish));
        if (!busy()) return;
        data.put("signature", signature.copy());
        data.putInt("ticks", duration);
        data.putLong("draw", draw);
        data.putInt("paid", progress);
        data.putInt("operations", operations);
        data.putLong("reserve", extraCapacity);
        data.putInt("slots", slots);
        data.putInt("liquids", tanks);
        data.putInt("yield", yield);
        data.putIntArray("doses", amounts);
        if (sealed()) {
            data.putInt("grade", grade);
            data.putBoolean("opened", opened);
        }
    }

    void load(CompoundTag data, Function<CompoundTag, ItemStack> decode) {
        vintages = new String[0];
        grade = 0;
        opened = false;
        cancel();
        dish =
                data.contains("serving")
                        ? decode.apply(SaveTags.getCompound(data, "serving"))
                        : ItemStack.EMPTY;
        if (!data.contains("signature") || SaveTags.getInt(data, "ticks") <= 0) return;
        signature = SaveTags.getCompound(data, "signature").copy();
        duration = SaveTags.getInt(data, "ticks");
        draw = Math.max(0, SaveTags.getLong(data, "draw"));
        progress = Math.min(duration - 1, Math.max(0, SaveTags.getInt(data, "paid")));
        operations = Math.max(1, Math.min(64, SaveTags.getInt(data, "operations")));
        extraCapacity = SaveTags.getLong(data, "reserve");
        slots = SaveTags.getInt(data, "slots");
        tanks = SaveTags.getInt(data, "liquids");
        yield = SaveTags.getInt(data, "yield");
        int[] saved = SaveTags.getIntArray(data, "doses");
        if (saved.length == 2) amounts = saved;
        if (node.layout.passive() && data.contains("grade")) {
            grade = Math.max(0, Math.min(3, SaveTags.getInt(data, "grade")));
            opened = SaveTags.getBoolean(data, "opened");
            vintages =
                    new String[] {
                        SaveTags.getString(signature, "grade0"),
                        SaveTags.getString(signature, "grade1"),
                        SaveTags.getString(signature, "grade2")
                    };
        }
    }
}
