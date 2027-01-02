package com.mafakarti.notes;

import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class WidgetConfigHelper {

    public static final String THEME_NOTION = "notion";
    public static final String THEME_CREAM = "cream";
    public static final String THEME_DARK = "dark";
    public static final String THEME_YELLOW = "yellow";
    public static final String THEME_SAGE = "sage";
    public static final String THEME_GLASS_LIGHT = "glass_light";
    public static final String THEME_GLASS_DARK = "glass_dark";
    public static final String THEME_WHITE = "white";

    public static final String STYLE_CLASSIC = "classic";
    public static final String STYLE_MINIMAL = "minimal";
    public static final String STYLE_STICKY = "sticky";
    public static final String STYLE_GLASS = "glass";

    public static final String FONT_SMALL = "small";
    public static final String FONT_MEDIUM = "medium";
    public static final String FONT_LARGE = "large";

    public static final String FILTER_PINNED = "pinned";
    public static final String FILTER_CATEGORY = "category";
    public static final String FILTER_MANUAL = "manual";

    public static final int SIZE_SMALL = 0;
    public static final int SIZE_MEDIUM = 1;
    public static final int SIZE_LARGE = 2;

    private static final String KEY_THEME_PREFIX = "widget_theme_";
    private static final String KEY_STYLE_PREFIX = "widget_style_";
    private static final String KEY_NOTE_ID_PREFIX = "widget_note_id_";
    private static final String KEY_FONT_PREFIX = "widget_font_";
    private static final String KEY_HEADER_PREFIX = "widget_header_";
    private static final String KEY_CUSTOM_TITLE_PREFIX = "widget_custom_title_";
    private static final String KEY_FILTER_MODE_PREFIX = "widget_filter_mode_";
    private static final String KEY_FILTER_CAT_PREFIX = "widget_filter_cat_";
    private static final String KEY_MANUAL_IDS_PREFIX = "widget_manual_ids_";

    private WidgetConfigHelper() {}

    public static class WidgetConfig {
        public String theme = THEME_CREAM;
        public String style = STYLE_CLASSIC;
        public String noteId = "";
        public String fontSize = FONT_MEDIUM;
        public boolean showHeader = true;

        // Notion-style specific options
        public String customTitle = "المفضلات";
        public String filterMode = FILTER_PINNED;
        public String filterCategory = "";
        public String manualNoteIds = "";
    }

    public static class ThemeColors {
        public final int rootBgRes;
        public final int cardBgRes;
        public final int titleColor;
        public final int bodyColor;
        public final int mutedColor;
        public final int accentColor;
        public final int badgeBgRes;
        public final boolean isDark;

        public ThemeColors(
                int rootBgRes,
                int cardBgRes,
                int titleColor,
                int bodyColor,
                int mutedColor,
                int accentColor,
                int badgeBgRes,
                boolean isDark
        ) {
            this.rootBgRes = rootBgRes;
            this.cardBgRes = cardBgRes;
            this.titleColor = titleColor;
            this.bodyColor = bodyColor;
            this.mutedColor = mutedColor;
            this.accentColor = accentColor;
            this.badgeBgRes = badgeBgRes;
            this.isDark = isDark;
        }
    }

    public static class PinnedNote {
        public final String id;
        public final String title;
        public final String content;
        public final boolean isChecklist;
        public final JSONArray checklistItems;
        public final String category;
        public final String icon;
        public final boolean isPinned;

        public PinnedNote(
                String id,
                String title,
                String content,
                boolean isChecklist,
                JSONArray checklistItems,
                String category,
                String icon,
                boolean isPinned
        ) {
            this.id = id;
            this.title = title;
            this.content = content;
            this.isChecklist = isChecklist;
            this.checklistItems = checklistItems;
            this.category = category;
            this.icon = icon;
            this.isPinned = isPinned;
        }
    }

    public static WidgetConfig loadConfig(Context context, int appWidgetId, boolean isNotionDefault) {
        WidgetConfig cfg = new WidgetConfig();
        if (isNotionDefault) {
            cfg.theme = THEME_NOTION;
            cfg.fontSize = FONT_MEDIUM;
        }
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            return cfg;
        }
        SharedPreferences prefs = context.getSharedPreferences(
                WidgetBridgePlugin.PREFS_NAME,
                Context.MODE_PRIVATE
        );
        cfg.theme = prefs.getString(
                KEY_THEME_PREFIX + appWidgetId,
                isNotionDefault ? THEME_NOTION : THEME_CREAM
        );
        cfg.style = prefs.getString(KEY_STYLE_PREFIX + appWidgetId, STYLE_CLASSIC);
        cfg.noteId = prefs.getString(KEY_NOTE_ID_PREFIX + appWidgetId, "");
        cfg.fontSize = prefs.getString(KEY_FONT_PREFIX + appWidgetId, FONT_MEDIUM);
        cfg.showHeader = prefs.getBoolean(KEY_HEADER_PREFIX + appWidgetId, true);
        cfg.customTitle = prefs.getString(KEY_CUSTOM_TITLE_PREFIX + appWidgetId, "المفضلات");
        cfg.filterMode = prefs.getString(KEY_FILTER_MODE_PREFIX + appWidgetId, FILTER_PINNED);
        cfg.filterCategory = prefs.getString(KEY_FILTER_CAT_PREFIX + appWidgetId, "");
        cfg.manualNoteIds = prefs.getString(KEY_MANUAL_IDS_PREFIX + appWidgetId, "");
        return cfg;
    }

    public static void saveConfig(Context context, int appWidgetId, WidgetConfig cfg) {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID || cfg == null) {
            return;
        }
        SharedPreferences prefs = context.getSharedPreferences(
                WidgetBridgePlugin.PREFS_NAME,
                Context.MODE_PRIVATE
        );
        prefs.edit()
                .putString(KEY_THEME_PREFIX + appWidgetId, cfg.theme)
                .putString(KEY_STYLE_PREFIX + appWidgetId, cfg.style)
                .putString(KEY_NOTE_ID_PREFIX + appWidgetId, cfg.noteId == null ? "" : cfg.noteId)
                .putString(KEY_FONT_PREFIX + appWidgetId, cfg.fontSize)
                .putBoolean(KEY_HEADER_PREFIX + appWidgetId, cfg.showHeader)
                .putString(KEY_CUSTOM_TITLE_PREFIX + appWidgetId, cfg.customTitle == null ? "المفضلات" : cfg.customTitle)
                .putString(KEY_FILTER_MODE_PREFIX + appWidgetId, cfg.filterMode == null ? FILTER_PINNED : cfg.filterMode)
                .putString(KEY_FILTER_CAT_PREFIX + appWidgetId, cfg.filterCategory == null ? "" : cfg.filterCategory)
                .putString(KEY_MANUAL_IDS_PREFIX + appWidgetId, cfg.manualNoteIds == null ? "" : cfg.manualNoteIds)
                .commit();
    }

    public static void deleteConfig(Context context, int appWidgetId) {
        SharedPreferences prefs = context.getSharedPreferences(
                WidgetBridgePlugin.PREFS_NAME,
                Context.MODE_PRIVATE
        );
        prefs.edit()
                .remove(KEY_THEME_PREFIX + appWidgetId)
                .remove(KEY_STYLE_PREFIX + appWidgetId)
                .remove(KEY_NOTE_ID_PREFIX + appWidgetId)
                .remove(KEY_FONT_PREFIX + appWidgetId)
                .remove(KEY_HEADER_PREFIX + appWidgetId)
                .remove(KEY_CUSTOM_TITLE_PREFIX + appWidgetId)
                .remove(KEY_FILTER_MODE_PREFIX + appWidgetId)
                .remove(KEY_FILTER_CAT_PREFIX + appWidgetId)
                .remove(KEY_MANUAL_IDS_PREFIX + appWidgetId)
                .apply();
    }

    public static int resolveSizeTier(Bundle options) {
        if (options == null) {
            return SIZE_MEDIUM;
        }
        int minW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 200);
        int minH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 140);
        if (minH < 105 || minW < 130) {
            return SIZE_SMALL;
        }
        if (minH >= 200) {
            return SIZE_LARGE;
        }
        return SIZE_MEDIUM;
    }

    public static int resolveDynamicMaxLines(Bundle options, boolean showHeader, float bodySp) {
        int minH = options != null ? options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 150) : 150;
        int overhead = showHeader ? 82 : 52;
        int availableDp = Math.max(40, minH - overhead);
        float lineHeightDp = bodySp * 1.45f;
        return Math.max(3, Math.min(18, Math.round(availableDp / lineHeightDp)));
    }

    public static int resolveDynamicChecklistCount(Bundle options, boolean showHeader, float bodySp) {
        return resolveDynamicMaxLines(options, showHeader, bodySp);
    }

    public static ThemeColors resolveThemeColors(WidgetConfig cfg) {
        String effectiveTheme = cfg != null ? cfg.theme : THEME_CREAM;
        String style = cfg != null ? cfg.style : STYLE_CLASSIC;

        if (STYLE_GLASS.equals(style)
                && !THEME_GLASS_LIGHT.equals(effectiveTheme)
                && !THEME_GLASS_DARK.equals(effectiveTheme)) {
            effectiveTheme = (THEME_DARK.equals(effectiveTheme) || THEME_NOTION.equals(effectiveTheme))
                    ? THEME_GLASS_DARK
                    : THEME_GLASS_LIGHT;
        }

        switch (effectiveTheme) {
            case THEME_NOTION:
                return new ThemeColors(
                        R.drawable.widget_bg_notion,
                        R.drawable.widget_card_notion,
                        Color.parseColor("#ECECEC"),
                        Color.parseColor("#D1D5DB"),
                        Color.parseColor("#9B9B9B"),
                        Color.parseColor("#E5E7EB"),
                        R.drawable.widget_badge_dark,
                        true
                );
            case THEME_DARK:
                return new ThemeColors(
                        R.drawable.widget_bg_dark,
                        R.drawable.widget_card_dark,
                        Color.parseColor("#F3F4F6"),
                        Color.parseColor("#D1D5DB"),
                        Color.parseColor("#9CA3AF"),
                        Color.parseColor("#A5B4FC"),
                        R.drawable.widget_badge_dark,
                        true
                );
            case THEME_YELLOW:
                return new ThemeColors(
                        R.drawable.widget_bg_yellow,
                        R.drawable.widget_card_yellow,
                        Color.parseColor("#422006"),
                        Color.parseColor("#5C3409"),
                        Color.parseColor("#854D0E"),
                        Color.parseColor("#92400E"),
                        R.drawable.widget_badge_yellow,
                        false
                );
            case THEME_SAGE:
                return new ThemeColors(
                        R.drawable.widget_bg_sage,
                        R.drawable.widget_card_sage,
                        Color.parseColor("#1E3A2F"),
                        Color.parseColor("#345446"),
                        Color.parseColor("#527565"),
                        Color.parseColor("#047857"),
                        R.drawable.widget_badge_sage,
                        false
                );
            case THEME_GLASS_LIGHT:
                return new ThemeColors(
                        R.drawable.widget_bg_glass_light,
                        R.drawable.widget_card_glass_light,
                        Color.parseColor("#111827"),
                        Color.parseColor("#374151"),
                        Color.parseColor("#4B5563"),
                        Color.parseColor("#4F46E5"),
                        R.drawable.widget_badge_bg,
                        false
                );
            case THEME_GLASS_DARK:
                return new ThemeColors(
                        R.drawable.widget_bg_glass_dark,
                        R.drawable.widget_card_glass_dark,
                        Color.parseColor("#F9FAFB"),
                        Color.parseColor("#E5E7EB"),
                        Color.parseColor("#D1D5DB"),
                        Color.parseColor("#C7D2FE"),
                        R.drawable.widget_badge_dark,
                        true
                );
            case THEME_WHITE:
                return new ThemeColors(
                        R.drawable.widget_bg_white,
                        R.drawable.widget_card_white,
                        Color.parseColor("#111827"),
                        Color.parseColor("#4B5563"),
                        Color.parseColor("#6B7280"),
                        Color.parseColor("#4F46E5"),
                        R.drawable.widget_badge_bg,
                        false
                );
            case THEME_CREAM:
            default:
                return new ThemeColors(
                        R.drawable.widget_bg_cream,
                        R.drawable.widget_card_cream,
                        Color.parseColor("#3B3126"),
                        Color.parseColor("#5C4F41"),
                        Color.parseColor("#7D6E5D"),
                        Color.parseColor("#B45309"),
                        R.drawable.widget_badge_cream,
                        false
                );
        }
    }

    public static float resolveTitleSp(WidgetConfig cfg, int sizeTier) {
        float base;
        if (FONT_SMALL.equals(cfg.fontSize)) {
            base = 14f;
        } else if (FONT_LARGE.equals(cfg.fontSize)) {
            base = 17.5f;
        } else {
            base = 15.5f;
        }
        if (STYLE_STICKY.equals(cfg.style)) {
            base += 0.5f;
        }
        if (sizeTier == SIZE_SMALL) {
            base -= 1f;
        }
        return base;
    }

    public static float resolveBodySp(WidgetConfig cfg, int sizeTier) {
        float base;
        if (FONT_SMALL.equals(cfg.fontSize)) {
            base = 12.5f;
        } else if (FONT_LARGE.equals(cfg.fontSize)) {
            base = 15.5f;
        } else {
            base = 14f;
        }
        if (sizeTier == SIZE_SMALL) {
            base -= 0.5f;
        }
        return base;
    }

    public static List<PinnedNote> loadAllNotes(Context context) {
        List<PinnedNote> all = new ArrayList<>();
        SharedPreferences prefs = context.getSharedPreferences(
                WidgetBridgePlugin.PREFS_NAME,
                Context.MODE_PRIVATE
        );
        String rawJson = prefs.getString(WidgetBridgePlugin.KEY_ALL_NOTES, "");
        if (rawJson.isEmpty()) {
            rawJson = prefs.getString(WidgetBridgePlugin.KEY_PINNED_NOTES, "[]");
        }
        try {
            JSONArray array = new JSONArray(rawJson);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.optJSONObject(i);
                if (obj == null) continue;
                all.add(new PinnedNote(
                        obj.optString("id", ""),
                        obj.optString("title", "").trim(),
                        obj.optString("content", "").trim(),
                        obj.optBoolean("isChecklist", false),
                        obj.optJSONArray("checklistItems"),
                        obj.optString("category", "").trim(),
                        obj.optString("icon", "").trim(),
                        obj.optBoolean("isPinned", true)
                ));
            }
        } catch (JSONException ignored) {
            // Return empty list on parse error
        }
        return all;
    }

    public static List<PinnedNote> loadPinnedNotes(Context context, String filterNoteId) {
        List<PinnedNote> all = loadAllNotes(context);
        List<PinnedNote> result = new ArrayList<>();
        for (PinnedNote n : all) {
            if (!n.isPinned) continue;
            if (filterNoteId != null && !filterNoteId.isEmpty() && !filterNoteId.equals(n.id)) {
                continue;
            }
            result.add(n);
        }
        return result;
    }

    public static List<PinnedNote> loadNotesForNotion(Context context, WidgetConfig cfg) {
        List<PinnedNote> all = loadAllNotes(context);
        List<PinnedNote> result = new ArrayList<>();
        if (cfg == null) {
            return loadPinnedNotes(context, "");
        }

        if (FILTER_CATEGORY.equals(cfg.filterMode)) {
            String targetCat = cfg.filterCategory != null ? cfg.filterCategory.trim() : "";
            for (PinnedNote n : all) {
                if (targetCat.isEmpty() || targetCat.equals(n.category)) {
                    result.add(n);
                }
            }
            return result;
        }

        if (FILTER_MANUAL.equals(cfg.filterMode)) {
            Set<String> selected = parseManualIds(cfg.manualNoteIds);
            for (PinnedNote n : all) {
                if (selected.contains(n.id)) {
                    result.add(n);
                }
            }
            return result;
        }

        // Default: pinned notes
        for (PinnedNote n : all) {
            if (n.isPinned) {
                result.add(n);
            }
        }
        return result;
    }

    public static Set<String> parseManualIds(String manualNoteIds) {
        Set<String> set = new HashSet<>();
        if (manualNoteIds == null || manualNoteIds.trim().isEmpty()) {
            return set;
        }
        set.addAll(Arrays.asList(manualNoteIds.split(",")));
        set.remove("");
        return set;
    }

    public static List<String> collectCategories(Context context) {
        Set<String> cats = new LinkedHashSet<>();
        cats.add("مهام");
        cats.add("أفكار");
        cats.add("شخصي");
        cats.add("عمل");
        cats.add("الدراسة");
        for (PinnedNote n : loadAllNotes(context)) {
            if (!n.category.isEmpty()) {
                cats.add(n.category);
            }
        }
        return new ArrayList<>(cats);
    }

    public static String buildSnippet(PinnedNote note, int maxChecklistItems) {
        if (note == null) return "";
        if (note.isChecklist) {
            JSONArray items = note.checklistItems;
            if (items == null || items.length() == 0) return "";
            StringBuilder sb = new StringBuilder();
            int limit = Math.min(items.length(), Math.max(1, maxChecklistItems));
            int added = 0;
            for (int i = 0; i < items.length() && added < limit; i++) {
                JSONObject item = items.optJSONObject(i);
                if (item == null) continue;
                String text = item.optString("text", "").trim();
                if (text.isEmpty()) continue;
                boolean done = item.optBoolean("done", false);
                if (sb.length() > 0) {
                    sb.append("\n");
                }
                sb.append(done ? "☑ " : "☐ ").append(text);
                added++;
            }
            if (items.length() > limit && sb.length() > 0) {
                sb.append("\n…");
            }
            return sb.toString();
        }
        return note.content;
    }
}
