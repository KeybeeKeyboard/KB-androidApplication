package it.keybeeproject.keybee.feature.autocorrect;

import android.text.InputType;
import android.view.inputmethod.EditorInfo;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class InputPolicyTest {

    private static final int TEXT = InputType.TYPE_CLASS_TEXT;

    @Test
    public void allowsPlainAndMultiLineText() {
        assertTrue(InputPolicy.allowsSuggestions(TEXT));
        assertTrue(InputPolicy.allowsSuggestions(TEXT | InputType.TYPE_TEXT_VARIATION_SHORT_MESSAGE
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES));
    }

    @Test
    public void rejectsSensitiveAndNonTextFields() {
        assertFalse(InputPolicy.allowsSuggestions(TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD));
        assertFalse(InputPolicy.allowsSuggestions(TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD));
        assertFalse(InputPolicy.allowsSuggestions(TEXT | InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD));
        assertFalse(InputPolicy.allowsSuggestions(TEXT | InputType.TYPE_TEXT_VARIATION_URI));
        assertFalse(InputPolicy.allowsSuggestions(TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS));
        assertFalse(InputPolicy.allowsSuggestions(TEXT | InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS));
        assertFalse(InputPolicy.allowsSuggestions(TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS));
        assertFalse(InputPolicy.allowsSuggestions(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD));
        assertFalse(InputPolicy.allowsSuggestions(InputType.TYPE_CLASS_PHONE));
        assertFalse(InputPolicy.allowsSuggestions(InputType.TYPE_NULL));
    }

    @Test
    public void respectsNoPersonalizedLearningRequest() {
        assertTrue(InputPolicy.allowsLearning(TEXT, EditorInfo.IME_ACTION_SEND));
        assertFalse(InputPolicy.allowsLearning(TEXT, EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING));
        assertFalse(InputPolicy.allowsLearning(TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD, 0));
    }
}
