package com.mafakarti.notes;

import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.util.TypedValue;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;

import java.util.ArrayList;
import java.util.List;

public class NotionStyleWidgetService extends RemoteViewsService {

    @Override
    public RemoteViewsFactory onGetViewFactory(Intent intent) {
        int appWidgetId = intent.getIntExtra(
                AppWidgetManager.EXTRA_APPWIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID
        );
        return new NotionNotesFactory(getApplicationContext(), appWidgetId);
    }

    private static class NotionNotesFactory implements RemoteViewsFactory {
        private final Context context;
        private final int appWidgetId;
        private final List<WidgetConfigHelper.PinnedNote> items = new ArrayList<>();
        private WidgetConfigHelper.WidgetConfig config;
        private WidgetConfigHelper.ThemeColors colors;

        NotionNotesFactory(Context context, int appWidgetId) {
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
            RemoteViews row = new RemoteViews(context.getPackageName(), R.layout.widget_notion_item);
            row.setInt(R.id.notion_item_root, "setBackgroundResource", colors.cardBgRes);

            String icon = note.icon.isEmpty() ? "📄" : note.icon;
            String title = note.title.isEmpty() ? "بدون عنوان" : note.title;
            float titleSp = WidgetConfigHelper.FONT_LARGE.equals(config.fontSize) ? 17f : 15.5f;

            row.setTextViewText(R.id.notion_item_icon, icon);
            row.setTextViewText(R.id.notion_item_title, title);
            row.setTextColor(R.id.notion_item_title, colors.titleColor);
            row.setTextViewTextSize(R.id.notion_item_title, TypedValue.COMPLEX_UNIT_SP, titleSp);

            Intent fillInIntent = new Intent();
            fillInIntent.putExtra(WidgetBridgePlugin.EXTRA_WIDGET_ACTION, WidgetBridgePlugin.ACTION_OPEN_NOTE);
            fillInIntent.putExtra(WidgetBridgePlugin.EXTRA_NOTE_ID, note.id);
            row.setOnClickFillInIntent(R.id.notion_item_root, fillInIntent);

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
            config = WidgetConfigHelper.loadConfig(context, appWidgetId, true);
            colors = WidgetConfigHelper.resolveThemeColors(config);
            items.addAll(WidgetConfigHelper.loadNotesForNotion(context, config));
        }
    }
}
