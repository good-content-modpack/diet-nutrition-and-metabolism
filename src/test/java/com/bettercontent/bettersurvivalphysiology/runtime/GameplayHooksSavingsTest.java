package com.bettercontent.bettersurvivalphysiology.runtime;

import com.bettercontent.bettersurvivalphysiology.nutrition.NutritionSnapshot;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GameplayHooksSavingsTest {
    @Test void grainsConserveResourcesAndSugarAmplificationRemainsCapped() {
        assertEquals(.85, GameplayHooks.resourceSavings(new NutritionSnapshot(0, 0, 1, 0, 0, 1, 0, 0)), 1e-12);
        assertEquals(.25, GameplayHooks.resourceSavings(new NutritionSnapshot(0, 0, .5f, 0, 0)), 1e-12);
        assertEquals(0, GameplayHooks.resourceSavings(new NutritionSnapshot(0, 0, 0, 0, 0, 1, 0, 0)), 1e-12);
    }

    @Test void seasoningCannotSubstituteForGrainsOrDoubleTheGrainAward() {
        assertEquals(.25, GameplayHooks.resourceSavings(new NutritionSnapshot(0, 0, .5f, 0, 0, 0, 1, 0)), 1e-12);
        assertEquals(0, GameplayHooks.resourceSavings(new NutritionSnapshot(0, 1, 0, 0, 0, 0, 1, 0)), 1e-12);
    }
}
