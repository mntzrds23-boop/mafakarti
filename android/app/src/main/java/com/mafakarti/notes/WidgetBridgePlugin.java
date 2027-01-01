package com.mafakarti.notes;

import android.content.Context;
import android.content.SharedPreferences;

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
}
