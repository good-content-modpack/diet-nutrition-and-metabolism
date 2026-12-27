package com.goodcontent.nutritionandmetabolism.metabolism;

import com.goodcontent.nutritionandmetabolism.config.SalienceConfig;

public final class MetabolicMath {
    public static final int SUGAR_HALF_LIFE_TICKS = 4 * 60 * 20;
    public static final int SPICE_CLEAR_TICKS = 4 * 60 * 20;
    public static final int ALCOHOL_CLEAR_TICKS = 20 * 60 * 20;

    private MetabolicMath() {}

    public static double amplification(double sugar) {
        return 1.0 + clamp01(sugar);
    }

    public static double sugarDrain(double sugar) {
        return Math.pow(8.0, clamp01(sugar));
    }

    public static double alcoholReduction(double alcohol, double sugar) {
        if (com.goodcontent.nutritionandmetabolism.api.BeverageProfiles.available())
            return com.goodcontent.nutritionandmetabolism.api.BeverageProfiles.alcoholReduction(alcohol, sugar);
        return Math.min(0.30, 0.30 * clamp01(alcohol) * amplification(sugar));
    }

    public static double alcoholImpairment(double alcohol, double sugar) {
        if (com.goodcontent.nutritionandmetabolism.api.BeverageProfiles.available())
            return com.goodcontent.nutritionandmetabolism.api.BeverageProfiles.alcoholImpairment(alcohol, sugar);
        return Math.min(1.0, Math.max(0.0, (clamp01(alcohol) - 0.30) / 0.70) * amplification(sugar));
    }

    public static double tickSugar(double sugar) {
        int halfLife = ticks(configured(SalienceConfig.SUGAR_HALF_LIFE_MINUTES, 4.0));
        return clamp01(sugar * Math.pow(0.5, sugarDrain(sugar) / halfLife));
    }

    public static double tickAlcohol(double alcohol, double sugar) {
        double current = Double.isFinite(alcohol) ? clamp01(alcohol) : 0;
        double carbs = Double.isFinite(sugar) ? clamp01(sugar) : 0;
        double proposed = com.goodcontent.nutritionandmetabolism.api.BeverageProfiles.available()
                ? com.goodcontent.nutritionandmetabolism.api.BeverageProfiles.tickAlcohol(current, carbs) : Double.NaN;
        return alcoholAfterTick(current, carbs, proposed);
    }

    static double alcoholAfterTick(double current, double sugar, double proposed) {
        if (Double.isFinite(proposed) && proposed >= 0 && proposed <= current) return proposed;
        return clamp01(current - sugarDrain(sugar) / ticks(configured(SalienceConfig.ALCOHOL_CLEAR_MINUTES, 20.0)));
    }

    public static double clamp01(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }

    private static int ticks(double minutes) {
        return Math.max(1, (int) Math.round(minutes * 60.0 * 20.0));
    }

    private static double configured(net.minecraftforge.common.ForgeConfigSpec.DoubleValue value, double fallback) {
        return SalienceConfig.value(value, fallback);
    }
}
