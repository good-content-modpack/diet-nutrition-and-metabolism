package com.goodcontent.nutritionandmetabolism;

import com.goodcontent.nutritionandmetabolism.config.SalienceConfig;
import com.goodcontent.nutritionandmetabolism.network.SalienceNetwork;
import com.goodcontent.nutritionandmetabolism.presentation.ModSounds;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(SystemicSalienceMod.MOD_ID)
public final class SystemicSalienceMod {
    public static final String MOD_ID = "nutrition_and_metabolism";

    public SystemicSalienceMod() {
        com.goodcontent.nutritionandmetabolism.diagnostics.RuntimeDiagnostics.initialize();
        var bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModSounds.register(bus);
        com.goodcontent.nutritionandmetabolism.clothing.WoolClothing.register(bus);
        bus.addListener((net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent event) ->
                com.goodcontent.nutritionandmetabolism.compat.BeverageAvailability.validateProvider());
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, SalienceConfig.SPEC);
        SalienceNetwork.init();
        if (net.minecraftforge.fml.ModList.get().isLoaded("deaths_door"))
            com.goodcontent.nutritionandmetabolism.recovery.PaidHealthGate.install();
        if (net.minecraftforge.fml.ModList.get().isLoaded("cold_sweat"))
            com.goodcontent.nutritionandmetabolism.climate.AmbientRateSeam.register();
        // Water registers its own profile/paid-sip adapter when present; the core
        // never discovers or classloads a provider implementation.
        // Spice initiates its optional event adapter after registration; this core
        // never loads Spice's event class or supplies a second placed-bite subscriber.
    }
}
