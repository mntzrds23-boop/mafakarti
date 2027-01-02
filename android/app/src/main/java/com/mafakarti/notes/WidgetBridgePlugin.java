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

    @PluginMethod
    public void syncPinnedNotes(PluginCall call) {
        JSArray notesArray = call.getArray("notes");
        JSONArray sanitized = new JSONArray();

        if (notesArray != null) {
            for (int i = 0; i < notesArray.length(); i++) {
                try {
                    JSONObject src = notesArray.getJSONObject(i);
                    if (src == null) continue;

                    JSONObject item = new JSONObject();
                    item.put("id", src.optString("id", ""));
                    item.put("title", src.optString("title", ""));
                    item.put("content", src.optString("content", ""));
                    item.put("isChecklist", src.optBoolean("isChecklist", false));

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
                    sanitized.put(item);
                } catch (JSONException ignored) {
                    // Skip malformed entry
                }
            }
        }

        Context context = getContext();
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_PINNED_NOTES, sanitized.toString()).commit();

        MafakartiWidgetProvider.notifyAllWidgets(context);

        JSObject result = new JSObject();
        result.put("synced", sanitized.length());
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

        ComponentName provider = new ComponentName(context, MafakartiWidgetProvider.class);
        boolean requested = appWidgetManager.requestPinAppWidget(provider, null, null);
        JSObject result = new JSObject();
        result.put("supported", true);
        result.put("requested", requested);
        call.resolve(result);
    }
}
