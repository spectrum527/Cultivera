package com.cultivera.cvera.machine;

import com.machinera.mhera.industrial.WorkshopPlatform;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** Simulated drains must not open a barrel. Finalize the grade only after the root commits. */
record NativeTanks(MachineNode node, Direction side, boolean manual)
        implements ResourceHandler<FluidResource> {
    static final class Journal extends SnapshotJournal<MachineTank[]> {
        private final MachineNode node;

        Journal(MachineNode node) {
            this.node = node;
        }

        @Override
        protected MachineTank[] createSnapshot() {
            return java.util.Arrays.stream(node.tanks)
                    .map(MachineTank::copy)
                    .toArray(MachineTank[]::new);
        }

        @Override
        protected void revertToSnapshot(MachineTank[] before) {
            for (int i = 0; i < before.length; i++) node.tanks[i].set(before[i]);
        }

        @Override
        protected void onRootCommit(MachineTank[] before) {
            if (node.batch.sealed() && before.length > 1 && node.amount(1) < before[1].amount())
                node.batch.open();
            node.changed();
        }
    }

    @Override
    public int size() {
        return node.tanks.length;
    }

    private boolean visible(int slot) {
        return slot >= 0
                && slot < size()
                && !node.isRemoved()
                && !node.isolated()
                && (manual || node.fluidPort(side, slot));
    }

    private static String key(FluidResource value) {
        if (value.isEmpty() || !value.toStack(1).getComponentsPatch().isEmpty()) return "";
        return BuiltInRegistries.FLUID.getKey(value.getFluid()).toString();
    }

    @Override
    public FluidResource getResource(int slot) {
        return getAmountAsLong(slot) > 0
                ? FluidResource.of(WorkshopPlatform.fluid(node.fluid(slot), 1))
                : FluidResource.EMPTY;
    }

    @Override
    public long getAmountAsLong(int slot) {
        return visible(slot) ? node.amount(slot) : 0;
    }

    @Override
    public long getCapacityAsLong(int slot, FluidResource value) {
        return visible(slot) ? node.tanks[slot].capacity : 0;
    }

    @Override
    public boolean isValid(int slot, FluidResource value) {
        return visible(slot) && !key(value).isEmpty() && node.acceptsFluid(slot, key(value));
    }

    @Override
    public int insert(int slot, FluidResource value, int amount, TransactionContext tx) {
        if (amount <= 0 || !isValid(slot, value)) return 0;
        int accepted = node.fill(slot, key(value), amount, true);
        if (accepted <= 0) return 0;
        node.tankJournal.updateSnapshots(tx);
        return node.tanks[slot].fill(key(value), accepted, false);
    }

    @Override
    public int extract(int slot, FluidResource value, int amount, TransactionContext tx) {
        if (amount <= 0
                || !visible(slot)
                || !node.canDrain(slot, manual)
                || value.isEmpty()
                || !value.equals(getResource(slot))) return 0;
        node.tankJournal.updateSnapshots(tx);
        return node.tanks[slot].drain(amount, false);
    }
}
