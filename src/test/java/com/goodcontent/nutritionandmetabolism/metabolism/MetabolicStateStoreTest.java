package com.goodcontent.nutritionandmetabolism.metabolism;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

class MetabolicStateStoreTest {
    private static final ResourceLocation OVERWORLD = new ResourceLocation("minecraft:overworld");
    private static final ResourceLocation NETHER = new ResourceLocation("minecraft:the_nether");

    private static CompoundTag anchor() {
        var tag = new CompoundTag();
        tag.putBoolean("blackout", true);
        tag.putString("blackout_dimension", OVERWORLD.toString());
        tag.putDouble("blackout_x", 0);
        tag.putDouble("blackout_z", 0);
        return tag;
    }

    @Test void onlyTypedFinitePresentAnchorsInTheCurrentDimensionAreTrusted() {
        var legit = MetabolicStateStore.decode(anchor());
        assertTrue(legit.ensureAnchor(OVERWORLD, 321, -193));
        assertEquals(0, legit.state.blackoutX);
        assertEquals(0, legit.state.blackoutZ);
        var arrival = MetabolicStateStore.decode(legit.encode());
        assertTrue(arrival.ensureAnchor(NETHER, 321, -193));
        assertEquals(321, arrival.state.blackoutX);
        assertEquals(-193, arrival.state.blackoutZ);
        assertEquals(NETHER.toString(), arrival.encode().getString("blackout_dimension"));

        List<Consumer<CompoundTag>> corruptions = List.of(
                tag -> tag.remove("blackout_x"), tag -> tag.putString("blackout_z", "0"),
                tag -> tag.putDouble("blackout_x", Double.NaN), tag -> tag.putDouble("blackout_z", Double.NEGATIVE_INFINITY),
                tag -> tag.putDouble("blackout_z", 30_000_000), tag -> tag.remove("blackout_dimension"));
        for (var corrupt : corruptions) {
            var tag = anchor(); corrupt.accept(tag);
            var loaded = MetabolicStateStore.decode(tag);
            assertTrue(loaded.ensureAnchor(OVERWORLD, 80, -74));
            assertEquals(80, loaded.state.blackoutX);
            assertEquals(-74, loaded.state.blackoutZ);
        }
        var bothInvalid = MetabolicStateStore.decode(new CompoundTag());
        bothInvalid.state.blackout = true;
        assertFalse(bothInvalid.ensureAnchor(OVERWORLD, Double.NaN, 9));
        assertFalse(bothInvalid.encode().contains("blackout_x"));
    }

    @Test void cloneAndRestoredSessionKeepAllActiveTimersButNewLifeStartsEmpty() {
        var fresh = MetabolicStateStore.decode(new CompoundTag());
        fresh.state.mealRecoveryCooldown = 43;
        fresh.state.orchardBurstCooldown = 67;
        fresh.state.enduranceReserveCooldown = 109;
        fresh.state.enduranceReserveTicks = 29;
        var next = MetabolicStateStore.decode(fresh.encode());
        assertEquals(43, next.state.mealRecoveryCooldown);
        assertEquals(67, next.state.orchardBurstCooldown);
        assertEquals(109, next.state.enduranceReserveCooldown);
        assertEquals(29, next.state.enduranceReserveTicks);
        next.state.tickTransient();
        assertEquals(28, next.state.enduranceReserveTicks);
        var reset = MetabolicStateStore.decode(new CompoundTag());
        assertEquals(0, reset.state.mealRecoveryCooldown);
        assertEquals(0, reset.state.orchardBurstCooldown);
        assertEquals(0, reset.state.enduranceReserveCooldown);
        assertEquals(0, reset.state.enduranceReserveTicks);
    }
}
