package com.ultraposer.ultraposerlogger;

import android.content.Intent;
import android.util.Log;

import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import com.google.android.gms.wearable.MessageEvent;
import com.google.android.gms.wearable.WearableListenerService;

public class IPListenerService extends WearableListenerService {
    private static final String TAG = "IPListenerService";

    @Override
    public void onMessageReceived(MessageEvent messageEvent) {
        Log.i("Test", "Test");
        if (messageEvent.getPath().equals("/message_path")) {
            String message = new String(messageEvent.getData());

            Log.d(TAG, "Received message: " + message);

            // Broadcast the message to MainActivity
            Intent intent = new Intent("message_intent");
            intent.putExtra("message_key", message);
            LocalBroadcastManager.getInstance(this).sendBroadcast(intent);
        }
    }
}
