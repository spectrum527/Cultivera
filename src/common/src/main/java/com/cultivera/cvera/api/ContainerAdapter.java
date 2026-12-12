package com.cultivera.cvera.api;

import java.util.Optional;

/** Pure container simulation on immutable stack snapshots. */
public interface ContainerAdapter<S> {
    /** Result of one exact fill or drain transaction. */
    record Transfer<S>(S replacement, String fluid, int amountMb) {
        /** Prevents a zero-volume transaction. */
        public Transfer {
            if (amountMb <= 0 || fluid == null || fluid.isBlank() || replacement == null)
                throw new IllegalArgumentException("Missing container or liquid");
        }
    }

    /** Returns an exact plan or no match, without changing the original. */
    Optional<Transfer<S>> fill(S empty, String fluid, int availableMb);

    /** Returns the recoverable contents if they fit the destination. */
    Optional<Transfer<S>> drain(S filled, int freeMb);
}
