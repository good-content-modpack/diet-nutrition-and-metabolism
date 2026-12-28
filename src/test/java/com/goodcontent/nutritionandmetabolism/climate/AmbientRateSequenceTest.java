package com.goodcontent.nutritionandmetabolism.climate;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AmbientRateSequenceTest {
    private static void valid(AmbientRateSeam.Frame frame) {
        frame.accept(0, 1, 1);
        frame.accept(1, 1, 2);
        frame.accept(2, 1, 3);
    }

    @Test void malformedFirstSampleLatchesUntilNextTick() {
        var frame = new AmbientRateSeam.Frame();
        frame.reset(20);
        frame.accept(1, 1, 2);
        valid(frame);
        assertFalse(frame.safe);
        frame.reset(21);
        frame.accept(0, 1, Double.NaN);
        valid(frame);
        assertFalse(frame.safe);
        frame.reset(22);
        valid(frame);
        assertTrue(frame.safe && frame.complete);
        assertEquals(1, frame.ambient);
        assertEquals(3, frame.previous);
    }

    @Test void onlyExactNativeWaterClassIsThePermittedLateAddition() throws java.io.IOException {
        String seam = java.nio.file.Files.readString(java.nio.file.Path.of(
                "src/main/java/com/goodcontent/nutritionandmetabolism/climate/AmbientRateSeam.java"));
        assertTrue(seam.contains("return type == WaterTempModifier.class"));
        assertFalse(seam.contains("instanceof WaterTempModifier"));
    }
}
