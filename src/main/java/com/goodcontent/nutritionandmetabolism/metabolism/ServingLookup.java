package com.goodcontent.nutritionandmetabolism.metabolism;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;

final class ServingLookup {
    private ServingLookup() {}

    static <T> Optional<T> resolve(Supplier<T> lookup, Consumer<RuntimeException> failed) {
        try { return Optional.of(lookup.get()); }
        catch (RuntimeException failure) { failed.accept(failure); return Optional.empty(); }
    }
}
