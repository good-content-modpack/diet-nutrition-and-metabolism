package com.goodcontent.nutritionandmetabolism.recovery;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.food.FoodData;

/** The native food bar is the only reserve. A timed dose is not carried through death. */
public final class PlayerRecovery {
    private static final String DOSE = "nutrition_and_metabolism:recovery_dose";
    private static final String PULSES = "nutrition_and_metabolism:recovery_pulses";
    private static volatile boolean enabled;
    private PlayerRecovery() {}
    static void enable() { enabled = true; }

    public static boolean active(ServerPlayer player) {
        return enabled && player.isAddedToWorld() && !player.isSpectator() && !player.isCreative()
                && player.isAlive() && player.server.getPlayerList().getPlayer(player.getUUID()) == player;
    }

    static RecoveryPolicy.State state(ServerPlayer player) {
        FoodData food = player.getFoodData();
        int hunger = Math.max(0, Math.min(20, food.getFoodLevel()));
        float saturation = food.getSaturationLevel();
        return new RecoveryPolicy.State(hunger, Float.isFinite(saturation) ? Math.max(0, Math.min(hunger, saturation)) : 0,
                Math.min(player.getHealth(), player.getMaxHealth()), player.getMaxHealth());
    }

    static void buyHunger(FoodData food, int quantity) {
        if (quantity == 0) return;
        int start = food.getFoodLevel();
        food.setFoodLevel(start + quantity);
        int restored = Math.max(0, food.getFoodLevel() - start);
        food.setSaturation(Math.max(0, food.getSaturationLevel() - restored));
    }

    public static void supply(FoodData food, double amount) {
        if (amount > 0 && food.getSaturationLevel() < food.getFoodLevel())
            food.setSaturation((float) Math.min(food.getFoodLevel(), food.getSaturationLevel() + amount));
    }

    public static void dose(ServerPlayer player, float amount) {
        if (!(amount > 0) || !Float.isFinite(amount)) return;
        var data = player.getPersistentData();
        data.putDouble(DOSE, Math.min(20, Math.max(0, data.getDouble(DOSE)) + amount));
        data.putInt(PULSES, 10);
    }

    public static void tick(ServerPlayer player, boolean naturalRegeneration) {
        if (player.tickCount % 20 == 0) {
            var data = player.getPersistentData();
            int left = data.getInt(PULSES);
            if (left > 0) {
                double dose = data.getDouble(DOSE);
                supply(player.getFoodData(), dose / left);
                if (left == 1) {
                    data.remove(DOSE);
                    data.remove(PULSES);
                } else {
                    data.putDouble(DOSE, dose - dose / left);
                    data.putInt(PULSES, left - 1);
                }
            }
        }
        if (!naturalRegeneration || player.tickCount % RecoveryPolicy.ORDINARY_INTERVAL_TICKS != 0) return;
        var plan = RecoveryPolicy.ordinary(state(player), RecoveryPolicy.ORDINARY_INTERVAL_TICKS, true);
        if (plan.hungerUnits() > 0) buyHunger(player.getFoodData(), plan.hungerUnits());
        else if (plan.healthUnits() > 0) player.heal((float) plan.healthUnits()); // normal Forge and Door admission
    }
}
