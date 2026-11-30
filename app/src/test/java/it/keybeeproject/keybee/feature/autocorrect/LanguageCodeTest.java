package it.keybeeproject.keybee.feature.autocorrect;

import org.junit.Test;

import it.keybeeproject.keybee.utility.PrefData;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class LanguageCodeTest {

    private static final int UNKNOWN_LAYOUT = 99;

    @Test
    public void mapsKeyboardLanguagesToCodes() {
        assertEquals("en", LanguageCode.of(PrefData.VAL_LAYOUT_ENGLISH));
        assertEquals("it", LanguageCode.of(PrefData.VAL_LAYOUT_ITALIAN));
        assertEquals("es", LanguageCode.of(PrefData.VAL_LAYOUT_SPANISH));
        assertEquals("de", LanguageCode.of(PrefData.VAL_LAYOUT_GERMAN));
        assertNull(LanguageCode.of(PrefData.VAL_LAYOUT_NUMBER));
        assertNull(LanguageCode.of(UNKNOWN_LAYOUT));
    }

}
