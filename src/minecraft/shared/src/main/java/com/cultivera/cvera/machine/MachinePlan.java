package com.cultivera.cvera.machine;

import com.machinera.mhera.industrial.WorkshopPlatform;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import net.minecraft.world.item.ItemStack;

/** One complete machine operation. Build a fresh plan per query and relinquish it to the host. */
public final class MachinePlan {
    record Output(String role, ItemStack stack) {}

    record Fill(int tank, String id, int mb) {}

    String owner = "";
    com.cultivera.cvera.api.MachineProcess policy;
    final String id;
    final int ticks;
    final int power;
    final Map<Integer, Integer> inputs = new LinkedHashMap<>();
    final Map<Integer, Integer> drains = new LinkedHashMap<>();
    final List<Output> outputs = new ArrayList<>();
    final List<Fill> fills = new ArrayList<>();
    ItemStack dish = ItemStack.EMPTY;
    int tool = -1;
    Supplier<List<ItemStack>> roll;
    UnaryOperator<ItemStack> damage;
    List<String> vintages = List.of();

    private MachinePlan(String id, int ticks, int power) {
        if (id == null || id.isBlank() || id.length() > 512 || ticks < 1 || power < 0)
            throw new IllegalArgumentException("Invalid machine process");
        this.id = id;
        this.ticks = ticks;
        this.power = power;
    }

    /** Starts a process specification. Power is EU per operating tick, before upgrades. */
    public static MachinePlan of(String id, int ticks, int euPerTick) {
        return new MachinePlan(id, ticks, euPerTick);
    }

    /** Reserves exactly one template or tool without consuming it. */
    public MachinePlan keep(int slot) {
        return require(slot, 0);
    }

    /** Reserves a quantity from one physical material slot for final settlement. */
    public MachinePlan take(int slot, int count) {
        if (count <= 0) throw new IllegalArgumentException("Empty machine input");
        return require(slot, count);
    }

    private MachinePlan require(int slot, int count) {
        if (slot < 0 || inputs.putIfAbsent(slot, count) != null)
            throw new IllegalArgumentException("Invalid or repeated machine input " + slot);
        return this;
    }

    /** Reserves an exact quantity of the current liquid. The host locks its identity. */
    public MachinePlan drain(int tank, int mb) {
        if (mb <= 0 || tank < 0 || drains.putIfAbsent(tank, mb) != null)
            throw new IllegalArgumentException("Invalid tank input");
        return this;
    }

    /** Emits a standard item to a named output group, splitting across members when needed. */
    public MachinePlan give(String role, String itemId, int count) {
        return give(role, WorkshopPlatform.itemStack(itemId, count));
    }

    /** Emits an exact component-bearing output, copied before storage. */
    public MachinePlan give(String role, ItemStack stack) {
        if (stack == null || stack.isEmpty() || outputs.size() >= 64)
            throw new IllegalArgumentException("Invalid machine output");
        outputs.add(new Output(role, stack.copy()));
        return this;
    }

    /** Fills an output tank upon successful settlement. */
    public MachinePlan fill(int tank, String id, int mb) {
        if (tank < 0 || id == null || id.isBlank() || mb <= 0 || fills.size() >= 2)
            throw new IllegalArgumentException("Invalid tank output");
        fills.add(new Fill(tank, id, mb));
        return this;
    }

    /** Locks the dish for each unit in a cooking pot. An empty stack serves without a container. */
    public MachinePlan serve(ItemStack dish) {
        this.dish = dish.copy();
        return this;
    }

    /** Replaces reserved output or prepared servings with the result of one final assembly. */
    public MachinePlan roll(Supplier<List<ItemStack>> results) {
        this.roll = java.util.Objects.requireNonNull(results);
        return this;
    }

    /**
     * Rolls the actual output and adjusts the tool only at commit after reserving maximum yields.
     */
    public MachinePlan cut(
            int toolSlot, Supplier<List<ItemStack>> roll, UnaryOperator<ItemStack> damage) {
        if (!inputs.containsKey(toolSlot)) keep(toolSlot);
        if (inputs.get(toolSlot) != 0 || roll == null || damage == null)
            throw new IllegalArgumentException("Missing tool strategy");
        this.tool = toolSlot;
        this.roll = roll;
        this.damage = damage;
        return this;
    }

    /** Seals a single wine recipe with a separate registered fluid key for each vintage. */
    public MachinePlan age(String first, String second, String third) {
        vintages = List.of(first, second, third);
        if (vintages.stream().distinct().count() != 3
                || vintages.stream().anyMatch(String::isBlank))
            throw new IllegalArgumentException("Invalid vintage keys");
        return this;
    }
}
