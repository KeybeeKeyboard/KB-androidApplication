package it.keybeeproject.keybee.feature.autocorrect;

import android.content.Context;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;

import java.util.ArrayList;
import java.util.List;

import it.keybeeproject.keybee.view.ButtonHexagon;

public final class AutoCorrector {

    private static final int SEPARATOR_LENGTH = 1;
    private static final float HALF = 0.5f;
    private static final int NO_LANGUAGE = -1;

    private final Context context;
    private final TouchTrail touchTrail = new TouchTrail();
    private final LearningSignals learningSignals = new LearningSignals();
    private final int[] screenLocation = new int[2];
    private final float[] keyCenter = new float[2];
    private ButtonHexagon[] buttons;
    private KeyLayout keyLayout;
    private LanguageModel languageModel;
    private int modelLanguageLayout = NO_LANGUAGE;
    private LanguageModel signalModel;
    private ButtonHexagon touchDownButton;
    private float touchDownX;
    private float touchDownY;
    private boolean isInputTracked;
    private boolean isLearningAllowed;

    public AutoCorrector(Context context) {
        this.context = context;
    }

    public void setButtons(ButtonHexagon[] buttons) {
        this.buttons = buttons;
        touchDownButton = null;
        keyLayout = null;
        for (final ButtonHexagon button : buttons) {
            button.setOnTouchListener(new View.OnTouchListener() {
                @Override
                public boolean onTouch(View view, MotionEvent event) {
                    if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                        onTouchDown(button, event.getRawX(), event.getRawY());
                    }
                    return false;
                }
            });
        }
    }

    public boolean onInputStarted(EditorInfo editorInfo) {
        onInputFinished();
        touchDownButton = null;
        keyLayout = null;
        isInputTracked = editorInfo != null && InputPolicy.allowsSuggestions(editorInfo.inputType);
        isLearningAllowed = editorInfo != null && InputPolicy.allowsLearning(editorInfo.inputType, editorInfo.imeOptions);
        return isInputTracked;
    }

    public void onInputFinished() {
        applyChanges(signalModel, learningSignals.onWordStarted());
        learningSignals.clearRevert();
        if (languageModel != null) {
            languageModel.saveLearning();
        }
    }

    public void onTouchDown(ButtonHexagon button, float x, float y) {
        if (!isInputTracked) {
            return;
        }
        touchDownButton = button;
        touchDownX = x;
        touchDownY = y;
    }

    public void recordPopupTouch(int position) {
        if (touchDownButton != null) {
            recordTouch(position, touchDownButton);
        }
    }

    public void recordTouch(int position, ButtonHexagon button) {
        if (!isInputTracked) {
            return;
        }
        learningSignals.clearRevert();
        if (position == 0) {
            applyChanges(signalModel, learningSignals.onWordStarted());
            keyLayout = null;
        }
        if (button == touchDownButton) {
            touchTrail.record(position, touchDownX, touchDownY);
            touchDownButton = null;
            return;
        }
        locateCenter(button);
        touchTrail.record(position, keyCenter[0], keyCenter[1]);
    }

    public String resumeWord(InputConnection inputConnection, char keyCode) {
        if (!isInputTracked || inputConnection == null || !KeyLayout.isTextKey(keyCode)) {
            return null;
        }
        CharSequence textAfterCursor = inputConnection.getTextAfterCursor(1, 0);
        if (textAfterCursor == null || textAfterCursor.length() > 0 && WordForm.isWordChar(textAfterCursor.charAt(0))) {
            return null;
        }
        CharSequence textBeforeCursor = inputConnection.getTextBeforeCursor(WordForm.MAX_USER_WORD_LENGTH, 0);
        if (textBeforeCursor == null) {
            return null;
        }
        int wordStart = WordForm.findWordStart(textBeforeCursor);
        if (wordStart == textBeforeCursor.length() || wordStart == 0 && textBeforeCursor.length() == WordForm.MAX_USER_WORD_LENGTH) {
            return null;
        }
        String word = textBeforeCursor.subSequence(wordStart, textBeforeCursor.length()).toString();
        keyLayout = null;
        if (!recordKeyCenters(word)) {
            return null;
        }
        learningSignals.onEdited();
        return word;
    }

    public ArrayList<String> suggest(String typedText, int languageLayout) {
        ArrayList<String> suggestions = new ArrayList<>();
        for (String candidate : decode(typedText, getLanguageModel(languageLayout)).getCandidates()) {
            suggestions.add(WordForm.applyTo(typedText, candidate));
        }
        return suggestions;
    }

    public String correct(String typedText, int languageLayout) {
        applyChanges(signalModel, learningSignals.onWordStarted());
        LanguageModel model = getLanguageModel(languageLayout);
        signalModel = model;
        if (model == null) {
            learningSignals.onKept(null, true);
            return null;
        }
        String decodedCorrection = decode(typedText, model).getCorrection();
        if (decodedCorrection == null) {
            String word = WordForm.toLearnableWord(typedText);
            learningSignals.onKept(word, word == null || model.isKnown(word));
            return null;
        }
        String correction = WordForm.applyTo(typedText, decodedCorrection);
        learningSignals.onCorrected(typedText, correction);
        return correction;
    }

    public void onSuggestionPicked(String suggestion, int languageLayout) {
        applyChanges(getLanguageModel(languageLayout), learningSignals.onPicked(suggestion));
    }

    public boolean revert(InputConnection inputConnection) {
        learningSignals.onEdited();
        String original = learningSignals.getRevertibleOriginal();
        String correction = learningSignals.getRevertibleCorrection();
        if (original == null || correction == null || inputConnection == null) {
            return false;
        }
        int revertLength = correction.length() + SEPARATOR_LENGTH;
        CharSequence textBeforeCursor = inputConnection.getTextBeforeCursor(revertLength, 0);
        if (textBeforeCursor == null || textBeforeCursor.length() != revertLength
                || !textBeforeCursor.toString().startsWith(correction)) {
            learningSignals.clearRevert();
            return false;
        }
        inputConnection.beginBatchEdit();
        inputConnection.deleteSurroundingText(revertLength, 0);
        inputConnection.commitText(original, 1);
        inputConnection.endBatchEdit();
        applyChanges(signalModel, learningSignals.onReverted());
        return true;
    }

    private TouchDecoder.Result decode(String typedText, LanguageModel model) {
        String word = typedText.substring(0, WordForm.findWordEnd(typedText));
        if (model == null || word.isEmpty()) {
            return TouchDecoder.Result.empty();
        }
        KeyLayout layout = getKeyLayout();
        float[][] touches = touchTrail.getTouches(word);
        if (layout == null || touches == null) {
            return TouchDecoder.Result.empty();
        }
        return model.decode(word, touches, layout);
    }

    private void applyChanges(LanguageModel model, List<LearningSignals.WeightChange> changes) {
        if (model == null || !isLearningAllowed || changes.isEmpty()) {
            return;
        }
        for (LearningSignals.WeightChange change : changes) {
            model.learn(change.getWord(), change.getDelta());
        }
        if (model != languageModel) {
            model.saveLearning();
        }
    }

    private LanguageModel getLanguageModel(int languageLayout) {
        if (languageLayout == modelLanguageLayout) {
            return languageModel;
        }
        String languageCode = LanguageCode.of(languageLayout);
        if (languageCode == null) {
            return null;
        }
        if (languageModel != null) {
            languageModel.saveLearning();
        }
        languageModel = new LanguageModel(context, languageLayout, languageCode);
        modelLanguageLayout = languageLayout;
        return languageModel;
    }

    private KeyLayout getKeyLayout() {
        if (keyLayout == null) {
            keyLayout = createKeyLayout();
        }
        return keyLayout;
    }

    private KeyLayout createKeyLayout() {
        if (buttons == null) {
            return null;
        }
        int letterCount = 0;
        for (ButtonHexagon button : buttons) {
            if (KeyLayout.isTextKey(button.getKeyCode())) {
                letterCount++;
            }
        }
        char[] letters = new char[letterCount];
        float[] centerX = new float[letterCount];
        float[] centerY = new float[letterCount];
        float keyWidth = 0f;
        int key = 0;
        for (ButtonHexagon button : buttons) {
            if (!KeyLayout.isTextKey(button.getKeyCode())) {
                continue;
            }
            locateCenter(button);
            letters[key] = button.getKeyCode();
            centerX[key] = keyCenter[0];
            centerY[key] = keyCenter[1];
            keyWidth = Math.max(keyWidth, button.getWidth());
            key++;
        }
        if (letterCount == 0 || keyWidth <= 0f) {
            return null;
        }
        return new KeyLayout(letters, centerX, centerY, keyWidth);
    }

    private boolean recordKeyCenters(String word) {
        KeyLayout layout = getKeyLayout();
        if (layout == null) {
            return false;
        }
        for (int i = 0; i < word.length(); i++) {
            if (word.charAt(i) == WordForm.APOSTROPHE) {
                touchTrail.record(i, Float.NaN, Float.NaN);
                continue;
            }
            int key = layout.findKey(word.charAt(i));
            if (key == KeyLayout.NO_KEY) {
                return false;
            }
            touchTrail.record(i, layout.getCenterX(key), layout.getCenterY(key));
        }
        return true;
    }

    private void locateCenter(ButtonHexagon button) {
        button.getLocationOnScreen(screenLocation);
        keyCenter[0] = screenLocation[0] + button.getWidth() * HALF;
        keyCenter[1] = screenLocation[1] + button.getHeight() * HALF;
    }
}
