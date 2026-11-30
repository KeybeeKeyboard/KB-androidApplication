package it.keybeeproject.keybee.feature.autocorrect;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class LearningSignalsTest {

    private static final float DELTA = 0.0001f;

    private static void assertChange(LearningSignals.WeightChange change, String word, float delta) {
        assertEquals(word, change.getWord());
        assertEquals(delta, change.getDelta(), DELTA);
    }

    @Test
    public void confirmsAcceptedCorrectionOnNextWord() {
        LearningSignals signals = new LearningSignals();
        signals.onCorrected("Perche,", "Perché,");
        List<LearningSignals.WeightChange> changes = signals.onWordStarted();
        assertEquals(1, changes.size());
        assertChange(changes.get(0), "perché", EngineWeights.ACCEPT_WEIGHT);
        assertTrue(signals.onWordStarted().isEmpty());
    }

    @Test
    public void confirmsOnlyUnknownKeptWords() {
        LearningSignals signals = new LearningSignals();
        signals.onKept("zioboia", false);
        assertChange(signals.onWordStarted().get(0), "zioboia", EngineWeights.COMMIT_WEIGHT);
        signals.onKept("ciao", true);
        assertTrue(signals.onWordStarted().isEmpty());
    }

    @Test
    public void dropsPendingSignalWhenEdited() {
        LearningSignals signals = new LearningSignals();
        signals.onKept("ciaf", false);
        signals.onEdited();
        assertTrue(signals.onWordStarted().isEmpty());
    }

    @Test
    public void revertsWithOppositeWeights() {
        LearningSignals signals = new LearningSignals();
        signals.onCorrected("cera", "c'era");
        assertEquals("cera", signals.getRevertibleOriginal());
        List<LearningSignals.WeightChange> changes = signals.onReverted();
        assertEquals(2, changes.size());
        assertChange(changes.get(0), "c'era", -EngineWeights.REVERT_REJECT_WEIGHT);
        assertChange(changes.get(1), "cera", EngineWeights.REVERT_KEEP_WEIGHT);
        assertNull(signals.getRevertibleCorrection());
        assertTrue(signals.onWordStarted().isEmpty());
    }

    @Test
    public void learnsPickedSuggestionAndClearsState() {
        LearningSignals signals = new LearningSignals();
        signals.onCorrected("e", "è");
        List<LearningSignals.WeightChange> changes = signals.onPicked("È");
        assertChange(changes.get(0), "è", EngineWeights.PICK_WEIGHT);
        assertNull(signals.getRevertibleOriginal());
        assertTrue(signals.onWordStarted().isEmpty());
    }

    @Test
    public void ignoresUnlearnableText() {
        LearningSignals signals = new LearningSignals();
        assertTrue(signals.onPicked("123").isEmpty());
        assertNull(WordForm.toLearnableWord("a1b"));
        assertEquals("ciao", WordForm.toLearnableWord("Ciao!"));
    }

    @Test
    public void keptWordClearsPreviousRevert() {
        LearningSignals signals = new LearningSignals();
        signals.onCorrected("cera", "c'era");
        signals.onKept("ciao", true);
        assertNull(signals.getRevertibleOriginal());
    }

    @Test
    public void singleRevertDoesNotPromoteWord() {
        assertTrue(EngineWeights.REVERT_KEEP_WEIGHT < EngineWeights.PROMOTION_WEIGHT);
        assertTrue(EngineWeights.REVERT_KEEP_WEIGHT + EngineWeights.COMMIT_WEIGHT >= EngineWeights.PROMOTION_WEIGHT);
    }
}
