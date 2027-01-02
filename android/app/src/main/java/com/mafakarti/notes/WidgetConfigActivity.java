package com.mafakarti.notes;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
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
    private boolean isQuickListWidget = false;
    private WidgetConfigHelper.WidgetConfig config;
    private List<WidgetConfigHelper.PinnedNote> allNotes = new ArrayList<>();
    private List<WidgetConfigHelper.PinnedNote> pinnedNotes = new ArrayList<>();
    private List<String> categories = new ArrayList<>();

    private LinearLayout previewRoot;
    private LinearLayout previewHeader;
    private LinearLayout previewCard;
    private LinearLayout previewQuickListBox;
    private TextView previewHeaderTitle;
    private TextView previewHeaderCount;
    private TextView previewNoteTitle;
    private TextView previewNoteBody;
    private TextView previewFabAdd;

    private RadioGroup rgTheme;
    private RadioGroup rgStyle;
    private RadioGroup rgQuickListStyle;
    private RadioGroup rgFont;
    private RadioGroup rgQuickListFilter;
    private Spinner spinnerNote;
    private Spinner spinnerQuickListCategory;
    private EditText etQuickListTitle;
    private SwitchCompat switchShowHeader;

    private LinearLayout sectionQuickListTitle;
    private LinearLayout sectionQuickListStyle;
    private LinearLayout sectionNoteStyle;
    private LinearLayout sectionNoteContent;
    private LinearLayout sectionQuickListContent;
    private LinearLayout boxQuickListCategory;
    private LinearLayout boxQuickListManual;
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
            isQuickListWidget = QuickListWidgetProvider.class.getName().equals(info.provider.getClassName());
        }

        setContentView(R.layout.activity_widget_config);

        config = WidgetConfigHelper.loadConfig(this, appWidgetId, isQuickListWidget);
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
        previewQuickListBox = findViewById(R.id.preview_quick_list_box);
        previewHeaderTitle = findViewById(R.id.preview_header_title);
        previewHeaderCount = findViewById(R.id.preview_header_count);
        previewNoteTitle = findViewById(R.id.preview_note_title);
        previewNoteBody = findViewById(R.id.preview_note_body);
        previewFabAdd = findViewById(R.id.preview_fab_add);

        rgTheme = findViewById(R.id.rg_theme);
        rgStyle = findViewById(R.id.rg_style);
        rgQuickListStyle = findViewById(R.id.rg_quick_list_style);
        rgFont = findViewById(R.id.rg_font);
        rgQuickListFilter = findViewById(R.id.rg_quick_list_filter);
        spinnerNote = findViewById(R.id.spinner_note);
        spinnerQuickListCategory = findViewById(R.id.spinner_quick_list_category);
        etQuickListTitle = findViewById(R.id.et_quick_list_title);
        switchShowHeader = findViewById(R.id.switch_show_header);

        sectionQuickListTitle = findViewById(R.id.section_quick_list_title);
        sectionQuickListStyle = findViewById(R.id.section_quick_list_style);
        sectionNoteStyle = findViewById(R.id.section_note_style);
        sectionNoteContent = findViewById(R.id.section_note_content);
        sectionQuickListContent = findViewById(R.id.section_quick_list_content);
        boxQuickListCategory = findViewById(R.id.box_quick_list_category);
        boxQuickListManual = findViewById(R.id.box_quick_list_manual);
    }

    private void configureModeVisibility() {
        TextView screenTitle = findViewById(R.id.config_screen_title);
        TextView labelShowHeader = findViewById(R.id.label_show_header);

        if (isQuickListWidget) {
            screenTitle.setText("تخصيص القائمة السريعة (4×2)");
            labelShowHeader.setText("إظهار ترويسة القائمة");
            sectionQuickListTitle.setVisibility(View.VISIBLE);
            sectionQuickListStyle.setVisibility(View.VISIBLE);
            sectionQuickListContent.setVisibility(View.VISIBLE);
            sectionNoteStyle.setVisibility(View.GONE);
            sectionNoteContent.setVisibility(View.GONE);
            findViewById(R.id.rb_font_small).setVisibility(View.GONE);
        } else {
            screenTitle.setText(R.string.widget_config_title);
            labelShowHeader.setText("إظهار شريط العنوان «مفكرتي»");
            sectionQuickListTitle.setVisibility(View.GONE);
            sectionQuickListStyle.setVisibility(View.GONE);
            sectionQuickListContent.setVisibility(View.GONE);
            sectionNoteStyle.setVisibility(View.VISIBLE);
            sectionNoteContent.setVisibility(View.VISIBLE);
        }
    }

    private void populateInitialState() {
        switch (config.theme) {
            case WidgetConfigHelper.THEME_PURPLE_DARK:
                rgTheme.check(R.id.rb_theme_purple_dark);
                break;
            case WidgetConfigHelper.THEME_LAVENDER:
                rgTheme.check(R.id.rb_theme_lavender);
                break;
            case WidgetConfigHelper.THEME_CHARCOAL:
                rgTheme.check(R.id.rb_theme_charcoal);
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

        switch (config.quickListStyle) {
            case WidgetConfigHelper.QL_STYLE_COMPACT:
                rgQuickListStyle.check(R.id.rb_ql_style_compact);
                break;
            case WidgetConfigHelper.QL_STYLE_BADGES:
                rgQuickListStyle.check(R.id.rb_ql_style_badges);
                break;
            case WidgetConfigHelper.QL_STYLE_CARDS:
            default:
                rgQuickListStyle.check(R.id.rb_ql_style_cards);
                break;
        }

        switch (config.fontSize) {
            case WidgetConfigHelper.FONT_SMALL:
                rgFont.check(isQuickListWidget ? R.id.rb_font_medium : R.id.rb_font_small);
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
        etQuickListTitle.setText(config.customTitle);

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

        // Quick List Filter Mode
        if (WidgetConfigHelper.FILTER_CATEGORY.equals(config.filterMode)) {
            rgQuickListFilter.check(R.id.rb_filter_category);
        } else if (WidgetConfigHelper.FILTER_MANUAL.equals(config.filterMode)) {
            rgQuickListFilter.check(R.id.rb_filter_manual);
        } else {
            rgQuickListFilter.check(R.id.rb_filter_pinned);
        }
        updateQuickListFilterBoxes();

        // Category Spinner
        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                categories
        );
        catAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerQuickListCategory.setAdapter(catAdapter);
        int catIdx = categories.indexOf(config.filterCategory);
        if (catIdx >= 0) {
            spinnerQuickListCategory.setSelection(catIdx);
        } else if (!categories.isEmpty()) {
            config.filterCategory = categories.get(0);
        }

        // Manual Notes Checkboxes
        boxQuickListManual.removeAllViews();
        manualCheckBoxes.clear();
        Set<String> selectedIds = WidgetConfigHelper.parseManualIds(config.manualNoteIds);
        if (allNotes.isEmpty()) {
            TextView emptyTv = new TextView(this);
            emptyTv.setText("لا توجد ملاحظات متزامنة بعد. افتح التطبيق أولاً.");
            emptyTv.setTextColor(0xFF6B7280);
            emptyTv.setPadding(8, 8, 8, 8);
            boxQuickListManual.addView(emptyTv);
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
                boxQuickListManual.addView(cb);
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

    private void updateQuickListFilterBoxes() {
        boxQuickListCategory.setVisibility(
                WidgetConfigHelper.FILTER_CATEGORY.equals(config.filterMode) ? View.VISIBLE : View.GONE
        );
        boxQuickListManual.setVisibility(
                WidgetConfigHelper.FILTER_MANUAL.equals(config.filterMode) ? View.VISIBLE : View.GONE
        );
    }

    private void setupListeners() {
        rgTheme.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rb_theme_purple_dark) {
                config.theme = WidgetConfigHelper.THEME_PURPLE_DARK;
            } else if (checkedId == R.id.rb_theme_lavender) {
                config.theme = WidgetConfigHelper.THEME_LAVENDER;
            } else if (checkedId == R.id.rb_theme_charcoal) {
                config.theme = WidgetConfigHelper.THEME_CHARCOAL;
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

        rgQuickListStyle.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rb_ql_style_compact) {
                config.quickListStyle = WidgetConfigHelper.QL_STYLE_COMPACT;
            } else if (checkedId == R.id.rb_ql_style_badges) {
                config.quickListStyle = WidgetConfigHelper.QL_STYLE_BADGES;
            } else {
                config.quickListStyle = WidgetConfigHelper.QL_STYLE_CARDS;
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

        etQuickListTitle.addTextChangedListener(new TextWatcher() {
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

        rgQuickListFilter.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rb_filter_category) {
                config.filterMode = WidgetConfigHelper.FILTER_CATEGORY;
            } else if (checkedId == R.id.rb_filter_manual) {
                config.filterMode = WidgetConfigHelper.FILTER_MANUAL;
            } else {
                config.filterMode = WidgetConfigHelper.FILTER_PINNED;
            }
            updateQuickListFilterBoxes();
            updateLivePreview();
        });

        spinnerQuickListCategory.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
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

    private int dp(int value) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                value,
                getResources().getDisplayMetrics()
        ));
    }

    private void updateLivePreview() {
        WidgetConfigHelper.ThemeColors colors = WidgetConfigHelper.resolveThemeColors(config);
        previewRoot.setBackgroundResource(colors.rootBgRes);

        if (isQuickListWidget) {
            previewHeader.setVisibility(config.showHeader ? View.VISIBLE : View.GONE);
            String title = (config.customTitle == null || config.customTitle.trim().isEmpty())
                    ? "المفضلات"
                    : config.customTitle.trim();
            previewHeaderTitle.setText(title);
            previewHeaderTitle.setTextColor(colors.mutedColor);
            previewHeaderCount.setVisibility(View.GONE);
            previewCard.setVisibility(View.GONE);
            previewQuickListBox.setVisibility(View.VISIBLE);
            previewFabAdd.setVisibility(View.VISIBLE);
            previewFabAdd.setBackgroundResource(colors.fabBgRes);

            previewQuickListBox.removeAllViews();

            List<String> previewLabels = new ArrayList<>();
            List<WidgetConfigHelper.PinnedNote> filtered =
                    WidgetConfigHelper.loadNotesForQuickList(this, config);
            int maxSamples = Math.min(filtered.size(), 4);
            for (int i = 0; i < maxSamples; i++) {
                WidgetConfigHelper.PinnedNote n = filtered.get(i);
                String ic = n.icon.isEmpty() ? "📄" : n.icon;
                String t = n.title.isEmpty() ? "بدون عنوان" : n.title;
                previewLabels.add(ic + "  " + t);
            }
            if (previewLabels.isEmpty()) {
                previewLabels.add("📝  ملاحظة سريعة");
                previewLabels.add("💡  أفكار المشروع");
                previewLabels.add("✅  مهام اليوم");
                previewLabels.add("📚  ملخص الدراسة");
            }

            float titleSp = WidgetConfigHelper.FONT_LARGE.equals(config.fontSize) ? 16f : 14f;

            if (WidgetConfigHelper.QL_STYLE_BADGES.equals(config.quickListStyle)) {
                for (int i = 0; i < previewLabels.size(); i += 2) {
                    LinearLayout row = new LinearLayout(this);
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                    LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                    );
                    rowLp.bottomMargin = dp(5);
                    row.setLayoutParams(rowLp);

                    TextView left = makePreviewItemView(previewLabels.get(i), colors, true, titleSp - 1f);
                    LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                    lp1.setMarginEnd(dp(3));
                    left.setLayoutParams(lp1);
                    row.addView(left);

                    if (i + 1 < previewLabels.size()) {
                        TextView right = makePreviewItemView(previewLabels.get(i + 1), colors, true, titleSp - 1f);
                        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                        lp2.setMarginStart(dp(3));
                        right.setLayoutParams(lp2);
                        row.addView(right);
                    } else {
                        View spacer = new View(this);
                        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, dp(1), 1f);
                        lp2.setMarginStart(dp(3));
                        spacer.setLayoutParams(lp2);
                        row.addView(spacer);
                    }
                    previewQuickListBox.addView(row);
                }
            } else if (WidgetConfigHelper.QL_STYLE_COMPACT.equals(config.quickListStyle)) {
                for (int i = 0; i < previewLabels.size(); i++) {
                    TextView tv = makePreviewItemView(previewLabels.get(i), colors, false, titleSp);
                    previewQuickListBox.addView(tv);
                    if (i < previewLabels.size() - 1) {
                        View div = new View(this);
                        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                dp(1)
                        );
                        div.setLayoutParams(dlp);
                        div.setBackgroundColor(colors.dividerColor);
                        previewQuickListBox.addView(div);
                    }
                }
            } else {
                // Wide Cards style
                for (int i = 0; i < previewLabels.size(); i++) {
                    TextView tv = makePreviewItemView(previewLabels.get(i), colors, true, titleSp);
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                    );
                    lp.bottomMargin = dp(5);
                    tv.setLayoutParams(lp);
                    previewQuickListBox.addView(tv);
                }
            }
            return;
        }

        // Square / Tall Note Widget Live Preview
        previewQuickListBox.setVisibility(View.GONE);
        previewFabAdd.setVisibility(View.GONE);
        previewCard.setVisibility(View.VISIBLE);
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
            CharSequence snippet = WidgetConfigHelper.buildStyledSnippet(first, 4, colors);
            if (snippet.length() == 0) {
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

    private TextView makePreviewItemView(
            String text,
            WidgetConfigHelper.ThemeColors colors,
            boolean withCardBg,
            float textSp
    ) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(colors.titleColor);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp);
        tv.setTypeface(tv.getTypeface(), Typeface.BOLD);
        tv.setSingleLine(true);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        tv.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        tv.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        tv.setTextDirection(View.TEXT_DIRECTION_RTL);
        if (withCardBg) {
            tv.setBackgroundResource(colors.cardBgRes);
            tv.setPadding(dp(10), dp(8), dp(10), dp(8));
        } else {
            tv.setPadding(dp(4), dp(6), dp(4), dp(6));
        }
        return tv;
    }

    private void saveAndFinish() {
        if (isQuickListWidget) {
            collectManualSelection();
        }
        WidgetConfigHelper.saveConfig(this, appWidgetId, config);
        AppWidgetManager appWidgetManager = AppWidgetManager.getInstance(this);

        if (isQuickListWidget) {
            QuickListWidgetProvider.updateSingleWidget(this, appWidgetManager, appWidgetId);
            appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.quick_list_notes_list);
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
