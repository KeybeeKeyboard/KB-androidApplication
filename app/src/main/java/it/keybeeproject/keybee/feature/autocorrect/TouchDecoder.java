package it.keybeeproject.keybee.feature.autocorrect;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class TouchDecoder {

    private static final float LN_10 = (float) Math.log(10);
    private static final int CANDIDATE_COUNT = 3;

    private TouchDecoder() {
    }

    public static Result decode(String typedWord, float[] touchX, float[] touchY, KeyLayout layout,
                                      ElisionRules elisionRules, LearnedWeights learnedWeights,
                                      WordDictionary... dictionaries) {
        String typed = WordForm.key(typedWord);
        int tapCount = touchX.length;
        int[] typedKeys = new int[tapCount];
        if (tapCount == 0 || touchY.length != tapCount || !findKeys(typed, layout, typedKeys)) {
            return Result.empty();
        }
        float spread = EngineWeights.TOUCH_SPREAD * layout.getKeyWidth();
        float distanceWeight = 1f / (2f * spread * spread * LN_10);
        float typedDictionaryZipf = findZipf(typed, dictionaries);
        if (Float.isNaN(typedDictionaryZipf) && elisionRules.isElidedForm(typed)) {
            typedDictionaryZipf = findZipf(ElisionRules.getElidedWord(typed), dictionaries)
                    - EngineWeights.ELISION_PENALTY;
        }
        boolean isTypedKnown = !Float.isNaN(typedDictionaryZipf);
        float typedZipf = (isTypedKnown ? typedDictionaryZipf : EngineWeights.UNKNOWN_WORD_ZIPF)
                + learnedWeights.get(typed);
        float typedSpatial = scoreKeys(typedKeys, touchX, touchY, layout, distanceWeight);

        CandidateRanking ranking = new CandidateRanking();
        String sameKeysWord = null;
        float sameKeysZipf = Float.NEGATIVE_INFINITY;
        int[] keys = new int[tapCount];
        for (WordDictionary dictionary : dictionaries) {
            for (WordDictionary.Entry entry : dictionary.getEntries(tapCount)) {
                String word = entry.getWord();
                if (!findKeys(word, layout, keys)) {
                    continue;
                }
                float zipf = entry.getZipf() + learnedWeights.get(word);
                ranking.offer(word, scoreKeys(keys, touchX, touchY, layout, distanceWeight) + zipf);
                if (zipf > sameKeysZipf && !word.equals(typed) && Arrays.equals(keys, typedKeys)) {
                    sameKeysWord = word;
                    sameKeysZipf = zipf;
                }
            }
        }
        for (String form : elisionRules.expand(typed)) {
            float elidedZipf = findZipf(ElisionRules.getElidedWord(form), dictionaries);
            if (Float.isNaN(elidedZipf)) {
                continue;
            }
            float zipf = elidedZipf - EngineWeights.ELISION_PENALTY + learnedWeights.get(form);
            ranking.offer(form, typedSpatial + zipf);
            if (zipf > sameKeysZipf) {
                sameKeysWord = form;
                sameKeysZipf = zipf;
            }
        }

        String correction = null;
        if (sameKeysWord != null && sameKeysZipf - typedZipf >= EngineWeights.SAME_KEYS_MARGIN) {
            correction = sameKeysWord;
        } else if (!isTypedKnown) {
            correction = chooseNeighbourCorrection(typed, typedKeys, typedSpatial + typedZipf, ranking, layout);
        }
        return new Result(ranking.toCandidates(correction), correction);
    }

    private static String chooseNeighbourCorrection(String typed, int[] typedKeys, float typedScore,
                                                    CandidateRanking ranking, KeyLayout layout) {
        String bestWord = ranking.getBestWord();
        if (bestWord == null || bestWord.equals(typed)) {
            return null;
        }
        int[] bestKeys = new int[typedKeys.length];
        if (!findKeys(bestWord, layout, bestKeys) || Arrays.equals(bestKeys, typedKeys)) {
            return null;
        }
        if (ranking.getBestScore() - typedScore < EngineWeights.UNKNOWN_WORD_MARGIN) {
            return null;
        }
        return bestWord;
    }

    private static float findZipf(String word, WordDictionary[] dictionaries) {
        float zipf = Float.NaN;
        for (WordDictionary dictionary : dictionaries) {
            if (dictionary.contains(word) && (Float.isNaN(zipf) || dictionary.getZipf(word) > zipf)) {
                zipf = dictionary.getZipf(word);
            }
        }
        return zipf;
    }

    private static boolean findKeys(String word, KeyLayout layout, int[] keys) {
        int tap = 0;
        for (int i = 0; i < word.length(); i++) {
            char letter = word.charAt(i);
            if (letter == WordForm.APOSTROPHE) {
                continue;
            }
            if (tap == keys.length) {
                return false;
            }
            int key = layout.findKey(letter);
            if (key == KeyLayout.NO_KEY) {
                return false;
            }
            keys[tap] = key;
            tap++;
        }
        return tap == keys.length;
    }

    private static float scoreKeys(int[] keys, float[] touchX, float[] touchY, KeyLayout layout,
                                   float distanceWeight) {
        float score = 0f;
        for (int tap = 0; tap < keys.length; tap++) {
            float dx = touchX[tap] - layout.getCenterX(keys[tap]);
            float dy = touchY[tap] - layout.getCenterY(keys[tap]);
            score -= (dx * dx + dy * dy) * distanceWeight;
        }
        return score;
    }

    private static final class CandidateRanking {

        private static final int NOT_FOUND = -1;

        private final String[] words = new String[CANDIDATE_COUNT];
        private final float[] scores = new float[CANDIDATE_COUNT];

        CandidateRanking() {
            Arrays.fill(scores, Float.NEGATIVE_INFINITY);
        }

        void offer(String word, float score) {
            if (score <= scores[CANDIDATE_COUNT - 1]) {
                return;
            }
            int existing = indexOf(word);
            if (existing != NOT_FOUND) {
                if (score <= scores[existing]) {
                    return;
                }
                remove(existing);
            }
            int position = CANDIDATE_COUNT - 1;
            while (position > 0 && score > scores[position - 1]) {
                words[position] = words[position - 1];
                scores[position] = scores[position - 1];
                position--;
            }
            words[position] = word;
            scores[position] = score;
        }

        String getBestWord() {
            return words[0];
        }

        float getBestScore() {
            return scores[0];
        }

        List<String> toCandidates(String first) {
            List<String> candidates = new ArrayList<>();
            if (first != null) {
                candidates.add(first);
            }
            for (String word : words) {
                if (word != null && candidates.size() < CANDIDATE_COUNT && !word.equals(first)) {
                    candidates.add(word);
                }
            }
            return candidates;
        }

        private int indexOf(String word) {
            for (int i = 0; i < CANDIDATE_COUNT; i++) {
                if (word.equals(words[i])) {
                    return i;
                }
            }
            return NOT_FOUND;
        }

        private void remove(int index) {
            for (int i = index; i < CANDIDATE_COUNT - 1; i++) {
                words[i] = words[i + 1];
                scores[i] = scores[i + 1];
            }
            words[CANDIDATE_COUNT - 1] = null;
            scores[CANDIDATE_COUNT - 1] = Float.NEGATIVE_INFINITY;
        }
    }

    public static final class Result {

        private static final Result EMPTY = new Result(Collections.<String>emptyList(), null);

        private final List<String> candidates;
        private final String correction;

        Result(List<String> candidates, String correction) {
            this.candidates = Collections.unmodifiableList(candidates);
            this.correction = correction;
        }

        public static Result empty() {
            return EMPTY;
        }

        public List<String> getCandidates() {
            return candidates;
        }

        public String getCorrection() {
            return correction;
        }
    }
}
