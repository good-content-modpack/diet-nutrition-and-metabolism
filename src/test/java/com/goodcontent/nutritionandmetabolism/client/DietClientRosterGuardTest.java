package com.goodcontent.nutritionandmetabolism.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DietClientRosterGuardTest {
    @Test
    void lateIncompleteSampleGetsItsOwnGracePeriod() {
        var window = new DietClientRosterGuard.SyncWindow();
        window.observe(new Object(), new Object());
        assertFalse(window.expired("incomplete", 25_000, 200));
        assertFalse(window.expired("incomplete", 25_199, 200));
        assertTrue(window.expired("incomplete", 25_200, 200));
    }

    @Test
    void replacingThePlayerInTheSameLevelResetsPendingChecks() {
        var window = new DietClientRosterGuard.SyncWindow();
        var level = new Object();
        var player = new Object();
        window.observe(level, player);
        assertFalse(window.expired("incomplete", 1_000, 200));
        window.observe(level, player);
        assertTrue(window.expired("incomplete", 1_200, 200));
        window.observe(level, new Object());
        assertFalse(window.expired("incomplete", 1_220, 200));
    }

    @Test
    void deadOrDisconnectedAndRecoveredSnapshotsClearPendingChecks() {
        var window = new DietClientRosterGuard.SyncWindow();
        var level = new Object();
        var player = new Object();
        window.observe(level, player);
        assertFalse(window.expired("incomplete", 1_000, 200));
        window.observe(null, null);
        window.observe(level, player);
        assertFalse(window.expired("incomplete", 2_000, 200));
        window.clearProblem();
        assertFalse(window.expired("incomplete", 2_300, 200));
    }

    @Test
    void changingMismatchDetailCannotRestartTheTimeout() {
        var window = new DietClientRosterGuard.SyncWindow();
        window.checkMismatch("first wrong suite", 0);
        window.checkMismatch("second wrong suite", 20);
        var failure = org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class,
                () -> window.checkMismatch("latest wrong suite", 40));
        assertTrue(failure.getMessage().endsWith("latest wrong suite"));
    }

    @Test
    void graceSamplesUseTheLocalPlayerClockNotServerWorldTime() throws java.io.IOException {
        String source = java.nio.file.Files.readString(java.nio.file.Path.of(
                "src/main/java/com/goodcontent/nutritionandmetabolism/client/DietClientRosterGuard.java"));
        assertTrue(source.contains("long now = player.tickCount"));
        assertFalse(source.contains("level.getGameTime()"));
        var window = new DietClientRosterGuard.SyncWindow();
        assertFalse(window.expired("incomplete", 0, 200));
        assertFalse(window.expired("incomplete", 20, 200));
        assertTrue(window.expired("incomplete", 200, 200));
    }

    @Test
    void completeButIncorrectRosterKeepsItsSeparateTimeout() {
        var window = new DietClientRosterGuard.SyncWindow();
        assertFalse(window.expired("wrong roster", 1_000, 40));
        assertFalse(window.expired("incomplete", 1_020, 200));
        assertFalse(window.expired("wrong roster", 1_040, 40));
        assertTrue(window.expired("wrong roster", 1_080, 40));
    }
}
