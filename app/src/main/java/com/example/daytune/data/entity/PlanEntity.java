package com.example.daytune.data.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

import com.example.daytune.logic.Plan;
import com.example.daytune.logic.UserCheckIn;

import java.util.ArrayList;
import java.util.List;

@Entity(tableName = "plans")
public class PlanEntity {

    @PrimaryKey
    @NonNull
    public String date; // yyyy-MM-dd

    // Inputs (optional but useful)
    public String mood;
    public String energyLevel;
    public String foodPreference;
    public String timeAvailable;
    public String tagsCsv;

    // Output plan
    public String workout;
    public String meals;
    public String waterIntake;
    public String workload;
    public String activities;

    // Weather (saved for history)
    public Double weatherTempC;
    public String weatherCondition;

    public PlanEntity(@NonNull String date) {
        this.date = date;
    }

    // Helpers
    public static PlanEntity from(@NonNull String date, UserCheckIn checkIn, Plan plan, List<String> tags) {
        PlanEntity e = new PlanEntity(date);
        if (checkIn != null) {
            e.mood = checkIn.getMood();
            e.energyLevel = checkIn.getEnergyLevel();
            e.foodPreference = checkIn.getFoodPreference();
            e.timeAvailable = checkIn.getTimeAvailable();
        }
        e.tagsCsv = join(tags);

        if (plan != null) {
            e.workout = plan.getWorkout();
            e.meals = plan.getMeals();
            e.waterIntake = plan.getWaterIntake();
            e.workload = plan.getWorkload();
            e.activities = plan.getActivities();
        }
        return e;
    }

    public Plan toPlan() {
        Plan p = new Plan();
        p.setWorkout(workout);
        p.setMeals(meals);
        p.setWaterIntake(waterIntake);
        p.setWorkload(workload);
        p.setActivities(activities);
        return p;
    }

    public List<String> tagsList() {
        List<String> out = new ArrayList<>();
        if (tagsCsv == null || tagsCsv.trim().isEmpty()) return out;
        String[] parts = tagsCsv.split(",");
        for (String s : parts) out.add(s.trim());
        return out;
    }

    private static String join(List<String> tags) {
        if (tags == null || tags.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < tags.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(tags.get(i));
        }
        return sb.toString();
    }
}
