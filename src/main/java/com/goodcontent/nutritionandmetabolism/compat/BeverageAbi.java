package com.goodcontent.nutritionandmetabolism.compat;

import java.util.function.Predicate;

/** Pure resource-level ABI admission, deliberately not reflective class loading or error recovery. */
public final class BeverageAbi {
    private BeverageAbi() {}
    private static final java.util.List<String> TYPED = java.util.List.of(
            "com/goodcontent/watercollection/PlantDrinks.class",
            "com/goodcontent/watercollection/api/BeverageEvents.class",
            "com/goodcontent/watercollection/api/BeverageEvents$Profile.class",
            "com/goodcontent/watercollection/api/BeverageEvents$Check.class",
            "com/goodcontent/watercollection/api/BeverageEvents$Sip.class");

    public static boolean supportsTyped(Predicate<String> hasResource) {
        var missing = TYPED.stream().filter(path -> !hasResource.test(path)).toList();
        if (missing.isEmpty()) return true;
        if (missing.size() == TYPED.size()) return false; // Explicit legacy ABI, not an exception fallback.
        throw new IllegalStateException("Partial Water Collection & Purification typed API; missing " + missing);
    }
}
