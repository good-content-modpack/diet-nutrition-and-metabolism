package com.goodcontent.nutritionandmetabolism.metabolism;

import net.minecraft.nbt.CompoundTag;

public final class MetabolicState {
    private static final String BLACKOUT = "blackout";
    private static final String NUTRITION_THREAD_TOKEN = "nutrition_thread_token";
    private static final String NUTRITION_WARNING_PUBLISHED = "nutrition_warning_published";

    // Remaining strengths of paid, time-limited effects. Never written to Diet.
    public float sugar, spice, alcohol;

    public void consume(double sweetness, double heat, double potency) {
        if (!Double.isFinite(sweetness + heat + potency) || sweetness < 0 || heat < 0 || potency < 0)
            throw new IllegalArgumentException("Invalid serving dose");
        sugar = (float) Math.min(1, sugar + sweetness);
        spice = (float) Math.min(1, spice + heat);
        alcohol = (float) Math.min(1, alcohol + potency);
    }

    public void tickEffects() {
        if (alcohol > 0) alcohol = (float) MetabolicMath.tickAlcohol(alcohol, sugar);
        if (sugar > 0) {
            sugar = (float) MetabolicMath.tickSugar(sugar);
            if (sugar < .0001f) sugar = 0; // the exponential tail otherwise never expires
        }
        if (spice > 0) spice = Math.max(0, spice - 1f / MetabolicMath.SPICE_CLEAR_TICKS);
    }

    public boolean blackout;
    public String nutritionThreadToken = "";
    public boolean nutritionWarningPublished;

    public int heavyBlowCooldown;
    public int enduranceReserveCooldown;
    public int enduranceReserveTicks;
    public int weatheredCooldown;
    public int dairyCleanseCooldown;
    public int sprintTicks;
    public int orchardBurstCooldown;
    public int mealRecoveryCooldown;
    public transient double renewalExpiryRemainder;
    public transient boolean nutritionSplash;
    public boolean wasOnGround;
    public double blackoutX;
    public double blackoutY;
    public double blackoutZ;
    public long lastAttackTick = -100L;
    public transient java.util.UUID heavyBlowTarget;
    public transient long heavyBlowAttackTick = -1L;
    public transient final com.goodcontent.nutritionandmetabolism.runtime.HeavyBlow.Feedback heavyBlowFeedback =
            new com.goodcontent.nutritionandmetabolism.runtime.HeavyBlow.Feedback();
    public transient int lastPresentationFlags = -1;
    public transient byte[] lastNutritionTiers = {-1, -1, -1, -1, -1};

    public void tickTransient() {
        heavyBlowCooldown = decrement(heavyBlowCooldown);
        enduranceReserveCooldown = decrement(enduranceReserveCooldown);
        enduranceReserveTicks = decrement(enduranceReserveTicks);
        weatheredCooldown = decrement(weatheredCooldown);
        dairyCleanseCooldown = decrement(dairyCleanseCooldown);
        orchardBurstCooldown = decrement(orchardBurstCooldown);
        mealRecoveryCooldown = decrement(mealRecoveryCooldown);
    }

    public int renewalExtraTicks(double vegetables, double sugar) {
        renewalExpiryRemainder += NutritionEffects.harmfulExpiryBonus(vegetables, sugar);
        int ticks = (int) renewalExpiryRemainder;
        renewalExpiryRemainder -= ticks;
        return ticks;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putFloat("rush", sugar);
        tag.putFloat("heat", spice);
        tag.putFloat("intoxication", alcohol);
        tag.putBoolean(BLACKOUT, blackout);
        if (blackout) {
            tag.putDouble("blackout_x", blackoutX);
            tag.putDouble("blackout_y", blackoutY);
            tag.putDouble("blackout_z", blackoutZ);
        }
        if (validToken(nutritionThreadToken)) tag.putString(NUTRITION_THREAD_TOKEN, nutritionThreadToken);
        tag.putBoolean(NUTRITION_WARNING_PUBLISHED, nutritionWarningPublished);
        tag.putInt("heavy_blow_cd", heavyBlowCooldown);
        tag.putInt("endurance_reserve_cd", enduranceReserveCooldown);
        tag.putInt("weathered_cd", weatheredCooldown);
        tag.putInt("dairy_cleanse_cd", dairyCleanseCooldown);
        return tag;
    }

    public static MetabolicState load(CompoundTag tag) {
        MetabolicState state = new MetabolicState();
        // Saved strengths are independent: one damaged value must not prevent
        // login or discard the other paid effects and their cooldowns.
        state.sugar = storedStrength(tag.getFloat("rush"));
        state.spice = storedStrength(tag.getFloat("heat"));
        state.alcohol = storedStrength(tag.getFloat("intoxication"));
        state.blackout = tag.getBoolean(BLACKOUT);
        state.blackoutX = tag.getDouble("blackout_x");
        state.blackoutY = tag.getDouble("blackout_y");
        state.blackoutZ = tag.getDouble("blackout_z");
        String nutritionThreadToken = tag.getString(NUTRITION_THREAD_TOKEN);
        state.nutritionThreadToken = validToken(nutritionThreadToken) ? nutritionThreadToken : "";
        state.nutritionWarningPublished = !state.nutritionThreadToken.isBlank()
                && tag.getBoolean(NUTRITION_WARNING_PUBLISHED);
        state.heavyBlowCooldown = nonnegative(tag.getInt("heavy_blow_cd"));
        state.enduranceReserveCooldown = nonnegative(tag.getInt("endurance_reserve_cd"));
        state.weatheredCooldown = nonnegative(tag.getInt("weathered_cd"));
        state.dairyCleanseCooldown = nonnegative(tag.getInt("dairy_cleanse_cd"));
        return state;
    }

    private static float storedStrength(float value) { return Float.isFinite(value) ? Math.max(0, Math.min(1, value)) : 0; }
    private static int decrement(int ticks) { return Math.max(0, ticks - 1); }
    private static int nonnegative(int value) { return Math.max(0, value); }
    private static boolean validToken(String value) {
        return value != null && !value.isBlank() && value.length() <= 128
                && value.chars().allMatch(character -> character >= 0x21 && character <= 0x7e);
    }
}
