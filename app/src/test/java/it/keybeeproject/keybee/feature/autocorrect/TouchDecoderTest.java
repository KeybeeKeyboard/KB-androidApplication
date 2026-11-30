package it.keybeeproject.keybee.feature.autocorrect;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class TouchDecoderTest {

    private static final String[] ROWS = {"qwertyuiop", "asdfghjkl", "zxcvbnm"};
    private static final float[] ROW_OFFSETS = {0f, 0.5f, 1.5f};
    private static final float KEY_WIDTH = 1f;
    private static final String ITALIAN_DICTIONARY = "src/main/assets/dictionary/it.txt";
    private static final String ITALIAN_ELISIONS = "src/main/assets/elisions/it.txt";
    private static final ElisionRules ELISIONS = ElisionRules.parse(Arrays.asList("initials\taeiouh", "prefix\tl'", "prefix\tc'",
            "prefix\tdell'"));
    private static final LearnedWeights NO_LEARNING = new LearnedWeights();
    private static final long MAX_DECODE_MILLIS = 50;
    private static final float PERSONAL_ZIPF = 6f;

    private static final KeyLayout LAYOUT = createLayout();
    private static final WordDictionary DICTIONARY = WordDictionary.parse(Arrays.asList(
            "ciao\t533",
            "perché\t618",
            "perche\t495",
            "e\t746",
            "è\t710",
            "casa\t560",
            "cosa\t620",
            "l'ho\t500",
            "lho\t268"));

    private static KeyLayout createLayout() {
        int keyCount = 0;
        for (String row : ROWS) {
            keyCount += row.length();
        }
        char[] letters = new char[keyCount];
        float[] centerX = new float[keyCount];
        float[] centerY = new float[keyCount];
        int key = 0;
        for (int row = 0; row < ROWS.length; row++) {
            for (int column = 0; column < ROWS[row].length(); column++) {
                letters[key] = ROWS[row].charAt(column);
                centerX[key] = ROW_OFFSETS[row] + column * KEY_WIDTH;
                centerY[key] = row * KEY_WIDTH;
                key++;
            }
        }
        return new KeyLayout(letters, centerX, centerY, KEY_WIDTH);
    }

    private static float[][] touchesOn(String letters) {
        float[][] touches = new float[2][WordForm.countTaps(letters)];
        int tap = 0;
        for (int i = 0; i < letters.length(); i++) {
            if (letters.charAt(i) == WordForm.APOSTROPHE) {
                continue;
            }
            int key = LAYOUT.findKey(letters.charAt(i));
            touches[0][tap] = LAYOUT.getCenterX(key);
            touches[1][tap] = LAYOUT.getCenterY(key);
            tap++;
        }
        return touches;
    }

    private static TouchDecoder.Result decodeCenters(String typed, ElisionRules elisions, WordDictionary... dictionaries) {
        float[][] touches = touchesOn(typed);
        return TouchDecoder.decode(typed, touches[0], touches[1], LAYOUT, elisions, NO_LEARNING, dictionaries);
    }

    private static TouchDecoder.Result decodeCenters(String typed, WordDictionary... dictionaries) {
        float[][] touches = touchesOn(typed);
        return TouchDecoder.decode(typed, touches[0], touches[1], LAYOUT, ELISIONS, NO_LEARNING, dictionaries);
    }

    @Test
    public void keepsExactKnownWord() {
        TouchDecoder.Result result = decodeCenters("ciao", DICTIONARY);
        assertNull(result.getCorrection());
        assertEquals("ciao", result.getCandidates().get(0));
    }

    @Test
    public void correctsNeighbourKey() {
        assertEquals("ciao", decodeCenters("ciap", DICTIONARY).getCorrection());
        assertEquals("ciao", decodeCenters("ciai", DICTIONARY).getCorrection());
    }

    @Test
    public void correctsTouchBetweenKeys() {
        float[][] touches = touchesOn("ciap");
        touches[0][3] -= 0.45f;
        assertEquals("ciao", TouchDecoder.decode("ciap", touches[0], touches[1], LAYOUT, ELISIONS, NO_LEARNING, DICTIONARY)
                .getCorrection());
    }

    @Test
    public void ignoresTouchesFarFromEveryWord() {
        assertNull(decodeCenters("pppp", DICTIONARY).getCorrection());
    }

    @Test
    public void correctsSeveralNeighbourKeys() {
        assertEquals("cosa", decodeCenters("ciaz", DICTIONARY).getCorrection());
    }

    @Test
    public void restoresAccentByFrequency() {
        assertEquals("perché", decodeCenters("perche", DICTIONARY).getCorrection());
    }

    @Test
    public void keepsAmbiguousAccent() {
        assertNull(decodeCenters("e", DICTIONARY).getCorrection());
    }

    @Test
    public void restoresApostrophe() {
        assertEquals("l'ho", decodeCenters("lho", DICTIONARY).getCorrection());
    }

    @Test
    public void protectsKnownWordAgainstSmallGain() {
        assertNull(decodeCenters("casa", DICTIONARY).getCorrection());
    }

    @Test
    public void returnsRankedCandidates() {
        List<String> candidates = decodeCenters("cosa", DICTIONARY).getCandidates();
        assertEquals("cosa", candidates.get(0));
        assertTrue(candidates.contains("casa"));
    }

    @Test
    public void returnsEmptyWhenTouchesDoNotMatchWord() {
        float[][] touches = touchesOn("cia");
        TouchDecoder.Result result = TouchDecoder.decode("ciao", touches[0], touches[1], LAYOUT, ELISIONS, NO_LEARNING, DICTIONARY);
        assertTrue(result.getCandidates().isEmpty());
        assertNull(result.getCorrection());
    }

    @Test
    public void returnsEmptyForUnmappableWord() {
        float[][] touches = touchesOn("cia");
        assertTrue(TouchDecoder.decode("ci4", touches[0], touches[1], LAYOUT, ELISIONS, NO_LEARNING, DICTIONARY)
                .getCandidates().isEmpty());
    }

    @Test
    public void decodesWithRealItalianDictionary() throws IOException {
        List<String> lines = Files.readAllLines(Paths.get(ITALIAN_DICTIONARY), StandardCharsets.UTF_8);
        WordDictionary dictionary = WordDictionary.parse(lines);
        ElisionRules elisions = ElisionRules.parse(Files.readAllLines(Paths.get(ITALIAN_ELISIONS), StandardCharsets.UTF_8));
        assertEquals("ciao", decodeCenters("ciap", elisions, dictionary).getCorrection());
        assertEquals("perché", decodeCenters("perche", elisions, dictionary).getCorrection());
        assertEquals("più", decodeCenters("piu", elisions, dictionary).getCorrection());
        assertEquals("l'amico", decodeCenters("lamico", elisions, dictionary).getCorrection());
        assertEquals("dell'acqua", decodeCenters("dellacqua", elisions, dictionary).getCorrection());
        assertEquals("c'era", decodeCenters("cera", elisions, dictionary).getCorrection());
        assertEquals("c'ho", decodeCenters("cho", elisions, dictionary).getCorrection());
        assertEquals("l'ho", decodeCenters("lho", elisions, dictionary).getCorrection());
        assertNull(decodeCenters("e", elisions, dictionary).getCorrection());
        assertNull(decodeCenters("ciao", elisions, dictionary).getCorrection());
        assertNull(decodeCenters("luna", elisions, dictionary).getCorrection());
        assertNull(decodeCenters("lago", elisions, dictionary).getCorrection());
        long start = System.nanoTime();
        decodeCenters("qualcosa", elisions, dictionary);
        long elapsedMillis = (System.nanoTime() - start) / 1_000_000;
        assertTrue("decode took " + elapsedMillis + " ms", elapsedMillis < MAX_DECODE_MILLIS);
    }

    @Test
    public void suggestsPersonalWord() {
        WordDictionary personal = WordDictionary.fromWords(Arrays.asList("peruzzi"), PERSONAL_ZIPF);
        assertEquals("peruzzi", decodeCenters("peruzzu", DICTIONARY, personal).getCorrection());
    }

    @Test
    public void prefersSameKeysOverFrequentNeighbour() {
        WordDictionary base = WordDictionary.parse(Arrays.asList("che\t736", "cho\t358"));
        WordDictionary personal = WordDictionary.fromWords(Arrays.asList("c'ho"), PERSONAL_ZIPF);
        float[][] touches = touchesOn("cho");
        touches[0][2] -= 0.4f;
        TouchDecoder.Result result = TouchDecoder.decode("cho", touches[0], touches[1], LAYOUT, ElisionRules.empty(), NO_LEARNING,
                base, personal);
        assertEquals("c'ho", result.getCorrection());
        assertEquals("c'ho", result.getCandidates().get(0));
    }

    @Test
    public void appliesElisionWhenTypedWordIsUnknown() {
        WordDictionary base = WordDictionary.parse(Arrays.asList("amico\t523", "acqua\t529"));
        assertEquals("l'amico", decodeCenters("lamico", base).getCorrection());
        assertEquals("dell'acqua", decodeCenters("dellacqua", base).getCorrection());
    }

    @Test
    public void keepsFrequentWordAgainstElision() {
        WordDictionary base = WordDictionary.parse(Arrays.asList("luna\t474", "una\t694", "lago\t464", "ago\t219"));
        assertNull(decodeCenters("luna", base).getCorrection());
        assertNull(decodeCenters("lago", base).getCorrection());
    }

    @Test
    public void protectsPersonalWord() {
        WordDictionary base = WordDictionary.parse(Arrays.asList("cosa\t620"));
        WordDictionary personal = WordDictionary.fromWords(Arrays.asList("ciaz"), PERSONAL_ZIPF);
        assertNull(decodeCenters("ciaz", base, personal).getCorrection());
        assertEquals("cosa", decodeCenters("ciaz", base).getCorrection());
    }

    @Test
    public void mergesDuplicateCandidates() {
        WordDictionary personal = WordDictionary.fromWords(Arrays.asList("Ciao"), PERSONAL_ZIPF);
        List<String> candidates = decodeCenters("ciao", DICTIONARY, personal).getCandidates();
        int occurrences = 0;
        for (String candidate : candidates) {
            if (candidate.equalsIgnoreCase("ciao")) {
                occurrences++;
            }
        }
        assertEquals(1, occurrences);
    }

    @Test
    public void learnsAccentFromPicks() {
        WordDictionary base = WordDictionary.parse(Arrays.asList("e\t746", "è\t710"));
        LearnedWeights learning = new LearnedWeights();
        float[][] touches = touchesOn("e");
        assertNull(TouchDecoder.decode("e", touches[0], touches[1], LAYOUT, ELISIONS, learning, base).getCorrection());
        learning.add("è", 1f);
        learning.add("è", 1f);
        assertEquals("è", TouchDecoder.decode("e", touches[0], touches[1], LAYOUT, ELISIONS, learning, base)
                .getCorrection());
    }

    @Test
    public void learnsToKeepWordAfterReverts() {
        WordDictionary base = WordDictionary.parse(Arrays.asList("cera\t383", "era\t625"));
        LearnedWeights learning = new LearnedWeights();
        float[][] touches = touchesOn("cera");
        assertEquals("c'era", TouchDecoder.decode("cera", touches[0], touches[1], LAYOUT, ELISIONS, learning, base)
                .getCorrection());
        learning.add("cera", 1.5f);
        learning.add("c'era", -1.5f);
        assertNull(TouchDecoder.decode("cera", touches[0], touches[1], LAYOUT, ELISIONS, learning, base)
                .getCorrection());
    }

    @Test
    public void protectsUnknownWordLearnedByUser() {
        WordDictionary base = WordDictionary.parse(Arrays.asList("cosa\t620"));
        LearnedWeights learning = new LearnedWeights();
        float[][] touches = touchesOn("ciaz");
        assertEquals("cosa", TouchDecoder.decode("ciaz", touches[0], touches[1], LAYOUT, ELISIONS, learning, base)
                .getCorrection());
        learning.add("ciaz", 3f);
        assertNull(TouchDecoder.decode("ciaz", touches[0], touches[1], LAYOUT, ELISIONS, learning, base)
                .getCorrection());
    }

    @Test
    public void neverReplacesKnownWordWithNeighbour() {
        WordDictionary base = WordDictionary.parse(Arrays.asList("abbandono\t422", "arrendono\t900", "ciaz\t100",
                "cosa\t900"));
        assertNull(decodeCenters("abbandono", base).getCorrection());
        assertNull(decodeCenters("ciaz", base).getCorrection());
    }

    @Test
    public void stillRestoresAccentOfKnownWord() {
        WordDictionary base = WordDictionary.parse(Arrays.asList("perche\t495", "perché\t618", "perchi\t900"));
        assertEquals("perché", decodeCenters("perche", base).getCorrection());
    }

    @Test
    public void keepsCorrectlyTypedElision() {
        WordDictionary base = WordDictionary.parse(Arrays.asList("amico\t523", "lamina\t900"));
        assertNull(decodeCenters("l'amico", base).getCorrection());
    }
}
