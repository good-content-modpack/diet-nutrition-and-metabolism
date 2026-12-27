package com.goodcontent.nutritionandmetabolism.mixin;

import com.goodcontent.nutritionandmetabolism.runtime.GameplayHooks;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(Player.class)
public abstract class PlayerExhaustionMixin {
    // Vanilla decides whether the player can accrue exhaustion before this invocation.
    @ModifyArg(method = "causeFoodExhaustion", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/food/FoodData;addExhaustion(F)V"), index = 0)
    private float systemicSalience$scaleActionExhaustion(float amount) {
        if (!((Object) this instanceof ServerPlayer player)) return amount;
        float multiplier = GameplayHooks.hungerMultiplier(player);
        return multiplier > 0 ? amount * multiplier : 0;
    }
}
