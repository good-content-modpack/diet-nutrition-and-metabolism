package com.bettercontent.bettersurvivalphysiology.metabolism;

import com.bettercontent.bettersurvivalphysiology.nutrition.NativeDietRoster;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DietMetabolicGroupsTest {
    @Test
    void exactlyFiveCanonicalGroupsAreAuthoredWithoutGenericEffects() throws Exception {
        var suite = json("/data/diet/diet/suites/builtin.json");
        Set<String> groups = new HashSet<>();
        suite.getAsJsonArray("groups").forEach(group -> groups.add(group.getAsString()));
        assertEquals(NativeDietRoster.GROUPS, groups);
        assertTrue(suite.getAsJsonArray("effects").isEmpty());
        String[] ordered = {"proteins", "fruits", "grains", "vegetables", "dairy"};
        for (int index = 0; index < ordered.length; index++) {
            var definition = json("/data/diet/diet/groups/" + ordered[index] + ".json");
            assertEquals(index, definition.get("order").getAsInt());
            assertEquals(0.0, definition.get("default_value").getAsDouble());
            assertEquals(1.0, definition.get("decay_multiplier").getAsDouble(), "All five groups decay normally");
        }
        assertEquals("minecraft:milk_bucket", json("/data/diet/diet/groups/dairy.json")
                .get("icon").getAsString());
    }

    @Test
    void dietFoodTagsCoverEveryConfiguredDrinkAndSugarProfile() throws Exception {
        var drinks = json("/data/diet/tags/items/alcohol.json").getAsJsonArray("values");
        Set<String> tagged = new HashSet<>();
        drinks.forEach(item -> {
            assertFalse(item.getAsJsonObject().get("required").getAsBoolean());
            tagged.add(item.getAsJsonObject().get("id").getAsString());
        });
        assertEquals(AlcoholProfiles.all().keySet(), tagged);

        var sugars = json("/data/diet/tags/items/sugars.json").getAsJsonArray("values");
        Set<String> included = new HashSet<>();
        sugars.forEach(item -> included.add(item.getAsString()));
        assertTrue(included.contains("#better_survival_physiology:sugar_medium"));
        assertTrue(included.contains("#better_survival_physiology:sugar_high"));
        for (String id : Set.of("spice", "alcohol", "carbs"))
            assertFalse(NativeDietRoster.GROUPS.contains(id));
    }

    private com.google.gson.JsonObject json(String path) throws Exception {
        try (var stream = getClass().getResourceAsStream(path)) {
            assertNotNull(stream, path);
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
}
