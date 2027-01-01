package com.goodcontent.nutritionandmetabolism.mixin;

import com.goodcontent.nutritionandmetabolism.recovery.PlayerRecovery;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MobEffect.class)
abstract class RecoveryEffectMixin {
    // Keep vanilla's amplifier-dependent pulse cadence, including at full health.
    @Inject(method = "applyEffectTick", at = @At("HEAD"), cancellable = true)
    private void nutrition$regen(LivingEntity target, int amplifier, CallbackInfo ci) {
        if ((Object) this == MobEffects.REGENERATION && target instanceof ServerPlayer player && PlayerRecovery.active(player)) {
            PlayerRecovery.supply(player.getFoodData(), 1);
            ci.cancel();
        }
    }

    // Intercept only actual healing: preserve inverted damage and NPC behavior.
    @WrapOperation(method = {"applyEffectTick", "applyInstantenousEffect"}, require = 3, allow = 3,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;heal(F)V"))
    private void nutrition$instant(LivingEntity target, float amount, Operation<Void> original) {
        if (target instanceof ServerPlayer player && PlayerRecovery.active(player)) PlayerRecovery.dose(player, amount);
        else original.call(target, amount);
    }
}
