package com.goodcontent.nutritionandmetabolism.nutrition;

import org.junit.jupiter.api.Test;

import java.util.HashMap;

import static org.junit.jupiter.api.Assertions.*;

class DietBridgeTest {
    @Test void missingTrackerDoesNotEraseIndependentMetabolicState() {
        var result = DietBridge.snapshot(null, .3f, .5f, .8f);
        assertEquals(new NutritionSnapshot(0, 0, 0, 0, 0, .3f, .5f, .8f), result);
    }

    @Test void inactiveTrackerIsNotReadDrainedOrSynced() {
        assertFalse(DietBridge.drainUpperBand(false, group -> fail("Read from inactive tracker"),
                (group, value) -> fail("Wrote to inactive tracker"), () -> fail("Synced inactive tracker"), .4, 0));
    }

    @Test void activeTrackerStillDrainsEligibleGroupsAndSyncsOnce() {
        var values = new HashMap<String, Float>();
        values.put("proteins", .9f);
        values.put("dairy", .2f);
        int[] syncs = {0};
        assertTrue(DietBridge.drainUpperBand(true, group -> values.getOrDefault(group, 0f), values::put,
                () -> syncs[0]++, .4, 0));
        assertEquals(NutritionDrain.next(.9f, .4, 0), values.get("proteins"));
        assertEquals(.2f, values.get("dairy"));
        assertEquals(1, syncs[0]);
    }
}
