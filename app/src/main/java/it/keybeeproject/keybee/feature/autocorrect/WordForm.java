package it.keybeeproject.keybee.feature.autocorrect;

import java.text.Normalizer;
import java.util.Locale;

public final class WordForm {

    public static final char APOSTROPHE = '\'';
    public static final int MAX_USER_WORD_LENGTH = 40;

    private static final String TYPOGRAPHIC_APOSTROPHE = "’";

    private WordForm() {
    }

    public static String key(String word) {
        return word.toLowerCase(Locale.ROOT);
    }

    public static int countTaps(String word) {
        int tapCount = 0;
        for (int i = 0; i < word.length(); i++) {
            if (word.charAt(i) != APOSTROPHE) {
                tapCount++;
            }
        }
        return tapCount;
    }

    public static char baseLetter(char letter) {
        String decomposed = Normalizer.normalize(String.valueOf(letter), Normalizer.Form.NFD);
        if (decomposed.isEmpty()) {
            return letter;
        }
        return decomposed.charAt(0);
    }

    public static boolean isWordChar(char character) {
        return Character.isLetter(character) || character == APOSTROPHE;
    }

    public static int findWordStart(CharSequence text) {
        int wordStart = text.length();
        while (wordStart > 0 && isWordChar(text.charAt(wordStart - 1))) {
            wordStart--;
        }
        return wordStart;
    }

    public static int findWordEnd(String text) {
        int wordEnd = text.length();
        while (wordEnd > 0 && !Character.isLetter(text.charAt(wordEnd - 1))) {
            wordEnd--;
        }
        return wordEnd;
    }

    public static String applyTo(String typedText, String candidate) {
        int wordEnd = findWordEnd(typedText);
        return matchCase(typedText.substring(0, wordEnd), candidate) + typedText.substring(wordEnd);
    }

    public static String matchCase(String typedWord, String replacement) {
        if (typedWord.isEmpty() || replacement.isEmpty()) {
            return replacement;
        }
        if (typedWord.length() > 1 && typedWord.equals(typedWord.toUpperCase(Locale.ROOT))
                && !typedWord.equals(key(typedWord))) {
            return replacement.toUpperCase(Locale.ROOT);
        }
        if (Character.isUpperCase(typedWord.charAt(0))) {
            return Character.toUpperCase(replacement.charAt(0)) + replacement.substring(1);
        }
        return replacement;
    }

    public static String toUserWord(String input) {
        if (input == null) {
            return null;
        }
        String word = key(input.trim().replace(TYPOGRAPHIC_APOSTROPHE, String.valueOf(APOSTROPHE)));
        if (word.isEmpty() || word.length() > MAX_USER_WORD_LENGTH) {
            return null;
        }
        boolean hasLetter = false;
        for (int i = 0; i < word.length(); i++) {
            char character = word.charAt(i);
            if (!isWordChar(character)) {
                return null;
            }
            if (Character.isLetter(character)) {
                hasLetter = true;
            }
        }
        if (!hasLetter) {
            return null;
        }
        return word;
    }

    public static String toLearnableWord(String typedText) {
        return toUserWord(typedText.substring(0, findWordEnd(typedText)));
    }
}
