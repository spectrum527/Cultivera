package com.cultivera.cvera.flask;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Whole millibuckets for both deficits. Zero means feeding is forbidden. */
public final class MealDose {
    public static final int CAPACITY = 8000;

    private MealDose() {}

    /** Uses decimal saturation as returned by the game, with no intermediate rounding. */
    public static int required(int hunger, float saturation, int food, int tenths, boolean effect) {
        if (hunger < 0
                || hunger >= 20
                || !Float.isFinite(saturation)
                || saturation < 0
                || saturation > hunger
                || food < 1
                || food > 20
                || tenths < 1
                || tenths > 200) return 0;
        int energy = ((20 - hunger) * 250 + food - 1) / food;
        int fullness =
                BigDecimal.valueOf(20)
                        .subtract(new BigDecimal(Float.toString(saturation)))
                        .multiply(BigDecimal.valueOf(2500))
                        .divide(BigDecimal.valueOf(tenths), 0, RoundingMode.CEILING)
                        .intValueExact();
        int mb = Math.max(energy, fullness);
        return effect ? ((mb + 249) / 250) * 250 : mb;
    }
}
