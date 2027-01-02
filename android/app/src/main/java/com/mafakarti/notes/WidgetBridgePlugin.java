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
    public static final String KEY_PENDING_TOGGLES = "pendingChecklistToggles";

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

    public static synchronized boolean toggleChecklistItemInPrefs(
            Context context,
            String noteId,
            String itemId,
            int itemIndex
    ) {
        if (context == null || noteId == null || noteId.isEmpty()) {
            return false;
        }
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        Boolean newDoneState = null;
        String resolvedItemId = itemId != null ? itemId : "";

        String allRaw = prefs.getString(KEY_ALL_NOTES, "[]");
        try {
            JSONArray allArr = new JSONArray(allRaw);
            ToggleResult res = toggleInNotesArray(allArr, noteId, resolvedItemId, itemIndex);
            if (res.toggled) {
                newDoneState = res.newDone;
                resolvedItemId = res.itemId;
                prefs.edit().putString(KEY_ALL_NOTES, allArr.toString()).commit();
            }
        } catch (JSONException ignored) {
            // Skip malformed JSON
        }

        String pinnedRaw = prefs.getString(KEY_PINNED_NOTES, "[]");
        try {
            JSONArray pinnedArr = new JSONArray(pinnedRaw);
            ToggleResult res = toggleInNotesArray(pinnedArr, noteId, resolvedItemId, itemIndex);
            if (res.toggled) {
                if (newDoneState == null) {
                    newDoneState = res.newDone;
                    resolvedItemId = res.itemId;
                }
                prefs.edit().putString(KEY_PINNED_NOTES, pinnedArr.toString()).commit();
            }
        } catch (JSONException ignored) {
            // Skip malformed JSON
        }

        if (newDoneState == null) {
            return false;
        }

        try {
            String pendingRaw = prefs.getString(KEY_PENDING_TOGGLES, "[]");
            JSONArray pendingArr = new JSONArray(pendingRaw);
            JSONObject record = new JSONObject();
            record.put("noteId", noteId);
            record.put("itemId", resolvedItemId);
            record.put("itemIndex", itemIndex);
            record.put("done", newDoneState);
            record.put("updatedAt", System.currentTimeMillis());
            pendingArr.put(record);
            prefs.edit().putString(KEY_PENDING_TOGGLES, pendingArr.toString()).commit();
        } catch (JSONException ignored) {
            // Ignore queue serialization issue
        }

        return true;
    }

    private static class ToggleResult {
        final boolean toggled;
        final boolean newDone;
        final String itemId;

        ToggleResult(boolean toggled, boolean newDone, String itemId) {
            this.toggled = toggled;
            this.newDone = newDone;
            this.itemId = itemId;
        }
    }

    private static ToggleResult toggleInNotesArray(
            JSONArray notesArr,
            String noteId,
            String itemId,
            int itemIndex
    ) {
        for (int i = 0; i < notesArr.length(); i++) {
            JSONObject note = notesArr.optJSONObject(i);
            if (note == null || !noteId.equals(note.optString("id", ""))) {
                continue;
            }
            JSONArray items = note.optJSONArray("checklistItems");
            if (items == null || items.length() == 0) {
                return new ToggleResult(false, false, "");
            }

            int targetIdx = -1;
            if (itemId != null && !itemId.isEmpty()) {
                for (int j = 0; j < items.length(); j++) {
                    JSONObject item = items.optJSONObject(j);
                    if (item != null && itemId.equals(item.optString("id", ""))) {
                        targetIdx = j;
                        break;
                    }
                }
            }
            if (targetIdx < 0 && itemIndex >= 0 && itemIndex < items.length()) {
                targetIdx = itemIndex;
            }
            if (targetIdx < 0) {
                return new ToggleResult(false, false, "");
            }

            JSONObject target = items.optJSONObject(targetIdx);
            if (target == null) {
                return new ToggleResult(false, false, "");
            }
            boolean nextDone = !target.optBoolean("done", false);
            try {
                target.put("done", nextDone);
                note.put("updatedAt", System.currentTimeMillis());
            } catch (JSONException e) {
                return new ToggleResult(false, false, "");
            }
            String actualItemId = target.optString("id", itemId != null ? itemId : "");
            return new ToggleResult(true, nextDone, actualItemId);
        }
        return new ToggleResult(false, false, "");
    }

    @PluginMethod
    public void getAndClearPendingToggles(PluginCall call) {
        Context context = getContext();
        JSArray outArray = new JSArray();
        synchronized (WidgetBridgePlugin.class) {
            SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            String pendingRaw = prefs.getString(KEY_PENDING_TOGGLES, "[]");
            prefs.edit().remove(KEY_PENDING_TOGGLES).commit();
            try {
                JSONArray arr = new JSONArray(pendingRaw);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject obj = arr.optJSONObject(i);
                    if (obj == null) continue;
                    JSObject jsObj = new JSObject();
                    jsObj.put("noteId", obj.optString("noteId", ""));
                    jsObj.put("itemId", obj.optString("itemId", ""));
                    jsObj.put("itemIndex", obj.optInt("itemIndex", -1));
                    jsObj.put("done", obj.optBoolean("done", false));
                    jsObj.put("updatedAt", obj.optLong("updatedAt", 0L));
                    outArray.put(jsObj);
                }
            } catch (JSONException ignored) {
                // Return empty list on parse error
            }
        }
        JSObject result = new JSObject();
        result.put("toggles", outArray);
        call.resolve(result);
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
        QuickListWidgetProvider.notifyAllWidgets(context);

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
        if ("quick_list".equals(widgetType)) {
            targetClass = QuickListWidgetProvider.class;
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
