package com.mafakarti.notes;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.view.View;
import android.widget.RemoteViews;

import org.json.JSONArray;
import org.json.JSONException;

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

    public static void notifyAllWidgets(Context context) {
        AppWidgetManager appWidgetManager = AppWidgetManager.getInstance(context);
        ComponentName componentName = new ComponentName(context, MafakartiWidgetProvider.class);
        int[] appWidgetIds = appWidgetManager.getAppWidgetIds(componentName);
        if (appWidgetIds == null || appWidgetIds.length == 0) {
            return;
        }

        for (int appWidgetId : appWidgetIds) {
            updateSingleWidget(context, appWidgetManager, appWidgetId);
        }
        appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetIds, R.id.widget_notes_list);

        Intent updateIntent = new Intent(context, MafakartiWidgetProvider.class);
        updateIntent.setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE);
        updateIntent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, appWidgetIds);
        context.sendBroadcast(updateIntent);
    }

    private static void updateSingleWidget(Context context, AppWidgetManager appWidgetManager, int appWidgetId) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_mafakarti);

        int pinnedCount = getPinnedNotesCount(context);
        String countText = pinnedCount + " مثبتة";
        views.setTextViewText(R.id.widget_count, countText);

        boolean isEmpty = pinnedCount == 0;
        views.setViewVisibility(R.id.widget_empty_view, isEmpty ? View.VISIBLE : View.GONE);
        views.setViewVisibility(R.id.widget_notes_list, isEmpty ? View.GONE : View.VISIBLE);
        views.setEmptyView(R.id.widget_notes_list, R.id.widget_empty_view);

        Intent launchIntent = new Intent(context, MainActivity.class);
        launchIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent launchPendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        views.setOnClickPendingIntent(R.id.widget_root, launchPendingIntent);
        views.setPendingIntentTemplate(R.id.widget_notes_list, launchPendingIntent);

        Intent serviceIntent = new Intent(context, MafakartiWidgetService.class);
        serviceIntent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
        serviceIntent.setData(Uri.parse(serviceIntent.toUri(Intent.URI_INTENT_SCHEME)));
        views.setRemoteAdapter(R.id.widget_notes_list, serviceIntent);

        appWidgetManager.updateAppWidget(appWidgetId, views);
    }

    private static int getPinnedNotesCount(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(
                WidgetBridgePlugin.PREFS_NAME,
                Context.MODE_PRIVATE
        );
        String rawJson = prefs.getString(WidgetBridgePlugin.KEY_PINNED_NOTES, "[]");
        try {
            JSONArray array = new JSONArray(rawJson);
            return array.length();
        } catch (JSONException e) {
            return 0;
        }
    }
}
