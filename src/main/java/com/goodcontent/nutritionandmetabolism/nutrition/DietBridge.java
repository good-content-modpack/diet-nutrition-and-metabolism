package com.goodcontent.nutritionandmetabolism.nutrition;

import com.goodcontent.nutritionandmetabolism.metabolism.MetabolicStateStore;
import com.illusivesoulworks.diet.api.type.IDietTracker;
import com.illusivesoulworks.diet.platform.Services;
import net.minecraft.world.entity.player.Player;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Function;

public final class DietBridge {
    private DietBridge() {}

    public static Optional<? extends IDietTracker> tracker(Player player) {
        return Services.CAPABILITY.get(player);
    }

    public static NutritionSnapshot snapshot(Player player) {
        var effects = player.level().isClientSide ? null : MetabolicStateStore.get(player);
        var diet = tracker(player).orElse(null);
        return snapshot(diet == null ? null : diet::getValue, effects == null ? 0 : effects.sugar,
                effects == null ? 0 : effects.spice, effects == null ? 0 : effects.alcohol);
    }

    static NutritionSnapshot snapshot(Function<String, Float> read, float sugar, float spice, float alcohol) {
        if (read == null) return new NutritionSnapshot(0, 0, 0, 0, 0, sugar, spice, alcohol);
        return new NutritionSnapshot(DietBalances.bounded(read.apply("proteins")), DietBalances.bounded(read.apply("fruits")),
                DietBalances.bounded(read.apply("grains")), DietBalances.bounded(read.apply("vegetables")),
                DietBalances.bounded(read.apply("dairy")), sugar, spice, alcohol);
    }

    public static void awardMilk(Player player) {
        tracker(player).filter(IDietTracker::isActive).ifPresent(diet -> {
            ServingVectors.milk().gains().forEach((group, dose) ->
                    diet.setValue(group, (float) Math.min(1.0, DietBalances.bounded(diet.getValue(group)) + dose)));
            diet.sync();
        });
    }

    public static boolean drainUpperBand(Player player, double prepared, double sugar) {
        return tracker(player).map(diet -> drainUpperBand(diet.isActive(), diet::getValue, diet::setValue,
                diet::sync, prepared, sugar)).orElse(false);
    }

    static boolean drainUpperBand(boolean active, Function<String, Float> read, BiConsumer<String, Float> write,
                                  Runnable sync, double prepared, double sugar) {
        if (!active) return false;
        boolean changed = false;
        for (NutritionSnapshot.Group group : NutritionSnapshot.Group.values()) {
            Float before = read.apply(group.id);
            float after = NutritionDrain.next(DietBalances.bounded(before), prepared, sugar);
            if (before != null && after == before) continue;
            write.accept(group.id, after);
            changed = true;
        }
        if (changed) sync.run();
        return changed;
    }
}
