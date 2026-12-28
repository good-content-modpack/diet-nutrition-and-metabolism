package com.goodcontent.nutritionandmetabolism.runtime;

import java.util.UUID;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

final class TransientAttributeBonus {
    private TransientAttributeBonus() {}

    static void apply(AttributeInstance instance, UUID uuid, double amount, AttributeModifier.Operation operation, String name) {
        AttributeModifier existing = instance.getModifier(uuid);
        if (existing != null) {
            if (amount != 0.0 && existing.getAmount() == amount && existing.getOperation() == operation) return;
            instance.removeModifier(existing);
        }
        if (amount != 0.0) instance.addTransientModifier(new AttributeModifier(uuid, name, amount, operation));
    }
}
