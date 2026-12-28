package com.goodcontent.nutritionandmetabolism.metabolism;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

@Tag("hud-source-contract")
final class HudNectarSourceContractTest {
    @Test void tooltipUsesTheSameResolvedServingAsConsumption() throws Exception {
        String source = System.getProperty("salience.hudTooltipSource");
        assertNotNull(source, "Set -PhudTooltipSource to the maintained HUD's ClientSalienceEvents.java");
        assertTrue(Files.readString(Path.of(source)).contains("ConsumableProfiles.servingSugar(event.getItemStack(), gains)"));
    }
}
