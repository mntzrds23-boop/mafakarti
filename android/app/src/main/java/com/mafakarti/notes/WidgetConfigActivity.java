package com.mafakarti.notes;

import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

import java.util.ArrayList;
import java.util.List;

public class WidgetConfigActivity extends AppCompatActivity {

    private int appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID;
    private WidgetConfigHelper.WidgetConfig config;
    private List<WidgetConfigHelper.PinnedNote> pinnedNotes = new ArrayList<>();

    private LinearLayout previewRoot;
    private LinearLayout previewHeader;
    private LinearLayout previewCard;
    private TextView previewHeaderTitle;
    private TextView previewHeaderCount;
    private TextView previewNoteTitle;
    private TextView previewNoteBody;

    private RadioGroup rgTheme;
    private RadioGroup rgStyle;
    private RadioGroup rgFont;
    private Spinner spinnerNote;
    private SwitchCompat switchShowHeader;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setResult(RESULT_CANCELED);

        Intent intent = getIntent();
        if (intent != null && intent.getExtras() != null) {
            appWidgetId = intent.getExtras().getInt(
                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                    AppWidgetManager.INVALID_APPWIDGET_ID
            );
        }

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish();
            return;
        }

        setContentView(R.layout.activity_widget_config);

        config = WidgetConfigHelper.loadConfig(this, appWidgetId);
        pinnedNotes = WidgetConfigHelper.loadPinnedNotes(this, null);

        bindViews();
        populateInitialState();
        setupListeners();
        updateLivePreview();
    }

    private void bindViews() {
        previewRoot = findViewById(R.id.preview_root);
        previewHeader = findViewById(R.id.preview_header);
        previewCard = findViewById(R.id.preview_card);
        previewHeaderTitle = findViewById(R.id.preview_header_title);
        previewHeaderCount = findViewById(R.id.preview_header_count);
        previewNoteTitle = findViewById(R.id.preview_note_title);
        previewNoteBody = findViewById(R.id.preview_note_body);

        rgTheme = findViewById(R.id.rg_theme);
        rgStyle = findViewById(R.id.rg_style);
        rgFont = findViewById(R.id.rg_font);
        spinnerNote = findViewById(R.id.spinner_note);
        switchShowHeader = findViewById(R.id.switch_show_header);
    }

    private void populateInitialState() {
        switch (config.theme) {
            case WidgetConfigHelper.THEME_DARK:
                rgTheme.check(R.id.rb_theme_dark);
                break;
            case WidgetConfigHelper.THEME_YELLOW:
                rgTheme.check(R.id.rb_theme_yellow);
                break;
            case WidgetConfigHelper.THEME_SAGE:
                rgTheme.check(R.id.rb_theme_sage);
                break;
            case WidgetConfigHelper.THEME_GLASS_LIGHT:
                rgTheme.check(R.id.rb_theme_glass_light);
                break;
            case WidgetConfigHelper.THEME_GLASS_DARK:
                rgTheme.check(R.id.rb_theme_glass_dark);
                break;
            case WidgetConfigHelper.THEME_WHITE:
                rgTheme.check(R.id.rb_theme_white);
                break;
            case WidgetConfigHelper.THEME_CREAM:
            default:
                rgTheme.check(R.id.rb_theme_cream);
                break;
        }

        switch (config.style) {
            case WidgetConfigHelper.STYLE_MINIMAL:
                rgStyle.check(R.id.rb_style_minimal);
                break;
            case WidgetConfigHelper.STYLE_STICKY:
                rgStyle.check(R.id.rb_style_sticky);
                break;
            case WidgetConfigHelper.STYLE_GLASS:
                rgStyle.check(R.id.rb_style_glass);
                break;
            case WidgetConfigHelper.STYLE_CLASSIC:
            default:
                rgStyle.check(R.id.rb_style_classic);
                break;
        }

        switch (config.fontSize) {
            case WidgetConfigHelper.FONT_SMALL:
                rgFont.check(R.id.rb_font_small);
                break;
            case WidgetConfigHelper.FONT_LARGE:
                rgFont.check(R.id.rb_font_large);
                break;
            case WidgetConfigHelper.FONT_MEDIUM:
            default:
                rgFont.check(R.id.rb_font_medium);
                break;
        }

        switchShowHeader.setChecked(config.showHeader);

        List<String> noteLabels = new ArrayList<>();
        noteLabels.add("كل الملاحظات المثبّتة (" + pinnedNotes.size() + ")");
        int selectedIndex = 0;
        for (int i = 0; i < pinnedNotes.size(); i++) {
            WidgetConfigHelper.PinnedNote note = pinnedNotes.get(i);
            String title = note.title.isEmpty() ? "بدون عنوان" : note.title;
            String label = note.icon.isEmpty() ? title : (note.icon + " " + title);
            noteLabels.add(label);
            if (!config.noteId.isEmpty() && config.noteId.equals(note.id)) {
                selectedIndex = i + 1;
            }
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                noteLabels
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerNote.setAdapter(adapter);
        spinnerNote.setSelection(selectedIndex);
    }

    private void setupListeners() {
        rgTheme.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rb_theme_dark) {
                config.theme = WidgetConfigHelper.THEME_DARK;
            } else if (checkedId == R.id.rb_theme_yellow) {
                config.theme = WidgetConfigHelper.THEME_YELLOW;
            } else if (checkedId == R.id.rb_theme_sage) {
                config.theme = WidgetConfigHelper.THEME_SAGE;
            } else if (checkedId == R.id.rb_theme_glass_light) {
                config.theme = WidgetConfigHelper.THEME_GLASS_LIGHT;
            } else if (checkedId == R.id.rb_theme_glass_dark) {
                config.theme = WidgetConfigHelper.THEME_GLASS_DARK;
            } else if (checkedId == R.id.rb_theme_white) {
                config.theme = WidgetConfigHelper.THEME_WHITE;
            } else {
                config.theme = WidgetConfigHelper.THEME_CREAM;
            }
            updateLivePreview();
        });

        rgStyle.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rb_style_minimal) {
                config.style = WidgetConfigHelper.STYLE_MINIMAL;
            } else if (checkedId == R.id.rb_style_sticky) {
                config.style = WidgetConfigHelper.STYLE_STICKY;
            } else if (checkedId == R.id.rb_style_glass) {
                config.style = WidgetConfigHelper.STYLE_GLASS;
            } else {
                config.style = WidgetConfigHelper.STYLE_CLASSIC;
            }
            updateLivePreview();
        });

        rgFont.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rb_font_small) {
                config.fontSize = WidgetConfigHelper.FONT_SMALL;
            } else if (checkedId == R.id.rb_font_large) {
                config.fontSize = WidgetConfigHelper.FONT_LARGE;
            } else {
                config.fontSize = WidgetConfigHelper.FONT_MEDIUM;
            }
            updateLivePreview();
        });

        switchShowHeader.setOnCheckedChangeListener((buttonView, isChecked) -> {
            config.showHeader = isChecked;
            updateLivePreview();
        });

        spinnerNote.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position <= 0 || position - 1 >= pinnedNotes.size()) {
                    config.noteId = "";
                } else {
                    config.noteId = pinnedNotes.get(position - 1).id;
                }
                updateLivePreview();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                config.noteId = "";
            }
        });

        Button btnSave = findViewById(R.id.btn_save_widget);
        Button btnCancel = findViewById(R.id.btn_cancel_widget);

        btnSave.setOnClickListener(v -> saveAndFinish());
        btnCancel.setOnClickListener(v -> finish());
    }

    private void updateLivePreview() {
        WidgetConfigHelper.ThemeColors colors = WidgetConfigHelper.resolveThemeColors(config);
        previewRoot.setBackgroundResource(colors.rootBgRes);

        boolean minimalOrSticky = WidgetConfigHelper.STYLE_MINIMAL.equals(config.style)
                || WidgetConfigHelper.STYLE_STICKY.equals(config.style);
        boolean showHeaderNow = config.showHeader && !minimalOrSticky;
        previewHeader.setVisibility(showHeaderNow ? View.VISIBLE : View.GONE);

        previewHeaderTitle.setTextColor(colors.titleColor);
        previewHeaderCount.setTextColor(colors.accentColor);
        previewHeaderCount.setBackgroundResource(colors.badgeBgRes);

        if (WidgetConfigHelper.STYLE_MINIMAL.equals(config.style)) {
            previewCard.setBackgroundResource(0);
        } else {
            previewCard.setBackgroundResource(colors.cardBgRes);
        }

        float titleSp = WidgetConfigHelper.resolveTitleSp(config, WidgetConfigHelper.SIZE_MEDIUM);
        float bodySp = WidgetConfigHelper.resolveBodySp(config, WidgetConfigHelper.SIZE_MEDIUM);
        previewNoteTitle.setTextColor(colors.titleColor);
        previewNoteTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, titleSp);
        previewNoteBody.setTextColor(colors.bodyColor);
        previewNoteBody.setTextSize(TypedValue.COMPLEX_UNIT_SP, bodySp);

        List<WidgetConfigHelper.PinnedNote> filtered =
                WidgetConfigHelper.loadPinnedNotes(this, config.noteId);
        previewHeaderCount.setText(filtered.size() + " مثبتة");

        if (!filtered.isEmpty()) {
            WidgetConfigHelper.PinnedNote first = filtered.get(0);
            String title = first.title.isEmpty() ? "بدون عنوان" : first.title;
            previewNoteTitle.setText(first.icon.isEmpty() ? title : (first.icon + " " + title));
            String snippet = WidgetConfigHelper.buildSnippet(first, 3, false);
            if (snippet.isEmpty()) {
                previewNoteBody.setVisibility(View.GONE);
            } else {
                previewNoteBody.setVisibility(View.VISIBLE);
                previewNoteBody.setText(snippet);
            }
        } else {
            previewNoteTitle.setText("📌 مهام اليوم السريعة");
            previewNoteBody.setVisibility(View.VISIBLE);
            previewNoteBody.setText("☑ مراجعة جدول الأعمال الصباحي\n☐ كتابة ملخص الأفكار الجديدة");
        }
    }

    private void saveAndFinish() {
        WidgetConfigHelper.saveConfig(this, appWidgetId, config);
        AppWidgetManager appWidgetManager = AppWidgetManager.getInstance(this);
        MafakartiWidgetProvider.updateSingleWidget(this, appWidgetManager, appWidgetId);
        appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.widget_notes_list);

        Intent resultValue = new Intent();
        resultValue.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
        setResult(RESULT_OK, resultValue);
        finish();
    }
}
