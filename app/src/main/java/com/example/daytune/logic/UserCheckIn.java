package com.example.daytune.logic;

public class UserCheckIn {
    private String mood;
    private String energyLevel;
    private String foodPreference;
    private String timeAvailable;

    // Constructor
    public UserCheckIn(String mood, String energyLevel, String foodPreference, String timeAvailable) {
        this.mood = mood;
        this.energyLevel = energyLevel;
        this.foodPreference = foodPreference;
        this.timeAvailable = timeAvailable;
    }

    // Getters and setters
    public String getMood() {
        return mood;
    }

    public void setMood(String mood) {
        this.mood = mood;
    }

    public String getEnergyLevel() {
        return energyLevel;
    }

    public void setEnergyLevel(String energyLevel) {
        this.energyLevel = energyLevel;
    }

    public String getFoodPreference() {
        return foodPreference;
    }

    public void setFoodPreference(String foodPreference) {
        this.foodPreference = foodPreference;
    }

    public String getTimeAvailable() {
        return timeAvailable;
    }

    public void setTimeAvailable(String timeAvailable) {
        this.timeAvailable = timeAvailable;
    }
}
