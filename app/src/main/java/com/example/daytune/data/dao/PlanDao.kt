package com.example.myapplication.data.dao

import androidx.room.*
import com.example.myapplication.data.entity.PlanEntity

@Dao
interface PlanDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(plan: PlanEntity)

    @Query("SELECT * FROM plans WHERE date = :date")
    suspend fun getPlanByDate(date: String): PlanEntity?
}
