package com.goodcontent.nutritionandmetabolism.metabolism;

import com.goodcontent.nutritionandmetabolism.config.SalienceConfig;

import java.util.Map;

public final class AlcoholProfiles {
    private AlcoholProfiles() {}

    public static double potency(String itemId) {
        return com.goodcontent.nutritionandmetabolism.api.BeverageProfiles.alcoholPotency(itemId);
    }

    public static Map<String, Double> all() {
        return SalienceConfig.alcoholPotencies();
    }
}
