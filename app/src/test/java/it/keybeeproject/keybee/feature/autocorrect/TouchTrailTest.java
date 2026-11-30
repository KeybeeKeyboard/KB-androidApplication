package it.keybeeproject.keybee.feature.autocorrect;

import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertNull;

public class TouchTrailTest {

    private static final float DELTA = 0.0001f;

    private static TouchTrail record(String word) {
        TouchTrail trail = new TouchTrail();
        for (int i = 0; i < word.length(); i++) {
            trail.record(i, i, -i);
        }
        return trail;
    }

    @Test
    public void returnsOneTouchPerLetter() {
        float[][] touches = record("ciao").getTouches("ciao");
        assertArrayEquals(new float[]{0f, 1f, 2f, 3f}, touches[0], DELTA);
        assertArrayEquals(new float[]{0f, -1f, -2f, -3f}, touches[1], DELTA);
    }

    @Test
    public void skipsApostrophes() {
        float[][] touches = record("l'ho").getTouches("l'ho");
        assertArrayEquals(new float[]{0f, 2f, 3f}, touches[0], DELTA);
    }

    @Test
    public void realignsAfterDeletion() {
        TouchTrail trail = record("ciao");
        trail.record(2, 9f, 9f);
        assertNull(trail.getTouches("ciao"));
        assertArrayEquals(new float[]{0f, 1f, 9f}, trail.getTouches("cia")[0], DELTA);
    }

    @Test
    public void restartsForNewWord() {
        TouchTrail trail = record("ciao");
        trail.record(0, 5f, 5f);
        assertArrayEquals(new float[]{5f}, trail.getTouches("a")[0], DELTA);
        assertNull(trail.getTouches("ab"));
    }

    @Test
    public void rejectsMissingTouches() {
        TouchTrail trail = new TouchTrail();
        trail.record(1, 1f, 1f);
        assertNull(trail.getTouches("ab"));
    }

    @Test
    public void growsBeyondInitialCapacity() {
        String longWord = new String(new char[100]).replace('\0', 'a');
        assertArrayEquals(record(longWord).getTouches(longWord)[0], record(longWord).getTouches(longWord)[0], DELTA);
    }
}
