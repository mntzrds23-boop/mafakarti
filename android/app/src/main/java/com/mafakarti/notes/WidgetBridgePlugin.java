package com.mafakarti.notes;

import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;

import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

@CapacitorPlugin(name = "WidgetBridge")
public class WidgetBridgePlugin extends Plugin {

    public static final String PREFS_NAME = "mafakarti_widget_prefs";
    public static final String KEY_PINNED_NOTES = "pinned_notes_json";
    public static final String KEY_ALL_NOTES = "all_notes_json";

    public static final String EXTRA_WIDGET_ACTION = "mafakarti_widget_action";
    public static final String EXTRA_NOTE_ID = "mafakarti_note_id";
    public static final String ACTION_OPEN_NOTE = "open_note";
    public static final String ACTION_NEW_NOTE = "new_note";

    private static String pendingAction = "";
    private static String pendingNoteId = "";

    public static synchronized void setPendingAction(String action, String noteId) {
        pendingAction = action != null ? action : "";
        pendingNoteId = noteId != null ? noteId : "";
    }

    @PluginMethod
    public void consumePendingAction(PluginCall call) {
        JSObject result = new JSObject();
        synchronized (WidgetBridgePlugin.class) {
            result.put("action", pendingAction);
            result.put("noteId", pendingNoteId);
            pendingAction = "";
            pendingNoteId = "";
        }
        call.resolve(result);
    }

    @PluginMethod
    public void syncPinnedNotes(PluginCall call) {
        JSArray notesArray = call.getArray("notes");
        JSONArray allSanitized = new JSONArray();
        JSONArray pinnedSanitized = new JSONArray();

        if (notesArray != null) {
            for (int i = 0; i < notesArray.length(); i++) {
                try {
                    JSONObject src = notesArray.getJSONObject(i);
                    if (src == null) continue;

                    boolean isPinned = src.has("isPinned") ? src.optBoolean("isPinned", true) : true;

                    JSONObject item = new JSONObject();
                    item.put("id", src.optString("id", ""));
                    item.put("title", src.optString("title", ""));
                    item.put("content", src.optString("content", ""));
                    item.put("isChecklist", src.optBoolean("isChecklist", false));
                    item.put("isPinned", isPinned);

                    JSONArray checklistSrc = src.optJSONArray("checklistItems");
                    JSONArray checklistOut = new JSONArray();
                    if (checklistSrc != null) {
                        for (int j = 0; j < checklistSrc.length(); j++) {
                            JSONObject checkObj = checklistSrc.optJSONObject(j);
                            if (checkObj == null) continue;
                            JSONObject outCheck = new JSONObject();
                            outCheck.put("id", checkObj.optString("id", ""));
                            outCheck.put("text", checkObj.optString("text", ""));
                            outCheck.put("done", checkObj.optBoolean("done", false));
                            checklistOut.put(outCheck);
                        }
                    }
                    item.put("checklistItems", checklistOut);
                    item.put("category", src.optString("category", ""));
                    item.put("icon", src.optString("icon", ""));
                    item.put("updatedAt", src.optLong("updatedAt", 0L));

                    allSanitized.put(item);
                    if (isPinned) {
                        pinnedSanitized.put(item);
                    }
                } catch (JSONException ignored) {
                    // Skip malformed entry
                }
            }
        }

        Context context = getContext();
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit()
                .putString(KEY_ALL_NOTES, allSanitized.toString())
                .putString(KEY_PINNED_NOTES, pinnedSanitized.toString())
                .commit();

        MafakartiWidgetProvider.notifyAllWidgets(context);
        NotionStyleWidgetProvider.notifyAllWidgets(context);

        JSObject result = new JSObject();
        result.put("synced", pinnedSanitized.length());
        result.put("total", allSanitized.length());
        call.resolve(result);
    }

    @PluginMethod
    public void requestPinWidget(PluginCall call) {
        Context context = getContext();
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            JSObject result = new JSObject();
            result.put("supported", false);
            result.put("reason", "requires_android_8");
            call.resolve(result);
            return;
        }

        AppWidgetManager appWidgetManager = AppWidgetManager.getInstance(context);
        if (appWidgetManager == null || !appWidgetManager.isRequestPinAppWidgetSupported()) {
            JSObject result = new JSObject();
            result.put("supported", false);
            result.put("reason", "launcher_not_supported");
            call.resolve(result);
            return;
        }

        String widgetType = call.getString("type", "square");
        Class<?> targetClass = MafakartiWidgetProvider.class;
        if ("notion".equals(widgetType)) {
            targetClass = NotionStyleWidgetProvider.class;
        } else if ("tall".equals(widgetType)) {
            targetClass = MafakartiTallWidgetProvider.class;
        }

        ComponentName provider = new ComponentName(context, targetClass);
        boolean requested = appWidgetManager.requestPinAppWidget(provider, null, null);
        JSObject result = new JSObject();
        result.put("supported", true);
        result.put("requested", requested);
        call.resolve(result);
    }
}
