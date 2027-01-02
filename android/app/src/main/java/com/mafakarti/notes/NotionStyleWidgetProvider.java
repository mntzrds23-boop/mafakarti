package com.mafakarti.notes;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.RemoteViews;

import java.util.List;

public class NotionStyleWidgetProvider extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        if (appWidgetIds == null || appWidgetIds.length == 0) {
            return;
        }
        for (int appWidgetId : appWidgetIds) {
            updateSingleWidget(context, appWidgetManager, appWidgetId);
        }
    }

    @Override
    public void onAppWidgetOptionsChanged(
            Context context,
            AppWidgetManager appWidgetManager,
            int appWidgetId,
            Bundle newOptions
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions);
        updateSingleWidget(context, appWidgetManager, appWidgetId);
        appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.notion_notes_list);
    }

    @Override
    public void onDeleted(Context context, int[] appWidgetIds) {
        super.onDeleted(context, appWidgetIds);
        if (appWidgetIds == null) return;
        for (int appWidgetId : appWidgetIds) {
            WidgetConfigHelper.deleteConfig(context, appWidgetId);
        }
    }

    public static void notifyAllWidgets(Context context) {
        AppWidgetManager appWidgetManager = AppWidgetManager.getInstance(context);
        ComponentName componentName = new ComponentName(context, NotionStyleWidgetProvider.class);
        int[] appWidgetIds = appWidgetManager.getAppWidgetIds(componentName);
        if (appWidgetIds == null || appWidgetIds.length == 0) {
            return;
        }

        for (int appWidgetId : appWidgetIds) {
            updateSingleWidget(context, appWidgetManager, appWidgetId);
        }
        appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetIds, R.id.notion_notes_list);

        Intent updateIntent = new Intent(context, NotionStyleWidgetProvider.class);
        updateIntent.setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE);
        updateIntent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, appWidgetIds);
        context.sendBroadcast(updateIntent);
    }

    public static void updateSingleWidget(
            Context context,
            AppWidgetManager appWidgetManager,
            int appWidgetId
    ) {
        WidgetConfigHelper.WidgetConfig cfg =
                WidgetConfigHelper.loadConfig(context, appWidgetId, true);
        WidgetConfigHelper.ThemeColors colors = WidgetConfigHelper.resolveThemeColors(cfg);
        List<WidgetConfigHelper.PinnedNote> notes =
                WidgetConfigHelper.loadNotesForNotion(context, cfg);

        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_notion);
        views.setInt(R.id.notion_widget_root, "setBackgroundResource", colors.rootBgRes);

        String headerTitle = (cfg.customTitle == null || cfg.customTitle.trim().isEmpty())
                ? "المفضلات"
                : cfg.customTitle.trim();
        views.setTextViewText(R.id.notion_header_title, headerTitle);
        views.setTextColor(R.id.notion_header_title, colors.mutedColor);
        views.setViewVisibility(R.id.notion_header, cfg.showHeader ? View.VISIBLE : View.GONE);

        views.setInt(
                R.id.notion_fab_add,
                "setBackgroundResource",
                colors.isDark ? R.drawable.widget_notion_fab_bg : R.drawable.widget_notion_fab_light_bg
        );

        // Template intent for opening a specific note on row click
        Intent templateIntent = new Intent(context, MainActivity.class);
        templateIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent templatePendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId + 20000,
                templateIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        views.setPendingIntentTemplate(R.id.notion_notes_list, templatePendingIntent);
        views.setOnClickPendingIntent(R.id.notion_widget_root, templatePendingIntent);

        // Floating (+) button intent for creating a new note
        Intent newNoteIntent = new Intent(context, MainActivity.class);
        newNoteIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        newNoteIntent.putExtra(WidgetBridgePlugin.EXTRA_WIDGET_ACTION, WidgetBridgePlugin.ACTION_NEW_NOTE);
        PendingIntent newNotePendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId + 80000,
                newNoteIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        views.setOnClickPendingIntent(R.id.notion_fab_add, newNotePendingIntent);

        boolean isEmpty = notes.isEmpty();
        views.setViewVisibility(R.id.notion_empty_view, isEmpty ? View.VISIBLE : View.GONE);
        views.setViewVisibility(R.id.notion_notes_list, isEmpty ? View.GONE : View.VISIBLE);
        views.setTextColor(R.id.notion_empty_view, colors.mutedColor);

        Intent serviceIntent = new Intent(context, NotionStyleWidgetService.class);
        serviceIntent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
        serviceIntent.setData(Uri.parse(serviceIntent.toUri(Intent.URI_INTENT_SCHEME)));
        views.setRemoteAdapter(R.id.notion_notes_list, serviceIntent);
        views.setEmptyView(R.id.notion_notes_list, R.id.notion_empty_view);

        appWidgetManager.updateAppWidget(appWidgetId, views);
    }
}
