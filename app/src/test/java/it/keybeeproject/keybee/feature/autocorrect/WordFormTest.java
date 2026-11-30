package it.keybeeproject.keybee.feature.autocorrect;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class WordFormTest {

    @Test
    public void buildsLowercaseKey() {
        assertEquals("perché", WordForm.key("PERCHÉ"));
    }

    @Test
    public void findsEndOfWordBeforePunctuation() {
        assertEquals(6, WordForm.findWordEnd("perche,"));
        assertEquals(6, WordForm.findWordEnd("perche?!"));
        assertEquals(4, WordForm.findWordEnd("ciao"));
        assertEquals(0, WordForm.findWordEnd(",;"));
    }

    @Test
    public void findsWordStartBeforeCursor() {
        assertEquals(5, WordForm.findWordStart("ciao abbandon"));
        assertEquals(6, WordForm.findWordStart("detto l'amic"));
        assertEquals(0, WordForm.findWordStart("perché"));
        assertEquals(5, WordForm.findWordStart("ciao "));
        assertEquals(0, WordForm.findWordStart(""));
    }

    @Test
    public void matchesTypedCase() {
        assertEquals("perché", WordForm.matchCase("perche", "perché"));
        assertEquals("Perché", WordForm.matchCase("Perche", "perché"));
        assertEquals("PERCHÉ", WordForm.matchCase("PERCHE", "perché"));
        assertEquals("L'ho", WordForm.matchCase("Lho", "l'ho"));
        assertEquals("L'HO", WordForm.matchCase("LHO", "l'ho"));
        assertEquals("È", WordForm.matchCase("E", "è"));
    }

    @Test
    public void appliesCaseAndKeepsSuffix() {
        assertEquals("Perché,", WordForm.applyTo("Perche,", "perché"));
        assertEquals("ciao", WordForm.applyTo("ciap", "ciao"));
    }

    @Test
    public void countsTapsWithoutApostrophes() {
        assertEquals(3, WordForm.countTaps("l'ho"));
        assertEquals(4, WordForm.countTaps("ciao"));
    }

    @Test
    public void findsBaseLetter() {
        assertEquals('e', WordForm.baseLetter('è'));
        assertEquals('n', WordForm.baseLetter('ñ'));
        assertEquals('ß', WordForm.baseLetter('ß'));
        assertEquals('a', WordForm.baseLetter('a'));
    }

    @Test
    public void acceptsUserWords() {
        assertEquals("peruzzi", WordForm.toUserWord("  Peruzzi "));
        assertEquals("c'ho", WordForm.toUserWord("C\u2019ho"));
        assertEquals("perché", WordForm.toUserWord("perché"));
    }

    @Test
    public void rejectsInvalidUserWords() {
        assertNull(WordForm.toUserWord(null));
        assertNull(WordForm.toUserWord("   "));
        assertNull(WordForm.toUserWord("two words"));
        assertNull(WordForm.toUserWord("a1b"));
        assertNull(WordForm.toUserWord("e-mail"));
        assertNull(WordForm.toUserWord("'''"));
        assertNull(WordForm.toUserWord(new String(new char[WordForm.MAX_USER_WORD_LENGTH + 1]).replace('\0', 'a')));
    }

    @Test
    public void extractsLearnableWord() {
        assertEquals("ciao", WordForm.toLearnableWord("Ciao!"));
        assertNull(WordForm.toLearnableWord("123"));
    }
}
