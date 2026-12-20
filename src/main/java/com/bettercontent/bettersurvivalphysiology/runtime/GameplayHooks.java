package com.bettercontent.bettersurvivalphysiology.runtime;

import com.bettercontent.bettersurvivalphysiology.metabolism.MetabolicMath;
import com.bettercontent.bettersurvivalphysiology.metabolism.NutritionEffects;
import com.bettercontent.bettersurvivalphysiology.metabolism.MetabolicState;
import com.bettercontent.bettersurvivalphysiology.metabolism.MetabolicStateStore;
import com.bettercontent.bettersurvivalphysiology.nutrition.DietBridge;
import com.bettercontent.bettersurvivalphysiology.nutrition.NutritionSnapshot;
import net.minecraft.server.level.ServerPlayer;

public final class GameplayHooks {
    private GameplayHooks() {}

    public static float hungerMultiplier(ServerPlayer player) {
        return costMultiplier(player);
    }

    public static float thirstMultiplier(ServerPlayer player) {
        return costMultiplier(player);
    }

    public static float staminaMultiplier(ServerPlayer player) {
        return costMultiplier(player);
    }

    static double resourceSavings(NutritionSnapshot nutrition) {
        return NutritionEffects.resourceSavings(nutrition.grains(), nutrition.sugar());
    }

    private static float costMultiplier(ServerPlayer player) {
        MetabolicState state = MetabolicStateStore.get(player);
        NutritionSnapshot nutrition = DietBridge.snapshot(player);
        double sugar = nutrition.sugar();
        double savings = resourceSavings(nutrition);
        double ordinary = state.enduranceReserveTicks > 0 ? 0.0 : 1.0 - savings;
        // Sugar expenditure and Alcohol impairment remain costs; Deep Reserve cannot erase them.
        return (float) (ordinary + MetabolicMath.sugarDrain(sugar) - 1.0
                + 2.0 * MetabolicMath.alcoholImpairment(nutrition.alcohol(), sugar));
    }
}
