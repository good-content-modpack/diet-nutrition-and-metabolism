package com.goodcontent.nutritionandmetabolism.nutrition;

import java.util.Map;
import java.util.function.BiConsumer;

/** Native Diet stores independent 0–1 balances. Never turn an unreadable value into an award. */
public final class DietBalances {
    private DietBalances() {}

    public static float bounded(Float value) {
        if (value == null || !Float.isFinite(value)) return 0;
        return Math.max(0, Math.min(1, value));
    }

    /** Signed finite deltas may be authored, but an invalid result must not commit any sibling. */
    public static boolean finiteAward(Map<?, Float> deltas) {
        return deltas != null && deltas.values().stream().allMatch(value -> value != null && Float.isFinite(value));
    }

    static boolean repair(Map<String, Float> balances, BiConsumer<String, Float> write) {
        boolean changed = false;
        for (String group : NativeDietRoster.GROUPS) {
            if (!balances.containsKey(group)) continue; // Roster validation owns missing/extra groups.
            Float raw = balances.get(group);
            float repaired = bounded(raw);
            if (raw != null && raw == repaired) continue;
            write.accept(group, repaired);
            changed = true;
        }
        return changed;
    }
}
