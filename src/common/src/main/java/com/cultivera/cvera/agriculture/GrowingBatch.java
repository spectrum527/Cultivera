package com.cultivera.cvera.agriculture;

import com.cultivera.cvera.catalog.Profiles;

/** Exact, immutable costs paid at the final commit. The host charges energy as ticks advance. */
public record GrowingBatch(int copies, int water, int booster, int duration, int power) {
    /** Calculates a new or resumed cultivation batch. A waiting machine never falls back. */
    public static GrowingBatch chamber(
            Profiles.Sample spec, int mode, int water, int available, int dose, String locked) {
        if (spec == null || water < spec.waterMb()) return null;
        int use = choose(mode, available, dose, locked);
        if (use < 0) return null;
        int copies = use == 0 ? spec.normal() : spec.boosted();
        return new GrowingBatch(
                copies,
                spec.waterMb(),
                use,
                spec.ticks(),
                Math.multiplyExact(copies, spec.fePerTickPerCopy()));
    }

    /** Returns a booster dose, zero for normal operation or -1 if the requested mode is blocked. */
    public static int choose(int mode, int available, int dose, String locked) {
        if (mode < 0 || mode > 2) return -1;
        boolean has = dose > 0 && available >= dose;
        boolean enhanced =
                locked.isEmpty() ? mode == 2 || mode == 0 && has : locked.endsWith("/boost");
        return enhanced ? (has ? dose : -1) : 0;
    }
}
