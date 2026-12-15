package com.cultivera.cvera.machine;

import com.machinera.mhera.world.MachineAutomation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Read-only view valid during the resolver call. Indices follow the logical layout. */
public final class MachineInput {
    private final MachineNode node;
    private final ItemStack[] arranged;

    MachineInput(MachineNode node) {
        this(node, null);
    }

    MachineInput(MachineNode node, ItemStack[] arranged) {
        this.node = node;
        this.arranged = arranged;
    }

    private ItemStack stack(int slot) {
        return arranged != null && slot < arranged.length && arranged[slot] != null
                ? arranged[slot]
                : node.inventory.getItem(slot);
    }

    /** Read one entire input stack without sharing a mutable server reference. */
    public ItemStack item(int slot) {
        return stack(slot).copy();
    }

    /** Qualified registry ID of one input. */
    public String id(int slot) {
        var s = stack(slot);
        return s.isEmpty() ? "" : MachineAutomation.id(s);
    }

    /** True only for a nonempty stack with exactly the default data. */
    public boolean standard(int slot) {
        return standard(stack(slot));
    }

    /** Compares NBT on Forge or all components on NeoForge, ignoring only the quantity. */
    public static boolean standard(ItemStack stack) {
        return !stack.isEmpty() && MachineHost.same(stack, stack.getItem().getDefaultInstance());
    }

    /** Fluid key, or an empty string for an empty tank. */
    public String fluid(int tank) {
        return node.tanks[tank].id();
    }

    /** Amount in millibuckets. */
    public int amount(int tank) {
        return node.tanks[tank].amount();
    }

    /** Selected processing mode. */
    public int mode() {
        return node.mode;
    }

    /** Selected batch size for a barrel, one on single-batch machines. */
    public int batches() {
        return node.batches;
    }

    /** Owning level for looking up native recipes and tags. */
    public Level level() {
        return node.getLevel();
    }

    /** Identifier of the already reserved recipe, or an empty string when choosing a new one. */
    public String locked() {
        return node.batch.recipe();
    }

    /** Recipe filter set by the player. An empty value means automatic selection. */
    public String filter() {
        return node.filter;
    }

    /** Immutable layout of this machine. */
    public MachineLayout layout() {
        return node.layout;
    }
}
