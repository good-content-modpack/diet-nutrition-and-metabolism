package com.goodcontent.nutritionandmetabolism.metabolism;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ServingLookupTest {
    @Test void failedProviderLookupIsNotAnIntentionalEmptyGainMap() {
        var failed = new AtomicInteger();
        var empty = ServingLookup.resolve(() -> Map.<String, Double>of(), error -> failed.incrementAndGet());
        assertEquals(.22, empty.map(gains -> NectarGain.capped(.22, gains)).orElse(0.0));
        var thrown = ServingLookup.<Map<String, Double>>resolve(() -> { throw new IllegalStateException(); }, error -> failed.incrementAndGet());
        assertEquals(0., thrown.map(gains -> NectarGain.capped(.22, gains)).orElse(0.0));
        assertTrue(ServingLookup.resolve(() -> null, error -> failed.incrementAndGet()).isEmpty());
        assertEquals(2, failed.get());
    }
}
