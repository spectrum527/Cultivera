package com.cultivera.cvera.api;

import com.cultivera.cvera.catalog.Profiles;
import java.util.Set;

/** Additional machine policies declared by code and evaluated against immutable process records. */
public interface MachineProcess {
    /** Physical capabilities and slot groups exposed by this machine. */
    record Spec(
            int inputs,
            int outputs,
            int fluidInputs,
            int fluidOutputs,
            int voltage,
            Set<String> slots,
            Set<String> upgrades) {
        /** Freezes slot and upgrade keys on declaration. */
        public Spec {
            slots = Set.copyOf(slots);
            upgrades = Set.copyOf(upgrades);
            if (inputs < 0 || outputs < 0 || fluidInputs < 0 || fluidOutputs < 0 || voltage < 0)
                throw new IllegalArgumentException("Invalid machine limits");
        }
    }

    /** Describes hard limits used at reload and by viewers. */
    Spec spec();

    /** Additional per-recipe validation after capacity checks. */
    default boolean accepts(Profiles.Process process) {
        return true;
    }

    /** Can veto a batch on the server before charging energy. */
    default boolean beforeStart(Profiles.Process process) {
        return true;
    }

    /** Notification after a successful commit. */
    default void committed(Profiles.Process process) {}
}
