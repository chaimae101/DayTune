package com.example.daytune.notifications;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import java.util.Calendar;

public class ReminderScheduler {

    private static final int REQ_CODE = 2001;

    private static final String PREFS = "daytune_prefs";
    private static final String KEY_ENABLED = "reminder_enabled";
    private static final String KEY_HOUR = "reminder_hour";
    private static final String KEY_MIN = "reminder_min";

    private static PendingIntent getPendingIntent(Context context) {
        Intent intent = new Intent(context, ReminderReceiver.class);

        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE; // required on Android 12+, safe on 23+
        }

        return PendingIntent.getBroadcast(context, REQ_CODE, intent, flags);
    }

    /** Backward-compatible helper for your old code: schedules at 9:00 by default. */
    public static void scheduleDaily9AM(Context context) {
        scheduleDailyAt(context, 9, 0);
    }

    /** Schedule one notification every day at the given time (device local time). */
    public static void scheduleDailyAt(Context context, int hour, int minute) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;

        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, hour);
        cal.set(Calendar.MINUTE, minute);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);

        // If it's already past the target time today, schedule for tomorrow.
        if (cal.getTimeInMillis() <= System.currentTimeMillis()) {
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }

        am.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                cal.getTimeInMillis(),
                AlarmManager.INTERVAL_DAY,
                getPendingIntent(context)
        );
    }

    /** Read preferences and schedule/cancel accordingly (useful for BOOT_COMPLETED). */
    public static void scheduleFromPrefs(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        boolean enabled = prefs.getBoolean(KEY_ENABLED, false);

        if (!enabled) {
            cancel(context);
            return;
        }

        int hour = prefs.getInt(KEY_HOUR, 9);
        int min = prefs.getInt(KEY_MIN, 0);
        scheduleDailyAt(context, hour, min);
    }

    public static void cancel(Context context) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;

        am.cancel(getPendingIntent(context));
    }
}
