package it.keybeeproject.keybee.feature.autocorrect;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class WordDictionary {

    private static final String FIELD_SEPARATOR = "\t";
    private static final int FIELD_COUNT = 2;
    private static final float ZIPF_SCALE = 100f;

    private final Map<Integer, List<Entry>> entriesByTapCount;
    private final Map<String, Entry> entriesByWord;

    private WordDictionary(Map<Integer, List<Entry>> entriesByTapCount, Map<String, Entry> entriesByWord) {
        this.entriesByTapCount = entriesByTapCount;
        this.entriesByWord = entriesByWord;
    }

    public static WordDictionary empty() {
        return new WordDictionary(Collections.<Integer, List<Entry>>emptyMap(), Collections.<String, Entry>emptyMap());
    }

    public static WordDictionary parse(List<String> lines) {
        Map<Integer, List<Entry>> entriesByTapCount = new HashMap<>();
        Map<String, Entry> entriesByWord = new HashMap<>();
        for (String line : lines) {
            String[] fields = line.split(FIELD_SEPARATOR);
            if (fields.length != FIELD_COUNT || fields[0].isEmpty()) {
                continue;
            }
            float zipf;
            try {
                zipf = Integer.parseInt(fields[1].trim()) / ZIPF_SCALE;
            } catch (NumberFormatException e) {
                continue;
            }
            addEntry(entriesByTapCount, entriesByWord, fields[0], zipf);
        }
        return new WordDictionary(entriesByTapCount, entriesByWord);
    }

    public static WordDictionary fromWords(Collection<String> words, float zipf) {
        Map<Integer, List<Entry>> entriesByTapCount = new HashMap<>();
        Map<String, Entry> entriesByWord = new HashMap<>();
        for (String word : words) {
            if (!word.isEmpty()) {
                addEntry(entriesByTapCount, entriesByWord, word, zipf);
            }
        }
        return new WordDictionary(entriesByTapCount, entriesByWord);
    }

    private static void addEntry(Map<Integer, List<Entry>> entriesByTapCount, Map<String, Entry> entriesByWord,
                                 String word, float zipf) {
        String key = WordForm.key(word);
        if (entriesByWord.containsKey(key)) {
            return;
        }
        Entry entry = new Entry(key, zipf);
        entriesByWord.put(key, entry);
        int tapCount = WordForm.countTaps(key);
        List<Entry> entries = entriesByTapCount.get(tapCount);
        if (entries == null) {
            entries = new ArrayList<>();
            entriesByTapCount.put(tapCount, entries);
        }
        entries.add(entry);
    }

    public List<Entry> getEntries(int tapCount) {
        List<Entry> entries = entriesByTapCount.get(tapCount);
        if (entries == null) {
            return Collections.emptyList();
        }
        return entries;
    }

    public boolean contains(String word) {
        return entriesByWord.containsKey(WordForm.key(word));
    }

    public float getZipf(String word) {
        Entry entry = entriesByWord.get(WordForm.key(word));
        if (entry == null) {
            return 0f;
        }
        return entry.getZipf();
    }

    public static final class Entry {

        private final String word;
        private final float zipf;

        private Entry(String word, float zipf) {
            this.word = word;
            this.zipf = zipf;
        }

        public String getWord() {
            return word;
        }

        public float getZipf() {
            return zipf;
        }
    }
}
