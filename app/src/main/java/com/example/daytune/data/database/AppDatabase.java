package com.example.daytune.data.database;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.example.daytune.data.dao.CheckInDao;
import com.example.daytune.data.dao.PlanDao;
import com.example.daytune.data.dao.TodoDao;
import com.example.daytune.data.entity.CheckInEntity;
import com.example.daytune.data.entity.PlanEntity;
import com.example.daytune.data.entity.TodoEntity;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Database(
        entities = {PlanEntity.class, CheckInEntity.class, TodoEntity.class},
        version = 2,
        exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {

    private static volatile AppDatabase INSTANCE;

    public static final ExecutorService DB_EXECUTOR = Executors.newSingleThreadExecutor();

    public abstract PlanDao planDao();
    public abstract CheckInDao checkInDao();
    public abstract TodoDao todoDao();


    public static AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    AppDatabase.class,
                                    "daytune.db"
                            ).fallbackToDestructiveMigration()
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}
