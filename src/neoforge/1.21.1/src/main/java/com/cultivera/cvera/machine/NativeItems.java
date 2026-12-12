package com.cultivera.cvera.machine;

import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

/** A retained handle resolves the live pairing and permission on every operation. */
record NativeItems(MachineNode node, Direction side) implements IItemHandler {
    @Override
    public int getSlots() {
        return node.work().layout.materials();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return node.itemPort(side, slot, false) || node.itemPort(side, slot, true)
                ? node.work().item(slot)
                : ItemStack.EMPTY;
    }

    @Override
    public int getSlotLimit(int slot) {
        return slot >= 0 && slot < getSlots() ? node.work().layout.slots().get(slot).limit() : 0;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return node.itemPort(side, slot, true) && node.work().accepts(slot, stack);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        return isItemValid(slot, stack) ? node.work().insert(slot, stack, simulate) : stack;
    }

    @Override
    public ItemStack extractItem(int slot, int count, boolean simulate) {
        return node.itemPort(side, slot, false)
                ? node.work().extract(slot, count, simulate)
                : ItemStack.EMPTY;
    }
}
