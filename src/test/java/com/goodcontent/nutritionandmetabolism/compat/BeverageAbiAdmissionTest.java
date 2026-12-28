package com.goodcontent.nutritionandmetabolism.compat;

import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BeverageAbiAdmissionTest {
    @Test void onlyFullyAbsentOrCompleteIsSupportedAcrossAllResourceCombinations() {
        var expected = List.of("com/goodcontent/watercollection/PlantDrinks.class",
                "com/goodcontent/watercollection/api/BeverageEvents.class",
                "com/goodcontent/watercollection/api/BeverageEvents$Profile.class",
                "com/goodcontent/watercollection/api/BeverageEvents$Check.class",
                "com/goodcontent/watercollection/api/BeverageEvents$Sip.class");
        assertFalse(BeverageAbi.supportsTyped(path -> false));
        assertTrue(BeverageAbi.supportsTyped(expected::contains));
        for (int mask = 1; mask < (1 << expected.size()) - 1; mask++) {
            var present = new HashSet<String>();
            for (int i = 0; i < expected.size(); i++) if ((mask & (1 << i)) != 0) present.add(expected.get(i));
            assertThrows(IllegalStateException.class, () -> BeverageAbi.supportsTyped(present::contains), present::toString);
        }
    }
}
