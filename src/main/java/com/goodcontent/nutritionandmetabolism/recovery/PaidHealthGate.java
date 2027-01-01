package com.goodcontent.nutritionandmetabolism.recovery;

import com.goodcontent.deathsdoor.api.HealthGate;
import com.goodcontent.nutritionandmetabolism.SystemicSalienceMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.food.FoodData;

import java.util.ArrayDeque;

/** Install only with Death's Door present. Its own admission and injury locks run first. */
public final class PaidHealthGate implements HealthGate {
    private static final class Frame {
        final WriteContext context;
        double children;
        double reserved;
        Frame(WriteContext context) { this.context = context; }
    }
    private final ThreadLocal<ArrayDeque<Frame>> writes = ThreadLocal.withInitial(ArrayDeque::new);

    public static void install() {
        HealthGate.installHealthGate(ResourceLocation.fromNamespaceAndPath(SystemicSalienceMod.MOD_ID, "recovery"),
                HealthGate.ABI, new PaidHealthGate());
        PlayerRecovery.enable();
    }

    @Override public Decision beforeWrite(WriteContext c) {
        Frame frame = new Frame(c);
        writes.get().push(frame);
        float before = c.beforeHealth(), target = c.projectedNativeTarget();
        ServerPlayer player = c.player();
        // Zero-budget writes include initial state, damage sentinels, cancelled death rollback and debug setup.
        // A heal clamped at full HP may still fund real missing hunger. Damage,
        // zero-gain non-heals and trauma locks cannot authorize any purchase.
        if (target < before || before <= 0 || c.earnedBudget() <= 0 || c.rawRequestedTarget() <= before
                || c.doorEligibility() == DoorEligibility.LOCKED || !PlayerRecovery.active(player))
            return HealthGate.identityDecision(target);
        FoodData food = player.getFoodData();
        var plan = RecoveryPolicy.plan(PlayerRecovery.state(player), c.earnedBudget(), true);
        PlayerRecovery.buyHunger(food, plan.hungerUnits());
        if (food.getFoodLevel() != RecoveryPolicy.FULL_HUNGER) return HealthGate.identityDecision(before);

        // Round toward the old HP, never up past the finite budget. Reserve before
        // the native setter so nested health writes cannot spend the same food twice.
        double limit = Math.min(target, before + plan.healthUnits());
        float admitted = (float) limit;
        if (admitted > limit) admitted = Math.nextDown(admitted);
        frame.reserved = (double) admitted - before;
        if (frame.reserved > 0) food.setSaturation((float) Math.max(0, food.getSaturationLevel() - frame.reserved));
        return new Decision(admitted, null);
    }

    @Override public void afterWrite(WriteContext c, Decision decision, float after, boolean normal) {
        var stack = writes.get();
        Frame current = stack.pop();
        if (stack.isEmpty()) writes.remove();
        if (current.context != c) throw new IllegalStateException("Mismatched recovery payment");
        if (!Float.isFinite(after)) return;
        double delta = (double) after - c.beforeHealth();
        for (Frame parent : stack) {
            if (parent.context.player() == c.player()) { parent.children += delta; break; }
        }
        double refund = current.reserved - Math.max(0, delta - current.children);
        if (refund > 0) PlayerRecovery.supply(c.player().getFoodData(), refund);
    }
}
