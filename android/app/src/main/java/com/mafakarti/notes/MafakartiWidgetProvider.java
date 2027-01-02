package com.mafakarti.notes;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Paint;
import android.net.Uri;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.List;

public class MafakartiWidgetProvider extends AppWidgetProvider {

    public static final String ACTION_TOGGLE_CHECKLIST_ITEM =
            "com.mafakarti.notes.ACTION_TOGGLE_CHECKLIST_ITEM";
    public static final String EXTRA_ITEM_ID = "mafakarti_item_id";
    public static final String EXTRA_ITEM_INDEX = "mafakarti_item_index";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent != null && ACTION_TOGGLE_CHECKLIST_ITEM.equals(intent.getAction())) {
            String noteId = intent.getStringExtra(WidgetBridgePlugin.EXTRA_NOTE_ID);
            String itemId = intent.getStringExtra(EXTRA_ITEM_ID);
            int itemIndex = intent.getIntExtra(EXTRA_ITEM_INDEX, -1);

            boolean changed = WidgetBridgePlugin.toggleChecklistItemInPrefs(
                    context,
                    noteId,
                    itemId,
                    itemIndex
            );
            if (changed) {
                notifyAllWidgets(context);
                QuickListWidgetProvider.notifyAllWidgets(context);
            }
            return;
        }
        super.onReceive(context, intent);
    }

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
            views.setOnClickPendingIntent(R.id.widget_single_title, singlePending);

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

            views.removeAllViews(R.id.widget_single_checklist_container);

            if (note.isChecklist && note.checklistItems != null && note.checklistItems.length() > 0) {
                views.setViewVisibility(R.id.widget_single_snippet, View.GONE);
                views.setViewVisibility(R.id.widget_single_checklist_container, View.VISIBLE);

                JSONArray items = note.checklistItems;
                int limit = Math.min(items.length(), Math.max(1, maxChecklist));
                int added = 0;

                for (int i = 0; i < items.length() && added < limit; i++) {
                    JSONObject item = items.optJSONObject(i);
                    if (item == null) continue;
                    String text = item.optString("text", "").trim();
                    if (text.isEmpty()) continue;
                    String itemId = item.optString("id", "");
                    boolean done = item.optBoolean("done", false);

                    RemoteViews row = new RemoteViews(
                            context.getPackageName(),
                            R.layout.widget_checklist_item
                    );
                    row.setTextViewText(R.id.check_item_box, done ? "☑" : "☐");
                    row.setTextColor(
                            R.id.check_item_box,
                            done ? colors.accentColor : colors.bodyColor
                    );
                    row.setTextViewTextSize(
                            R.id.check_item_box,
                            TypedValue.COMPLEX_UNIT_SP,
                            Math.min(18f, bodySp + 2f)
                    );

                    row.setTextViewText(R.id.check_item_text, text);
                    row.setTextColor(
                            R.id.check_item_text,
                            done ? colors.mutedColor : colors.bodyColor
                    );
                    row.setTextViewTextSize(
                            R.id.check_item_text,
                            TypedValue.COMPLEX_UNIT_SP,
                            bodySp
                    );
                    int paintFlags = done
                            ? (Paint.ANTI_ALIAS_FLAG | Paint.STRIKE_THRU_TEXT_FLAG)
                            : Paint.ANTI_ALIAS_FLAG;
                    row.setInt(R.id.check_item_text, "setPaintFlags", paintFlags);

                    Intent toggleIntent = new Intent(context, MafakartiWidgetProvider.class);
                    toggleIntent.setAction(ACTION_TOGGLE_CHECKLIST_ITEM);
                    toggleIntent.putExtra(WidgetBridgePlugin.EXTRA_NOTE_ID, note.id);
                    toggleIntent.putExtra(EXTRA_ITEM_ID, itemId);
                    toggleIntent.putExtra(EXTRA_ITEM_INDEX, i);

                    int requestCode = (appWidgetId + ":" + note.id + ":" + itemId + ":" + i).hashCode();
                    PendingIntent togglePending = PendingIntent.getBroadcast(
                            context,
                            requestCode,
                            toggleIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                    );
                    row.setOnClickPendingIntent(R.id.check_item_row, togglePending);

                    views.addView(R.id.widget_single_checklist_container, row);
                    added++;
                }

                if (items.length() > limit) {
                    RemoteViews moreRow = new RemoteViews(
                            context.getPackageName(),
                            R.layout.widget_checklist_item
                    );
                    moreRow.setViewVisibility(R.id.check_item_box, View.GONE);
                    moreRow.setTextViewText(R.id.check_item_text, "… عرض الكل داخل التطبيق");
                    moreRow.setTextColor(R.id.check_item_text, colors.mutedColor);
                    moreRow.setTextViewTextSize(R.id.check_item_text, TypedValue.COMPLEX_UNIT_SP, bodySp - 1.5f);
                    moreRow.setOnClickPendingIntent(R.id.check_item_row, singlePending);
                    views.addView(R.id.widget_single_checklist_container, moreRow);
                }
            } else {
                views.setViewVisibility(R.id.widget_single_checklist_container, View.GONE);
                CharSequence snippet = WidgetConfigHelper.buildStyledSnippet(note, maxChecklist, colors);
                if (snippet.length() == 0) {
                    views.setViewVisibility(R.id.widget_single_snippet, View.GONE);
                } else {
                    views.setViewVisibility(R.id.widget_single_snippet, View.VISIBLE);
                    views.setTextViewText(R.id.widget_single_snippet, snippet);
                    views.setTextColor(R.id.widget_single_snippet, colors.bodyColor);
                    views.setTextViewTextSize(R.id.widget_single_snippet, TypedValue.COMPLEX_UNIT_SP, bodySp);
                    views.setInt(R.id.widget_single_snippet, "setMaxLines", maxLines);
                }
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
