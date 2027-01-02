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
import java.util.List;

public final class WidgetConfigHelper {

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

    public static final int SIZE_SMALL = 0;
    public static final int SIZE_MEDIUM = 1;
    public static final int SIZE_LARGE = 2;

    private static final String KEY_THEME_PREFIX = "widget_theme_";
    private static final String KEY_STYLE_PREFIX = "widget_style_";
    private static final String KEY_NOTE_ID_PREFIX = "widget_note_id_";
    private static final String KEY_FONT_PREFIX = "widget_font_";
    private static final String KEY_HEADER_PREFIX = "widget_header_";

    private WidgetConfigHelper() {}

    public static class WidgetConfig {
        public String theme = THEME_CREAM;
        public String style = STYLE_CLASSIC;
        public String noteId = "";
        public String fontSize = FONT_MEDIUM;
        public boolean showHeader = true;
    }

    public static class ThemeColors {
        public final int rootBgRes;
        public final int cardBgRes;
        public final int titleColor;
        public final int bodyColor;
        public final int mutedColor;
        public final int accentColor;
        public final int badgeBgRes;

        public ThemeColors(
                int rootBgRes,
                int cardBgRes,
                int titleColor,
                int bodyColor,
                int mutedColor,
                int accentColor,
                int badgeBgRes
        ) {
            this.rootBgRes = rootBgRes;
            this.cardBgRes = cardBgRes;
            this.titleColor = titleColor;
            this.bodyColor = bodyColor;
            this.mutedColor = mutedColor;
            this.accentColor = accentColor;
            this.badgeBgRes = badgeBgRes;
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

        public PinnedNote(
                String id,
                String title,
                String content,
                boolean isChecklist,
                JSONArray checklistItems,
                String category,
                String icon
        ) {
            this.id = id;
            this.title = title;
            this.content = content;
            this.isChecklist = isChecklist;
            this.checklistItems = checklistItems;
            this.category = category;
            this.icon = icon;
        }
    }

    public static WidgetConfig loadConfig(Context context, int appWidgetId) {
        WidgetConfig cfg = new WidgetConfig();
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            return cfg;
        }
        SharedPreferences prefs = context.getSharedPreferences(
                WidgetBridgePlugin.PREFS_NAME,
                Context.MODE_PRIVATE
        );
        cfg.theme = prefs.getString(KEY_THEME_PREFIX + appWidgetId, THEME_CREAM);
        cfg.style = prefs.getString(KEY_STYLE_PREFIX + appWidgetId, STYLE_CLASSIC);
        cfg.noteId = prefs.getString(KEY_NOTE_ID_PREFIX + appWidgetId, "");
        cfg.fontSize = prefs.getString(KEY_FONT_PREFIX + appWidgetId, FONT_MEDIUM);
        cfg.showHeader = prefs.getBoolean(KEY_HEADER_PREFIX + appWidgetId, true);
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
                .apply();
    }

    public static int resolveSizeTier(Bundle options) {
        if (options == null) {
            return SIZE_MEDIUM;
        }
        int minW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 220);
        int minH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 140);
        if (minH < 105 || minW < 165) {
            return SIZE_SMALL;
        }
        if (minH >= 215) {
            return SIZE_LARGE;
        }
        return SIZE_MEDIUM;
    }

    public static ThemeColors resolveThemeColors(WidgetConfig cfg) {
        String effectiveTheme = cfg != null ? cfg.theme : THEME_CREAM;
        String style = cfg != null ? cfg.style : STYLE_CLASSIC;

        if (STYLE_GLASS.equals(style)
                && !THEME_GLASS_LIGHT.equals(effectiveTheme)
                && !THEME_GLASS_DARK.equals(effectiveTheme)) {
            effectiveTheme = THEME_DARK.equals(effectiveTheme) ? THEME_GLASS_DARK : THEME_GLASS_LIGHT;
        }

        switch (effectiveTheme) {
            case THEME_DARK:
                return new ThemeColors(
                        R.drawable.widget_bg_dark,
                        R.drawable.widget_card_dark,
                        Color.parseColor("#F3F4F6"),
                        Color.parseColor("#D1D5DB"),
                        Color.parseColor("#9CA3AF"),
                        Color.parseColor("#A5B4FC"),
                        R.drawable.widget_badge_dark
                );
            case THEME_YELLOW:
                return new ThemeColors(
                        R.drawable.widget_bg_yellow,
                        R.drawable.widget_card_yellow,
                        Color.parseColor("#422006"),
                        Color.parseColor("#5C3409"),
                        Color.parseColor("#854D0E"),
                        Color.parseColor("#92400E"),
                        R.drawable.widget_badge_yellow
                );
            case THEME_SAGE:
                return new ThemeColors(
                        R.drawable.widget_bg_sage,
                        R.drawable.widget_card_sage,
                        Color.parseColor("#1E3A2F"),
                        Color.parseColor("#345446"),
                        Color.parseColor("#527565"),
                        Color.parseColor("#047857"),
                        R.drawable.widget_badge_sage
                );
            case THEME_GLASS_LIGHT:
                return new ThemeColors(
                        R.drawable.widget_bg_glass_light,
                        R.drawable.widget_card_glass_light,
                        Color.parseColor("#111827"),
                        Color.parseColor("#374151"),
                        Color.parseColor("#4B5563"),
                        Color.parseColor("#4F46E5"),
                        R.drawable.widget_badge_bg
                );
            case THEME_GLASS_DARK:
                return new ThemeColors(
                        R.drawable.widget_bg_glass_dark,
                        R.drawable.widget_card_glass_dark,
                        Color.parseColor("#F9FAFB"),
                        Color.parseColor("#E5E7EB"),
                        Color.parseColor("#D1D5DB"),
                        Color.parseColor("#C7D2FE"),
                        R.drawable.widget_badge_dark
                );
            case THEME_WHITE:
                return new ThemeColors(
                        R.drawable.widget_bg_white,
                        R.drawable.widget_card_white,
                        Color.parseColor("#111827"),
                        Color.parseColor("#4B5563"),
                        Color.parseColor("#6B7280"),
                        Color.parseColor("#4F46E5"),
                        R.drawable.widget_badge_bg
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
                        R.drawable.widget_badge_cream
                );
        }
    }

    public static float resolveTitleSp(WidgetConfig cfg, int sizeTier) {
        float base;
        if (FONT_SMALL.equals(cfg.fontSize)) {
            base = 12.5f;
        } else if (FONT_LARGE.equals(cfg.fontSize)) {
            base = 16f;
        } else {
            base = 14f;
        }
        if (STYLE_STICKY.equals(cfg.style)) {
            base += 1f;
        }
        if (sizeTier == SIZE_SMALL) {
            base -= 1f;
        }
        return base;
    }

    public static float resolveBodySp(WidgetConfig cfg, int sizeTier) {
        float base;
        if (FONT_SMALL.equals(cfg.fontSize)) {
            base = 11f;
        } else if (FONT_LARGE.equals(cfg.fontSize)) {
            base = 14.5f;
        } else {
            base = 12.5f;
        }
        if (sizeTier == SIZE_SMALL) {
            base -= 0.5f;
        }
        return base;
    }

    public static List<PinnedNote> loadPinnedNotes(Context context, String filterNoteId) {
        List<PinnedNote> all = new ArrayList<>();
        SharedPreferences prefs = context.getSharedPreferences(
                WidgetBridgePlugin.PREFS_NAME,
                Context.MODE_PRIVATE
        );
        String rawJson = prefs.getString(WidgetBridgePlugin.KEY_PINNED_NOTES, "[]");
        try {
            JSONArray array = new JSONArray(rawJson);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.optJSONObject(i);
                if (obj == null) continue;
                String id = obj.optString("id", "");
                if (filterNoteId != null && !filterNoteId.isEmpty() && !filterNoteId.equals(id)) {
                    continue;
                }
                all.add(new PinnedNote(
                        id,
                        obj.optString("title", "").trim(),
                        obj.optString("content", "").trim(),
                        obj.optBoolean("isChecklist", false),
                        obj.optJSONArray("checklistItems"),
                        obj.optString("category", "").trim(),
                        obj.optString("icon", "").trim()
                ));
            }
        } catch (JSONException ignored) {
            // Return empty list on parse error
        }
        return all;
    }

    public static String buildSnippet(PinnedNote note, int maxChecklistItems, boolean singleLine) {
        if (note == null) return "";
        if (note.isChecklist) {
            JSONArray items = note.checklistItems;
            if (items == null || items.length() == 0) return "";
            StringBuilder sb = new StringBuilder();
            int limit = Math.min(items.length(), maxChecklistItems);
            for (int i = 0; i < limit; i++) {
                JSONObject item = items.optJSONObject(i);
                if (item == null) continue;
                String text = item.optString("text", "").trim();
                if (text.isEmpty()) continue;
                boolean done = item.optBoolean("done", false);
                if (sb.length() > 0) {
                    sb.append(singleLine ? " • " : "\n");
                }
                sb.append(done ? "☑ " : "☐ ").append(text);
            }
            if (items.length() > limit && sb.length() > 0) {
                sb.append(singleLine ? " …" : "\n…");
            }
            return sb.toString();
        }
        if (singleLine) {
            return note.content.replaceAll("\\s+", " ");
        }
        return note.content;
    }
}
