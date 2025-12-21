package com.example.myapplication.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "plans")
data class PlanEntity(
    @PrimaryKey
    val date: String,   // YYYY-MM-DD
    val title: String,
    val notes: String?
)
