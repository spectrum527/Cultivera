package com.cultivera.cvera.power;

/** EU buffer shared by network and battery transfers. Reducing capacity never destroys paid EU. */
public final class MachinePower {
    private double stored;

    /** Current charge including fractions left by cable losses. */
    public double stored() {
        return stored;
    }

    /** Restores finite charge only. */
    public void restore(double value) {
        stored = Double.isFinite(value) ? Math.min(Integer.MAX_VALUE, Math.max(0, value)) : 0;
    }

    /** Space available for charging after a recipe or upgrade change. */
    public double space(int capacity) {
        return Math.max(0, capacity - stored);
    }

    /** Accepts up to the current buffer limit. */
    public double receive(double offered, int capacity) {
        if (!Double.isFinite(offered) || offered <= 0) return 0;
        double accepted = Math.min(offered, space(capacity));
        stored += accepted;
        return accepted;
    }

    /** Pays exactly one tick, with no debit on insufficient charge. */
    public boolean spend(int amount) {
        if (amount < 0 || stored < amount) return false;
        stored -= amount;
        return true;
    }

    /** Preserves a nonnegative menu value across signed 16-bit transport. */
    public static int unpack(int low, int high) {
        return (low & 0xffff) | ((high & 0x7fff) << 16);
    }

    /** Saturating capacity arithmetic for overclocked recipes with storage upgrades. */
    public static int capacity(int reserve, int ticks, int draw, int storage) {
        return (int)
                Math.min(
                        Integer.MAX_VALUE,
                        Math.max(0, reserve)
                                + (long) Math.max(0, ticks) * Math.max(0, draw)
                                + 10_000L * Math.max(0, storage));
    }
}
