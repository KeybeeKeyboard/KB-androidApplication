package it.keybeeproject.keybee.feature.autocorrect;

import android.content.Context;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class LanguageModel {

    private static final String DICTIONARY_DIRECTORY = "dictionary/";
    private static final String ELISIONS_DIRECTORY = "elisions/";
    private static final String DATA_EXTENSION = ".txt";

    private final Context context;
    private final int languageLayout;
    private final String languageCode;
    private final ElisionRules elisionRules;
    private volatile WordDictionary dictionary;
    private boolean isDictionaryRequested;
    private WordDictionary personalDictionary;
    private String personalWordsJson;
    private LearnedWeights learnedWeights;
    private String learnedWeightsJson;
    private boolean hasUnsavedWeights;

    LanguageModel(Context context, int languageLayout, String languageCode) {
        this.context = context;
        this.languageLayout = languageLayout;
        this.languageCode = languageCode;
        this.elisionRules = ElisionRules.parse(readAsset(ELISIONS_DIRECTORY + languageCode + DATA_EXTENSION));
    }

    TouchDecoder.Result decode(String word, float[][] touches, KeyLayout layout) {
        WordDictionary baseDictionary = getDictionary();
        if (baseDictionary == null) {
            return TouchDecoder.Result.empty();
        }
        return TouchDecoder.decode(word, touches[0], touches[1], layout, elisionRules, getLearnedWeights(),
                baseDictionary, getPersonalDictionary());
    }

    boolean isKnown(String word) {
        WordDictionary baseDictionary = getDictionary();
        if (baseDictionary == null || baseDictionary.contains(word) || getPersonalDictionary().contains(word)) {
            return true;
        }
        return elisionRules.isElidedForm(word) && baseDictionary.contains(ElisionRules.getElidedWord(word));
    }

    void learn(String word, float delta) {
        float weight = getLearnedWeights().add(word, delta);
        hasUnsavedWeights = true;
        if (weight >= EngineWeights.PROMOTION_WEIGHT && !isKnown(word)) {
            ArrayList<String> personalWords = UserWordStore.loadWords(context, languageLayout);
            personalWords.add(word);
            UserWordStore.saveWords(context, languageLayout, personalWords);
        }
    }

    void saveLearning() {
        if (!hasUnsavedWeights) {
            return;
        }
        hasUnsavedWeights = false;
        if (!UserWordStore.readWeightsJson(context, languageLayout).equals(learnedWeightsJson)) {
            learnedWeights = null;
            return;
        }
        learnedWeightsJson = UserWordStore.saveWeights(context, languageLayout, learnedWeights);
    }

    private WordDictionary getDictionary() {
        if (dictionary == null && !isDictionaryRequested) {
            isDictionaryRequested = true;
            new Thread(new Runnable() {
                @Override
                public void run() {
                    dictionary = WordDictionary.parse(readAsset(DICTIONARY_DIRECTORY + languageCode + DATA_EXTENSION));
                }
            }).start();
        }
        return dictionary;
    }

    private WordDictionary getPersonalDictionary() {
        String storedJson = UserWordStore.readWordsJson(context, languageLayout);
        if (personalDictionary == null || !storedJson.equals(personalWordsJson)) {
            personalWordsJson = storedJson;
            personalDictionary = WordDictionary.fromWords(UserWordStore.wordsFromJson(storedJson),
                    EngineWeights.PERSONAL_WORD_ZIPF);
        }
        return personalDictionary;
    }

    private LearnedWeights getLearnedWeights() {
        String storedJson = UserWordStore.readWeightsJson(context, languageLayout);
        if (learnedWeights == null || !storedJson.equals(learnedWeightsJson)) {
            learnedWeightsJson = storedJson;
            learnedWeights = UserWordStore.weightsFromJson(storedJson);
            hasUnsavedWeights = false;
        }
        return learnedWeights;
    }

    private List<String> readAsset(String path) {
        List<String> lines = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(context.getAssets().open(path),
                StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                lines.add(line);
            }
        } catch (IOException e) {
            return Collections.emptyList();
        }
        return lines;
    }
}
