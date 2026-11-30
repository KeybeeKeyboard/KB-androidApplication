package it.keybeeproject.keybee.feature.autocorrect;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class LearnedWeights {

    private final Map<String, Float> weights;

    public LearnedWeights() {
        this(new HashMap<String, Float>());
    }

    public LearnedWeights(Map<String, Float> weights) {
        this.weights = new HashMap<>();
        for (Map.Entry<String, Float> entry : weights.entrySet()) {
            if (entry.getKey() != null && entry.getValue() != null) {
                this.weights.put(WordForm.key(entry.getKey()), clamp(entry.getValue()));
            }
        }
    }

    public float get(String key) {
        Float weight = weights.get(key);
        if (weight == null) {
            return 0f;
        }
        return weight;
    }

    public float add(String word, float delta) {
        String key = WordForm.key(word);
        float weight = clamp(get(key) + delta);
        weights.put(key, weight);
        prune();
        return weight;
    }

    public void remove(String word) {
        weights.remove(WordForm.key(word));
    }

    public Map<String, Float> toMap() {
        return new HashMap<>(weights);
    }

    private void prune() {
        if (weights.size() <= EngineWeights.MAX_LEARNED_WORDS) {
            return;
        }
        List<Map.Entry<String, Float>> entries = new ArrayList<>(weights.entrySet());
        Collections.sort(entries, new Comparator<Map.Entry<String, Float>>() {
            @Override
            public int compare(Map.Entry<String, Float> first, Map.Entry<String, Float> second) {
                return Float.compare(Math.abs(first.getValue()), Math.abs(second.getValue()));
            }
        });
        for (int i = 0; i < entries.size() - EngineWeights.LEARNED_WORDS_AFTER_PRUNE; i++) {
            weights.remove(entries.get(i).getKey());
        }
    }

    private static float clamp(float weight) {
        return Math.max(EngineWeights.MIN_LEARNED_WEIGHT, Math.min(EngineWeights.MAX_LEARNED_WEIGHT, weight));
    }
}
