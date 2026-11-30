package it.keybeeproject.keybee.feature.autocorrect;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class KeyLayoutTest {

    private static final float DELTA = 0.0001f;
    private static final KeyLayout LAYOUT = new KeyLayout(new char[]{'a', 'E', 'o'},
            new float[]{0f, 1f, 2f}, new float[]{0f, 0f, 1f}, 1f);

    @Test
    public void findsKeysIgnoringCase() {
        assertEquals(0, LAYOUT.findKey('A'));
        assertEquals(1, LAYOUT.findKey('e'));
    }

    @Test
    public void mapsAccentedLettersToBaseKey() {
        assertEquals(1, LAYOUT.findKey('è'));
        assertEquals(1, LAYOUT.findKey('É'));
        assertEquals(2, LAYOUT.findKey('ò'));
    }

    @Test
    public void returnsNoKeyForMissingLetters() {
        assertEquals(KeyLayout.NO_KEY, LAYOUT.findKey('z'));
        assertEquals(KeyLayout.NO_KEY, LAYOUT.findKey('ù'));
        assertEquals(KeyLayout.NO_KEY, LAYOUT.findKey('4'));
    }

    @Test
    public void exposesKeyGeometry() {
        assertEquals(2f, LAYOUT.getCenterX(2), DELTA);
        assertEquals(1f, LAYOUT.getCenterY(2), DELTA);
        assertEquals(1f, LAYOUT.getKeyWidth(), DELTA);
    }

    @Test
    public void recognisesOnlyLowercaseLettersAsTextKeys() {
        assertTrue(KeyLayout.isTextKey('b'));
        assertTrue(KeyLayout.isTextKey('ß'));
        assertTrue(KeyLayout.isTextKey('ñ'));
        assertFalse(KeyLayout.isTextKey((char) 66));
        assertFalse(KeyLayout.isTextKey((char) 67));
        assertFalse(KeyLayout.isTextKey((char) -111));
        assertFalse(KeyLayout.isTextKey((char) -122));
        assertFalse(KeyLayout.isTextKey('7'));
    }

    @Test
    public void resolvesLettersOutsideDirectTable() {
        KeyLayout greek = new KeyLayout(new char[]{'α', 'a'}, new float[]{0f, 1f}, new float[]{0f, 0f}, 1f);
        assertEquals(0, greek.findKey('Α'));
        assertEquals(0, greek.findKey('ά'));
        assertEquals(KeyLayout.NO_KEY, greek.findKey('ω'));
        assertEquals(1, greek.findKey('à'));
        assertEquals(1, greek.findKey('à'));
    }
}
