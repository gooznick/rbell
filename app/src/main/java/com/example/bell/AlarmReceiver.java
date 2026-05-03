package com.example.bell;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public class AlarmReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;

        String action = intent.getAction();

        if ("com.example.bell.ALARM_TRIGGER".equals(action)) {
            // Pull duration from the triggering intent and forward it to the service
            long durationMs = intent.getLongExtra(
                    AlarmService.EXTRA_DURATION_MS,
                    AlarmService.DEFAULT_DURATION_MS);

            Intent serviceIntent = new Intent(context, AlarmService.class);
            serviceIntent.putExtra(AlarmService.EXTRA_DURATION_MS, durationMs);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(serviceIntent);
            } else {
                context.startService(serviceIntent);
            }
        }
    }
}
