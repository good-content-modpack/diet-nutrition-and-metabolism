package com.goodcontent.nutritionandmetabolism.nutrition;

import org.junit.jupiter.api.Test;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

/** Pure source contracts; the interception and channel admission are still exercised only at runtime. */
class NativeEligibilitySourceTest {
    private static String source(String relative) throws Exception {
        return Files.readString(Path.of("src/main/java/com/goodcontent/nutritionandmetabolism", relative));
    }

    @Test void exhaustionOnlyChangesTheAmountOfAnEligibleNativeAdd() throws Exception {
        String mixin = source("mixin/PlayerExhaustionMixin.java");
        assertTrue(mixin.contains("@ModifyArg(method = \"causeFoodExhaustion\""));
        assertTrue(mixin.contains("Lnet/minecraft/world/food/FoodData;addExhaustion(F)V"));
        assertFalse(mixin.contains(".addExhaustion("));
        assertFalse(mixin.contains("cancellable"));
    }

    @Test void invalidNativeDietAwardStopsAtTheFinalApplyBoundary() throws Exception {
        String mixin = source("mixin/DietApplyGuardMixin.java");
        int head = mixin.indexOf("at = @At(\"HEAD\")");
        int amounts = mixin.indexOf("if (!DietBalances.finiteAward(amounts))");
        int cancel = mixin.indexOf("ci.cancel();");
        assertTrue(head >= 0 && amounts > head && cancel > amounts && mixin.contains("cancellable = true"));
    }

    @Test void stoppedUsesCannotLendFeedbackToAnotherServingAndFailedCleansesDontSpendCooldown() throws Exception {
        String events = source("runtime/SalienceEvents.java");
        int stop = events.indexOf("void onUseStop(");
        int clear = events.indexOf("CONSUMPTION_STARTS.remove(player.getUUID())", stop);
        int finish = events.indexOf("void onUseFinish(");
        int match = events.indexOf("ItemStack.matches(observed.input(), stack)", finish);
        int pending = events.indexOf("if (start != null) PENDING_MEALS.put", finish);
        assertTrue(stop >= 0 && clear > stop && finish > clear && match > finish && pending > match);
        assertTrue(events.contains("new ObservedUse(stack.copy(),"));
        int skip = events.indexOf("if (!player.removeEffect(effect.getEffect())) continue;");
        int spend = events.indexOf("state.dairyCleanseCooldown =", skip);
        assertTrue(skip >= 0 && spend > skip);
    }

    @Test void presentationPacketIsRegisteredClientboundAndGuardsDispatch() throws Exception {
        assertTrue(source("network/SalienceNetwork.java").contains("Optional.of(NetworkDirection.PLAY_TO_CLIENT)"));
        String packet = source("network/MetabolicSyncPacket.java");
        int sideGuard = packet.indexOf("if (context.getDirection() != NetworkDirection.PLAY_TO_CLIENT) return;");
        assertTrue(sideGuard >= 0 && packet.indexOf("context.enqueueWork(") > sideGuard);
    }
}
