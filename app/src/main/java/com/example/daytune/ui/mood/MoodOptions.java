package com.example.daytune.ui.mood;

import com.example.daytune.R;

import java.util.Locale;

/**
 * Single source of truth for mood options used across History and Check-in.
 *
 * Stored mood values are: Happy, Good, Neutral, Stressed, Tired
 * Score mapping is 5..1 respectively to match History buckets:
 *   5=rad, 4=good, 3=meh, 2=bad, 1=awful
 */
public final class MoodOptions {

    private MoodOptions() {}

    // Button IDs (MUST match step_mood.xml)
    public static final int BTN_HAPPY     = R.id.moodHappy;       // 😀 happy
    public static final int BTN_GOOD    = R.id.moodGood;      // 🙂 good
    public static final int BTN_MEH     = R.id.moodNeutral;   // 😐 meh
    public static final int BTN_BAD     = R.id.moodStressed;  // 🙁 bad
    public static final int BTN_AWFUL   = R.id.moodTired;     // 😫 awful

    // Stored mood values (used in DB / history)
    public static final String MOOD_Happy   = "Happy";
    public static final String MOOD_GOOD  = "Good";
    public static final String MOOD_MEH   = "Neutral";
    public static final String MOOD_BAD   = "Stressed";
    public static final String MOOD_AWFUL = "Tired";


    /** Convert stored mood value to a 1..5 score for History visualization. */
    public static Integer scoreFromMood(String mood) {
        if (mood == null) return null;
        String m = mood.trim().toLowerCase(Locale.ROOT);

        // Stored values
        if (m.contains("happy")) return 5;
        if (m.contains("good")) return 4;
        if (m.contains("neutral") || m.contains("meh")) return 3;
        if (m.contains("stressed") || m.contains("bad")) return 2;
        if (m.contains("tired") || m.contains("awful")) return 1;

        // Fallback: neutral
        return 3;
    }
    public static String bucketFromScore(int score) {
        if (score >= 5) return "happy";
        if (score == 4) return "good";
        if (score == 3) return "meh";
        if (score == 2) return "bad";
        return "awful";
    }

    public static String moodFromButtonId(int checkedId) {
        if (checkedId == R.id.moodHappy) {
            return "Happy";
        } else if (checkedId == R.id.moodGood) {
            return "Good";
        } else if (checkedId == R.id.moodNeutral) {
            return "Neutral";
        } else if (checkedId == R.id.moodStressed) {
            return "Stressed";
        } else if (checkedId == R.id.moodTired) {
            return "Tired";
        } else {
            return null;
        }
    }



}
