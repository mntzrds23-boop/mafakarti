package com.mafakarti.notes;

import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;

import java.util.ArrayList;
import java.util.List;

public class MafakartiWidgetService extends RemoteViewsService {

    @Override
    public RemoteViewsFactory onGetViewFactory(Intent intent) {
        int appWidgetId = intent.getIntExtra(
                AppWidgetManager.EXTRA_APPWIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID
        );
        return new PinnedNotesFactory(getApplicationContext(), appWidgetId);
    }

    private static class PinnedNotesFactory implements RemoteViewsFactory {
        private final Context context;
        private final int appWidgetId;
        private final List<WidgetConfigHelper.PinnedNote> items = new ArrayList<>();
        private WidgetConfigHelper.WidgetConfig config = new WidgetConfigHelper.WidgetConfig();
        private WidgetConfigHelper.ThemeColors colors;
        private int sizeTier = WidgetConfigHelper.SIZE_MEDIUM;

        PinnedNotesFactory(Context context, int appWidgetId) {
            this.context = context;
            this.appWidgetId = appWidgetId;
            this.colors = WidgetConfigHelper.resolveThemeColors(config);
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

        @Override
        public int getCount() {
            return items.size();
        }

        @Override
        public RemoteViews getViewAt(int position) {
            if (position < 0 || position >= items.size()) {
                return null;
            }

            WidgetConfigHelper.PinnedNote note = items.get(position);
            RemoteViews row = new RemoteViews(context.getPackageName(), R.layout.widget_note_item);

            if (WidgetConfigHelper.STYLE_MINIMAL.equals(config.style)) {
                row.setInt(R.id.widget_item_root, "setBackgroundResource", 0);
            } else {
                row.setInt(R.id.widget_item_root, "setBackgroundResource", colors.cardBgRes);
            }

            float titleSp = WidgetConfigHelper.resolveTitleSp(config, sizeTier);
            float bodySp = WidgetConfigHelper.resolveBodySp(config, sizeTier);

            String displayTitle = note.title.isEmpty() ? "بدون عنوان" : note.title;
            row.setTextViewText(R.id.widget_item_title, displayTitle);
            row.setTextColor(R.id.widget_item_title, colors.titleColor);
            row.setTextViewTextSize(R.id.widget_item_title, TypedValue.COMPLEX_UNIT_SP, titleSp);

            if (note.icon.isEmpty() || WidgetConfigHelper.STYLE_MINIMAL.equals(config.style)) {
                row.setViewVisibility(R.id.widget_item_icon, View.GONE);
            } else {
                row.setViewVisibility(R.id.widget_item_icon, View.VISIBLE);
                row.setTextViewText(R.id.widget_item_icon, note.icon);
            }

            if (note.category.isEmpty() || WidgetConfigHelper.STYLE_MINIMAL.equals(config.style)) {
                row.setViewVisibility(R.id.widget_item_category, View.GONE);
            } else {
                row.setViewVisibility(R.id.widget_item_category, View.VISIBLE);
                row.setTextViewText(R.id.widget_item_category, note.category);
                row.setTextColor(R.id.widget_item_category, colors.accentColor);
                row.setInt(R.id.widget_item_category, "setBackgroundResource", colors.badgeBgRes);
            }

            int maxLines = sizeTier == WidgetConfigHelper.SIZE_LARGE ? 6 : 4;
            int maxChecklist = sizeTier == WidgetConfigHelper.SIZE_LARGE ? 6 : 4;
            CharSequence snippet = WidgetConfigHelper.buildStyledSnippet(note, maxChecklist, colors);
            if (snippet.length() == 0) {
                row.setViewVisibility(R.id.widget_item_snippet, View.GONE);
            } else {
                row.setViewVisibility(R.id.widget_item_snippet, View.VISIBLE);
                row.setTextViewText(R.id.widget_item_snippet, snippet);
                row.setTextColor(R.id.widget_item_snippet, colors.bodyColor);
                row.setTextViewTextSize(R.id.widget_item_snippet, TypedValue.COMPLEX_UNIT_SP, bodySp);
                row.setInt(R.id.widget_item_snippet, "setMaxLines", maxLines);
            }

            Intent fillInIntent = new Intent();
            fillInIntent.putExtra(WidgetBridgePlugin.EXTRA_WIDGET_ACTION, WidgetBridgePlugin.ACTION_OPEN_NOTE);
            fillInIntent.putExtra(WidgetBridgePlugin.EXTRA_NOTE_ID, note.id);
            row.setOnClickFillInIntent(R.id.widget_item_root, fillInIntent);

            return row;
        }

        @Override
        public RemoteViews getLoadingView() {
            return null;
        }

        @Override
        public int getViewTypeCount() {
            return 1;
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
            config = WidgetConfigHelper.loadConfig(context, appWidgetId, false);
            colors = WidgetConfigHelper.resolveThemeColors(config);
            if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                Bundle options = AppWidgetManager.getInstance(context).getAppWidgetOptions(appWidgetId);
                sizeTier = WidgetConfigHelper.resolveSizeTier(options);
            }
            items.addAll(WidgetConfigHelper.loadPinnedNotes(context, config.noteId));
        }
    }
}
