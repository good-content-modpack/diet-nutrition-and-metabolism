package com.goodcontent.nutritionandmetabolism.compat;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** Executed in separate actual-JVM classpaths, never mocked provider classes or source-string checks.
 * The present-provider run invokes the actual provider policy directly because standalone JVMs
 * have no Forge registration; native qualification checks provider-initiated registration. */
public final class SpiceBridgeClassloadingTest {
    @Test void actualProviderOptionalInStandaloneJvms(@TempDir Path output) throws Exception {
        String absent = System.getProperty("salience.spiceAbsentClasspath");
        String provider = System.getProperty("salience.spiceProvider");
        assertNotNull(absent);
        assertNotNull(provider);
        assertTrue(Files.isRegularFile(Path.of(provider)));
        for (String mode : new String[]{"absent", "present"}) {
            String classpath = mode.equals("present") ? provider + File.pathSeparator + absent : absent;
            Path log = output.resolve(mode + ".log");
            var process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                    "-Djava.io.tmpdir=" + output, "-cp", classpath, getClass().getName(), mode)
                    .redirectErrorStream(true).redirectOutput(log.toFile()).start();
            try {
                assertTrue(process.waitFor(30, TimeUnit.SECONDS), "Spice classloading timeout: " + mode);
                assertEquals(0, process.exitValue(), () -> read(log));
                assertTrue(read(log).contains("SpiceBridgeClassloadingTest PASS " + mode));
            } finally {
                if (process.isAlive()) process.destroyForcibly().waitFor(10, TimeUnit.SECONDS);
            }
        }
    }

    private static String read(Path log) {
        try { return Files.readString(log); }
        catch (java.io.IOException failure) { throw new java.io.UncheckedIOException(failure); }
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("absent or present");
        ClassLoader loader = SpiceBridgeClassloadingTest.class.getClassLoader();
        if (args[0].equals("absent")) {
            boolean absent = false;
            try { Class.forName("com.goodcontent.spicesandseasoning.core.SpiceMath", false, loader); }
            catch (ClassNotFoundException expected) { absent = true; }
            require(absent, "Actual newmod classes MUST be absent from this process");
            require(!SpiceBridge.available(), "No Forge-loaded optional mod in standalone classloading check");
            zero(SpiceBridge.resolveUnits(null, null)); zero(SpiceBridge.dietGain(1));
            zero(SpiceBridge.miningBonus(1, 3)); zero(SpiceBridge.movementBonus(1, 3));
            zero(SpiceBridge.hpPerUnit()); zero(SpiceBridge.hpCap());
            zero(SpiceBridge.miningCap()); zero(SpiceBridge.movementCap());
            require(!SpiceBridge.isConsumption(null), "Absent damage-source check never links newmod");
            SpiceBridge.applyCompletedUnits(null, 1);
            SpiceBridge.registerExternalCompletionOwner(
                    new net.minecraft.resources.ResourceLocation("nutrition_and_metabolism", "absent_fixture"),
                    stack -> false);
            System.out.println("SpiceBridgeClassloadingTest PASS absent: actual no-newmod classpath, all public fallbacks invoked");
        } else if (args[0].equals("present")) {
            Class<?> provider = Class.forName("com.goodcontent.spicesandseasoning.core.SpiceMath", true, loader);
            require(provider.getProtectionDomain().getCodeSource() != null, "Actual provider code source required");
            Class<?> policy = Class.forName("com.goodcontent.spicesandseasoning.runtime.SpiceRuntimeConfig", true, loader);
            near((double) provider.getMethod("dietGain", double.class).invoke(null, 1d), .2);
            near((double) provider.getMethod("dietGain", double.class).invoke(null, 10d), 1);
            near((double) policy.getMethod("miningBonus", double.class, double.class).invoke(null, 1d, 3d), .4);
            near((double) policy.getMethod("movementBonus", double.class, double.class).invoke(null, 1d, 3d), .2);
            near((double) policy.getMethod("hpPerUnit").invoke(null), 4);
            near((double) policy.getMethod("hpCap").invoke(null), 8);
            near((double) policy.getMethod("miningCap").invoke(null), .4);
            near((double) policy.getMethod("movementCap").invoke(null), .2);
            require(!SpiceBridge.available(), "Classpath alone cannot register a provider or mutate Diet");
            zero(SpiceBridge.resolveUnits(null, null));
            System.out.println("SpiceBridgeClassloadingTest PASS present: actual provider="
                    + provider.getProtectionDomain().getCodeSource().getLocation()
                    + "; real provider config/math invoked; no Forge launch or inferred payment");
        } else throw new IllegalArgumentException(args[0]);
    }
    private static void zero(double value) { near(value, 0); }
    private static void near(double actual, double expected) {
        require(Math.abs(actual - expected) < 1e-9, "Expected " + expected + ", got " + actual);
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
