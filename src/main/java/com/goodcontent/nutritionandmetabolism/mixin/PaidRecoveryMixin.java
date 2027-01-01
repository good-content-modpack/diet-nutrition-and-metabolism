package com.goodcontent.nutritionandmetabolism.mixin;

import com.goodcontent.nutritionandmetabolism.recovery.PlayerRecovery;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FoodData.class)
abstract class PaidRecoveryMixin {
    // Vanilla has already handled exhaustion. Replace just its regen branch, not starvation.
    @ModifyExpressionValue(method = "tick", require = 1, allow = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z"))
    private boolean nutrition$regenerate(boolean allowed, Player player) {
        if (!(player instanceof ServerPlayer server) || !PlayerRecovery.active(server)) return allowed;
        PlayerRecovery.tick(server, allowed);
        return false;
    }
}
