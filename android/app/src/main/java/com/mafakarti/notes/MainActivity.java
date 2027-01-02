package com.mafakarti.notes;

import android.content.Intent;
import android.os.Bundle;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(WidgetBridgePlugin.class);
        super.onCreate(savedInstanceState);
        handleWidgetIntent(getIntent(), false);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleWidgetIntent(intent, true);
    }

    private void handleWidgetIntent(Intent intent, boolean notifyWeb) {
        if (intent == null) return;
        String action = intent.getStringExtra(WidgetBridgePlugin.EXTRA_WIDGET_ACTION);
        String noteId = intent.getStringExtra(WidgetBridgePlugin.EXTRA_NOTE_ID);
        if (action == null || action.isEmpty()) return;

        WidgetBridgePlugin.setPendingAction(action, noteId);
        if (notifyWeb && getBridge() != null && getBridge().getWebView() != null) {
            getBridge().getWebView().post(() ->
                    getBridge().eval("window.dispatchEvent(new CustomEvent('mafakartiWidgetAction'));", null)
            );
        }
    }
}
