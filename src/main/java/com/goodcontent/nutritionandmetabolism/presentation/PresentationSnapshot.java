package com.goodcontent.nutritionandmetabolism.presentation;

import com.goodcontent.nutritionandmetabolism.config.SalienceConfig;
import com.goodcontent.nutritionandmetabolism.metabolism.MetabolicState;
import com.goodcontent.nutritionandmetabolism.nutrition.NutritionSnapshot;
import com.goodcontent.nutritionandmetabolism.runtime.HeavyBlow;
import net.minecraft.server.level.ServerPlayer;

// workSequence is a reserved wire slot, always zero; no work-sequence gameplay state remains.
public record PresentationSnapshot(int flags, int workSequence, int[] nutrientSeconds,
                                   float ordinary, float prepared, float feast) {
    public static PresentationSnapshot create(ServerPlayer player, NutritionSnapshot nutrition, MetabolicState state) {
        // No shipped consumer displays a nutrient countdown. Keep its existing wire slots
        // unavailable rather than predicting future player actions or doing speculative tick work.
        return new PresentationSnapshot(flags(player, nutrition, state), 0, new int[]{-1, -1, -1, -1, -1},
                (float) SalienceConfig.FIRST, (float) SalienceConfig.SECOND, (float) SalienceConfig.FOURTH);
    }

    public static int flags(ServerPlayer player, NutritionSnapshot nutrition, MetabolicState state) {
        return flags(nutrition, state, player.level().getGameTime(), player.getAttackStrengthScale(0.5f));
    }

    static int flags(NutritionSnapshot nutrition, MetabolicState state, long now, float strength) {
        double prepared = SalienceConfig.SECOND;
        double feast = SalienceConfig.FOURTH;
        int flags = 0;
        if (HeavyBlow.ready(nutrition.proteins(), prepared, state.heavyBlowCooldown,
                now, state.lastAttackTick, strength, state.blackout)) flags |= PresentationFlags.IMPACT_READY;
        if (nutrition.grains() >= feast && state.enduranceReserveCooldown == 0) flags |= PresentationFlags.ENDURANCE_READY;
        if (state.enduranceReserveTicks > 0) flags |= PresentationFlags.ENDURANCE_ACTIVE;
        if (nutrition.dairy() >= feast && state.dairyCleanseCooldown == 0) flags |= PresentationFlags.RENEWAL_READY;
        if (nutrition.sugar() > 0.01) flags |= PresentationFlags.TEMPO_ONE;
        if (state.blackout) flags |= PresentationFlags.CONTROL_BLACKOUT;
        if (nutrition.alcohol() > 0.30) flags |= PresentationFlags.CONTROL_IMPAIRED;

        return flags;
    }
}
