package com.goodcontent.nutritionandmetabolism.nutrition;

import com.goodcontent.nutritionandmetabolism.metabolism.MetabolicState;
import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

final class ServingVectorsTest {
    @Test void nativeGroupsStayDistinctAndDairyConservesItsDose() {
        var source = Map.of("proteins", .04, "grains", .02, "fruits", .03, "vegetables", .05, "dairy", .10);
        var serving = new ServingVectors.CanonicalServing(source);
        assertEquals(NativeDietRoster.GROUPS, serving.gains().keySet());
        assertEquals(source, serving.gains());
        assertEquals(Map.of("dairy", .06), ServingVectors.milk().gains());
    }

    @Test void paidEffectsCannotChangeFoodGroupsAndExpireAfterSaveLoad() {
        var fruit = new ServingVectors.CanonicalServing(Map.of("fruits", .01));
        var portion = new CommittedDietIntake.Portion(fruit, 1, .03, .04);
        assertEquals(Map.of("fruits", .01), portion.nutrients().gains());
        var state = new MetabolicState();
        state.consume(portion.sugar(), .2, portion.alcohol());
        state = MetabolicState.load(state.save());
        assertEquals(.03f, state.sugar);
        assertEquals(.2f, state.spice);
        assertEquals(.04f, state.alcohol);
        state.tickEffects();
        assertTrue(state.sugar < .03f && state.spice < .2f && state.alcohol < .04f);
        for (int tick = 0; tick < 48000; tick++) state.tickEffects();
        assertEquals(0, state.sugar + state.alcohol + state.spice);
    }

    @Test void obsoleteKeysAndInvalidAmountsNeverReachTheCanonicalTracker() {
        var nullGroup = new java.util.HashMap<String, Double>();
        nullGroup.put(null, .1);
        assertThrows(IllegalArgumentException.class, () -> new ServingVectors.CanonicalServing(nullGroup));
        for (String id : new String[]{"carbs", "sugar", "sugars", "spice", "alcohol"})
            assertThrows(IllegalArgumentException.class, () -> new ServingVectors.CanonicalServing(Map.of(id, .1)));
        for (double invalid : new double[]{-1, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class, () -> new ServingVectors.CanonicalServing(Map.of("dairy", invalid)));
            assertThrows(IllegalArgumentException.class, () -> new CommittedDietIntake.Portion(ServingVectors.milk(), 0, invalid, 0));
            assertThrows(IllegalArgumentException.class, () -> new CommittedDietIntake.Portion(ServingVectors.milk(), 0, 0, invalid));
        }
    }
}
