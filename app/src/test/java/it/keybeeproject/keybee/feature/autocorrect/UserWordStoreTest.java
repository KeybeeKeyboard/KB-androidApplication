package it.keybeeproject.keybee.feature.autocorrect;

import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class UserWordStoreTest {

    private static final float DELTA = 0.0001f;

    @Test
    public void readsWordsNormalisedSortedAndUnique() {
        assertEquals(Arrays.asList("c'ho", "peruzzi"),
                UserWordStore.wordsFromJson("[\"Peruzzi\",\"C'ho\",\"peruzzi\",\"two words\"]"));
    }

    @Test
    public void readsWeightsWithinLimits() {
        LearnedWeights weights = UserWordStore.weightsFromJson("{\"Ciao\":1.5,\"cera\":-9}");
        assertEquals(1.5f, weights.get("ciao"), DELTA);
        assertEquals(EngineWeights.MIN_LEARNED_WEIGHT, weights.get("cera"), DELTA);
    }

    @Test
    public void toleratesMissingOrCorruptData() {
        assertTrue(UserWordStore.wordsFromJson("").isEmpty());
        assertTrue(UserWordStore.wordsFromJson("{oops").isEmpty());
        assertTrue(UserWordStore.wordsFromJson("null").isEmpty());
        assertTrue(UserWordStore.weightsFromJson("").toMap().isEmpty());
        assertTrue(UserWordStore.weightsFromJson("not json").toMap().isEmpty());
        assertTrue(UserWordStore.weightsFromJson("[1,2]").toMap().isEmpty());
    }
}
