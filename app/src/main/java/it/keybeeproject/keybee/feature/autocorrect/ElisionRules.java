package it.keybeeproject.keybee.feature.autocorrect;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ElisionRules {

    private static final String FIELD_SEPARATOR = "\t";
    private static final int FIELD_COUNT = 2;
    private static final String INITIALS_KEY = "initials";
    private static final String PREFIX_KEY = "prefix";

    private final String elidableInitials;
    private final List<String> prefixes;

    private ElisionRules(String elidableInitials, List<String> prefixes) {
        this.elidableInitials = elidableInitials;
        this.prefixes = prefixes;
    }

    public static ElisionRules empty() {
        return new ElisionRules("", Collections.<String>emptyList());
    }

    public static ElisionRules parse(List<String> lines) {
        String elidableInitials = "";
        List<String> prefixes = new ArrayList<>();
        for (String line : lines) {
            String[] fields = line.split(FIELD_SEPARATOR);
            if (fields.length != FIELD_COUNT) {
                continue;
            }
            String value = WordForm.key(fields[1].trim());
            switch (fields[0].trim()) {
                case INITIALS_KEY:
                    elidableInitials = value;
                    break;
                case PREFIX_KEY:
                    if (value.length() > 1 && value.charAt(value.length() - 1) == WordForm.APOSTROPHE) {
                        prefixes.add(value.substring(0, value.length() - 1));
                    }
                    break;
                default:
                    break;
            }
        }
        return new ElisionRules(elidableInitials, prefixes);
    }

    public List<String> expand(String typedWord) {
        List<String> forms = new ArrayList<>();
        if (typedWord.indexOf(WordForm.APOSTROPHE) >= 0) {
            return forms;
        }
        for (String prefix : prefixes) {
            if (typedWord.length() > prefix.length() && typedWord.startsWith(prefix)
                    && isElidable(typedWord.charAt(prefix.length()))) {
                forms.add(prefix + WordForm.APOSTROPHE + typedWord.substring(prefix.length()));
            }
        }
        return forms;
    }

    public boolean isElidedForm(String word) {
        int apostrophe = word.indexOf(WordForm.APOSTROPHE);
        if (apostrophe <= 0 || apostrophe != word.lastIndexOf(WordForm.APOSTROPHE)
                || apostrophe == word.length() - 1 || !isElidable(word.charAt(apostrophe + 1))) {
            return false;
        }
        return prefixes.contains(word.substring(0, apostrophe));
    }

    public static String getElidedWord(String form) {
        return form.substring(form.indexOf(WordForm.APOSTROPHE) + 1);
    }

    private boolean isElidable(char initial) {
        return elidableInitials.indexOf(WordForm.baseLetter(initial)) >= 0;
    }
}
