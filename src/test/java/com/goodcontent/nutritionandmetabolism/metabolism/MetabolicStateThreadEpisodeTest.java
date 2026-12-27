package com.goodcontent.nutritionandmetabolism.metabolism;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class MetabolicStateThreadEpisodeTest {
    @Test
    void nutritionEpisodeTokenSurvivesStatePersistence() {
        MetabolicState state = new MetabolicState();
        state.nutritionThreadToken = "player:nutrition:120";
        state.nutritionWarningPublished = true;

        MetabolicState restored = MetabolicState.load(state.save());
        assertEquals(state.nutritionThreadToken, restored.nutritionThreadToken);
        assertTrue(restored.nutritionWarningPublished);
    }

    @Test
    void corruptSavedStrengthsAreRepairedIndependentlyWithoutRelaxingNewDoseAdmission() {
        var tag = new net.minecraft.nbt.CompoundTag();
        tag.putFloat("rush", .25f);
        tag.putFloat("heat", Float.NaN);
        tag.putFloat("intoxication", 1.4f);
        tag.putInt("heavy_blow_cd", 120);
        MetabolicState repaired = MetabolicState.load(tag);
        assertEquals(.25f, repaired.sugar);
        assertEquals(0f, repaired.spice);
        assertEquals(1f, repaired.alcohol);
        assertEquals(120, repaired.heavyBlowCooldown);
        tag.putFloat("rush", -.1f);
        tag.putFloat("heat", .8f);
        tag.putFloat("intoxication", Float.POSITIVE_INFINITY);
        var second = MetabolicState.load(tag);
        assertEquals(0f, second.sugar);
        assertEquals(.8f, second.spice);
        assertEquals(0f, MetabolicState.load(second.save()).alcohol);
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> second.consume(0, 0, Double.NaN));
    }

    @Test
    void invalidNutritionEpisodeTokenIsNotLoaded() {
        MetabolicState state = new MetabolicState();
        state.nutritionThreadToken = "bad token with spaces";
        state.nutritionWarningPublished = true;

        MetabolicState restored = MetabolicState.load(state.save());
        assertEquals("", restored.nutritionThreadToken);
        assertFalse(restored.nutritionWarningPublished);
    }
}
