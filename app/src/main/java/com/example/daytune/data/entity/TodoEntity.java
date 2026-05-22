package com.example.daytune.data.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "todos")
public class TodoEntity {

    // Required empty constructor for Room
    public TodoEntity() {}


    @PrimaryKey(autoGenerate = true)
    public int id;

    public String title;
    public boolean done;

    // optional: link todos to a specific date
    public String date; // yyyy-MM-dd

    public TodoEntity(String title, boolean done, String date) {
        this.title = title;
        this.done = done;
        this.date = date;
    }
}
