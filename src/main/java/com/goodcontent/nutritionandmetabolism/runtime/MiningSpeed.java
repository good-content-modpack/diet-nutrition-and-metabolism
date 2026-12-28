package com.goodcontent.nutritionandmetabolism.runtime;

import com.goodcontent.nutritionandmetabolism.compat.SpiceBridge;
import com.goodcontent.nutritionandmetabolism.metabolism.MetabolicMath;
import com.goodcontent.nutritionandmetabolism.metabolism.NutritionEffects;

/** Same forecast on the local client and authority on the server; neither side writes the other's state. */
public final class MiningSpeed {
    private MiningSpeed() {}

    public static float apply(float speed, boolean correctTool, double proteins, double sugar,
                              double spice, double alcohol, boolean blackout) {
        if (blackout) return 0;
        float slowed = (float) (speed * Math.max(0.05,
                1.0 - 0.90 * MetabolicMath.alcoholImpairment(alcohol, sugar)));
        if (!correctTool) return slowed;
        double bonus = NutritionEffects.miningSpeed(proteins, sugar)
                + SpiceBridge.miningBonus(spice, MetabolicMath.amplification(sugar));
        return (float) (slowed * (1.0 + bonus));
    }
}
