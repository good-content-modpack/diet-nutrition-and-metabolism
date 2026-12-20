package com.bettercontent.bettersurvivalphysiology.nutrition;

import com.bettercontent.bettersurvivalphysiology.metabolism.MetabolicStateStore;
import com.illusivesoulworks.diet.api.type.IDietTracker;
import com.illusivesoulworks.diet.platform.Services;
import net.minecraft.world.entity.player.Player;
import java.util.Optional;

public final class DietBridge {
    private DietBridge() {}

    public static Optional<? extends IDietTracker> tracker(Player player) {
        return Services.CAPABILITY.get(player);
    }

    public static NutritionSnapshot snapshot(Player player) {
        var diet = tracker(player).orElse(null);
        if (diet == null) return NutritionSnapshot.EMPTY;
        var effects = player.level().isClientSide ? null : MetabolicStateStore.get(player);
        return new NutritionSnapshot(diet.getValue("proteins"), diet.getValue("fruits"), diet.getValue("grains"),
                diet.getValue("vegetables"), diet.getValue("dairy"), effects == null ? 0 : effects.sugar,
                effects == null ? 0 : effects.spice, effects == null ? 0 : effects.alcohol);
    }

    public static void awardMilk(Player player) {
        tracker(player).filter(IDietTracker::isActive).ifPresent(diet -> {
            ServingVectors.milk().gains().forEach((group, dose) ->
                    diet.setValue(group, (float) Math.min(1.0, diet.getValue(group) + dose)));
            diet.sync();
        });
    }

    public static boolean drainUpperBand(Player player, double prepared, double sugar) {
        return tracker(player).map(diet -> {
            boolean changed = false;
            for (NutritionSnapshot.Group group : NutritionSnapshot.Group.values()) {
                float before = diet.getValue(group.id);
                float after = NutritionDrain.next(before, prepared, sugar);
                if (after >= before) continue;
                diet.setValue(group.id, after);
                changed = true;
            }
            if (changed) diet.sync();
            return changed;
        }).orElse(false);
    }
}
