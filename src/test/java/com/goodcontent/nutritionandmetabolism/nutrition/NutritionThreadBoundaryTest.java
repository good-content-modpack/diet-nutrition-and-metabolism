package com.goodcontent.nutritionandmetabolism.nutrition;

import com.goodcontent.nutritionandmetabolism.api.event.NutritionEpisodeEvent;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class NutritionThreadBoundaryTest {
    @Test void recoveringWithARestoredUnpublishedTokenClearsItWithoutEmittingAnEpisode() {
        var tag = new net.minecraft.nbt.CompoundTag();
        tag.putString("nutrition_thread_token", "episode:one");
        var state = com.goodcontent.nutritionandmetabolism.metabolism.MetabolicState.load(tag);
        assertNull(NutritionThreadBoundary.settleRecoveryToken(state));
        assertEquals("", state.nutritionThreadToken);
        assertFalse(state.nutritionWarningPublished);
        state.nutritionThreadToken = "episode:two";
        state.nutritionWarningPublished = true;
        assertEquals("episode:two", NutritionThreadBoundary.settleRecoveryToken(state));
        assertNull(NutritionThreadBoundary.settleRecoveryToken(state));
    }
    @Test void aResumedWarningKeepsItsTokenButANewEpisodeNeverReusesIt() {
        var id = java.util.UUID.fromString("98dad244-de46-4e91-b92e-d28a2757596b");
        var state = new com.goodcontent.nutritionandmetabolism.metabolism.MetabolicState();
        NutritionThreadBoundary.openWarning(state, id);
        state.nutritionWarningPublished = true;
        String first = state.nutritionThreadToken;
        var restored = com.goodcontent.nutritionandmetabolism.metabolism.MetabolicState.load(state.save());
        NutritionThreadBoundary.openWarning(restored, id);
        assertEquals(first, restored.nutritionThreadToken);
        assertEquals(first, NutritionThreadBoundary.settleRecoveryToken(restored));
        NutritionThreadBoundary.openWarning(restored, id);
        assertFalse(restored.nutritionThreadToken.equals(first));
        assertFalse(restored.nutritionWarningPublished);
    }
    private static final double ORDINARY = 0.50;

    @Test
    void anyLowNourishingGroupMakesNutritionLow() {
        NutritionSnapshot lowVegetables = new NutritionSnapshot(.75f, .75f, .75f, .49f, 1f);
        assertTrue(NutritionThreadBoundary.isNutritionLow(lowVegetables, ORDINARY));
        assertFalse(NutritionThreadBoundary.isBalanced(lowVegetables, ORDINARY));
    }

    @Test
    void allFiveNourishingGroupsAtThresholdQualifyWithZeroAlcohol() {
        NutritionSnapshot boundary = new NutritionSnapshot(.50f, .50f, .50f, .50f, .50f);
        assertFalse(NutritionThreadBoundary.isBalanced(new NutritionSnapshot(.5f,.5f,.5f,.5f,0,1,1,1), ORDINARY));
        assertFalse(NutritionThreadBoundary.isNutritionLow(boundary, ORDINARY));
        assertTrue(NutritionThreadBoundary.isBalanced(boundary, ORDINARY));
        assertTrue(NutritionThreadBoundary.isBalanced(new NutritionSnapshot(.50f, .50f, .50f, .50f, 1f), ORDINARY));
    }

    @Test
    void recoveryCrossesFromLowToFiveBalancedWithoutRequiringAlcohol() {
        NutritionSnapshot low = new NutritionSnapshot(.75f, .75f, .75f, .49f, .50f);
        NutritionSnapshot balanced = new NutritionSnapshot(.75f, .75f, .75f, .50f, .50f);
        assertTrue(NutritionThreadBoundary.isQualifyingRecovery(low, balanced, ORDINARY));
        assertFalse(NutritionThreadBoundary.isQualifyingRecovery(balanced, balanced, ORDINARY));
        assertFalse(NutritionThreadBoundary.isQualifyingRecovery(low, low, ORDINARY));
        assertFalse(NutritionThreadBoundary.isQualifyingRecovery(balanced,
                new NutritionSnapshot(.75f, .75f, .75f, .50f, 1f), ORDINARY));
    }

    @Test
    void providerEventExposesBothDomainBoundaries() {
        assertTrue(java.util.Set.of(NutritionEpisodeEvent.Kind.values()).containsAll(
                java.util.Set.of(NutritionEpisodeEvent.Kind.WARNING, NutritionEpisodeEvent.Kind.RECOVERED)));
    }
}
