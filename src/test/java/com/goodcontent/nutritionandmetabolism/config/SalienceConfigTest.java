package com.goodcontent.nutritionandmetabolism.config;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class SalienceConfigTest {
    @Test void alcoholConfigUsesExplicitCanonicalKeysWithoutDependingOnInstalledMods() {
        for (String invalid : new String[]{"mod:beer =0.2", "mod:beer:extra=0.2", "mod:=0.2", ":beer=0.2", "beer=0.2",
                "mod:beer=NaN", "mod:beer=1.01", "mod:beer=0"}) {
            assertFalse(SalienceConfig.validAlcoholEntry(invalid), invalid);
        }
        assertTrue(SalienceConfig.validAlcoholEntry("optional_provider:aging/beer=0.2"));
        assertTrue(SalienceConfig.validAlcoholEntry("minecraft:apple=1.0"));
    }
}
