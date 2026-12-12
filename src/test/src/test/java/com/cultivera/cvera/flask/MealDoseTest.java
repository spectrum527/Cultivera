package com.cultivera.cvera.flask;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class MealDoseTest {
    @Test
    void servingExamples() {
        assertEquals(1563, MealDose.required(14, 5f, 4, 24, false));
        assertEquals(348, MealDose.required(19, 0f, 6, 144, false));
        assertEquals(250, MealDose.required(16, 15f, 5, 60, true));
        assertEquals(0, MealDose.required(20, 0f, 5, 60, true));
        assertEquals(0, MealDose.required(0, Float.NaN, 1, 10, false));
        assertEquals(0, MealDose.required(17, 0, 0, 0, false));
    }

    @Test
    void everyTenthMatchesTheExactIntegerCeiling() {
        for (int h = 0; h <= 20; h++)
            for (int s = 0; s <= h * 10; s++)
                for (int n : new int[] {10, 12, 24, 60, 144, 200}) {
                    int expected =
                            h == 20
                                    ? 0
                                    : Math.max(
                                            ((20 - h) * 250 + 3) / 4,
                                            ((200 - s) * 250 + n - 1) / n);
                    assertEquals(expected, MealDose.required(h, s / 10f, 4, n, false));
                    assertEquals(
                            (expected + 249) / 250 * 250,
                            MealDose.required(h, s / 10f, 4, n, true));
                }
    }
}
