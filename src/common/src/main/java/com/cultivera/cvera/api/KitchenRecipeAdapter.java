package com.cultivera.cvera.api;

import java.util.List;

/** Kitchen adapter operating on immutable stack snapshots, including their platform components. */
public interface KitchenRecipeAdapter<S> {
    /** Tests a complete recipe input including tool and serving vessel. */
    boolean matches(List<S> inputs);

    /** Calculates reservations without consuming randomness. */
    List<S> maximumOutputs(List<S> inputs);

    /** Assembles one batch after all slots have been reserved. */
    List<S> assemble(List<S> inputs, java.util.random.RandomGenerator random);

    /** Computes tool and vessel remainders for that same batch. */
    List<S> remainders(List<S> inputs);
}
