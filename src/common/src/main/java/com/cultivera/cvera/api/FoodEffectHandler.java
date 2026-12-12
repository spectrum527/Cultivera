package com.cultivera.cvera.api;

/** Trusted food strategy. Implementations are supplied by code, never by packets or data files. */
@FunctionalInterface
public interface FoodEffectHandler {
    /** Side effects the logical server can apply to the current eater. */
    interface Eater {
        /** Applies a status effect registered on this platform. */
        void status(String id, int ticks, int amplifier);

        /** Returns true if this food's shared cooldown is still running. */
        boolean coolingDown(String id);

        /** Starts a shared cooldown. */
        void cooldown(String id, int ticks);

        /** Runs an approved platform action. */
        void action(String handler, int amount);
    }

    /** Tests eligibility before the consumption transaction. */
    default boolean canEat(Eater eater) {
        return true;
    }

    /** Applies the effect once on the server after eligibility and stock checks. */
    void apply(Eater eater, int portions);
}
