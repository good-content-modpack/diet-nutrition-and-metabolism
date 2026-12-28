package com.goodcontent.nutritionandmetabolism.nutrition;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/** Pinned native API boundary, not an in-game beverage acceptance test. */
class NativeBeverageDietContractTest {
    @Test
    void nativeConsumptionResolvesDietApiButCannotBeCalledForEachSip() throws Exception {
        Path jar = Path.of(System.getProperty("salience.nativeDiet"));
        assertEquals("c5f5d5980803259931dfa62236e888fb08ecf70a",
                HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(Files.readAllBytes(jar))));
        Path output = Files.createTempDirectory(Path.of("build"), "native-beverage-diet-").resolve("tracker.txt");
        Process process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "javap").toString(),
                "-p", "-c", "-classpath", jar.toString(),
                "com.illusivesoulworks.diet.common.capability.PlayerDietTracker")
                .redirectErrorStream(true).redirectOutput(output.toFile()).start();
        try {
            assertTrue(process.waitFor(30, TimeUnit.SECONDS), "native javap timeout: " + output);
            assertEquals(0, process.exitValue());
            String bytecode = Files.readString(output);
            int start = bytecode.indexOf("public void consume(net.minecraft.world.item.ItemStack);");
            String consume = bytecode.substring(start, bytecode.indexOf("public float getValue", start));
            assertTrue(consume.contains("DietApi.getInstance"));
            assertTrue(consume.contains("DietApi.get:"));
            assertTrue(consume.contains("fireConsumeStackEvent"));
            assertTrue(consume.contains("Method apply:"));
            String resolver = Files.readString(Path.of("src/main/java/com/goodcontent/nutritionandmetabolism/metabolism/ConsumableProfiles.java"));
            assertTrue(resolver.contains("DietApi.getInstance().get(player, stack).get()"));
            String writer = Files.readString(Path.of("src/main/java/com/goodcontent/nutritionandmetabolism/nutrition/CommittedDietIntake.java"));
            assertTrue(writer.contains("gains.forEach((group, gain) -> diet.setValue"));
            assertTrue(writer.contains("resolveHistoryItem(eatenItem, net.minecraft.core.registries.BuiltInRegistries.ITEM::getOptional)"));
            assertTrue(writer.contains("if (historyItem != null) diet.addEaten(historyItem)"));
            assertTrue(writer.contains("diet.sync()"));
        } finally {
            if (process.isAlive()) {
                process.destroyForcibly();
                assertTrue(process.waitFor(10, TimeUnit.SECONDS), "native javap cleanup failed");
            }
        }
    }
}
