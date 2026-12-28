package com.goodcontent.nutritionandmetabolism.api;

import com.goodcontent.nutritionandmetabolism.nutrition.CommittedDietIntake;
import com.goodcontent.nutritionandmetabolism.nutrition.DietBridge;
import com.goodcontent.nutritionandmetabolism.nutrition.ServingVectors;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import java.util.*;

/** Optional culinary entitlement bridge. Providers own provenance/yield/quality resolution;
 * physiology owns intake. Neither registration nor resolution consumes anything. */
public final class CulinaryNutritionApi {
    public record Serving(ServingVectors.CanonicalServing unscaled, ServingVectors.CanonicalServing adjusted,
                          double sugar, double alcohol) {
        public Serving {
            Objects.requireNonNull(unscaled);
            Objects.requireNonNull(adjusted);
            check(sugar); check(alcohol);
        }
        private static void check(double value) {
            if (!Double.isFinite(value) || value < 0) throw new IllegalArgumentException("Invalid serving dose");
        }
    }
    @FunctionalInterface public interface Provider {
        /** Null-player resolution declares stack ownership and a baseline dose. A player-specific
         * result may adjust that dose; an empty adjustment keeps the baseline. Always side-effect free. */
        Optional<Serving> resolve(Player player, ItemStack stack);
    }
    private static final ServingProviders<Player, ItemStack, Serving> PROVIDERS = new ServingProviders<>();
    private CulinaryNutritionApi() {}
    public static synchronized void register(ResourceLocation owner, Provider provider) {
        Objects.requireNonNull(provider);
        PROVIDERS.register(Objects.requireNonNull(owner).toString(), provider::resolve);
    }
    public static synchronized Optional<Serving> resolve(Player player, ItemStack stack) {
        return PROVIDERS.resolve(player, stack);
    }
    /** Explicit adapters call ONCE after a real committed portion, never preview/start/cancel.
     * There is NO automatic Finish award for managed foods. The registering consumer owns
     * completion dispatch and deduplication for ordinary Finish and explicit custom/placed servings. */
    /** Legacy ABI: caller already proved a real completed serving and still owns the
     * separate Spice health charge. Preserve its original captured-stack dose rather
     * than silently dropping Spice for already compiled Cooking consumers. New callers
     * must pass their verified paid dose explicitly via the overload below. */
    @Deprecated
    public static boolean complete(ServerPlayer player, ItemStack stack) {
        if (!eligible(player)) return false;
        var serving = resolve(player, stack);
        if (serving.isEmpty()) return false;
        double units = com.goodcontent.nutritionandmetabolism.compat.SpiceBridge.resolveUnits(player, stack);
        CommittedDietIntake.commit(player, stack,
                new CommittedDietIntake.Portion(serving.get().adjusted(), units, serving.get().sugar(), serving.get().alcohol()), true);
        return true;
    }
    /** Verified paid Spice units, captured by the provider AFTER actual completion. */
    public static boolean complete(ServerPlayer player, ItemStack stack, double paidSpiceUnits) {
        if (!eligible(player)) return false;
        var serving = resolve(player, stack);
        if (serving.isEmpty()) return false;
        CommittedDietIntake.commit(player, stack,
                new CommittedDietIntake.Portion(serving.get().adjusted(), paidSpiceUnits, serving.get().sugar(), serving.get().alcohol()), true);
        return true;
    }
    private static boolean eligible(ServerPlayer player) {
        return com.goodcontent.nutritionandmetabolism.nutrition.NativePlacedDose.eligible(
                DietBridge.tracker(player).map(tracker -> tracker.isActive()).orElse(false),
                player.isCreative(), player.isSpectator());
    }
    /** KC placed bites have no native ItemStack Finish; the Spice owner invokes this ONLY
     * after verifying a real native bite transition. Ordinary item meals remain native Diet.
     * The supplied nutrition/saturation are the EXACT post-quality native FoodData.eat
     * arguments, not a second inferred quality or an entire block-item entitlement. */
    public static void completeNativePlaced(ServerPlayer player, ItemStack capturedPortion,
                                            int nativeHunger, float nativeSaturation,
                                            double actualFraction, double paidSpiceUnits) {
        com.goodcontent.nutritionandmetabolism.nutrition.NativePlacedDose.requireFoodValues(nativeHunger, nativeSaturation);
        var diet = DietBridge.tracker(player).orElseThrow(() ->
                new IllegalStateException("Cannot commit placed nutrition: native Diet tracker unavailable"));
        if (!com.goodcontent.nutritionandmetabolism.nutrition.NativePlacedDose.eligible(
                diet.isActive(), player.isCreative(), player.isSpectator())) return;
        // No preview/provider resolution may claim paid Spice. Existing providers must not
        // simultaneously claim this exact placed serving; refuse rather than double award.
        if (resolve(player, capturedPortion).isPresent())
            throw new IllegalStateException("Placed native serving overlaps a registered food provider");
        double alcohol = com.goodcontent.nutritionandmetabolism.nutrition.NativePlacedDose.perBite(
                com.goodcontent.nutritionandmetabolism.metabolism.ConsumableProfiles.alcohol(capturedPortion), actualFraction);
        var result = com.illusivesoulworks.diet.api.DietApi.getInstance()
                .get(player, capturedPortion, nativeHunger, nativeSaturation);
        var nativeGains = ServingVectors.CanonicalServing.fromNative(result);
        // Native group-set result is ALREADY one post-quality bite; do not scale it.
        // The separate whole-item sugar/alcohol mirrors alone take the bite fraction.
        double sugar = com.goodcontent.nutritionandmetabolism.nutrition.NativePlacedDose.sugarMirror(
                com.goodcontent.nutritionandmetabolism.metabolism.ConsumableProfiles.baseSugar(capturedPortion),
                actualFraction, nativeGains.gains());
        CommittedDietIntake.commit(player, capturedPortion,
                new CommittedDietIntake.Portion(nativeGains, paidSpiceUnits, sugar, alcohol), true);
    }
}
