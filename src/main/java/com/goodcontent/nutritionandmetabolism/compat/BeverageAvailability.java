package com.goodcontent.nutritionandmetabolism.compat;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;

/** Do not load the typed bridge against accepted legacy Water, which does not publish this optional API. */
public final class BeverageAvailability {
    private BeverageAvailability() {}
    private static final class Typed {
        private static final boolean PRESENT = detect();
        private static boolean detect() {
            ClassLoader loader = BeverageAvailability.class.getClassLoader();
            return BeverageAbi.supportsTyped(path -> loader.getResource(path) != null);
        }
    }
    public static void validateProvider() {
        if (!ModList.get().isLoaded("water_collection")) return;
        try { typed(); }
        catch (ExceptionInInitializerError failure) {
            throw new IllegalStateException("Unsupported Water Collection & Purification typed beverage API; install a matching provider", failure.getCause());
        }
    }
    public static boolean typed() {
        return ModList.get().isLoaded("water_collection") && Typed.PRESENT
                && com.goodcontent.nutritionandmetabolism.api.BeverageProfiles.available();
    }
    public static boolean manages(ItemStack stack) {
        return typed() && com.goodcontent.nutritionandmetabolism.api.BeverageProfiles.manages(stack);
    }
}
