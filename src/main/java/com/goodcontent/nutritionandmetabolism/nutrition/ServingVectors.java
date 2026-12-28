package com.goodcontent.nutritionandmetabolism.nutrition;

import com.illusivesoulworks.diet.api.type.IDietResult;
import java.util.HashMap;
import java.util.Map;

/** Paid food groups are already native. Consumption effects travel separately. */
public final class ServingVectors {
    private ServingVectors() {}

    public static CanonicalServing milk() { return new CanonicalServing(Map.of("dairy", .06)); }

    public record CanonicalServing(Map<String, Double> gains) {
        public CanonicalServing {
            if (gains == null) throw new IllegalArgumentException("Missing serving vector");
            gains.forEach((group, amount) -> {
                if (group == null || !NativeDietRoster.GROUPS.contains(group)
                        || amount == null || !Double.isFinite(amount) || amount < 0)
                    throw new IllegalArgumentException("Invalid serving contribution: " + group);
            });
            gains = Map.copyOf(gains);
        }

        public static CanonicalServing fromNative(IDietResult result) {
            Map<String, Double> gains = new HashMap<>();
            result.get().forEach((group, amount) -> {
                if (group == null || amount == null) throw new IllegalArgumentException("Missing native Diet gain");
                gains.merge(group.getName(), amount.doubleValue(), Double::sum);
            });
            return new CanonicalServing(gains);
        }
    }
}
