package com.goodcontent.nutritionandmetabolism.api;

import org.junit.jupiter.api.Test;
import com.goodcontent.nutritionandmetabolism.nutrition.ServingVectors;
import java.util.*;
import java.nio.file.*;
import static org.junit.jupiter.api.Assertions.*;

class CulinaryNutritionApiTest {
    @Test void absentProviderRetainsFallback() {
        var providers = new ServingProviders<Object, String, Integer>();
        assertTrue(providers.resolve(null, "vanilla").isEmpty());
    }
    @Test void duplicateAndLateRegistrationRejected() {
        var providers = new ServingProviders<Object, String, Integer>();
        providers.register("cooking", (p, s) -> Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> providers.register("cooking", (p, s) -> Optional.of(1)));
        providers.resolve(null, "food");
        assertThrows(IllegalStateException.class, () -> providers.register("late", (p, s) -> Optional.of(1)));
    }
    @Test void overlappingOwnersFailInsteadOfDoubleIntake() {
        var providers = new ServingProviders<Object, String, Integer>();
        providers.register("a", (p, s) -> Optional.of(1));
        providers.register("b", (p, s) -> Optional.of(2));
        assertThrows(IllegalStateException.class, () -> providers.resolve(null, "food"));
    }
    @Test void stackOwnsAdmissionAndOnlyItsProviderCanAdjustThePlayerDose() {
        var providers = new ServingProviders<Object, String, Integer>();
        providers.register("stack owner", (player, stack) -> stack.startsWith("managed")
                ? (player == null || !stack.endsWith("unavailable") ? Optional.of(player == null ? 1 : 2) : Optional.empty())
                : Optional.empty());
        providers.register("bad late claim", (player, stack) -> player == null ? Optional.empty() : Optional.of(999));
        assertTrue(providers.resolve(null, "ordinary").isEmpty());
        assertTrue(providers.resolve(new Object(), "ordinary").isEmpty());
        assertEquals(1, providers.resolve(null, "managed").orElseThrow());
        assertEquals(2, providers.resolve(new Object(), "managed").orElseThrow());
        assertEquals(1, providers.resolve(new Object(), "managed unavailable").orElseThrow());
    }
    @Test void resolvedProvenanceAndQualityAreNotRescaledOrMergedWithTags() {
        var base = new HashMap<>(Map.of("grains", .08)); // already canonical and divided by paid yield
        var adjusted = new HashMap<>(Map.of("grains", .104)); // Superb exactly once
        var serving = new CulinaryNutritionApi.Serving(new ServingVectors.CanonicalServing(base),
                new ServingVectors.CanonicalServing(adjusted), .02, .03);
        base.put("grains", .9); adjusted.put("grains", .9);
        assertEquals(.08, serving.unscaled().gains().get("grains"));
        assertEquals(.104, serving.adjusted().gains().get("grains"));
        assertEquals(.02, serving.sugar()); assertEquals(.03, serving.alcohol());
        assertThrows(UnsupportedOperationException.class, () -> serving.adjusted().gains().put("fats", 1D));
        assertThrows(IllegalArgumentException.class, () -> new ServingVectors.CanonicalServing(Map.of("carbs", .1)));
        assertThrows(IllegalArgumentException.class, () -> new CulinaryNutritionApi.Serving(
                new ServingVectors.CanonicalServing(Map.of()), new ServingVectors.CanonicalServing(Map.of()), Double.NaN, 0));
    }
    @Test void managedFinishDoesNotAutoCompleteAndCancellationNeverCallsComplete() throws Exception {
        String hooks = Files.readString(Path.of("src/main/java/com/goodcontent/nutritionandmetabolism/runtime/SalienceEvents.java"));
        assertFalse(hooks.contains("CulinaryNutritionApi.complete("));
        String api = Files.readString(Path.of("src/main/java/com/goodcontent/nutritionandmetabolism/api/CulinaryNutritionApi.java"));
        assertFalse(api.contains("@SubscribeEvent"));
        String commit = Files.readString(Path.of("src/main/java/com/goodcontent/nutritionandmetabolism/nutrition/CommittedDietIntake.java"));
        assertTrue(api.contains("CommittedDietIntake.commit(player, stack"));
        assertTrue(api.contains("CommittedDietIntake.commit(player, capturedPortion"));
        assertTrue(commit.contains("gains.forEach((group, gain) -> diet.setValue"));
        assertEquals(1, api.split("DietApi.getInstance", -1).length - 1); // only the explicit native placed-bite route
        assertFalse(commit.contains("DietApi.getInstance")); // no fallback/tag credit after provenance
        assertFalse(commit.contains("SpiceBridge.resolveUnits")); // no preview masquerades as paid dose
        assertTrue(api.contains("complete(ServerPlayer player, ItemStack stack, double paidSpiceUnits)"));
        assertEquals(2, api.split(java.util.regex.Pattern.quote("if (!eligible(player)) return false;"), -1).length - 1);
        assertTrue(api.indexOf("requireFoodValues(nativeHunger, nativeSaturation)") < api.indexOf("DietApi.getInstance"));
    }
    @Test void paidPortionRejectsInvalidDoseBeforeTrackerMutation() {
        var serving = new ServingVectors.CanonicalServing(Map.of("grains", .12));
        assertThrows(IllegalArgumentException.class, () -> new com.goodcontent.nutritionandmetabolism.nutrition.CommittedDietIntake.Portion(serving, Double.NaN, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new com.goodcontent.nutritionandmetabolism.nutrition.CommittedDietIntake.Portion(serving, -1, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new com.goodcontent.nutritionandmetabolism.nutrition.CommittedDietIntake.Portion(serving, 10001, 0, 0));
    }
    public static void main(String[] args) throws Exception {
        var tests = new CulinaryNutritionApiTest();
        tests.absentProviderRetainsFallback(); tests.duplicateAndLateRegistrationRejected();
        tests.overlappingOwnersFailInsteadOfDoubleIntake();
        tests.resolvedProvenanceAndQualityAreNotRescaledOrMergedWithTags();
        tests.managedFinishDoesNotAutoCompleteAndCancellationNeverCallsComplete();
        tests.paidPortionRejectsInvalidDoseBeforeTrackerMutation();
        System.out.println("CulinaryNutritionApiTest: 6 PASS (pure/provider and source-boundary; not native completion acceptance)");
    }
}
