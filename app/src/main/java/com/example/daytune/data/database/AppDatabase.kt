package com.example.myapplication.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.myapplication.data.dao.CheckInDao
import com.example.myapplication.data.dao.PlanDao
import com.example.myapplication.data.dao.TodoDao
import com.example.myapplication.data.entity.CheckInEntity
import com.example.myapplication.data.entity.PlanEntity
import com.example.myapplication.data.entity.TodoEntity

@Database(
    entities = [
        TodoEntity::class,
        PlanEntity::class,
        CheckInEntity::class
    ],
    version = 1
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun todoDao(): TodoDao
    abstract fun planDao(): PlanDao
    abstract fun checkInDao(): CheckInDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "app_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
