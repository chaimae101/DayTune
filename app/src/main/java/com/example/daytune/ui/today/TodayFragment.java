package com.example.daytune.ui.today;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.daytune.R;
import com.example.daytune.data.database.AppDatabase;
import com.example.daytune.data.entity.PlanEntity;
import com.example.daytune.data.util.DateUtils;
import com.example.daytune.logic.Plan;
import com.example.daytune.logic.PlanGenerator;
import com.example.daytune.network.RetrofitClient;
import com.example.daytune.network.WeatherCodeMapper;
import com.example.daytune.network.model.GeoResponse;
import com.example.daytune.network.model.WeatherResponse;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class TodayFragment extends Fragment {

    private TextView workoutText, mealsText, waterText, workloadText, activitiesText, weatherText;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_today, container, false);

        workoutText = view.findViewById(R.id.workoutText);
        mealsText = view.findViewById(R.id.mealsText);
        waterText = view.findViewById(R.id.waterText);
        workloadText = view.findViewById(R.id.workloadText);
        activitiesText = view.findViewById(R.id.activitiesText);
        weatherText = view.findViewById(R.id.weatherText);
        TextView todaySubtitle = view.findViewById(R.id.todaySubtitle);
        SharedPreferences prefs = requireContext().getSharedPreferences("daytune_prefs", Context.MODE_PRIVATE);
        String name = prefs.getString("user_name", "");
        if (todaySubtitle != null) {
            if (name != null && !name.trim().isEmpty()) {
                todaySubtitle.setText("Hello " + name.trim() + " ✨");
            } else {
                todaySubtitle.setText(getString(R.string.today_subtitle));
            }
        }

        String dateKey = DateUtils.todayKey();

        Plan plan = null;
        if (getArguments() != null) {
            Plan p = (Plan) getArguments().getSerializable("plan");
            String d = getArguments().getString("date");
            if (d != null && !d.trim().isEmpty()) dateKey = d;
            plan = p;
        }

        if (plan != null) {
            showPlan(plan);
        } else {
            workoutText.setText("Loading your plan...");
            loadFromDb(dateKey);
        }

        // Weather (Daylio style: small info card)
        loadTodayWeather(dateKey);

        return view;
    }

    private void loadTodayWeather(String dateKey) {
        SharedPreferences prefs = requireContext().getSharedPreferences("daytune_prefs", Context.MODE_PRIVATE);
        String city = prefs.getString("weather_city", "Casablanca");

        weatherText.setText("Weather: loading...");

        RetrofitClient.geoApi()
                .geocodeCity(city, 1, "en", "json")
                .enqueue(new Callback<GeoResponse>() {
                    @Override
                    public void onResponse(Call<GeoResponse> call, Response<GeoResponse> response) {
                        if (!response.isSuccessful() || response.body() == null || response.body().results == null || response.body().results.isEmpty()) {
                            showWeatherUnavailable(dateKey);
                            return;
                        }

                        double lat = response.body().results.get(0).latitude;
                        double lon = response.body().results.get(0).longitude;

                        RetrofitClient.weatherApi()
                                .getCurrentWeather(lat, lon, true)
                                .enqueue(new Callback<WeatherResponse>() {
                                    @Override
                                    public void onResponse(Call<WeatherResponse> call2, Response<WeatherResponse> response2) {
                                        if (!response2.isSuccessful() || response2.body() == null || response2.body().current_weather == null) {
                                            showWeatherUnavailable(dateKey);
                                            return;
                                        }

                                        double tempC = response2.body().current_weather.temperature;
                                        int code = response2.body().current_weather.weathercode;

                                        String condition = WeatherCodeMapper.toText(code);
                                        String icon = WeatherCodeMapper.toIcon(code);

                                        weatherText.setText(icon + " " + Math.round(tempC) + "°C • " + condition);

                                        // Adjust water text (hot weather +0.3L) and persist weather for history
                                        applyWeatherToPlanAndSave(dateKey, tempC, condition);
                                    }

                                    @Override
                                    public void onFailure(Call<WeatherResponse> call2, Throwable t) {
                                        showWeatherUnavailable(dateKey);
                                    }
                                });
                    }

                    @Override
                    public void onFailure(Call<GeoResponse> call, Throwable t) {
                        showWeatherUnavailable(dateKey);
                    }
                });
    }

    private void showWeatherUnavailable(String dateKey) {
        // If we already have cached weather in DB for this day, show it (offline-friendly)
        AppDatabase db = AppDatabase.getInstance(requireContext());
        AppDatabase.DB_EXECUTOR.execute(() -> {
            PlanEntity e = db.planDao().getByDate(dateKey);
            if (!isAdded()) return;

            requireActivity().runOnUiThread(() -> {
                if (e != null && e.weatherTempC != null && e.weatherCondition != null) {
                    weatherText.setText("🌡 " + Math.round(e.weatherTempC) + "°C • " + e.weatherCondition + " (offline)");
                } else {
                    weatherText.setText("Weather: unavailable");
                }
            });
        });
    }

    private void applyWeatherToPlanAndSave(String dateKey, double tempC, String condition) {
        AppDatabase db = AppDatabase.getInstance(requireContext());
        AppDatabase.DB_EXECUTOR.execute(() -> {
            PlanEntity entity = db.planDao().getByDate(dateKey);
            if (entity == null) return;

            // Save weather for History / DayDetails
            entity.weatherTempC = tempC;
            entity.weatherCondition = condition;

            // Adjust water goal text for hot days (+0.3L when temp >= 25°C)
            entity.waterIntake = PlanGenerator.applyWeatherToWaterText(entity.waterIntake, tempC);

            db.planDao().upsert(entity);

            if (!isAdded()) return;
            requireActivity().runOnUiThread(() -> {
                // Update visible water text too
                waterText.setText(entity.waterIntake);
            });
        });
    }

    private void loadFromDb(String dateKey) {
        AppDatabase db = AppDatabase.getInstance(requireContext());
        AppDatabase.DB_EXECUTOR.execute(() -> {
            PlanEntity entity = db.planDao().getByDate(dateKey);
            if (!isAdded()) return;

            requireActivity().runOnUiThread(() -> {
                if (entity == null) {
                    workoutText.setText("No plan yet. Do your check-in!");
                    mealsText.setText("-");
                    waterText.setText("-");
                    workloadText.setText("-");
                    activitiesText.setText("-");
                } else {
                    showPlan(entity.toPlan());
                    // Show cached weather in Today if already saved
                    if (entity.weatherTempC != null && entity.weatherCondition != null) {
                        weatherText.setText("🌡 " + Math.round(entity.weatherTempC) + "°C • " + entity.weatherCondition);
                    }
                }
            });
        });
    }

    private void showPlan(Plan plan) {
        workoutText.setText(plan.getWorkout());
        mealsText.setText(plan.getMeals());
        waterText.setText(plan.getWaterIntake());
        workloadText.setText(plan.getWorkload());
        activitiesText.setText(plan.getActivities());
    }
}
