package com.goodcontent.nutritionandmetabolism.nutrition;

import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CommittedDietHistoryTest {
    @Test void onlyExplicitNullSkipsHistoryAndUnknownItemsAreRejected() {
        assertNull(CommittedDietIntake.resolveHistoryItem(null, unused -> { throw new AssertionError("No lookup"); }));
        var known = new ResourceLocation("test:serving");
        assertEquals("resolved", CommittedDietIntake.resolveHistoryItem(known, id -> id.equals(known) ? Optional.of("resolved") : Optional.empty()));
        assertThrows(IllegalArgumentException.class, () -> CommittedDietIntake.resolveHistoryItem(
                new ResourceLocation("test:missing"), id -> Optional.empty()));
    }
}
