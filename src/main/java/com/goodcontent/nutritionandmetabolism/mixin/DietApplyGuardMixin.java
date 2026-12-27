package com.goodcontent.nutritionandmetabolism.mixin;

import com.goodcontent.nutritionandmetabolism.nutrition.DietBalances;
import com.goodcontent.nutritionandmetabolism.nutrition.NativeDietRoster;
import com.mojang.logging.LogUtils;
import com.illusivesoulworks.diet.api.type.IDietResult;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

/** Both native single-item and composite consume() reach this one final apply() boundary.
 * Missing or unrecognized groups are a hard configuration failure, not silent omission. */
@Mixin(targets = "com.illusivesoulworks.diet.common.capability.PlayerDietTracker", remap = false)
public abstract class DietApplyGuardMixin {
    @Shadow @Final private Map<String, Float> values;
    @Unique private static final AtomicBoolean betterContent$warnedInvalidAward = new AtomicBoolean();

    @Inject(method = "apply(Lcom/illusivesoulworks/diet/api/type/IDietResult;)V", at = @At("HEAD"), remap = false, cancellable = true)
    private void betterContent$rejectMissingGroups(IDietResult result, CallbackInfo ci) {
        var amounts = result.get();
        var unknown = amounts.keySet().stream().map(group -> group.getName())
                .filter(group -> !NativeDietRoster.GROUPS.contains(group) || !values.containsKey(group))
                .collect(Collectors.toSet());
        if (!unknown.isEmpty() || !values.keySet().equals(NativeDietRoster.GROUPS))
            throw new IllegalStateException("Diet config error: native result groups " + unknown
                    + " cannot be committed to tracker " + values.keySet());
        if (!DietBalances.finiteAward(amounts)) {
            if (betterContent$warnedInvalidAward.compareAndSet(false, true))
                LogUtils.getLogger().warn("Skipped a native Diet award with invalid group amounts; no balances were changed");
            ci.cancel();
        }
    }
}
