package com.cultivera.cvera.agriculture;

import static org.junit.jupiter.api.Assertions.*;

import com.cultivera.cvera.catalog.Profiles;
import org.junit.jupiter.api.Test;

class GrowingBatchTest {
    private final Profiles.Sample grape =
            new Profiles.Sample("cvera:grape", 64, 250, 100, 300, 1, 3);

    @Test
    void boundaryAndLock() {
        assertNull(GrowingBatch.chamber(grape, 0, 249, 100, 100, ""));
        assertNull(GrowingBatch.chamber(grape, 2, 250, 99, 100, ""));
        assertNull(GrowingBatch.chamber(grape, 2, 250, 100, 0, ""));
        var water = new GrowingBatch(1, 250, 0, 300, 64);
        assertEquals(water, GrowingBatch.chamber(grape, 0, 250, 99, 100, ""));
        assertEquals(water, GrowingBatch.chamber(grape, 1, 250, 100, 100, ""));
        assertEquals(water, GrowingBatch.chamber(grape, 0, 250, 150, 100, "grape/plain"));
        assertNull(GrowingBatch.chamber(grape, 0, 250, 0, 100, "grape/boost"));
        assertEquals(
                new GrowingBatch(3, 250, 100, 300, 192),
                GrowingBatch.chamber(grape, 0, 250, 100, 100, ""));
    }

    @Test
    void pumpkinIsNotPricedAsGrapes() {
        var pumpkin = new Profiles.Sample("minecraft:pumpkin", 1152, 250, 100, 300, 1, 3);
        var batch = GrowingBatch.chamber(pumpkin, 0, 250, 100, 100, "");
        assertEquals(1036800, batch.power() * batch.duration());
    }
}
