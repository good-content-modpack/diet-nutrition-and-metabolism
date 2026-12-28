package com.goodcontent.nutritionandmetabolism.runtime;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FruitAndMiningTest {
    @Test void sharedMiningPolicyPreservesCorrectToolAndBlackoutRules() {
        assertEquals(2, MiningSpeed.apply(2, false, 1, 0, 0, 0, false));
        assertTrue(MiningSpeed.apply(2, true, 1, 0, 0, 0, false) > 2);
        assertTrue(MiningSpeed.apply(2, true, 0, 0, 0, .7, false) < 2);
        assertEquals(0, MiningSpeed.apply(2, true, 1, 1, 1, 1, true));
    }

    @Test void onlyTheIncomingNativeFoodDoseIsCappedAndNoTimerWaitsForLogout() throws Exception {
        assertEquals(new FruitEffectDose(false, 1200, 0), FruitEffectDose.limit("minecraft:speed", true, 3600, 1));
        assertEquals(new FruitEffectDose(false, 1200, 0), FruitEffectDose.limit("minecraft:speed", true, -1, 0));
        assertEquals(new FruitEffectDose(false, 200, 2), FruitEffectDose.limit("minecraft:poison", false, 200, 2));
        assertTrue(FruitEffectDose.limit("minecraft:health_boost", true, 3600, 1).suppressed());
        var root = Path.of("src/main/java/com/goodcontent/nutritionandmetabolism");
        var mixin = Files.readString(root.resolve("mixin/FruitFoodEffectMixin.java"));
        assertTrue(mixin.contains("@Redirect(method = \"addEatEffect\""));
        assertTrue(mixin.contains("target.addEffect(incoming)"));
        assertFalse(mixin.contains("getActiveEffects()") || mixin.contains("removeEffect("));
        assertFalse(Files.readString(root.resolve("runtime/SalienceEvents.java")).contains("PENDING_FRUIT_EFFECTS"));
    }
}
