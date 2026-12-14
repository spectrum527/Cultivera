package com.cultivera.cvera.power;

/** Whole-FE buffer shared by the platform port and the battery slot. */
public final class MachinePower {
    private long stored;

    /** Current balance in FE. */
    public long stored() {
        return stored;
    }

    /** Restores a balance, retaining any credit above a reduced capacity. */
    public void restore(long value) {
        if (value < 0) throw new IllegalArgumentException("Negative FE balance");
        stored = value;
    }

    /** Space available after a recipe or upgrade change. */
    public long space(long capacity) {
        return capacity > stored ? capacity - stored : 0;
    }

    /** Accepts up to the current buffer limit. */
    public long receive(long offered, long capacity) {
        if (offered <= 0) return 0;
        long accepted = Math.min(offered, space(capacity));
        stored += accepted;
        return accepted;
    }

    /** Pays one full tick. A failed debit leaves the balance intact. */
    public boolean spend(long amount) {
        if (amount < 0 || stored < amount) return false;
        stored -= amount;
        return true;
    }

    /** Reconstructs one signed 64-bit field from unsigned 16-bit words. */
    public static long unpack(int a, int b, int c, int d) {
        return (a & 0xffffL)
                | ((b & 0xffffL) << 16)
                | ((c & 0xffffL) << 32)
                | ((d & 0xffffL) << 48);
    }

    /** Whole-batch capacity with spare charge and all installed storage upgrades. */
    public static long capacity(long reserve, int ticks, long draw, int storage) {
        if (reserve < 0 || ticks < 0 || draw < 0 || storage < 0)
            throw new IllegalArgumentException("Negative FE capacity component");
        return Math.addExact(
                Math.addExact(reserve, 40_000L * storage), Math.multiplyExact(ticks, draw));
    }
}
