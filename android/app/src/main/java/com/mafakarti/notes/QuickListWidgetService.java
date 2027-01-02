package com.mafakarti.notes;

import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;

import java.util.ArrayList;
import java.util.List;

public class QuickListWidgetService extends RemoteViewsService {

    @Override
    public RemoteViewsFactory onGetViewFactory(Intent intent) {
        int appWidgetId = intent.getIntExtra(
                AppWidgetManager.EXTRA_APPWIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID
        );
        return new QuickListNotesFactory(getApplicationContext(), appWidgetId);
    }

    private static class QuickListNotesFactory implements RemoteViewsFactory {
        private final Context context;
        private final int appWidgetId;
        private final List<WidgetConfigHelper.PinnedNote> items = new ArrayList<>();
        private WidgetConfigHelper.WidgetConfig config;
        private WidgetConfigHelper.ThemeColors colors;

        QuickListNotesFactory(Context context, int appWidgetId) {
            this.context = context;
            this.appWidgetId = appWidgetId;
            this.config = WidgetConfigHelper.loadConfig(context, appWidgetId, true);
            this.colors = WidgetConfigHelper.resolveThemeColors(this.config);
        }

        @Override
        public void onCreate() {
            loadNotes();
        }

        @Override
        public void onDataSetChanged() {
            loadNotes();
        }

        @Override
        public void onDestroy() {
            items.clear();
        }

        private boolean isBadgeGrid() {
            return config != null && WidgetConfigHelper.QL_STYLE_BADGES.equals(config.quickListStyle);
        }

        private boolean isCompact() {
            return config != null && WidgetConfigHelper.QL_STYLE_COMPACT.equals(config.quickListStyle);
        }

        @Override
        public int getCount() {
            if (isBadgeGrid()) {
                return (items.size() + 1) / 2;
            }
            return items.size();
        }

        @Override
        public RemoteViews getViewAt(int position) {
            if (position < 0) return null;

            if (isBadgeGrid()) {
                return buildBadgeRow(position);
            }
            if (position >= items.size()) {
                return null;
            }
            WidgetConfigHelper.PinnedNote note = items.get(position);
            if (isCompact()) {
                return buildCompactRow(note, position);
            }
            return buildCardRow(note);
        }

        private RemoteViews buildCardRow(WidgetConfigHelper.PinnedNote note) {
            RemoteViews row = new RemoteViews(context.getPackageName(), R.layout.widget_quick_list_item);
            row.setInt(R.id.quick_list_item_root, "setBackgroundResource", colors.cardBgRes);

            String icon = note.icon.isEmpty() ? "📄" : note.icon;
            String title = note.title.isEmpty() ? "بدون عنوان" : note.title;
            float titleSp = WidgetConfigHelper.FONT_LARGE.equals(config.fontSize) ? 17f : 15.5f;

            row.setTextViewText(R.id.quick_list_item_icon, icon);
            row.setTextViewText(R.id.quick_list_item_title, title);
            row.setTextColor(R.id.quick_list_item_title, colors.titleColor);
            row.setTextViewTextSize(R.id.quick_list_item_title, TypedValue.COMPLEX_UNIT_SP, titleSp);

            row.setOnClickFillInIntent(R.id.quick_list_item_root, makeOpenNoteIntent(note.id));
            return row;
        }

        private RemoteViews buildCompactRow(WidgetConfigHelper.PinnedNote note, int position) {
            RemoteViews row = new RemoteViews(
                    context.getPackageName(),
                    R.layout.widget_quick_list_compact_item
            );

            String icon = note.icon.isEmpty() ? "📄" : note.icon;
            String title = note.title.isEmpty() ? "بدون عنوان" : note.title;
            float titleSp = WidgetConfigHelper.FONT_LARGE.equals(config.fontSize) ? 16f : 14.5f;

            row.setTextViewText(R.id.quick_list_item_icon, icon);
            row.setTextViewText(R.id.quick_list_item_title, title);
            row.setTextColor(R.id.quick_list_item_title, colors.titleColor);
            row.setTextViewTextSize(R.id.quick_list_item_title, TypedValue.COMPLEX_UNIT_SP, titleSp);

            boolean isLast = position == items.size() - 1;
            row.setViewVisibility(R.id.quick_list_item_divider, isLast ? View.GONE : View.VISIBLE);
            row.setInt(R.id.quick_list_item_divider, "setBackgroundColor", colors.dividerColor);

            row.setOnClickFillInIntent(R.id.quick_list_item_root, makeOpenNoteIntent(note.id));
            return row;
        }

        private RemoteViews buildBadgeRow(int rowIndex) {
            int firstIdx = rowIndex * 2;
            if (firstIdx >= items.size()) return null;

            RemoteViews row = new RemoteViews(
                    context.getPackageName(),
                    R.layout.widget_quick_list_badge_row
            );

            float titleSp = WidgetConfigHelper.FONT_LARGE.equals(config.fontSize) ? 14.5f : 13f;

            WidgetConfigHelper.PinnedNote leftNote = items.get(firstIdx);
            row.setInt(R.id.quick_list_badge_left, "setBackgroundResource", colors.cardBgRes);
            row.setTextViewText(R.id.quick_list_badge_left_icon, leftNote.icon.isEmpty() ? "📄" : leftNote.icon);
            row.setTextViewText(R.id.quick_list_badge_left_title, leftNote.title.isEmpty() ? "بدون عنوان" : leftNote.title);
            row.setTextColor(R.id.quick_list_badge_left_title, colors.titleColor);
            row.setTextViewTextSize(R.id.quick_list_badge_left_title, TypedValue.COMPLEX_UNIT_SP, titleSp);
            row.setOnClickFillInIntent(R.id.quick_list_badge_left, makeOpenNoteIntent(leftNote.id));

            int secondIdx = firstIdx + 1;
            if (secondIdx < items.size()) {
                WidgetConfigHelper.PinnedNote rightNote = items.get(secondIdx);
                row.setViewVisibility(R.id.quick_list_badge_right, View.VISIBLE);
                row.setInt(R.id.quick_list_badge_right, "setBackgroundResource", colors.cardBgRes);
                row.setTextViewText(R.id.quick_list_badge_right_icon, rightNote.icon.isEmpty() ? "📄" : rightNote.icon);
                row.setTextViewText(R.id.quick_list_badge_right_title, rightNote.title.isEmpty() ? "بدون عنوان" : rightNote.title);
                row.setTextColor(R.id.quick_list_badge_right_title, colors.titleColor);
                row.setTextViewTextSize(R.id.quick_list_badge_right_title, TypedValue.COMPLEX_UNIT_SP, titleSp);
                row.setOnClickFillInIntent(R.id.quick_list_badge_right, makeOpenNoteIntent(rightNote.id));
            } else {
                row.setViewVisibility(R.id.quick_list_badge_right, View.INVISIBLE);
            }

            return row;
        }

        private Intent makeOpenNoteIntent(String noteId) {
            Intent fillInIntent = new Intent();
            fillInIntent.putExtra(WidgetBridgePlugin.EXTRA_WIDGET_ACTION, WidgetBridgePlugin.ACTION_OPEN_NOTE);
            fillInIntent.putExtra(WidgetBridgePlugin.EXTRA_NOTE_ID, noteId);
            return fillInIntent;
        }

        @Override
        public RemoteViews getLoadingView() {
            return null;
        }

        @Override
        public int getViewTypeCount() {
            return 3;
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public boolean hasStableIds() {
            return false;
        }

        private void loadNotes() {
            items.clear();
            config = WidgetConfigHelper.loadConfig(context, appWidgetId, true);
            colors = WidgetConfigHelper.resolveThemeColors(config);
            items.addAll(WidgetConfigHelper.loadNotesForQuickList(context, config));
        }
    }
}
