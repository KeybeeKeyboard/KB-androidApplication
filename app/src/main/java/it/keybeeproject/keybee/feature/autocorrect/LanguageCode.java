package it.keybeeproject.keybee.feature.autocorrect;

import it.keybeeproject.keybee.utility.PrefData;

public final class LanguageCode {

    private LanguageCode() {
    }

    public static String of(int languageLayout) {
        switch (languageLayout) {
            case PrefData.VAL_LAYOUT_ENGLISH:
                return "en";
            case PrefData.VAL_LAYOUT_ITALIAN:
                return "it";
            case PrefData.VAL_LAYOUT_SPANISH:
                return "es";
            case PrefData.VAL_LAYOUT_GERMAN:
                return "de";
            default:
                return null;
        }
    }
}
