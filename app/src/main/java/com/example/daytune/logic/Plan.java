package com.example.daytune.logic;

import java.io.Serializable;

public class Plan implements Serializable {
    private String workout;
    private String meals;
    private String waterIntake;
    private String workload;
    private String activities;

    public String getWorkout() { return workout; }
    public void setWorkout(String workout) { this.workout = workout; }

    public String getMeals() { return meals; }
    public void setMeals(String meals) { this.meals = meals; }

    public String getWaterIntake() { return waterIntake; }
    public void setWaterIntake(String waterIntake) { this.waterIntake = waterIntake; }

    public String getWorkload() { return workload; }
    public void setWorkload(String workload) { this.workload = workload; }

    public String getActivities() { return activities; }
    public void setActivities(String activities) { this.activities = activities; }
}
