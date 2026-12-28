package com.goodcontent.nutritionandmetabolism.nutrition;

import com.goodcontent.nutritionandmetabolism.api.event.NutritionEpisodeEvent;
import com.goodcontent.nutritionandmetabolism.metabolism.MetabolicState;
import com.goodcontent.nutritionandmetabolism.metabolism.MetabolicStateStore;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;

/** Authoritative server-side Diet transitions exposed as optional learning-surface evidence. */
public final class NutritionThreadBoundary {
    private NutritionThreadBoundary() {}

    /** Observes the post-decay Diet snapshot; called once per authoritative server second. */
    public static void onAuthoritativeTick(ServerPlayer player, NutritionSnapshot nutrition, double ordinaryThreshold) {
        if (player.getFoodData().getFoodLevel() < 20 || !isNutritionLow(nutrition, ordinaryThreshold)) return;
        MetabolicState state = MetabolicStateStore.get(player);
        openWarning(state, player.getUUID());
        if (!state.nutritionWarningPublished) {
            MinecraftForge.EVENT_BUS.post(new NutritionEpisodeEvent(
                    player, NutritionEpisodeEvent.Kind.WARNING, nutrition, nutrition, state.nutritionThreadToken));
            state.nutritionWarningPublished = true;
            MetabolicStateStore.save(player);
        }
    }

    /** Completes only when a finished edible use moves the settled Diet snapshot into balance. */
    public static void onMealSettled(ServerPlayer player, NutritionSnapshot before,
                                     NutritionSnapshot after, double ordinaryThreshold) {
        if (!isQualifyingRecovery(before, after, ordinaryThreshold)) return;
        MetabolicState state = MetabolicStateStore.get(player);
        if (state.nutritionThreadToken.isBlank()) return;
        String token = settleRecoveryToken(state);
        MetabolicStateStore.save(player);
        if (token != null) MinecraftForge.EVENT_BUS.post(new NutritionEpisodeEvent(
                player, NutritionEpisodeEvent.Kind.RECOVERED, before, after, token));
    }

    static void openWarning(MetabolicState state, java.util.UUID player) {
        if (!state.nutritionThreadToken.isBlank()) return;
        state.nutritionThreadToken = player + ":nutrition:" + java.util.UUID.randomUUID();
        state.nutritionWarningPublished = false;
    }

    static String settleRecoveryToken(MetabolicState state) {
        String token = state.nutritionWarningPublished && !state.nutritionThreadToken.isBlank()
                ? state.nutritionThreadToken : null;
        state.nutritionThreadToken = "";
        state.nutritionWarningPublished = false;
        return token;
    }

    public static boolean isNutritionLow(NutritionSnapshot nutrition, double ordinaryThreshold) {
        for (NutritionSnapshot.Group group : NutritionSnapshot.Group.values()) {
            // Optional alcohol must never be a dietary completeness/recovery requirement.
            if (nutrition.actual(group) < ordinaryThreshold) return true;
        }
        return false;
    }

    public static boolean isBalanced(NutritionSnapshot nutrition, double ordinaryThreshold) {
        return !isNutritionLow(nutrition, ordinaryThreshold);
    }

    public static boolean isQualifyingRecovery(NutritionSnapshot before, NutritionSnapshot after,
                                               double ordinaryThreshold) {
        return isNutritionLow(before, ordinaryThreshold) && isBalanced(after, ordinaryThreshold);
    }
}
