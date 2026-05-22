package com.example.daytune.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.example.daytune.data.entity.CheckInEntity;

@Dao
public interface CheckInDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsert(CheckInEntity entity);

    @Query("SELECT * FROM checkins WHERE date = :date LIMIT 1")
    CheckInEntity getByDate(String date);
}
