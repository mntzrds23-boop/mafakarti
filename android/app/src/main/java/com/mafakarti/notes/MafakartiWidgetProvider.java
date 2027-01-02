package com.mafakarti.notes;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;

import java.util.List;

public class MafakartiWidgetProvider extends AppWidgetProvider {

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
        appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.widget_notes_list);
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
        notifyProviderClass(context, MafakartiWidgetProvider.class);
        notifyProviderClass(context, MafakartiTallWidgetProvider.class);
    }

    private static void notifyProviderClass(Context context, Class<?> providerClass) {
        AppWidgetManager appWidgetManager = AppWidgetManager.getInstance(context);
        ComponentName componentName = new ComponentName(context, providerClass);
        int[] appWidgetIds = appWidgetManager.getAppWidgetIds(componentName);
        if (appWidgetIds == null || appWidgetIds.length == 0) {
            return;
        }

        for (int appWidgetId : appWidgetIds) {
            updateSingleWidget(context, appWidgetManager, appWidgetId);
        }
        appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetIds, R.id.widget_notes_list);

        Intent updateIntent = new Intent(context, providerClass);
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
                WidgetConfigHelper.loadConfig(context, appWidgetId, false);
        WidgetConfigHelper.ThemeColors colors = WidgetConfigHelper.resolveThemeColors(cfg);
        Bundle options = appWidgetManager.getAppWidgetOptions(appWidgetId);
        int sizeTier = WidgetConfigHelper.resolveSizeTier(options);

        List<WidgetConfigHelper.PinnedNote> notes =
                WidgetConfigHelper.loadPinnedNotes(context, cfg.noteId);

        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_mafakarti);
        views.setInt(R.id.widget_root, "setBackgroundResource", colors.rootBgRes);

        boolean minimalOrSticky = WidgetConfigHelper.STYLE_MINIMAL.equals(cfg.style)
                || WidgetConfigHelper.STYLE_STICKY.equals(cfg.style);
        boolean showHeader = cfg.showHeader && !minimalOrSticky && sizeTier != WidgetConfigHelper.SIZE_SMALL;

        views.setViewVisibility(R.id.widget_header, showHeader ? View.VISIBLE : View.GONE);
        views.setTextColor(R.id.widget_title, colors.titleColor);
        views.setTextColor(R.id.widget_count, colors.accentColor);
        views.setInt(R.id.widget_count, "setBackgroundResource", colors.badgeBgRes);
        views.setTextViewText(R.id.widget_count, notes.size() + " مثبتة");

        Intent templateIntent = new Intent(context, MainActivity.class);
        templateIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent templatePendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId,
                templateIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        views.setPendingIntentTemplate(R.id.widget_notes_list, templatePendingIntent);

        if (notes.isEmpty()) {
            views.setViewVisibility(R.id.widget_empty_view, View.VISIBLE);
            views.setViewVisibility(R.id.widget_single_container, View.GONE);
            views.setViewVisibility(R.id.widget_notes_list, View.GONE);
            views.setTextColor(R.id.widget_empty_view, colors.mutedColor);
            views.setOnClickPendingIntent(R.id.widget_root, templatePendingIntent);
        } else if (notes.size() == 1 || sizeTier == WidgetConfigHelper.SIZE_SMALL) {
            WidgetConfigHelper.PinnedNote note = notes.get(0);
            views.setViewVisibility(R.id.widget_empty_view, View.GONE);
            views.setViewVisibility(R.id.widget_notes_list, View.GONE);
            views.setViewVisibility(R.id.widget_single_container, View.VISIBLE);

            Intent singleLaunch = new Intent(context, MainActivity.class);
            singleLaunch.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            singleLaunch.putExtra(WidgetBridgePlugin.EXTRA_WIDGET_ACTION, WidgetBridgePlugin.ACTION_OPEN_NOTE);
            singleLaunch.putExtra(WidgetBridgePlugin.EXTRA_NOTE_ID, note.id);
            PendingIntent singlePending = PendingIntent.getActivity(
                    context,
                    appWidgetId + 50000,
                    singleLaunch,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );
            views.setOnClickPendingIntent(R.id.widget_root, singlePending);

            if (minimalOrSticky || sizeTier == WidgetConfigHelper.SIZE_SMALL) {
                views.setInt(R.id.widget_single_container, "setBackgroundResource", 0);
            } else {
                views.setInt(R.id.widget_single_container, "setBackgroundResource", colors.cardBgRes);
            }

            float titleSp = WidgetConfigHelper.resolveTitleSp(cfg, sizeTier);
            float bodySp = WidgetConfigHelper.resolveBodySp(cfg, sizeTier);

            String rawTitle = note.title.isEmpty() ? "بدون عنوان" : note.title;
            String displayTitle = note.icon.isEmpty() ? rawTitle : (note.icon + " " + rawTitle);
            views.setTextViewText(R.id.widget_single_title, displayTitle);
            views.setTextColor(R.id.widget_single_title, colors.titleColor);
            views.setTextViewTextSize(R.id.widget_single_title, TypedValue.COMPLEX_UNIT_SP, titleSp);
            views.setInt(R.id.widget_single_title, "setMaxLines", 2);

            if (note.category.isEmpty() || sizeTier == WidgetConfigHelper.SIZE_SMALL || minimalOrSticky) {
                views.setViewVisibility(R.id.widget_single_category, View.GONE);
            } else {
                views.setViewVisibility(R.id.widget_single_category, View.VISIBLE);
                views.setTextViewText(R.id.widget_single_category, note.category);
                views.setTextColor(R.id.widget_single_category, colors.accentColor);
                views.setInt(R.id.widget_single_category, "setBackgroundResource", colors.badgeBgRes);
            }

            int maxLines = WidgetConfigHelper.resolveDynamicMaxLines(options, showHeader, bodySp);
            int maxChecklist = WidgetConfigHelper.resolveDynamicChecklistCount(options, showHeader, bodySp);

            String snippet = WidgetConfigHelper.buildSnippet(note, maxChecklist);
            if (snippet.isEmpty()) {
                views.setViewVisibility(R.id.widget_single_snippet, View.GONE);
            } else {
                views.setViewVisibility(R.id.widget_single_snippet, View.VISIBLE);
                views.setTextViewText(R.id.widget_single_snippet, snippet);
                views.setTextColor(R.id.widget_single_snippet, colors.bodyColor);
                views.setTextViewTextSize(R.id.widget_single_snippet, TypedValue.COMPLEX_UNIT_SP, bodySp);
                views.setInt(R.id.widget_single_snippet, "setMaxLines", maxLines);
            }
        } else {
            views.setViewVisibility(R.id.widget_empty_view, View.GONE);
            views.setViewVisibility(R.id.widget_single_container, View.GONE);
            views.setViewVisibility(R.id.widget_notes_list, View.VISIBLE);
            views.setOnClickPendingIntent(R.id.widget_root, templatePendingIntent);

            Intent serviceIntent = new Intent(context, MafakartiWidgetService.class);
            serviceIntent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
            serviceIntent.setData(Uri.parse(serviceIntent.toUri(Intent.URI_INTENT_SCHEME)));
            views.setRemoteAdapter(R.id.widget_notes_list, serviceIntent);
            views.setEmptyView(R.id.widget_notes_list, R.id.widget_empty_view);
        }

        appWidgetManager.updateAppWidget(appWidgetId, views);
    }
}
