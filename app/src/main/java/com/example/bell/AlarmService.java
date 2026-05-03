package com.example.bell;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import androidx.core.app.NotificationCompat;

public class AlarmService extends Service {

    // -----------------------------------------------------------------------
    // Public constants shared with MainActivity and AlarmReceiver
    // -----------------------------------------------------------------------
    public static final String EXTRA_DURATION_MS  = "extra_duration_ms";
    public static final long   DEFAULT_DURATION_MS = 10_000L; // 10 seconds

    private static final String CHANNEL_ID   = "bell_alarm_channel";
    private static final int    NOTIF_ID     = 1;

    // -----------------------------------------------------------------------
    private Ringtone ringtone;
    private Handler  handler;
    private final Runnable stopRunnable = this::stopAlarm;

    // -----------------------------------------------------------------------
    @Override
    public void onCreate() {
        super.onCreate();
        handler = new Handler(Looper.getMainLooper());
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        long durationMs = DEFAULT_DURATION_MS;
        if (intent != null) {
            durationMs = intent.getLongExtra(EXTRA_DURATION_MS, DEFAULT_DURATION_MS);
        }

        // Move to foreground immediately so the system doesn't kill us
        startForeground(NOTIF_ID, buildNotification(durationMs));

        // Play alarm ringtone
        playAlarm();

        // Schedule auto-stop
        handler.removeCallbacks(stopRunnable);
        handler.postDelayed(stopRunnable, durationMs);

        return START_NOT_STICKY;
    }

    // -----------------------------------------------------------------------
    private void playAlarm() {
        try {
            Uri alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            if (alarmUri == null) {
                alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            }

            ringtone = RingtoneManager.getRingtone(getApplicationContext(), alarmUri);

            if (ringtone != null) {
                ringtone.setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .setLegacyStreamType(AudioManager.STREAM_ALARM)
                        .build());
                ringtone.play();
            }
        } catch (Exception e) {
            // Ringtone unavailable – still show notification, auto-stop will still fire
        }
    }

    private void stopAlarm() {
        if (ringtone != null && ringtone.isPlaying()) {
            ringtone.stop();
        }
        stopForeground(true);
        stopSelf();
    }

    // -----------------------------------------------------------------------
    private Notification buildNotification(long durationMs) {
        // Tap the notification to open MainActivity
        Intent openApp = new Intent(this, MainActivity.class);
        openApp.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent openPi = PendingIntent.getActivity(
                this, 0, openApp,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        long seconds = durationMs / 1000;

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(getString(R.string.notif_title))
                .setContentText(getString(R.string.notif_text, seconds))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setOngoing(true)
                .setContentIntent(openPi)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .build();
    }

    private void createNotificationChannel() {
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_HIGH);
        channel.setDescription(getString(R.string.notif_channel_desc));
        channel.setBypassDnd(true);
        channel.enableVibration(true);

        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm != null) {
            nm.createNotificationChannel(channel);
        }
    }

    // -----------------------------------------------------------------------
    @Override
    public void onDestroy() {
        handler.removeCallbacks(stopRunnable);
        if (ringtone != null && ringtone.isPlaying()) {
            ringtone.stop();
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null; // Not a bound service
    }
}
