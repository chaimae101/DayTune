package com.example.daytune.data.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "checkins")
public class CheckInEntity {

    @PrimaryKey
    @NonNull
    public String date; // yyyy-MM-dd

    public String mood;
    public String energyLevel;
    public String foodPreference;
    public String timeAvailable;
    public String tagsCsv;

    public CheckInEntity(@NonNull String date) {
        this.date = date;
    }
}
