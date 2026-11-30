package it.keybeeproject.keybee.feature.autocorrect;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class UserWordStore {

    public static final String PREFERENCES_NAME = "autocorrect_user_words";

    private static final String WORDS_PREFIX = "words_";
    private static final String WEIGHTS_PREFIX = "weights_";
    private static final Type WORDS_TYPE = new TypeToken<ArrayList<String>>() {
    }.getType();
    private static final Type WEIGHTS_TYPE = new TypeToken<HashMap<String, Float>>() {
    }.getType();

    private UserWordStore() {
    }

    public static String readWordsJson(Context context, int languageLayout) {
        return read(context, WORDS_PREFIX, languageLayout);
    }

    public static ArrayList<String> loadWords(Context context, int languageLayout) {
        return wordsFromJson(readWordsJson(context, languageLayout));
    }

    public static void saveWords(Context context, int languageLayout, List<String> words) {
        write(context, WORDS_PREFIX, languageLayout, new Gson().toJson(new ArrayList<>(words)));
    }

    public static String readWeightsJson(Context context, int languageLayout) {
        return read(context, WEIGHTS_PREFIX, languageLayout);
    }

    public static String saveWeights(Context context, int languageLayout, LearnedWeights weights) {
        String json = new Gson().toJson(weights.toMap());
        write(context, WEIGHTS_PREFIX, languageLayout, json);
        return json;
    }

    public static void removeWeight(Context context, int languageLayout, String word) {
        LearnedWeights weights = weightsFromJson(readWeightsJson(context, languageLayout));
        weights.remove(word);
        saveWeights(context, languageLayout, weights);
    }

    public static void clearWeights(Context context, int languageLayout) {
        write(context, WEIGHTS_PREFIX, languageLayout, "");
    }

    public static void clearAll(Context context) {
        preferences(context).edit().clear().apply();
    }

    public static ArrayList<String> wordsFromJson(String json) {
        ArrayList<String> words = new ArrayList<>();
        List<String> storedWords = parse(json, WORDS_TYPE);
        if (storedWords == null) {
            return words;
        }
        Set<String> uniqueWords = new LinkedHashSet<>();
        for (String storedWord : storedWords) {
            String word = WordForm.toUserWord(storedWord);
            if (word != null) {
                uniqueWords.add(word);
            }
        }
        words.addAll(uniqueWords);
        Collections.sort(words);
        return words;
    }

    public static LearnedWeights weightsFromJson(String json) {
        Map<String, Float> weights = parse(json, WEIGHTS_TYPE);
        if (weights == null) {
            return new LearnedWeights();
        }
        return new LearnedWeights(weights);
    }

    private static <T> T parse(String json, Type type) {
        if (json.isEmpty()) {
            return null;
        }
        try {
            return new Gson().fromJson(json, type);
        } catch (JsonParseException e) {
            return null;
        }
    }

    private static String read(Context context, String prefix, int languageLayout) {
        String languageCode = LanguageCode.of(languageLayout);
        if (languageCode == null) {
            return "";
        }
        return preferences(context).getString(prefix + languageCode, "");
    }

    private static void write(Context context, String prefix, int languageLayout, String value) {
        String languageCode = LanguageCode.of(languageLayout);
        if (languageCode != null) {
            preferences(context).edit().putString(prefix + languageCode, value).apply();
        }
    }

    private static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE);
    }
}
