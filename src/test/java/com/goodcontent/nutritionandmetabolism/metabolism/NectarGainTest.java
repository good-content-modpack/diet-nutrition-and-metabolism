package com.goodcontent.nutritionandmetabolism.metabolism;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class NectarGainTest {
    @Test
    void capsAtHalfTheSmallestLastingGainWithoutIncreasingTheBase() {
        assertEquals(0, NectarGain.capped(0, Map.of("fruits", .04)));
        assertEquals(.02, NectarGain.capped(.06, Map.of("fruits", .04)));
        assertEquals(.02, NectarGain.capped(.22, Map.of("proteins", .10, "fruits", .04)));
        assertEquals(.01, NectarGain.capped(.01, Map.of("fruits", .04)));
        for (String group : new String[]{"proteins", "fruits", "vegetables", "grains", "dairy"})
            assertEquals(.02, NectarGain.capped(.34, Map.of(group, .04)), group);
    }

    @Test
    void ignoresNonLastingAndInvalidGainsButPreservesPureNectar() {
        assertEquals(.22, NectarGain.capped(.22, Map.of()));
        assertEquals(.22, NectarGain.capped(.22, Map.of("sugars", .001, "alcohol", .001,
                "unknown", .001, "proteins", -1.0, "grains", 0.0, "fruits", Double.NaN,
                "dairy", Double.POSITIVE_INFINITY, "vegetables", Double.NEGATIVE_INFINITY)));
        assertEquals(.000005, NectarGain.capped(.06, Map.of("fruits", .00001)));
        assertEquals(.06, NectarGain.capped(.06, Map.of("carbs", .00001)),
                "Legacy source labels cannot masquerade as a native potential serving");
        assertEquals(0, NectarGain.capped(Double.NaN, Map.of("fruits", .04)));
    }

    @Test
    void allDeliveryPathsUseResolvedServingAndPaidSipsDoNotRecalculate() throws Exception {
        Path root = Path.of("src/main/java/com/goodcontent/nutritionandmetabolism");
        String profiles = Files.readString(root.resolve("metabolism/ConsumableProfiles.java"));
        assertTrue(profiles.contains("NectarGain.capped(baseSugar(stack), dietGains)"));
        assertTrue(profiles.contains(".map(gains -> servingSugar(stack, gains)).orElse(0.0)"));
        assertTrue(profiles.contains("LOGGER.error("));
        String finish = Files.readString(root.resolve("runtime/SalienceEvents.java"));
        assertTrue(finish.contains("state.consume(ConsumableProfiles.servingSugar(player, stack) * fraction"));
        assertTrue(finish.contains("Items.CAKE) ? 1.0 / 7 : 1"));
        String tooltip = Files.readString(Path.of("../auto-fading-survival-hud/src/main/java/com/goodcontent/autofadingsurvivalhud/client/physiology/ClientSalienceEvents.java"));
        assertTrue(tooltip.contains("ConsumableProfiles.servingSugar(event.getItemStack(), gains)"));
        String beverage = Files.readString(Path.of("../thirst-was-taken-water-collection-and-purification/src/main/java/com/goodcontent/watercollection/integration/PhysiologyBeverages.java"));
        assertTrue(beverage.contains("ConsumableProfiles.servingSugar(stack, serving)"));
        assertFalse(beverage.contains("gains.putDouble(\"carbs\""));
        String sip = beverage.substring(beverage.indexOf("public static void sip("));
        assertFalse(sip.contains("servingSugar"));
        assertEquals(1, sip.split(java.util.regex.Pattern.quote("BeverageNutrition.award(nutrition.getDouble(SUGAR), event.from(), event.to())"), -1).length - 1,
                "Paid juice releases captured sugar once");
        assertFalse(profiles.contains("getValue("), "Potential serving calculation must not read current nutrition capacity");
    }
}
