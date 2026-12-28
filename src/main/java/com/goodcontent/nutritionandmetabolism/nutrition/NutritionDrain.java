package com.goodcontent.nutritionandmetabolism.nutrition;

import com.goodcontent.nutritionandmetabolism.metabolism.MetabolicMath;

/** The short-lived upper band is an additional, clock-based cost on Diet's stored values. */
public final class NutritionDrain {
    public static final double UPPER_BAND_PER_SECOND = 0.03 / 60.0;

    private NutritionDrain() {}

    public static float next(float value, double prepared, double sugar) {
        if (value < prepared) return value;
        return (float) Math.max(0.0, value - UPPER_BAND_PER_SECOND * MetabolicMath.sugarDrain(sugar));
    }

    /** A forecast from a just-settled second, assuming no new food or other mutations. */
    public static int secondsUntilBelow(double value, double threshold, double prepared, double sugar) {
        if (!Double.isFinite(value) || !Double.isFinite(threshold) || !Double.isFinite(prepared)
                || value > 1 || threshold > 1 || prepared <= 0 || value < prepared || threshold < prepared) return -1;
        float nutrient = (float) value;
        float sweetness = Double.isFinite(sugar) ? (float) MetabolicMath.clamp01(sugar) : 0;
        // The slowest possible drop is .0005/second. Allow a little room for float rounding.
        for (int elapsed = 1; elapsed <= 2005; elapsed++) {
            for (int tick = 0; tick < 20 && sweetness > 0; tick++) {
                sweetness = (float) MetabolicMath.tickSugar(sweetness);
                if (sweetness < .0001f) sweetness = 0;
            }
            nutrient = next(nutrient, prepared, sweetness);
            if (nutrient < threshold) return elapsed;
        }
        return -1;
    }
}
