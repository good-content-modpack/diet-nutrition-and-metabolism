package com.goodcontent.nutritionandmetabolism.runtime;

import com.goodcontent.nutritionandmetabolism.metabolism.MetabolicState;
import com.goodcontent.nutritionandmetabolism.presentation.PresentationFlags;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class MealFeedbackBoundaryTest {
    @Test void paidPortionAlwaysRequestsOneSyncEvenBelowFeedbackEpsilon() {
        assertTrue(SalienceEvents.mealSyncNeeded(true, false, false, false, false));
        assertTrue(SalienceEvents.mealSyncNeeded(true, true, true, true, true));
        assertTrue(SalienceEvents.mealSyncNeeded(false, true, false, false, false));
        assertFalse(SalienceEvents.mealSyncNeeded(false, false, false, false, false));
    }

    @Test void callbacksAndNextTickShareOneCueWithoutHidingTheStateTransition() {
        var state = new MetabolicState();
        int blackout = PresentationFlags.CONTROL_BLACKOUT;
        state.lastPresentationFlags = 0;
        assertFalse(BlackoutFeedback.claim(state));
        state.blackout = true;
        assertTrue(BlackoutFeedback.claim(state));
        assertFalse(BlackoutFeedback.claim(state));
        assertTrue(BlackoutFeedback.presentationChanged(state.lastPresentationFlags, blackout));
        state.lastPresentationFlags = blackout; // Normal presentation tick.
        assertFalse(BlackoutFeedback.claim(state));
        state.blackout = false;
        assertTrue(BlackoutFeedback.presentationChanged(state.lastPresentationFlags, 0));
        state.lastPresentationFlags = 0;
        state.blackout = true;
        assertTrue(BlackoutFeedback.claim(state));
    }
}
