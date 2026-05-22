package com.example.daytune;

import android.Manifest;
import android.app.TimePickerDialog;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.daytune.notifications.ReminderScheduler;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.textfield.TextInputEditText;

import java.util.Locale;

public class SettingsActivity extends AppCompatActivity {

    private static final int REQ_POST_NOTIFICATIONS = 1001;

    private static final String PREFS = "daytune_prefs";
    private static final String KEY_REMINDER_ENABLED = "reminder_enabled";
    private static final String KEY_REMINDER_HOUR = "reminder_hour";
    private static final String KEY_REMINDER_MIN = "reminder_min";
    private static final String KEY_DARK_MODE = "dark_mode_enabled";
    private static final String KEY_WEATHER_CITY = "weather_city";

    private SharedPreferences prefs;

    private SwitchMaterial switchReminder;
    private SwitchMaterial switchDarkMode;
    private MaterialButton btnReminderTime;

    private boolean ignoreReminderCallback = false;
    private boolean ignoreDarkCallback = false;

    private int reminderHour = 9;
    private int reminderMin = 0;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);

        switchReminder = findViewById(R.id.switchReminder);
        switchDarkMode = findViewById(R.id.switchDarkMode);
        btnReminderTime = findViewById(R.id.btnReminderTime);
        TextInputEditText editCity = findViewById(R.id.editCity);

        // ---- Load saved states ----
        boolean reminderEnabled = prefs.getBoolean(KEY_REMINDER_ENABLED, false);
        reminderHour = prefs.getInt(KEY_REMINDER_HOUR, 9);
        reminderMin = prefs.getInt(KEY_REMINDER_MIN, 0);

        boolean darkEnabled = prefs.getBoolean(KEY_DARK_MODE, false);
        String city = prefs.getString(KEY_WEATHER_CITY, "Casablanca");

        // Apply to UI
        ignoreReminderCallback = true;
        switchReminder.setChecked(reminderEnabled);
        ignoreReminderCallback = false;

        ignoreDarkCallback = true;
        switchDarkMode.setChecked(darkEnabled);
        ignoreDarkCallback = false;

        editCity.setText(city);

        updateReminderUi(reminderEnabled);

        // ---- Change reminder time ----
        btnReminderTime.setOnClickListener(v -> showReminderTimePicker());

        // ---- Reminder switch ----
        switchReminder.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (ignoreReminderCallback) return;

            if (isChecked) {
                // Android 13+ requires POST_NOTIFICATIONS runtime permission
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                            != PackageManager.PERMISSION_GRANTED) {

                        // Revert switch (permission not granted yet)
                        prefs.edit().putBoolean(KEY_REMINDER_ENABLED, false).apply();

                        ignoreReminderCallback = true;
                        switchReminder.setChecked(false);
                        ignoreReminderCallback = false;

                        updateReminderUi(false);

                        ActivityCompat.requestPermissions(
                                this,
                                new String[]{Manifest.permission.POST_NOTIFICATIONS},
                                REQ_POST_NOTIFICATIONS
                        );
                        return;
                    }
                }

                prefs.edit().putBoolean(KEY_REMINDER_ENABLED, true).apply();
                ReminderScheduler.scheduleDailyAt(this, reminderHour, reminderMin);
                updateReminderUi(true);

            } else {
                prefs.edit().putBoolean(KEY_REMINDER_ENABLED, false).apply();
                ReminderScheduler.cancel(this);
                updateReminderUi(false);
            }
        });

        // ---- Dark mode switch ----
        switchDarkMode.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (ignoreDarkCallback) return;

            prefs.edit().putBoolean(KEY_DARK_MODE, isChecked).apply();

            AppCompatDelegate.setDefaultNightMode(
                    isChecked ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO
            );

            // Recreate to apply instantly on this screen
            recreate();
        });

        // ---- City input ----
        editCity.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                prefs.edit().putString(KEY_WEATHER_CITY, s.toString().trim()).apply();
            }
            @Override public void afterTextChanged(Editable s) { }
        });
    }

    private void showReminderTimePicker() {
        boolean is24 = true;
        TimePickerDialog dialog = new TimePickerDialog(
                this,
                (view, hourOfDay, minute) -> {
                    reminderHour = hourOfDay;
                    reminderMin = minute;

                    prefs.edit()
                            .putInt(KEY_REMINDER_HOUR, reminderHour)
                            .putInt(KEY_REMINDER_MIN, reminderMin)
                            .apply();

                    boolean enabled = prefs.getBoolean(KEY_REMINDER_ENABLED, false);
                    updateReminderUi(enabled);

                    if (enabled) {
                        ReminderScheduler.scheduleDailyAt(this, reminderHour, reminderMin);
                    }
                },
                reminderHour,
                reminderMin,
                is24
        );
        dialog.show();
    }

    private void updateReminderUi(boolean enabled) {
        String time = formatTime(reminderHour, reminderMin);
        switchReminder.setText("Daily reminder at " + time);
        if (btnReminderTime != null) {
            btnReminderTime.setText("Reminder time: " + time);
            btnReminderTime.setEnabled(true);
            btnReminderTime.setAlpha(1f);
        }
    }

    private String formatTime(int hour, int min) {
        return String.format(Locale.getDefault(), "%02d:%02d", hour, min);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == REQ_POST_NOTIFICATIONS) {
            boolean granted = grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;

            if (granted) {
                prefs.edit().putBoolean(KEY_REMINDER_ENABLED, true).apply();

                ignoreReminderCallback = true;
                switchReminder.setChecked(true);
                ignoreReminderCallback = false;

                ReminderScheduler.scheduleDailyAt(this, reminderHour, reminderMin);
                updateReminderUi(true);
            } else {
                Toast.makeText(this, "Notification permission denied. Reminder is off.", Toast.LENGTH_SHORT).show();

                prefs.edit().putBoolean(KEY_REMINDER_ENABLED, false).apply();

                ignoreReminderCallback = true;
                switchReminder.setChecked(false);
                ignoreReminderCallback = false;

                updateReminderUi(false);
            }
        }
    }
}
