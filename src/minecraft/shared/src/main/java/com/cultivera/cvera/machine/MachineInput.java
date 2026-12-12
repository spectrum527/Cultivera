package com.cultivera.cvera.machine;

import com.machinera.mhera.world.MachineAutomation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Read-only view valid during the resolver call. Indices follow the logical layout. */
public final class MachineInput {
    private final MachineNode node;

    MachineInput(MachineNode node) {
        this.node = node;
    }

    /** Read one entire input stack without sharing a mutable server reference. */
    public ItemStack item(int slot) {
        return node.inventory.getItem(slot).copy();
    }

    /** Qualified registry ID of one input. */
    public String id(int slot) {
        var s = node.inventory.getItem(slot);
        return s.isEmpty() ? "" : MachineAutomation.id(s);
    }

    /** True only for a nonempty stack with exactly the default data. */
    public boolean standard(int slot) {
        return standard(node.inventory.getItem(slot));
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
