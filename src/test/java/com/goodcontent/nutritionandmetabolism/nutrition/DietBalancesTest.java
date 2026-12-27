package com.goodcontent.nutritionandmetabolism.nutrition;

import org.junit.jupiter.api.Test;
import java.util.HashMap;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class DietBalancesTest {
    @Test void oneInvalidNativeDeltaRejectsTheResultWithoutFilteringItsSiblings() {
        var deltas = new HashMap<>(Map.of("proteins", .2f, "grains", -.4f));
        assertTrue(DietBalances.finiteAward(deltas));
        for (Float bad : new Float[]{Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY, null}) {
            deltas.put("fruits", bad);
            assertFalse(DietBalances.finiteAward(deltas));
            assertEquals(.2f, deltas.get("proteins"));
            assertEquals(-.4f, deltas.get("grains"));
        }
    }

    @Test void repairsOnlyTheCorruptGroupsAndDoesNotInventMissingGroups() {
        var map = new HashMap<>(Map.of("proteins", .75f, "fruits", Float.NaN, "grains", 1.25f,
                "vegetables", Float.NEGATIVE_INFINITY));
        var written = new HashMap<String, Float>();
        assertTrue(DietBalances.repair(map, written::put));
        assertEquals(Map.of("fruits", 0f, "grains", 1f, "vegetables", 0f), written);
        assertEquals(.75f, map.get("proteins"));
        map.putAll(written);
        assertFalse(DietBalances.repair(map, (key, value) -> fail("Rewrote valid balance " + key)));
        var view = DietBridge.snapshot(map::get, .25f, 0, .5f);
        assertEquals(new NutritionSnapshot(.75f, 0, 1, 0, 0, .25f, 0, .5f), view);
    }
}
