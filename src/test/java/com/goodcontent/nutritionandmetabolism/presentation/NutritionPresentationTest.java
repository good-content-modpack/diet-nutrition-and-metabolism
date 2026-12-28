package com.goodcontent.nutritionandmetabolism.presentation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class NutritionPresentationTest {
    @Test
    void tiersUseFourProgressionMilestones() {
        assertEquals(NutritionTier.BUILDING, NutritionTier.of(.19));
        assertEquals(NutritionTier.FIRST, NutritionTier.of(.20));
        assertEquals(NutritionTier.SECOND, NutritionTier.of(.40));
        assertEquals(NutritionTier.THIRD, NutritionTier.of(.60));
        assertEquals(NutritionTier.FOURTH, NutritionTier.of(.80));
    }

    @Test
    void upperBandCountdownReflectsTheActiveSugarLoad() {
        assertTrue(NutritionEstimates.nutrientSeconds(.95, .80, .70)
                < NutritionEstimates.nutrientSeconds(.95, .80, 0.0));
        assertEquals(-1, NutritionEstimates.nutrientSeconds(.70, .40, 0.0));
    }

    @Test void standaloneForecastFollowsNativeDecayedSugarAndFloatDrain() {
        var state = new com.goodcontent.nutritionandmetabolism.metabolism.MetabolicState();
        state.sugar = 1;
        float nutrient = 1;
        int elapsed = 0;
        while (nutrient >= .80 && elapsed < 500) {
            for (int j = 0; j < 20; j++) state.tickEffects();
            nutrient = com.goodcontent.nutritionandmetabolism.nutrition.NutritionDrain.next(nutrient, .80, state.sugar);
            elapsed++;
        }
        assertTrue(elapsed > 50 && elapsed < 500);
        assertEquals(elapsed, NutritionEstimates.nutrientSeconds(1, .80, 1));
    }

    @Test void tickPathOnlyComputesFlags() throws Exception {
        var state = new com.goodcontent.nutritionandmetabolism.metabolism.MetabolicState();
        var n = new com.goodcontent.nutritionandmetabolism.nutrition.NutritionSnapshot(1, 0, 1, 0, 1, 0, 0, .4f);
        int flags = PresentationSnapshot.flags(n, state, 100, 1);
        assertTrue(PresentationFlags.has(flags, PresentationFlags.ENDURANCE_READY));
        assertTrue(PresentationFlags.has(flags, PresentationFlags.CONTROL_IMPAIRED));
        state.blackout = true;
        assertTrue(PresentationFlags.has(PresentationSnapshot.flags(n, state, 100, 1), PresentationFlags.CONTROL_BLACKOUT));
        var source = java.nio.file.Files.readString(java.nio.file.Path.of("src/main/java/com/goodcontent/nutritionandmetabolism/runtime/SalienceEvents.java"));
        assertTrue(source.contains("PresentationSnapshot.flags(player, nutrition, state)"));
        assertTrue(!source.contains("PresentationSnapshot.create("));
    }

    @Test
    void aspectOrderAndDietIdentitiesAreExact() {
        assertEquals(5, AspectIdentity.values().length);
        assertEquals(AspectIdentity.POWER, AspectIdentity.fromGroupName("diet:PROTEINS"));
        assertEquals(AspectIdentity.MOTION, AspectIdentity.fromGroupName("Fruits"));
        assertEquals(AspectIdentity.ENDURANCE, AspectIdentity.fromGroupName("diet:grains"));
        assertEquals(AspectIdentity.RENEWAL, AspectIdentity.fromGroupName("vegetables"));
        assertEquals(AspectIdentity.CONTROL, AspectIdentity.fromGroupName("dairy"));
        for (String retired : new String[]{"earth", "carbs", "spice", "alcohol", "sugars"})
            assertNull(AspectIdentity.fromGroupName("diet:" + retired), "Retired source cannot masquerade as native group");
        assertEquals("Grains", AspectIdentity.ENDURANCE.displayName);
        assertArrayEquals(new int[]{0xFF4055, 0xE0B01F, 0x52606A, 0x6CCAF0, 0x8E5BB7},
                java.util.Arrays.stream(AspectIdentity.values()).mapToInt(aspect -> aspect.color).toArray());
        assertArrayEquals(new int[]{0, 3, 5, 4, 7},
                java.util.Arrays.stream(AspectIdentity.values()).mapToInt(aspect -> aspect.icon).toArray());
    }
}
