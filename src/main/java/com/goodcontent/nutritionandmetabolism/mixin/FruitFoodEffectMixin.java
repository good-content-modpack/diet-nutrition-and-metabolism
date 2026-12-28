package com.goodcontent.nutritionandmetabolism.mixin;

import com.goodcontent.nutritionandmetabolism.runtime.FruitEffectDose;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Bound to the detached native effect roll from the actual food, before vanilla merges it. */
@Mixin(LivingEntity.class)
abstract class FruitFoodEffectMixin {
    @Redirect(method = "addEatEffect", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/entity/LivingEntity;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;)Z"),
            require = 1, allow = 1)
    private boolean metabolism$fruitDose(LivingEntity target, MobEffectInstance incoming,
                                         ItemStack stack, Level level, LivingEntity eater) {
        if (target instanceof ServerPlayer player && !player.isCreative() && !player.isSpectator()) {
            var item = ForgeRegistries.ITEMS.getKey(stack.getItem());
            var effect = ForgeRegistries.MOB_EFFECTS.getKey(incoming.getEffect());
            if (item != null && item.getNamespace().equals("fruitsdelight") && effect != null) {
                var limited = FruitEffectDose.limit(effect.toString(), incoming.getEffect().isBeneficial(),
                        incoming.getDuration(), incoming.getAmplifier());
                if (limited.suppressed()) return false;
                var editing = (MobEffectInstanceAccessor) (Object) incoming;
                editing.systemicSalience$setDuration(limited.duration());
                editing.systemicSalience$setAmplifier(limited.amplifier());
            }
        }
        return target.addEffect(incoming);
    }
}
