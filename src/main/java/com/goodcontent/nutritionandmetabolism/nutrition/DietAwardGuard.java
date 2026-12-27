package com.goodcontent.nutritionandmetabolism.nutrition;

import com.goodcontent.nutritionandmetabolism.SystemicSalienceMod;
import com.illusivesoulworks.diet.api.type.IDietTracker;
import com.illusivesoulworks.diet.common.data.group.DietGroups;
import com.illusivesoulworks.diet.common.data.suite.DietSuites;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Set;
import java.util.stream.Collectors;

/** Invalid native registry/suite/tracker data is a configuration error, never an award to
 * silently discard. Registry validation does not require resolving a serving. */
@Mod.EventBusSubscriber(modid = SystemicSalienceMod.MOD_ID)
public final class DietAwardGuard {
    private DietAwardGuard() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void started(ServerStartedEvent event) {
        validate(event.getServer());
        event.getServer().getPlayerList().getPlayers().forEach(DietAwardGuard::validateTracker);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void reloaded(OnDatapackSyncEvent event) {
        MinecraftServer server = event.getPlayerList().getServer();
        validate(server);
        if (event.getPlayer() != null) return;
        // Diet's tracker may have retained values from the previous suite across reload.
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            tracker(player).initSuite();
            validateAndRepairTracker(player);
            tracker(player).sync();
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void joined(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) validateTracker(player);
    }

    public static void validate(MinecraftServer server) {
        var level = server.overworld();
        var suite = DietSuites.getSuite(level, "builtin").orElseThrow(() ->
                new IllegalStateException("Diet config error: builtin suite missing"));
        var defined = DietGroups.getGroups(level).stream().map(g -> g.getName()).collect(Collectors.toSet());
        var active = suite.getGroups().stream().map(g -> g.getName()).collect(Collectors.toSet());
        validateRoster(defined, active);
        for (var group : DietGroups.getGroups(level)) {
            double multiplier = group.getDecayMultiplier();
            if (!Double.isFinite(multiplier) || multiplier <= 0.0)
                throw new IllegalStateException("Diet config error: " + group.getName()
                        + " decay_multiplier=" + multiplier + " (requires positive)");
        }
    }

    public static void validateRoster(Set<String> defined, Set<String> active) {
        if (!defined.equals(NativeDietRoster.GROUPS) || !active.equals(NativeDietRoster.GROUPS))
            throw new IllegalStateException("Diet config error: defined=" + defined + ", active=" + active
                    + ", expected exactly=" + NativeDietRoster.GROUPS + ". Correct the data pack before play.");
    }

    public static void validateTracker(ServerPlayer player) {
        if (validateAndRepairTracker(player)) tracker(player).sync();
    }

    private static boolean validateAndRepairTracker(ServerPlayer player) {
        IDietTracker tracker = tracker(player);
        validateRoster(DietGroups.getGroups(player.level()).stream().map(g -> g.getName()).collect(Collectors.toSet()),
                DietSuites.getSuite(player.level(), tracker.getSuite()).orElseThrow(() ->
                        new IllegalStateException("Diet config error: missing player suite " + tracker.getSuite()))
                        .getGroups().stream().map(g -> g.getName()).collect(Collectors.toSet()));
        var balances = tracker.getValues();
        if (!tracker.getSuite().equals("builtin") || !balances.keySet().equals(NativeDietRoster.GROUPS))
            throw new IllegalStateException("Diet config error: player " + player.getUUID() + " suite="
                    + tracker.getSuite() + ", tracker=" + balances.keySet());
        return DietBalances.repair(balances, tracker::setValue);
    }

    private static IDietTracker tracker(ServerPlayer player) {
        return DietBridge.tracker(player).orElseThrow(() ->
                new IllegalStateException("Diet config error: missing tracker for " + player.getUUID()));
    }
}
