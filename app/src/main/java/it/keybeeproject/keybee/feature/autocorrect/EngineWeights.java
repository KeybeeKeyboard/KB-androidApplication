package it.keybeeproject.keybee.feature.autocorrect;

public final class EngineWeights {

    public static final float TOUCH_SPREAD = 0.5f;
    public static final float UNKNOWN_WORD_ZIPF = 1f;
    public static final float PERSONAL_WORD_ZIPF = 6f;
    public static final float ELISION_PENALTY = 1.3f;

    public static final float SAME_KEYS_MARGIN = 1f;
    public static final float UNKNOWN_WORD_MARGIN = 0.5f;

    public static final float ACCEPT_WEIGHT = 0.3f;
    public static final float COMMIT_WEIGHT = 0.5f;
    public static final float PICK_WEIGHT = 1f;
    public static final float REVERT_KEEP_WEIGHT = 1f;
    public static final float REVERT_REJECT_WEIGHT = 0.5f;
    public static final float PROMOTION_WEIGHT = 1.5f;
    public static final float MIN_LEARNED_WEIGHT = -3f;
    public static final float MAX_LEARNED_WEIGHT = 3f;
    public static final int MAX_LEARNED_WORDS = 2000;
    public static final int LEARNED_WORDS_AFTER_PRUNE = 1800;

    private EngineWeights() {
    }
}
