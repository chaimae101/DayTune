package com.example.daytune.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.example.daytune.data.entity.PlanEntity;

import java.util.List;

@Dao
public interface PlanDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsert(PlanEntity entity);

    @Query("SELECT * FROM plans WHERE date = :date LIMIT 1")
    PlanEntity getByDate(String date);

    @Query("SELECT * FROM plans ORDER BY date DESC")
    List<PlanEntity> getAllDesc();

    // ADD THIS for compatibility with PlanStorage.java
    @Query("SELECT * FROM plans ORDER BY date DESC")
    List<PlanEntity> getAll();

    @Query("SELECT mood FROM plans WHERE date LIKE :monthPrefix || '%'")
    List<String> getMoodsForMonth(String monthPrefix);

}

