package com.mafakarti.notes;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class WidgetConfigActivity extends AppCompatActivity {

    private int appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID;
    private boolean isNotionWidget = false;
    private WidgetConfigHelper.WidgetConfig config;
    private List<WidgetConfigHelper.PinnedNote> allNotes = new ArrayList<>();
    private List<WidgetConfigHelper.PinnedNote> pinnedNotes = new ArrayList<>();
    private List<String> categories = new ArrayList<>();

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
    private RadioGroup rgNotionFilter;
    private Spinner spinnerNote;
    private Spinner spinnerNotionCategory;
    private EditText etNotionTitle;
    private SwitchCompat switchShowHeader;

    private LinearLayout sectionNotionTitle;
    private LinearLayout sectionNoteStyle;
    private LinearLayout sectionNoteContent;
    private LinearLayout sectionNotionContent;
    private LinearLayout boxNotionCategory;
    private LinearLayout boxNotionManual;
    private final List<CheckBox> manualCheckBoxes = new ArrayList<>();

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

        AppWidgetProviderInfo info = AppWidgetManager.getInstance(this).getAppWidgetInfo(appWidgetId);
        if (info != null && info.provider != null) {
            isNotionWidget = NotionStyleWidgetProvider.class.getName().equals(info.provider.getClassName());
        }

        setContentView(R.layout.activity_widget_config);

        config = WidgetConfigHelper.loadConfig(this, appWidgetId, isNotionWidget);
        allNotes = WidgetConfigHelper.loadAllNotes(this);
        pinnedNotes = WidgetConfigHelper.loadPinnedNotes(this, null);
        categories = WidgetConfigHelper.collectCategories(this);

        bindViews();
        configureModeVisibility();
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
        rgNotionFilter = findViewById(R.id.rg_notion_filter);
        spinnerNote = findViewById(R.id.spinner_note);
        spinnerNotionCategory = findViewById(R.id.spinner_notion_category);
        etNotionTitle = findViewById(R.id.et_notion_title);
        switchShowHeader = findViewById(R.id.switch_show_header);

        sectionNotionTitle = findViewById(R.id.section_notion_title);
        sectionNoteStyle = findViewById(R.id.section_note_style);
        sectionNoteContent = findViewById(R.id.section_note_content);
        sectionNotionContent = findViewById(R.id.section_notion_content);
        boxNotionCategory = findViewById(R.id.box_notion_category);
        boxNotionManual = findViewById(R.id.box_notion_manual);
    }

    private void configureModeVisibility() {
        TextView screenTitle = findViewById(R.id.config_screen_title);
        TextView labelShowHeader = findViewById(R.id.label_show_header);

        if (isNotionWidget) {
            screenTitle.setText("تخصيص قائمة مفكرتي (Notion)");
            labelShowHeader.setText("إظهار ترويسة القائمة");
            sectionNotionTitle.setVisibility(View.VISIBLE);
            sectionNotionContent.setVisibility(View.VISIBLE);
            sectionNoteStyle.setVisibility(View.GONE);
            sectionNoteContent.setVisibility(View.GONE);
            findViewById(R.id.rb_font_small).setVisibility(View.GONE);
        } else {
            screenTitle.setText(R.string.widget_config_title);
            labelShowHeader.setText("إظهار شريط العنوان «مفكرتي»");
            sectionNotionTitle.setVisibility(View.GONE);
            sectionNotionContent.setVisibility(View.GONE);
            sectionNoteStyle.setVisibility(View.VISIBLE);
            sectionNoteContent.setVisibility(View.VISIBLE);
        }
    }

    private void populateInitialState() {
        switch (config.theme) {
            case WidgetConfigHelper.THEME_NOTION:
                rgTheme.check(R.id.rb_theme_notion);
                break;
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
                rgFont.check(isNotionWidget ? R.id.rb_font_medium : R.id.rb_font_small);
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
        etNotionTitle.setText(config.customTitle);

        // Note Widget Spinner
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
        ArrayAdapter<String> noteAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                noteLabels
        );
        noteAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerNote.setAdapter(noteAdapter);
        spinnerNote.setSelection(selectedIndex);

        // Notion Filter Mode
        if (WidgetConfigHelper.FILTER_CATEGORY.equals(config.filterMode)) {
            rgNotionFilter.check(R.id.rb_filter_category);
        } else if (WidgetConfigHelper.FILTER_MANUAL.equals(config.filterMode)) {
            rgNotionFilter.check(R.id.rb_filter_manual);
        } else {
            rgNotionFilter.check(R.id.rb_filter_pinned);
        }
        updateNotionFilterBoxes();

        // Category Spinner
        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                categories
        );
        catAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerNotionCategory.setAdapter(catAdapter);
        int catIdx = categories.indexOf(config.filterCategory);
        if (catIdx >= 0) {
            spinnerNotionCategory.setSelection(catIdx);
        } else if (!categories.isEmpty()) {
            config.filterCategory = categories.get(0);
        }

        // Manual Notes Checkboxes
        boxNotionManual.removeAllViews();
        manualCheckBoxes.clear();
        Set<String> selectedIds = WidgetConfigHelper.parseManualIds(config.manualNoteIds);
        if (allNotes.isEmpty()) {
            TextView emptyTv = new TextView(this);
            emptyTv.setText("لا توجد ملاحظات متزامنة بعد. افتح التطبيق أولاً.");
            emptyTv.setTextColor(0xFF6B7280);
            emptyTv.setPadding(8, 8, 8, 8);
            boxNotionManual.addView(emptyTv);
        } else {
            for (WidgetConfigHelper.PinnedNote n : allNotes) {
                CheckBox cb = new CheckBox(this);
                String t = n.title.isEmpty() ? "بدون عنوان" : n.title;
                cb.setText(n.icon.isEmpty() ? t : (n.icon + " " + t));
                cb.setTag(n.id);
                cb.setChecked(selectedIds.contains(n.id));
                cb.setTextColor(0xFF111827);
                cb.setOnCheckedChangeListener((buttonView, isChecked) -> {
                    collectManualSelection();
                    updateLivePreview();
                });
                manualCheckBoxes.add(cb);
                boxNotionManual.addView(cb);
            }
        }
    }

    private void collectManualSelection() {
        StringBuilder sb = new StringBuilder();
        for (CheckBox cb : manualCheckBoxes) {
            if (cb.isChecked() && cb.getTag() != null) {
                if (sb.length() > 0) sb.append(",");
                sb.append(cb.getTag().toString());
            }
        }
        config.manualNoteIds = sb.toString();
    }

    private void updateNotionFilterBoxes() {
        boxNotionCategory.setVisibility(
                WidgetConfigHelper.FILTER_CATEGORY.equals(config.filterMode) ? View.VISIBLE : View.GONE
        );
        boxNotionManual.setVisibility(
                WidgetConfigHelper.FILTER_MANUAL.equals(config.filterMode) ? View.VISIBLE : View.GONE
        );
    }

    private void setupListeners() {
        rgTheme.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rb_theme_notion) {
                config.theme = WidgetConfigHelper.THEME_NOTION;
            } else if (checkedId == R.id.rb_theme_dark) {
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

        etNotionTitle.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                config.customTitle = s != null ? s.toString() : "المفضلات";
                updateLivePreview();
            }

            @Override
            public void afterTextChanged(Editable s) {}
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

        rgNotionFilter.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rb_filter_category) {
                config.filterMode = WidgetConfigHelper.FILTER_CATEGORY;
            } else if (checkedId == R.id.rb_filter_manual) {
                config.filterMode = WidgetConfigHelper.FILTER_MANUAL;
            } else {
                config.filterMode = WidgetConfigHelper.FILTER_PINNED;
            }
            updateNotionFilterBoxes();
            updateLivePreview();
        });

        spinnerNotionCategory.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position >= 0 && position < categories.size()) {
                    config.filterCategory = categories.get(position);
                    updateLivePreview();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        Button btnSave = findViewById(R.id.btn_save_widget);
        Button btnCancel = findViewById(R.id.btn_cancel_widget);

        btnSave.setOnClickListener(v -> saveAndFinish());
        btnCancel.setOnClickListener(v -> finish());
    }

    private void updateLivePreview() {
        WidgetConfigHelper.ThemeColors colors = WidgetConfigHelper.resolveThemeColors(config);
        previewRoot.setBackgroundResource(colors.rootBgRes);

        if (isNotionWidget) {
            previewHeader.setVisibility(config.showHeader ? View.VISIBLE : View.GONE);
            String title = (config.customTitle == null || config.customTitle.trim().isEmpty())
                    ? "المفضلات"
                    : config.customTitle.trim();
            previewHeaderTitle.setText(title);
            previewHeaderTitle.setTextColor(colors.mutedColor);
            previewHeaderCount.setVisibility(View.GONE);

            previewCard.setBackgroundResource(colors.cardBgRes);
            float titleSp = WidgetConfigHelper.FONT_LARGE.equals(config.fontSize) ? 17f : 15.5f;
            previewNoteTitle.setTextColor(colors.titleColor);
            previewNoteTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, titleSp);
            previewNoteBody.setTextColor(colors.mutedColor);
            previewNoteBody.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);

            List<WidgetConfigHelper.PinnedNote> filtered =
                    WidgetConfigHelper.loadNotesForNotion(this, config);
            if (!filtered.isEmpty()) {
                WidgetConfigHelper.PinnedNote first = filtered.get(0);
                String icon = first.icon.isEmpty() ? "📄" : first.icon;
                String t = first.title.isEmpty() ? "بدون عنوان" : first.title;
                previewNoteTitle.setText(icon + "  " + t);
                if (filtered.size() > 1) {
                    WidgetConfigHelper.PinnedNote second = filtered.get(1);
                    String icon2 = second.icon.isEmpty() ? "📄" : second.icon;
                    String t2 = second.title.isEmpty() ? "بدون عنوان" : second.title;
                    previewNoteBody.setVisibility(View.VISIBLE);
                    previewNoteBody.setText(icon2 + "  " + t2);
                } else {
                    previewNoteBody.setVisibility(View.GONE);
                }
            } else {
                previewNoteTitle.setText("📝  ملاحظة سريعة");
                previewNoteBody.setVisibility(View.VISIBLE);
                previewNoteBody.setText("💡  أفكار المشروع الجديد");
            }
            return;
        }

        previewHeaderCount.setVisibility(View.VISIBLE);
        boolean minimalOrSticky = WidgetConfigHelper.STYLE_MINIMAL.equals(config.style)
                || WidgetConfigHelper.STYLE_STICKY.equals(config.style);
        boolean showHeaderNow = config.showHeader && !minimalOrSticky;
        previewHeader.setVisibility(showHeaderNow ? View.VISIBLE : View.GONE);
        previewHeaderTitle.setText(R.string.app_name);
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
            String snippet = WidgetConfigHelper.buildSnippet(first, 4);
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
        if (isNotionWidget) {
            collectManualSelection();
        }
        WidgetConfigHelper.saveConfig(this, appWidgetId, config);
        AppWidgetManager appWidgetManager = AppWidgetManager.getInstance(this);

        if (isNotionWidget) {
            NotionStyleWidgetProvider.updateSingleWidget(this, appWidgetManager, appWidgetId);
            appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.notion_notes_list);
        } else {
            MafakartiWidgetProvider.updateSingleWidget(this, appWidgetManager, appWidgetId);
            appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.widget_notes_list);
        }

        Intent resultValue = new Intent();
        resultValue.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
        setResult(RESULT_OK, resultValue);
        finish();
    }
}
