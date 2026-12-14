package com.cultivera.cvera.api;

import com.cultivera.cvera.catalog.Profiles;
import java.util.Set;

/** Additional machine policies declared by code and evaluated against immutable process records. */
public interface MachineProcess {
    /** Source of power and identity of the block that holds the buffer. */
    enum Supply {
        DIRECT,
        BASE,
        APPLIANCE,
        PASSIVE;

        /** A base and a self-powered machine both expose FE inputs. */
        public boolean receivesFe() {
            return this == DIRECT || this == BASE;
        }

        /** Only appliances and ordinary electric machines run paid recipes. */
        public boolean consumesFe() {
            return this == DIRECT || this == APPLIANCE;
        }
    }

    /** Physical capabilities and slot groups exposed by this machine. */
    record Spec(
            int inputs,
            int outputs,
            int fluidInputs,
            int fluidOutputs,
            Supply supply,
            Set<String> slots,
            Set<String> upgrades) {
        /** Freezes slot and upgrade keys on declaration. */
        public Spec {
            slots = Set.copyOf(slots);
            upgrades = Set.copyOf(upgrades);
            if (inputs < 0 || outputs < 0 || fluidInputs < 0 || fluidOutputs < 0 || supply == null)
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
