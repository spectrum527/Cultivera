package com.cultivera.cvera.api;

import com.cultivera.cvera.catalog.Profiles;
import java.util.List;

/**
 * Server-side crop policy. Positions and state are immutable values supplied by the world bridge.
 */
public interface CropAdapter {
    /** One observed crop cell. */
    record Cell(int x, int y, int z, String block, int age) {}

    /** Resolves the root cell for a single- or multi-block plant. */
    Cell root(Cell observed);

    /** True if the root is ready for harvesting. */
    boolean mature(Cell root, Profiles.Crop crop);

    /** Returns worst-case drops without changing the plant or rolling randomness. */
    List<Profiles.Ingredient> preview(Cell root, Profiles.Crop crop);

    /** Resolves one harvest. The caller validates the root and commits all outputs atomically. */
    List<Profiles.Ingredient> harvest(
            Cell root, Profiles.Crop crop, java.util.random.RandomGenerator random);

    /** Describes the cell to leave after a successful pick or replant. */
    Cell replant(Cell root, Profiles.Crop crop);
}
