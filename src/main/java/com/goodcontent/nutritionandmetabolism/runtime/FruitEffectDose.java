package com.goodcontent.nutritionandmetabolism.runtime;

/** Normalize only the detached native incoming serving effect, never an already active effect. */
public record FruitEffectDose(boolean suppressed, int duration, int amplifier) {
    public static FruitEffectDose limit(String id, boolean beneficial, int duration, int amplifier) {
        if (id.equals("fruitsdelight:cycling") || id.equals("fruitsdelight:digesting") || id.equals("minecraft:health_boost"))
            return new FruitEffectDose(true, duration, amplifier);
        if (beneficial && id.startsWith("minecraft:"))
            return new FruitEffectDose(false, duration < 0 ? 1200 : Math.min(duration, 1200), 0);
        return new FruitEffectDose(false, duration, amplifier);
    }
}
