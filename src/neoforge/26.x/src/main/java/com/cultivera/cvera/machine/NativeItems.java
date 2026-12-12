package com.cultivera.cvera.machine;

import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** All faces, including the kitchen base, participate in the working inventory's journal. */
record NativeItems(MachineNode node, Direction side) implements ResourceHandler<ItemResource> {
    static final class Journal extends SnapshotJournal<ItemStack[]> {
        private final MachineNode node;

        Journal(MachineNode node) {
            this.node = node;
        }

        @Override
        protected ItemStack[] createSnapshot() {
            var before = new ItemStack[node.layout.materials()];
            for (int i = 0; i < before.length; i++) before[i] = node.inventory.getItem(i).copy();
            return before;
        }

        @Override
        protected void revertToSnapshot(ItemStack[] before) {
            for (int i = 0; i < before.length; i++) node.inventory.setItem(i, before[i]);
        }

        @Override
        protected void onRootCommit(ItemStack[] before) {
            node.changed();
        }
    }

    @Override
    public int size() {
        return node.work().layout.materials();
    }

    private ItemStack stack(int slot) {
        return node.itemPort(side, slot, false) || node.itemPort(side, slot, true)
                ? node.work().item(slot)
                : ItemStack.EMPTY;
    }

    @Override
    public ItemResource getResource(int slot) {
        return ItemResource.of(stack(slot));
    }

    @Override
    public long getAmountAsLong(int slot) {
        return stack(slot).getCount();
    }

    @Override
    public long getCapacityAsLong(int slot, ItemResource value) {
        if (slot < 0 || slot >= size()) return 0;
        return node.work().layout.slots().get(slot).limit();
    }

    @Override
    public boolean isValid(int slot, ItemResource value) {
        return !value.isEmpty()
                && node.itemPort(side, slot, true)
                && node.work().accepts(slot, value.toStack());
    }

    @Override
    public int insert(int slot, ItemResource value, int amount, TransactionContext tx) {
        if (amount <= 0 || !isValid(slot, value)) return 0;
        var work = node.work();
        work.itemJournal.updateSnapshots(tx);
        int offered = Math.min(amount, value.toStack().getMaxStackSize());
        return offered - work.insert(slot, value.toStack(offered), false).getCount();
    }

    @Override
    public int extract(int slot, ItemResource value, int amount, TransactionContext tx) {
        if (amount <= 0
                || value.isEmpty()
                || !node.itemPort(side, slot, false)
                || !value.equals(getResource(slot))) return 0;
        var work = node.work();
        work.itemJournal.updateSnapshots(tx);
        return work.extract(slot, amount, false).getCount();
    }
}
