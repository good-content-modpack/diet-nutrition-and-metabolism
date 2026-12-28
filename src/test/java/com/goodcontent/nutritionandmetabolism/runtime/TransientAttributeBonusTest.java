package com.goodcontent.nutritionandmetabolism.runtime;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TransientAttributeBonusTest {
    @Test void unchangedModifierDoesNotDirtyNativeAttributeButRealChangesStillDo() {
        var dirty = new AtomicInteger();
        var instance = new AttributeInstance(new RangedAttribute("test", 1, 0, 100), ignored -> dirty.incrementAndGet());
        var uuid = UUID.randomUUID();
        var mult = AttributeModifier.Operation.MULTIPLY_TOTAL;
        TransientAttributeBonus.apply(instance, uuid, .2, mult, "test");
        assertEquals(1, dirty.get());
        var original = instance.getModifier(uuid);
        for (int i = 0; i < 20; i++) TransientAttributeBonus.apply(instance, uuid, .2, mult, "test");
        assertEquals(1, dirty.get());
        assertSame(original, instance.getModifier(uuid));
        TransientAttributeBonus.apply(instance, uuid, .2, AttributeModifier.Operation.ADDITION, "test");
        assertEquals(3, dirty.get());
        assertEquals(AttributeModifier.Operation.ADDITION, instance.getModifier(uuid).getOperation());
        TransientAttributeBonus.apply(instance, uuid, 0, mult, "test");
        TransientAttributeBonus.apply(instance, uuid, 0, mult, "test");
        assertNull(instance.getModifier(uuid));
        assertEquals(4, dirty.get());
    }
}
