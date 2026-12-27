package com.goodcontent.nutritionandmetabolism.presentation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AspectSoundPathTest {
    @Test @ResourceLock(Resources.LOCALE)
    void registeredSoundNamesAreIndependentOfSystemLocale() {
        Locale before = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            assertEquals("aspect.motion", AspectIdentity.MOTION.soundPath());
            assertEquals("aspect.power", AspectIdentity.POWER.soundPath());
        } finally { Locale.setDefault(before); }
    }
}
