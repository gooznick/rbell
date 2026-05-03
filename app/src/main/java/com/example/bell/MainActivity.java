package com.example.bell;

import android.app.AlarmManager;
import android.app.DatePickerDialog;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.util.Calendar;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final int REQUEST_NOTIFICATION_PERMISSION = 100;
    private static final int ALARM_REQUEST_CODE = 42;

    // UI elements
    private TextView tvSelectedDate;
    private TextView tvDurationLabel;
    private TextView tvAlarmStatus;
    private SeekBar seekBarDuration;
    private TimePicker timePicker;
    private Button btnPickDate;
    private Button btnSetAlarm;
    private Button btnCancelAlarm;

    // State
    private Calendar selectedCalendar;
    private int alarmDurationSeconds = 10;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initViews();
        setupListeners();
        requestNotificationPermission();

        // Default: today's date and current time + 1 minute
        selectedCalendar = Calendar.getInstance();
        selectedCalendar.add(Calendar.MINUTE, 1);
        updateDateTimeDisplay();
    }

    private void initViews() {
        tvSelectedDate   = findViewById(R.id.tvSelectedDate);
        tvDurationLabel  = findViewById(R.id.tvDurationLabel);
        tvAlarmStatus    = findViewById(R.id.tvAlarmStatus);
        seekBarDuration  = findViewById(R.id.seekBarDuration);
        timePicker       = findViewById(R.id.timePicker);
        btnPickDate      = findViewById(R.id.btnPickDate);
        btnSetAlarm      = findViewById(R.id.btnSetAlarm);
        btnCancelAlarm   = findViewById(R.id.btnCancelAlarm);

        timePicker.setIs24HourView(true);

        seekBarDuration.setMax(59);       // 0..59 maps to 1..60 seconds
        seekBarDuration.setProgress(9);   // default 10 seconds
        tvDurationLabel.setText(getString(R.string.ring_for, alarmDurationSeconds));
    }

    private void setupListeners() {
        btnPickDate.setOnClickListener(v -> showDatePicker());
        btnSetAlarm.setOnClickListener(v -> setAlarm());
        btnCancelAlarm.setOnClickListener(v -> cancelAlarm());

        seekBarDuration.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                alarmDurationSeconds = progress + 1; // 1..60
                tvDurationLabel.setText(getString(R.string.ring_for, alarmDurationSeconds));
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
    }

    private void showDatePicker() {
        int year  = selectedCalendar.get(Calendar.YEAR);
        int month = selectedCalendar.get(Calendar.MONTH);
        int day   = selectedCalendar.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog dialog = new DatePickerDialog(this,
                (view, y, m, d) -> {
                    selectedCalendar.set(Calendar.YEAR, y);
                    selectedCalendar.set(Calendar.MONTH, m);
                    selectedCalendar.set(Calendar.DAY_OF_MONTH, d);
                    updateDateTimeDisplay();
                }, year, month, day);
        dialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        dialog.show();
    }

    private void updateDateTimeDisplay() {
        tvSelectedDate.setText(String.format(Locale.getDefault(),
                "%04d-%02d-%02d",
                selectedCalendar.get(Calendar.YEAR),
                selectedCalendar.get(Calendar.MONTH) + 1,
                selectedCalendar.get(Calendar.DAY_OF_MONTH)));
    }

    private void setAlarm() {
        // Read hours and minutes from the inline TimePicker
        selectedCalendar.set(Calendar.HOUR_OF_DAY, timePicker.getHour());
        selectedCalendar.set(Calendar.MINUTE, timePicker.getMinute());
        selectedCalendar.set(Calendar.SECOND, 0);
        selectedCalendar.set(Calendar.MILLISECOND, 0);

        // Validate that the chosen time is in the future
        if (selectedCalendar.getTimeInMillis() <= System.currentTimeMillis()) {
            Toast.makeText(this, getString(R.string.alarm_past_error), Toast.LENGTH_SHORT).show();
            return;
        }

        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);

        // On Android 12+ (API 31+) verify exact alarm permission
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!alarmManager.canScheduleExactAlarms()) {
                Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                startActivity(intent);
                return;
            }
        }

        Intent intent = new Intent(this, AlarmReceiver.class);
        intent.setAction("com.example.bell.ALARM_TRIGGER");
        intent.putExtra(AlarmService.EXTRA_DURATION_MS, alarmDurationSeconds * 1000L);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this,
                ALARM_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                selectedCalendar.getTimeInMillis(),
                pendingIntent);

        String statusMsg = getString(R.string.alarm_set_status,
                tvSelectedDate.getText(),
                String.format(Locale.getDefault(), "%02d:%02d",
                        timePicker.getHour(), timePicker.getMinute()),
                alarmDurationSeconds);
        tvAlarmStatus.setText(statusMsg);

        Toast.makeText(this, getString(R.string.alarm_scheduled), Toast.LENGTH_SHORT).show();
    }

    private void cancelAlarm() {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);

        Intent intent = new Intent(this, AlarmReceiver.class);
        intent.setAction("com.example.bell.ALARM_TRIGGER");

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this,
                ALARM_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        alarmManager.cancel(pendingIntent);
        pendingIntent.cancel();

        // Also stop any running alarm service
        stopService(new Intent(this, AlarmService.class));

        tvAlarmStatus.setText(getString(R.string.alarm_status_none));
        Toast.makeText(this, getString(R.string.alarm_cancelled), Toast.LENGTH_SHORT).show();
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this,
                    android.Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{android.Manifest.permission.POST_NOTIFICATIONS},
                        REQUEST_NOTIFICATION_PERMISSION);
            }
        }
    }
}
