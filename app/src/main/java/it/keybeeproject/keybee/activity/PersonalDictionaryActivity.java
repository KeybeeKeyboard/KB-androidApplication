package it.keybeeproject.keybee.activity;

import android.content.DialogInterface;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.TextWatcher;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;

import it.keybeeproject.keybee.R;
import it.keybeeproject.keybee.feature.autocorrect.UserWordStore;
import it.keybeeproject.keybee.feature.autocorrect.WordForm;
import it.keybeeproject.keybee.utility.PrefData;
import it.keybeeproject.keybee.utility.TypefaceSpan;

public class PersonalDictionaryActivity extends AppCompatActivity {

    private Spinner spinnerLanguage;
    private EditText editSearch;
    private ListView listWords;
    private Button buttonAddWord;
    private Button buttonResetLearning;
    private Button buttonDeleteAllData;
    private ArrayAdapter<String> adapterWords;
    private int languageLayout;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_personal_dictionary);

        setUpControls();
        initGlobal();
    }

    private void setUpControls() {
        ActionBar actionBar = getSupportActionBar();
        actionBar.setHomeButtonEnabled(true);
        actionBar.setDisplayHomeAsUpEnabled(true);
        SpannableString spannableString = new SpannableString(actionBar.getTitle());
        spannableString.setSpan(new TypefaceSpan(this, getString(R.string.font_dosis_regular)), 0, spannableString.length(),
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        actionBar.setTitle(spannableString);

        spinnerLanguage = findViewById(R.id.spinner_language);
        editSearch = findViewById(R.id.edit_search);
        listWords = findViewById(R.id.list_words);
        buttonAddWord = findViewById(R.id.button_addWord);
        buttonResetLearning = findViewById(R.id.button_resetLearning);
        buttonDeleteAllData = findViewById(R.id.button_deleteAllData);
    }

    private void initGlobal() {
        adapterWords = new ArrayAdapter<>(this, R.layout.item_personal_word, new ArrayList<String>());
        listWords.setAdapter(adapterWords);
        listWords.setEmptyView(findViewById(R.id.text_noWords));

        ArrayAdapter<CharSequence> adapterLanguages = ArrayAdapter.createFromResource(this, R.array.layout,
                android.R.layout.simple_spinner_item);
        adapterLanguages.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerLanguage.setAdapter(adapterLanguages);
        languageLayout = PrefData.getIntPrefs(this, PrefData.KEY_KEYBOARD_LAYOUT_I, PrefData.VAL_LAYOUT_ENGLISH);
        spinnerLanguage.setSelection(languageLayout);
        spinnerLanguage.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                languageLayout = position;
                loadWords();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        editSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                adapterWords.getFilter().filter(s);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        listWords.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                showWordDialog(adapterWords.getItem(position));
            }
        });

        buttonAddWord.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showWordDialog(null);
            }
        });

        buttonResetLearning.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showResetLearningDialog();
            }
        });

        buttonDeleteAllData.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showDeleteAllDataDialog();
            }
        });
    }

    private void showDeleteAllDataDialog() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_all_data)
                .setMessage(R.string.delete_all_data_message)
                .setPositiveButton(R.string.delete, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        UserWordStore.clearAll(PersonalDictionaryActivity.this);
                        loadWords();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showResetLearningDialog() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.reset_learning)
                .setMessage(R.string.reset_learning_message)
                .setPositiveButton(R.string.reset, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        UserWordStore.clearWeights(PersonalDictionaryActivity.this, languageLayout);
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadWords();
    }

    private void loadWords() {
        adapterWords.clear();
        adapterWords.addAll(UserWordStore.loadWords(this, languageLayout));
        adapterWords.getFilter().filter(editSearch.getText());
    }

    private void showWordDialog(final String originalWord) {
        final EditText editWord = new EditText(this);
        editWord.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        editWord.setSingleLine(true);
        if (originalWord != null) {
            editWord.setText(originalWord);
            editWord.setSelection(originalWord.length());
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle(originalWord == null ? R.string.add_word : R.string.edit_word)
                .setView(editWord)
                .setPositiveButton(R.string.save, null)
                .setNegativeButton(R.string.cancel, null);
        if (originalWord != null) {
            builder.setNeutralButton(R.string.delete, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    deleteWord(originalWord);
                }
            });
        }
        final AlertDialog dialog = builder.create();
        dialog.setOnShowListener(new DialogInterface.OnShowListener() {
            @Override
            public void onShow(DialogInterface dialogInterface) {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        if (saveWord(originalWord, editWord)) {
                            dialog.dismiss();
                        }
                    }
                });
            }
        });
        dialog.show();
    }

    private boolean saveWord(String originalWord, EditText editWord) {
        String word = WordForm.toUserWord(editWord.getText().toString());
        if (word == null) {
            editWord.setError(getString(R.string.invalid_word));
            return false;
        }
        ArrayList<String> updatedWords = UserWordStore.loadWords(this, languageLayout);
        if (!word.equals(originalWord) && updatedWords.contains(word)) {
            editWord.setError(getString(R.string.duplicate_word));
            return false;
        }
        if (originalWord != null) {
            updatedWords.remove(originalWord);
            UserWordStore.removeWeight(this, languageLayout, originalWord);
        }
        updatedWords.add(word);
        UserWordStore.removeWeight(this, languageLayout, word);
        UserWordStore.saveWords(this, languageLayout, updatedWords);
        loadWords();
        return true;
    }

    private void deleteWord(String word) {
        ArrayList<String> updatedWords = UserWordStore.loadWords(this, languageLayout);
        updatedWords.remove(word);
        UserWordStore.removeWeight(this, languageLayout, word);
        UserWordStore.saveWords(this, languageLayout, updatedWords);
        loadWords();
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case android.R.id.home:
                finish();
                break;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onPause() {
        overridePendingTransition(0, android.R.anim.fade_out);
        super.onPause();
    }
}
