package it.keybeeproject.keybee.feature.autocorrect;

import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class WordDictionaryTest {

    private static final float DELTA = 0.0001f;

    @Test
    public void parsesWordsAndFrequencies() {
        WordDictionary dictionary = WordDictionary.parse(Arrays.asList("ciao\t533", "l'ho\t500"));
        assertTrue(dictionary.contains("CIAO"));
        assertEquals(5.33f, dictionary.getZipf("ciao"), DELTA);
        assertEquals(1, dictionary.getEntries(3).size());
        assertEquals("l'ho", dictionary.getEntries(3).get(0).getWord());
    }

    @Test
    public void ignoresMalformedLines() {
        WordDictionary dictionary = WordDictionary.parse(Arrays.asList("", "ciao", "ciao\tabc", "\t500", "a\tb\tc"));
        assertFalse(dictionary.contains("ciao"));
        assertTrue(dictionary.getEntries(4).isEmpty());
    }

    @Test
    public void keepsFirstOccurrenceIgnoringCase() {
        WordDictionary dictionary = WordDictionary.parse(Arrays.asList("ciao\t533", "Ciao\t100"));
        assertEquals(5.33f, dictionary.getZipf("ciao"), DELTA);
        assertEquals(1, dictionary.getEntries(4).size());
    }

    @Test
    public void storesWordsAsKeys() {
        WordDictionary dictionary = WordDictionary.fromWords(Arrays.asList("Peruzzi", ""), 6f);
        assertEquals("peruzzi", dictionary.getEntries(7).get(0).getWord());
        assertEquals(6f, dictionary.getZipf("PERUZZI"), DELTA);
    }


    @Test
    public void returnsZeroForUnknownWord() {
        assertEquals(0f, WordDictionary.empty().getZipf("ciao"), DELTA);
    }
}
