package com.cultivera.cvera.machine;

/** Plain source fluids only. Metadata-bearing liquid never enters a workshop tank. */
final class MachineTank {
    private String id = "";
    private int amount;
    final int capacity;

    MachineTank(int capacity) {
        this.capacity = capacity;
    }

    MachineTank copy() {
        var other = new MachineTank(capacity);
        other.set(this);
        return other;
    }

    void set(MachineTank other) {
        id = other.id;
        amount = other.amount;
    }

    String id() {
        return id;
    }

    int amount() {
        return amount;
    }

    int fill(String fluid, int requested, boolean simulate) {
        if (fluid == null || fluid.isBlank() || requested <= 0 || amount > 0 && !id.equals(fluid))
            return 0;
        int moved = Math.min(capacity - amount, requested);
        if (!simulate && moved > 0) {
            amount += moved;
            id = fluid;
        }
        return moved;
    }

    int drain(int requested, boolean simulate) {
        int moved = Math.min(amount, Math.max(0, requested));
        if (!simulate) {
            amount -= moved;
            if (amount == 0) id = "";
        }
        return moved;
    }
}
