package com.goodcontent.nutritionandmetabolism.api;

import java.util.*;
import java.util.function.BiFunction;

/** Setup-time single-authority resolution, independent of Minecraft for deterministic tests. */
final class ServingProviders<P, S, V> {
    private final Map<String, BiFunction<P, S, Optional<V>>> providers = new LinkedHashMap<>();
    private boolean frozen;
    synchronized void register(String owner, BiFunction<P, S, Optional<V>> provider) {
        if (frozen) throw new IllegalStateException("Serving registration has closed");
        if (providers.putIfAbsent(Objects.requireNonNull(owner), Objects.requireNonNull(provider)) != null)
            throw new IllegalArgumentException("Duplicate serving provider: " + owner);
    }
    synchronized Optional<V> resolve(P player, S stack) {
        frozen = true;
        BiFunction<P, S, Optional<V>> owner = null;
        Optional<V> baseline = Optional.empty();
        for (var provider : providers.values()) {
            var candidate = Objects.requireNonNull(provider.apply(null, stack));
            if (candidate.isEmpty()) continue;
            if (owner != null) throw new IllegalStateException("Overlapping serving providers");
            owner = provider;
            baseline = candidate;
        }
        if (player == null || owner == null) return baseline;
        // The Diet event has no player context. Player-specific adjustments can refine only
        // the same stack owner; a missing adjustment falls back to its admitted baseline dose.
        var defaultServing = baseline;
        return Objects.requireNonNull(owner.apply(player, stack)).or(() -> defaultServing);
    }
}
