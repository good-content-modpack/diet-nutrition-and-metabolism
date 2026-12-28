package com.goodcontent.nutritionandmetabolism.client;

import com.goodcontent.nutritionandmetabolism.SystemicSalienceMod;
import com.goodcontent.nutritionandmetabolism.nutrition.DietAwardGuard;
import com.goodcontent.nutritionandmetabolism.nutrition.DietBridge;
import com.goodcontent.nutritionandmetabolism.nutrition.NativeDietRoster;
import com.illusivesoulworks.diet.common.data.group.DietGroups;
import com.illusivesoulworks.diet.common.data.suite.DietSuites;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Set;
import java.util.StringJoiner;
import java.util.stream.Collectors;

/** Check Diet's actual client-side synced registry, suite and player tracker on load/reload.
 * The three native packets arrive separately; tolerate only a brief transient disagreement. */
@Mod.EventBusSubscriber(modid = SystemicSalienceMod.MOD_ID, value = Dist.CLIENT)
public final class DietClientRosterGuard {
    private static final String INCOMPLETE = "incomplete";
    private static final String MISMATCH = "complete mismatch";
    private static final SyncWindow WINDOW = new SyncWindow();

    private DietClientRosterGuard() {}

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var client = Minecraft.getInstance();
        var level = client.level;
        var player = client.player;
        if (level == null || player == null || !player.isAlive()) {
            WINDOW.observe(null, null);
            return;
        }
        // Same-dimension respawns replace the local player without replacing the level.
        WINDOW.observe(level, player);
        if (player.tickCount % 20 != 0) return;
        long now = player.tickCount; // The server can jump the client world's game time during initial sync.
        var suite = DietSuites.getSuite(level, "builtin");
        var tracker = DietBridge.tracker(player);
        var nativeGroups = DietGroups.getGroups(level);
        boolean trackerValuesReady = tracker.isPresent() && !tracker.get().getValues().isEmpty();
        if (suite.isEmpty() || nativeGroups.isEmpty() || !trackerValuesReady) {
            if (WINDOW.expired(INCOMPLETE, now, 200)) {
                var missing = new StringJoiner(", ");
                if (suite.isEmpty()) missing.add("builtin suite");
                if (nativeGroups.isEmpty()) missing.add("group registry");
                if (tracker.isEmpty()) missing.add("player tracker");
                else if (!trackerValuesReady) missing.add("tracker values");
                throw new IllegalStateException("Diet config error: native client sync incomplete: " + missing);
            }
            return;
        }
        Set<String> groups = nativeGroups.stream()
                .map(group -> group.getName()).collect(Collectors.toSet());
        Set<String> suiteGroups = suite.get().getGroups().stream()
                .map(group -> group.getName()).collect(Collectors.toSet());
        Set<String> trackerGroups = tracker.get().getValues().keySet();
        String current = (!groups.equals(NativeDietRoster.GROUPS)
                || !suiteGroups.equals(NativeDietRoster.GROUPS)
                || !trackerGroups.equals(NativeDietRoster.GROUPS)
                || !tracker.get().getSuite().equals("builtin"))
                ? "client groups=" + groups + ", suite=" + suiteGroups + ", tracker=" + trackerGroups
                    + ", suite id=" + tracker.get().getSuite() : "";
        if (current.isEmpty()) {
            WINDOW.clearProblem();
            DietAwardGuard.validateRoster(groups, suiteGroups);
        } else {
            WINDOW.checkMismatch(current, now);
        }
    }

    static final class SyncWindow {
        private Object level;
        private Object player;
        private String problem;
        private long since;

        void observe(Object level, Object player) {
            if (this.level != level || this.player != player) {
                this.level = level;
                this.player = player;
                clearProblem();
            }
        }

        void clearProblem() {
            problem = null;
        }

        void checkMismatch(String detail, long now) {
            if (expired(MISMATCH, now, 40))
                throw new IllegalStateException("Diet config error after native client sync: " + detail);
        }

        boolean expired(String problem, long now, long graceTicks) {
            if (!problem.equals(this.problem)) {
                this.problem = problem;
                since = now;
            }
            return now - since >= graceTicks;
        }
    }
}
