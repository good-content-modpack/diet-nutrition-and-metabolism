package com.goodcontent.nutritionandmetabolism.api;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import com.goodcontent.nutritionandmetabolism.config.SalienceConfig;
import com.goodcontent.nutritionandmetabolism.metabolism.MetabolicMath;
import com.goodcontent.nutritionandmetabolism.metabolism.MetabolicState;
import com.goodcontent.nutritionandmetabolism.nutrition.NutritionSnapshot;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import static com.goodcontent.nutritionandmetabolism.metabolism.NutritionEffects.activateReserve;
import java.util.function.Predicate;
import static org.junit.jupiter.api.Assertions.*;

class SpiceEffectsTest {
    @Test void paidDoseValidationPrecedesTheZeroNoOp() {
        for (double bad : new double[]{-.001, Double.NEGATIVE_INFINITY, Double.NaN, 10000.1}) {
            assertThrows(IllegalArgumentException.class, () -> SpiceEffects.dietGain(bad));
            assertThrows(IllegalArgumentException.class, () -> SpiceEffects.applyCompletedUnits(null, bad));
        }
        assertDoesNotThrow(() -> SpiceEffects.applyCompletedUnits(null, 0));
    }
    @Test void pendingOwnersDeliverOnceEvenWhenWaterRegistersBeforeSpice() {
        ResourceLocation water = new ResourceLocation("water_collection", "profile");
        ResourceLocation cooking = new ResourceLocation("better_cooking", "food");
        List<ResourceLocation> delivered = new ArrayList<>();
        SpiceEffects.registerExternalCompletionOwner(water, stack -> false);
        assertThrows(IllegalArgumentException.class,
                () -> SpiceEffects.registerExternalCompletionOwner(water, stack -> false));
        SpiceEffects.register(new ResourceLocation("spices_and_seasoning", "runtime"), new SpiceEffects.Provider() {
            public double resolveUnits(Player player, ItemStack stack) { return .5; }
            public double dietGain(double units) { return .2 * units; }
            public SpiceEffects.Terms terms(double level, double amp) {
                return new SpiceEffects.Terms(.4 * level, .2 * level, .4, .2, 4, 8);
            }
            public boolean isConsumption(DamageSource source) { return false; }
            public void applyCompletedUnits(Player player, double units) { assertEquals(.5, units); }
            public void registerExternalCompletionOwner(ResourceLocation owner, Predicate<ItemStack> predicate) {
                delivered.add(owner);
            }
        });
        SpiceEffects.registerExternalCompletionOwner(cooking, stack -> false);
        assertEquals(List.of(water, cooking), delivered);
        assertEquals(.1, SpiceEffects.dietGain(.5), 1e-12);
        assertEquals(.2, SpiceEffects.terms(.5, 1).mining(), 1e-12);
        assertEquals(.1, SpiceEffects.terms(.5, 1).movement(), 1e-12);
        var presentState = new MetabolicState();
        presentState.consume(0, 1, 0);
        assertFalse(activateReserve(presentState, 0, 0, 1, false, false), "Heat cannot unlock reserve");
        assertTrue(activateReserve(presentState, 1, 0, 1, false, false));
        assertFalse(activateReserve(presentState, 1, 0, 1, false, false), "No double activation with provider");
        assertThrows(IllegalArgumentException.class, () -> SpiceEffects.dietGain(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> SpiceEffects.dietGain(-1));
        assertThrows(IllegalArgumentException.class, () -> new SpiceEffects.Terms(0, -1, 0, 0, 0, 0));
        assertThrows(IllegalStateException.class,
                () -> SpiceEffects.register(new ResourceLocation("duplicate", "runtime"), nullProvider()));
    }
    @Test void absentProviderPreservesGrainReserveTriggerDurationAndCooldown() {
        float threshold = (float) SalienceConfig.FOURTH;
        var eligible = new NutritionSnapshot(0, 0, threshold, 0, 0, 1, 0, 0);
        var below = new NutritionSnapshot(0, 1, Math.nextDown(threshold), 0, 0);
        assertFalse(activateReserve(new MetabolicState(), below.grains(), below.sugar(), 2, false, false));
        assertFalse(activateReserve(new MetabolicState(), eligible.grains(), eligible.sugar(), 3, false, false));
        var hungry = new MetabolicState();
        assertTrue(activateReserve(hungry, eligible.grains(), eligible.sugar(), 2, false, false));
        assertEquals((int) (200 * MetabolicMath.amplification(eligible.sugar())), hungry.enduranceReserveTicks);
        assertEquals(2400, hungry.enduranceReserveCooldown);
        assertFalse(activateReserve(hungry, eligible.grains(), eligible.sugar(), 2, false, false),
                "Only one trigger before cooldown expires");
        assertEquals(2400, MetabolicState.load(hungry.save()).enduranceReserveCooldown,
                "Historic reserve cooldown survives a save/load without Spice installed");
        hungry.tickTransient();
        assertEquals(2399, hungry.enduranceReserveCooldown);
        assertEquals((int) (200 * MetabolicMath.amplification(eligible.sugar())) - 1,
                hungry.enduranceReserveTicks);
        assertTrue(activateReserve(new MetabolicState(), eligible.grains(), eligible.sugar(), 20, true, false));
        assertTrue(activateReserve(new MetabolicState(), eligible.grains(), eligible.sugar(), 20, false, true));
    }

    private static SpiceEffects.Provider nullProvider() {
        return new SpiceEffects.Provider() {
            public double resolveUnits(Player player, ItemStack stack) { return 0; }
            public double dietGain(double units) { return 0; }
            public SpiceEffects.Terms terms(double level, double amp) { return SpiceEffects.Terms.EMPTY; }
            public boolean isConsumption(DamageSource source) { return false; }
            public void applyCompletedUnits(Player player, double units) {}
            public void registerExternalCompletionOwner(ResourceLocation owner, Predicate<ItemStack> manages) {}
        };
    }
}
