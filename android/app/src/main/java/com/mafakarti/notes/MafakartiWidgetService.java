package com.mafakarti.notes;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.view.View;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class MafakartiWidgetService extends RemoteViewsService {

    @Override
    public RemoteViewsFactory onGetViewFactory(Intent intent) {
        return new PinnedNotesFactory(getApplicationContext());
    }

    private static class WidgetNoteItem {
        final String id;
        final String title;
        final String icon;
        final String category;
        final String snippet;

        WidgetNoteItem(String id, String title, String icon, String category, String snippet) {
            this.id = id;
            this.title = title;
            this.icon = icon;
            this.category = category;
            this.snippet = snippet;
        }
    }

    private static class PinnedNotesFactory implements RemoteViewsFactory {
        private final Context context;
        private final List<WidgetNoteItem> items = new ArrayList<>();

        PinnedNotesFactory(Context context) {
            this.context = context;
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

            WidgetNoteItem note = items.get(position);
            RemoteViews row = new RemoteViews(context.getPackageName(), R.layout.widget_note_item);

            String displayTitle = note.title.isEmpty() ? "بدون عنوان" : note.title;
            row.setTextViewText(R.id.widget_item_title, displayTitle);

            if (note.icon.isEmpty()) {
                row.setViewVisibility(R.id.widget_item_icon, View.GONE);
            } else {
                row.setViewVisibility(R.id.widget_item_icon, View.VISIBLE);
                row.setTextViewText(R.id.widget_item_icon, note.icon);
            }

            if (note.category.isEmpty()) {
                row.setViewVisibility(R.id.widget_item_category, View.GONE);
            } else {
                row.setViewVisibility(R.id.widget_item_category, View.VISIBLE);
                row.setTextViewText(R.id.widget_item_category, note.category);
            }

            if (note.snippet.isEmpty()) {
                row.setViewVisibility(R.id.widget_item_snippet, View.GONE);
            } else {
                row.setViewVisibility(R.id.widget_item_snippet, View.VISIBLE);
                row.setTextViewText(R.id.widget_item_snippet, note.snippet);
            }

            Intent fillInIntent = new Intent();
            fillInIntent.putExtra("noteId", note.id);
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
            SharedPreferences prefs = context.getSharedPreferences(
                    WidgetBridgePlugin.PREFS_NAME,
                    Context.MODE_PRIVATE
            );
            String rawJson = prefs.getString(WidgetBridgePlugin.KEY_PINNED_NOTES, "[]");
            try {
                JSONArray array = new JSONArray(rawJson);
                for (int i = 0; i < array.length(); i++) {
                    JSONObject obj = array.optJSONObject(i);
                    if (obj == null) continue;

                    String id = obj.optString("id", "");
                    String title = obj.optString("title", "").trim();
                    String icon = obj.optString("icon", "").trim();
                    String category = obj.optString("category", "").trim();
                    boolean isChecklist = obj.optBoolean("isChecklist", false);

                    String snippet;
                    if (isChecklist) {
                        snippet = buildChecklistSnippet(obj.optJSONArray("checklistItems"));
                    } else {
                        snippet = obj.optString("content", "").trim().replaceAll("\\s+", " ");
                    }

                    items.add(new WidgetNoteItem(id, title, icon, category, snippet));
                }
            } catch (JSONException ignored) {
                // Keep empty list on malformed JSON
            }
        }

        private String buildChecklistSnippet(JSONArray checklistItems) {
            if (checklistItems == null || checklistItems.length() == 0) {
                return "";
            }
            StringBuilder sb = new StringBuilder();
            int maxItems = Math.min(checklistItems.length(), 3);
            for (int i = 0; i < maxItems; i++) {
                JSONObject item = checklistItems.optJSONObject(i);
                if (item == null) continue;
                String text = item.optString("text", "").trim();
                if (text.isEmpty()) continue;
                boolean done = item.optBoolean("done", false);
                if (sb.length() > 0) {
                    sb.append("\n");
                }
                sb.append(done ? "☑ " : "☐ ").append(text);
            }
            if (checklistItems.length() > 3 && sb.length() > 0) {
                sb.append("\n…");
            }
            return sb.toString();
        }
    }
}
