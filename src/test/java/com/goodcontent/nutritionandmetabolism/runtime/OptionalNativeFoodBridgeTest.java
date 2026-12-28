package com.goodcontent.nutritionandmetabolism.runtime;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import static org.junit.jupiter.api.Assertions.*;

class OptionalNativeFoodBridgeTest {
    @Test void coreStartupDoesNotLoadOptionalSpiceEventOrDoubleRegisterPlacedBites() throws Exception {
        String startup = Files.readString(Path.of("src/main/java/com/goodcontent/nutritionandmetabolism/SystemicSalienceMod.java"));
        assertFalse(startup.contains("OptionalNativeFoodBridge.installIfPresent("));
        assertFalse(Files.exists(Path.of("src/main/java/com/goodcontent/nutritionandmetabolism/runtime/NativePlacedIntake.java")));
    }

    @Test void boundProviderOwnsThePlacedReceiptDeduplication(@TempDir Path temp) throws Exception {
        String provider = System.getProperty("salience.spiceProvider");
        assertNotNull(provider);
        Path output = temp.resolve("provider-bytecode.txt");
        String contributions = "com.goodcontent.spicesandseasoning.api.SpiceContributions";
        Process process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "javap").toString(),
                "-p", "-c", "-classpath", provider, contributions, contributions + "$PhysiologyPresent$NativePlaced")
                .redirectErrorStream(true).redirectOutput(output.toFile()).start();
        try {
            assertTrue(process.waitFor(30, TimeUnit.SECONDS), "Spice javap timeout");
            String code = Files.readString(output);
            assertEquals(0, process.exitValue(), code);
            assertTrue(code.contains("installPhysiology()"));
            assertTrue(code.contains("SpiceContributions$PhysiologyPresent.install:()V"));
            assertTrue(code.contains("CommittedServingTokens.\"<init>\":()V"));
            assertTrue(code.contains("CommittedServingTokens.claim:(Ljava/lang/Object;)Z"));
        } finally {
            if (process.isAlive()) process.destroyForcibly().waitFor(10, TimeUnit.SECONDS);
        }
    }
}
