package com.example.daytune.ui.profile;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.daytune.AboutActivity;
import com.example.daytune.ProfileActivity;
import com.example.daytune.R;
import com.example.daytune.SettingsActivity;
import com.example.daytune.data.database.AppDatabase;
import com.example.daytune.data.entity.CheckInEntity;
import com.example.daytune.data.util.DateUtils;
import com.example.daytune.notifications.ReminderScheduler;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.textfield.TextInputEditText;

/**
 * DayTune profile hub:
 * - Friendly header (avatar + name + today's mood)
 * - Quick toggles (theme, reminder, weather city)
 * - Big action tiles (edit profile, history, todos, settings, about)
 */
public class ProfileFragment extends Fragment {

    private static final String TAG = "ProfileFragment";

    private static final int REQ_POST_NOTIFICATIONS = 1001;

    private static final String PREFS = "daytune_prefs";
    private static final String KEY_REMINDER_ENABLED = "reminder_enabled";
    private static final String KEY_WEATHER_CITY = "weather_city";
    private static final String KEY_USER_NAME = "user_name";
    private static final String KEY_PROFILE_IMAGE_URI = "profile_image_uri";

    private SharedPreferences prefs;

    private ImageView imgAvatar;
    private TextView tvProfileName;
    private TextView chipTodayMood;

    private SwitchMaterial switchReminder;
    private TextInputEditText editCity;

    private boolean ignoreReminderSwitch = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View v = inflater.inflate(R.layout.fragment_profile, container, false);

        prefs = requireContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);

        imgAvatar = v.findViewById(R.id.imgAvatar);
        tvProfileName = v.findViewById(R.id.tvProfileName);
        chipTodayMood = v.findViewById(R.id.chipTodayMood);

        MaterialButton btnCheckInNow = v.findViewById(R.id.btnCheckInNow);
        switchReminder = v.findViewById(R.id.switchReminderProfile);
        editCity = v.findViewById(R.id.editCityProfile);

        // Header actions
        View header = v.findViewById(R.id.cardProfileHeader);
        header.setOnClickListener(view -> openProfileEditor());
        imgAvatar.setOnClickListener(view -> openProfileEditor());

        btnCheckInNow.setOnClickListener(view -> {
            try {
                NavHostFragment.findNavController(ProfileFragment.this)
                        .navigate(R.id.checkInFragment);
            } catch (Exception ignored) {
                // If navigation isn't available for some reason, fail gracefully.
                Toast.makeText(requireContext(), "Open the Check-in tab to continue", Toast.LENGTH_SHORT).show();
            }
        });

        // Quick preference values


        // Reminder switch (can be null if a different layout variant is loaded at runtime)
        if (switchReminder != null) {
            boolean reminderEnabled = prefs.getBoolean(KEY_REMINDER_ENABLED, false);
            switchReminder.setChecked(reminderEnabled);
            switchReminder.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (ignoreReminderSwitch) return;

                if (isChecked) {
                    // Android 13+ permission
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS)
                                != PackageManager.PERMISSION_GRANTED) {

                            // revert until permission granted
                            prefs.edit().putBoolean(KEY_REMINDER_ENABLED, false).apply();
                            ignoreReminderSwitch = true;
                            // Use the callback view to avoid capturing a potentially null reference
                            buttonView.setChecked(false);
                            ignoreReminderSwitch = false;

                            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_POST_NOTIFICATIONS);
                            return;
                        }
                    }

                    prefs.edit().putBoolean(KEY_REMINDER_ENABLED, true).apply();
                    ReminderScheduler.scheduleDaily9AM(requireContext());
                } else {
                    prefs.edit().putBoolean(KEY_REMINDER_ENABLED, false).apply();
                    ReminderScheduler.cancel(requireContext());
                }
            });
        } else {
            Log.w(TAG, "switchReminderProfile not found in fragment_profile layout (or a layout variant). Skipping reminder toggle setup.");
        }

        // Weather city input
        if (editCity != null) {
            String city = prefs.getString(KEY_WEATHER_CITY, "Casablanca");
            editCity.setText(city);
            editCity.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                    prefs.edit().putString(KEY_WEATHER_CITY, s == null ? "" : s.toString().trim()).apply();
                }
                @Override public void afterTextChanged(Editable s) {}
            });
        } else {
            Log.w(TAG, "editCityProfile not found in fragment_profile layout (or a layout variant). Skipping city field setup.");
        }

        // Action tiles
        v.findViewById(R.id.rowEditProfile).setOnClickListener(view -> openProfileEditor());
        v.findViewById(R.id.rowSettings).setOnClickListener(view ->
                startActivity(new Intent(requireContext(), SettingsActivity.class)));
        v.findViewById(R.id.rowAbout).setOnClickListener(view ->
                startActivity(new Intent(requireContext(), AboutActivity.class)));

        v.findViewById(R.id.rowHistory).setOnClickListener(view -> {
            try {
                NavHostFragment.findNavController(ProfileFragment.this)
                        .navigate(R.id.historyFragment);
            } catch (Exception ignored) {
                Toast.makeText(requireContext(), "Open the History tab to continue", Toast.LENGTH_SHORT).show();
            }
        });

        v.findViewById(R.id.rowTodo).setOnClickListener(view -> {
            try {
                NavHostFragment.findNavController(ProfileFragment.this)
                        .navigate(R.id.todoFragment);
            } catch (Exception ignored) {
                Toast.makeText(requireContext(), "Open the To-do tab to continue", Toast.LENGTH_SHORT).show();
            }
        });

        // Initial UI refresh
        refreshHeader();
        refreshTodayMood();

        return v;
    }

    @Override
    public void onResume() {
        super.onResume();
        // If the user edited name/photo in ProfileActivity, reflect it.
        if (prefs != null) {
            refreshHeader();
        }
        refreshTodayMood();
    }

    private void openProfileEditor() {
        startActivity(new Intent(requireContext(), ProfileActivity.class));
    }

    private void refreshHeader() {
        String name = prefs.getString(KEY_USER_NAME, "");
        tvProfileName.setText(TextUtils.isEmpty(name)
                ? getString(R.string.profile_username_default)
                : name);

        String uriStr = prefs.getString(KEY_PROFILE_IMAGE_URI, "");
        if (!TextUtils.isEmpty(uriStr)) {
            try {
                imgAvatar.setImageURI(Uri.parse(uriStr));
            } catch (Exception e) {
                imgAvatar.setImageResource(R.drawable.ic_profile_placeholder);
            }
        } else {
            imgAvatar.setImageResource(R.drawable.ic_profile_placeholder);
        }
    }

    private void refreshTodayMood() {
        if (chipTodayMood == null) return;

        final String today = DateUtils.todayKey();
        chipTodayMood.setText("Today: —");

        AppDatabase.DB_EXECUTOR.execute(() -> {
            CheckInEntity entity = null;
            try {
                entity = AppDatabase.getInstance(requireContext())
                        .checkInDao()
                        .getByDate(today);
            } catch (Exception ignored) {}

            final String moodText;
            if (entity != null && !TextUtils.isEmpty(entity.mood)) {
                moodText = "Today: " + entity.mood;
            } else {
                moodText = "Today: No check-in yet";
            }

            if (!isAdded()) return;
            requireActivity().runOnUiThread(() -> chipTodayMood.setText(moodText));
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == REQ_POST_NOTIFICATIONS) {
            boolean granted = grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;

            if (granted) {
                prefs.edit().putBoolean(KEY_REMINDER_ENABLED, true).apply();

                ignoreReminderSwitch = true;
                switchReminder.setChecked(true);
                ignoreReminderSwitch = false;

                ReminderScheduler.scheduleDaily9AM(requireContext());
            } else {
                Toast.makeText(requireContext(), "Notification permission denied. Reminder is off.", Toast.LENGTH_SHORT).show();

                prefs.edit().putBoolean(KEY_REMINDER_ENABLED, false).apply();
                ignoreReminderSwitch = true;
                switchReminder.setChecked(false);
                ignoreReminderSwitch = false;
            }
        }
    }
}
