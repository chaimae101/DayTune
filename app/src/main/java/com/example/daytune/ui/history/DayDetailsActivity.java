package com.example.daytune.ui.history;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatActivity;

import com.example.daytune.R;
import com.example.daytune.data.database.AppDatabase;
import com.example.daytune.data.entity.PlanEntity;
import com.example.daytune.util.ThemeUtils;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class DayDetailsActivity extends AppCompatActivity {

    private TextView tvDate, tvUserGreeting, tvMood, tvEnergy, tvSleep, tvMealStyle, tvFocus,
            tvHobby, tvSport, tvWorkout, tvWater, tvWeather, tvMeals, tvWorkload, tvActivities, tvTags;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ThemeUtils.applySavedTheme(this);
        setContentView(R.layout.activity_day_details);

        tvDate = findViewById(R.id.tvDate);
        tvUserGreeting = findViewById(R.id.tvUserGreeting);
        tvMood = findViewById(R.id.tvMood);
        tvEnergy = findViewById(R.id.tvEnergy);
        tvSleep = findViewById(R.id.tvSleep);
        tvMealStyle = findViewById(R.id.tvMealStyle);
        tvFocus = findViewById(R.id.tvFocus);
        tvHobby = findViewById(R.id.tvHobby);
        tvSport = findViewById(R.id.tvSport);
        tvWorkout = findViewById(R.id.tvWorkout);
        tvWater = findViewById(R.id.tvWater);
        tvWeather = findViewById(R.id.tvWeather);
        tvMeals = findViewById(R.id.tvMeals);
        tvWorkload = findViewById(R.id.tvWorkload);
        tvActivities = findViewById(R.id.tvActivities);
        tvTags = findViewById(R.id.tvTags);

        // Greeting (optional)
        if (tvUserGreeting != null) {
            SharedPreferences prefs = getSharedPreferences("daytune_prefs", MODE_PRIVATE);
            String name = prefs.getString("user_name", "");
            if (name != null) name = name.trim();
            tvUserGreeting.setText((name == null || name.isEmpty()) ? "👋 Hello" : "👋 Hello, " + name);
        }

        String dateString = getIntent().getStringExtra("date");
        if (dateString == null || dateString.trim().isEmpty()) {
            dateString = LocalDate.now().toString(); // yyyy-MM-dd
        }

        // Title date
        try {
            LocalDate date = LocalDate.parse(dateString);
            tvDate.setText(date.format(DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy")));
        } catch (Exception e) {
            tvDate.setText(dateString);
        }

        loadDayFromDb(dateString);
    }

    private void loadDayFromDb(String dateKey) {
        AppDatabase db = AppDatabase.getInstance(this);

        AppDatabase.DB_EXECUTOR.execute(() -> {
            PlanEntity e = db.planDao().getByDate(dateKey);

            runOnUiThread(() -> {
                if (e == null) {
                    tvMood.setText("Mood: -");
                    tvEnergy.setText("Energy: -");
                    tvSleep.setText("Sleep: -");
                    if (tvMealStyle != null) tvMealStyle.setText("Meal style: -");
                    if (tvFocus != null) tvFocus.setText("Today: -");
                    if (tvHobby != null) tvHobby.setText("Hobby: -");
                    if (tvSport != null) tvSport.setText("Sport: -");
                    tvWorkout.setText("Workout: -");
                    tvWater.setText("Water: -");
                    tvMeals.setText("Meals: -");
                    if (tvWorkload != null) tvWorkload.setText("📚 Workload: -");
                    if (tvActivities != null) tvActivities.setText("✨ Activities: -");
                    tvTags.setText("Tags: -");
                    return;
                }

                tvMood.setText("Mood: " + safe(e.mood));
                tvEnergy.setText("Energy: " + safe(e.energyLevel));

                if (tvMealStyle != null) tvMealStyle.setText("Meal style: " + safe(e.foodPreference));

                // Parse tags for hobby/sport + focus
                TagInfo info = parseTags(e.tagsCsv);
                if (tvSleep != null) tvSleep.setText("Sleep: " + (info.sleep == null ? "-" : info.sleep));
                if (tvHobby != null) tvHobby.setText("Hobby: " + (info.hobby == null ? "-" : info.hobby));
                if (tvSport != null) tvSport.setText("Sport: " + (info.sport == null ? "-" : info.sport));
                if (tvFocus != null) tvFocus.setText("Today: " + (info.focusItems.isEmpty() ? "-" : join(info.focusItems)));

                tvWorkout.setText("🏃 Workout: " + safe(e.workout));
                tvWater.setText("💧 Water goal: " + safe(e.waterIntake));
                if (e.weatherTempC != null && e.weatherCondition != null) {
                    tvWeather.setText("☀ Weather: " + Math.round(e.weatherTempC) + "°C • " + e.weatherCondition);
                    tvWeather.setVisibility(View.VISIBLE);
                } else {
                    tvWeather.setVisibility(View.GONE);
                }
                tvMeals.setText("🍳 Meals: " + safe(e.meals));
                if (tvWorkload != null) tvWorkload.setText("📚 Workload: " + safe(e.workload));
                if (tvActivities != null) tvActivities.setText("✨ Activities: " + safe(e.activities));
                tvTags.setText("Tags: " + (e.tagsCsv == null || e.tagsCsv.trim().isEmpty() ? "-" : e.tagsCsv));
            });
        });
    }

    private String safe(String s) {
        return (s == null || s.trim().isEmpty()) ? "-" : s.trim();
    }

    private static class TagInfo {
        String hobby;
        String sport;
        String sleep;
        List<String> focusItems = new ArrayList<>();
    }

    private TagInfo parseTags(String tagsCsv) {
        TagInfo info = new TagInfo();

        if (tagsCsv == null || tagsCsv.trim().isEmpty()) return info;

        // Things that represent "today's focus" (study/work)
        Set<String> focusSet = new HashSet<>(Arrays.asList(
                "Exam",
                "Homework",
                "Study session",
                "Project",
                "Work project"
        ));

        String[] parts = tagsCsv.split(",");
        for (String raw : parts) {
            if (raw == null) continue;
            String t = raw.trim();
            if (t.isEmpty()) continue;

            String lower = t.toLowerCase();
            if (lower.startsWith("sleep:")) {
                info.sleep = t.substring(6).trim();
                continue;
            }
            if (lower.startsWith("hobby:")) {
                info.hobby = t.substring(6).trim();
                continue;
            }
            if (lower.startsWith("sport:")) {
                info.sport = t.substring(6).trim();
                continue;
            }
            if (focusSet.contains(t)) {
                info.focusItems.add(t);
            }
        }

        return info;
    }

    private String join(List<String> items) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(items.get(i));
        }
        return sb.toString();
    }
}