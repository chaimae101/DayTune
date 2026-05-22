package com.example.daytune.data.repo;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.daytune.data.database.AppDatabase;
import com.example.daytune.data.entity.PlanEntity;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;


public final class PlanStorage {

    private static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private PlanStorage() {}

    public interface Callback<T> {
        void onResult(@Nullable T result);
    }

    public static void save(@NonNull Context context,
                            @NonNull PlanEntity entity,
                            @Nullable Runnable onDone) {
        Context appCtx = context.getApplicationContext();
        IO.execute(() -> {
            AppDatabase.getInstance(appCtx).planDao().upsert(entity);
            if (onDone != null) {
                MAIN.post(onDone);
            }
        });
    }

    public static void loadByDate(@NonNull Context context,
                                  @NonNull String date,
                                  @NonNull Callback<PlanEntity> cb) {
        Context appCtx = context.getApplicationContext();
        IO.execute(() -> {
            PlanEntity entity = AppDatabase.getInstance(appCtx).planDao().getByDate(date);
            MAIN.post(() -> cb.onResult(entity));
        });
    }

    public static void loadAll(@NonNull Context context,
                               @NonNull Callback<List<PlanEntity>> cb) {
        Context appCtx = context.getApplicationContext();
        IO.execute(() -> {
            List<PlanEntity> all = AppDatabase.getInstance(appCtx).planDao().getAll();

            MAIN.post(() -> cb.onResult(all));
        });
    }
}
