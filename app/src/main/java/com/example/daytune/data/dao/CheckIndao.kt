package com.example.myapplication.data.dao

import androidx.room.*
import com.example.myapplication.data.entity.CheckInEntity

@Dao
interface CheckInDao {

    @Insert
    suspend fun insert(checkIn: CheckInEntity)

    @Query("SELECT * FROM checkins WHERE date = :date")
    suspend fun getCheckInByDate(date: String): CheckInEntity?
}
