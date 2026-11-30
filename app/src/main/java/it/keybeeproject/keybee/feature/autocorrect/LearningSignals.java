package it.keybeeproject.keybee.feature.autocorrect;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class LearningSignals {

    private String pendingWord;
    private float pendingWeight;
    private String revertibleOriginal;
    private String revertibleCorrection;

    public void onCorrected(String original, String correction) {
        revertibleOriginal = original;
        revertibleCorrection = correction;
        setPending(WordForm.toLearnableWord(correction), EngineWeights.ACCEPT_WEIGHT);
    }

    public void onKept(String learnableWord, boolean isKnown) {
        clearRevert();
        pendingWord = null;
        if (learnableWord != null && !isKnown) {
            setPending(learnableWord, EngineWeights.COMMIT_WEIGHT);
        }
    }

    public List<WeightChange> onWordStarted() {
        if (pendingWord == null) {
            return Collections.emptyList();
        }
        List<WeightChange> changes = Collections.singletonList(new WeightChange(pendingWord, pendingWeight));
        pendingWord = null;
        return changes;
    }

    public List<WeightChange> onPicked(String suggestion) {
        clearRevert();
        pendingWord = null;
        String word = WordForm.toLearnableWord(suggestion);
        if (word == null) {
            return Collections.emptyList();
        }
        return Collections.singletonList(new WeightChange(word, EngineWeights.PICK_WEIGHT));
    }

    public void onEdited() {
        pendingWord = null;
    }

    public List<WeightChange> onReverted() {
        List<WeightChange> changes = new ArrayList<>();
        String correctedWord = revertibleCorrection == null ? null : WordForm.toLearnableWord(revertibleCorrection);
        String originalWord = revertibleOriginal == null ? null : WordForm.toLearnableWord(revertibleOriginal);
        if (correctedWord != null) {
            changes.add(new WeightChange(correctedWord, -EngineWeights.REVERT_REJECT_WEIGHT));
        }
        if (originalWord != null) {
            changes.add(new WeightChange(originalWord, EngineWeights.REVERT_KEEP_WEIGHT));
        }
        clearRevert();
        pendingWord = null;
        return changes;
    }

    public String getRevertibleOriginal() {
        return revertibleOriginal;
    }

    public String getRevertibleCorrection() {
        return revertibleCorrection;
    }

    public void clearRevert() {
        revertibleOriginal = null;
        revertibleCorrection = null;
    }

    private void setPending(String word, float weight) {
        pendingWord = word;
        pendingWeight = weight;
    }

    public static final class WeightChange {

        private final String word;
        private final float delta;

        WeightChange(String word, float delta) {
            this.word = word;
            this.delta = delta;
        }

        public String getWord() {
            return word;
        }

        public float getDelta() {
            return delta;
        }
    }
}
