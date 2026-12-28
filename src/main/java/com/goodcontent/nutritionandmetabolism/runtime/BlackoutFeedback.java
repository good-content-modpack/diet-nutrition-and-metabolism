package com.goodcontent.nutritionandmetabolism.runtime;

import com.goodcontent.nutritionandmetabolism.metabolism.MetabolicState;
import com.goodcontent.nutritionandmetabolism.presentation.PresentationFlags;

/** A native/provider callback and the next tick share one transient blackout cue. */
final class BlackoutFeedback {
    private static final int CUE_BEFORE_SYNC = 1 << 30;
    private static final int CUE_BEFORE_FIRST_SYNC = Integer.MIN_VALUE;
    private BlackoutFeedback() {}

    static boolean claim(MetabolicState state) {
        int previous = state.lastPresentationFlags;
        if (!state.blackout || previous == CUE_BEFORE_FIRST_SYNC
                || (previous >= 0 && (previous & (CUE_BEFORE_SYNC | PresentationFlags.CONTROL_BLACKOUT)) != 0)) return false;
        // Do not set the presentation bit prematurely: the next tick must still sync the transition.
        state.lastPresentationFlags = previous < 0 ? CUE_BEFORE_FIRST_SYNC : previous | CUE_BEFORE_SYNC;
        return true;
    }

    static boolean presentationChanged(int previous, int current) {
        return previous < 0 || (previous & ~CUE_BEFORE_SYNC) != current;
    }
}
