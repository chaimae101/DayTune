package com.example.daytune.ui.history;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.daytune.R;
import com.example.daytune.ui.mood.MoodOptions;
import com.example.daytune.data.database.AppDatabase;
import com.example.daytune.data.entity.PlanEntity;
import com.kizitonwose.calendar.core.CalendarDay;
import com.kizitonwose.calendar.core.CalendarMonth;
import com.kizitonwose.calendar.core.DayPosition;
import com.kizitonwose.calendar.view.CalendarView;
import com.kizitonwose.calendar.view.MonthDayBinder;
import com.kizitonwose.calendar.view.MonthHeaderFooterBinder;
import com.kizitonwose.calendar.view.ViewContainer;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class HistoryFragment extends Fragment {

    private CalendarView calendarView;
    private TextView tvStreak;
    private TextView tvHistoryTitle;

    private TextView moodHappy, moodGood, moodMeh, moodBad, moodAwful;

    private final Map<LocalDate, Integer> moodMap = new HashMap<>();
    private YearMonth currentVisibleMonth = YearMonth.now();

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_history, container, false);

        calendarView = view.findViewById(R.id.calendarView);
        tvStreak = view.findViewById(R.id.tvStreak);
        tvHistoryTitle = view.findViewById(R.id.tvHistoryTitle);

        // Personalized header (optional)
        if (tvHistoryTitle != null) {
            SharedPreferences prefs = requireContext().getSharedPreferences("daytune_prefs", android.content.Context.MODE_PRIVATE);
            String name = prefs.getString("user_name", "");
            if (name != null) name = name.trim();
            tvHistoryTitle.setText((name == null || name.isEmpty()) ? "📅 History" : "📅 " + name + "'s History");
        }

        // These might be missing in XML (so we allow null safely)
        moodHappy = view.findViewById(R.id.moodHappy);
        moodGood = view.findViewById(R.id.moodGood);
        moodMeh = view.findViewById(R.id.moodMeh);
        moodBad = view.findViewById(R.id.moodBad);
        moodAwful = view.findViewById(R.id.moodAwful);

        setupCalendar();
        loadFromDb();

        return view;
    }

    private void setupCalendar() {
        YearMonth currentMonth = YearMonth.now();
        YearMonth startMonth = currentMonth.minusYears(1);
        YearMonth endMonth = currentMonth.plusYears(1);

        calendarView.setup(startMonth, endMonth, DayOfWeek.MONDAY);
        calendarView.scrollToMonth(currentMonth);
        currentVisibleMonth = currentMonth;

        calendarView.setMonthScrollListener(month -> {
            currentVisibleMonth = month.getYearMonth();
            updateMoodCountFromMoodMap(currentVisibleMonth);
            return null;
        });

        calendarView.setMonthHeaderBinder(new MonthHeaderFooterBinder<MonthViewContainer>() {
            @NonNull
            @Override
            public MonthViewContainer create(@NonNull View view) {
                return new MonthViewContainer(view);
            }

            @Override
            public void bind(@NonNull MonthViewContainer container, CalendarMonth month) {
                // SAFE: do not crash if tvMonthTitle is missing
                TextView title = container.getView().findViewById(R.id.tvMonthTitle);
                if (title == null) return;

                title.setText(
                        month.getYearMonth().getMonth().getDisplayName(TextStyle.FULL, Locale.getDefault())
                                + " " + month.getYearMonth().getYear()
                );
            }
        });

        calendarView.setDayBinder(new MonthDayBinder<DayViewContainer>() {
            @NonNull
            @Override
            public DayViewContainer create(@NonNull View view) {
                return new DayViewContainer(view);
            }

            @Override
            public void bind(@NonNull DayViewContainer container, CalendarDay day) {
                // SAFE: do not crash if ids are missing in calendar_day_layout.xml
                TextView tvDay = container.getView().findViewById(R.id.tvDayNumber);
                View bg = container.getView().findViewById(R.id.dayBackground);
                if (tvDay == null || bg == null) return;

                tvDay.setText(String.valueOf(day.getDate().getDayOfMonth()));

                if (day.getPosition() != DayPosition.MonthDate) {
                    bg.setBackgroundColor(Color.TRANSPARENT);
                    tvDay.setTextColor(Color.GRAY);
                    container.getView().setOnClickListener(null);
                    return;
                }

                Integer moodScore = moodMap.get(day.getDate());
                if (moodScore != null) {
                    bg.setBackgroundColor(getMoodColor(moodScore));
                    tvDay.setTextColor(Color.WHITE);
                } else {
                    bg.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.no_mood));
                    tvDay.setTextColor(Color.BLACK);
                }

                container.getView().setOnClickListener(v -> {
                    if (moodScore != null) {
                        Intent intent = new Intent(getActivity(), DayDetailsActivity.class);
                        intent.putExtra("date", day.getDate().toString());
                        startActivity(intent);
                    }
                });
            }
        });
    }

    private void loadFromDb() {
        AppDatabase db = AppDatabase.getInstance(requireContext());

        AppDatabase.DB_EXECUTOR.execute(() -> {
            List<PlanEntity> all = db.planDao().getAllDesc();

            moodMap.clear();
            for (PlanEntity e : all) {
                if (e == null || e.date == null) continue;
                try {
                    LocalDate d = LocalDate.parse(e.date);
                    Integer score = scoreFromMood(e.mood);
                    if (score != null) moodMap.put(d, score);
                } catch (Exception ignored) {}
            }

            if (!isAdded()) return;
            requireActivity().runOnUiThread(() -> {
                calculateStreak();
                calendarView.notifyCalendarChanged();
                updateMoodCountFromMoodMap(currentVisibleMonth);
            });
        });
    }

    private void calculateStreak() {
        if (tvStreak == null) return;

        int streak = 0;
        LocalDate date = LocalDate.now();
        while (moodMap.containsKey(date)) {
            streak++;
            date = date.minusDays(1);
        }
        tvStreak.setText("🔥 Streak: " + streak + " days");
    }

    private Integer scoreFromMood(String mood) {
        return MoodOptions.scoreFromMood(mood);
    }

    private String bucketFromScore(int score) {
        return MoodOptions.bucketFromScore(score);
    }

    private void updateMoodCountFromMoodMap(YearMonth month) {
        // SAFE: if mood views not in XML, just skip (no crash)
        if (moodHappy == null || moodGood == null || moodMeh == null || moodBad == null || moodAwful == null) return;

        int happy = 0, good = 0, meh = 0, bad = 0, awful = 0;

        for (Map.Entry<LocalDate, Integer> entry : moodMap.entrySet()) {
            LocalDate date = entry.getKey();
            Integer score = entry.getValue();
            if (score == null) continue;

            if (date.getYear() == month.getYear() && date.getMonthValue() == month.getMonthValue()) {
                switch (bucketFromScore(score)) {
                    case "happy": happy++; break;
                    case "good": good++; break;
                    case "meh": meh++; break;
                    case "bad": bad++; break;
                    case "awful": awful++; break;
                }
            }
        }

        moodHappy.setText("😀\n" + happy + "\nhappy");
        moodGood.setText("🙂\n" + good + "\ngood");
        moodMeh.setText("😐\n" + meh + "\nmeh");
        moodBad.setText("🙁\n" + bad + "\nbad");
        moodAwful.setText("😫\n" + awful + "\nawful");
    }

    private int getMoodColor(int mood) {
        if (mood == 1) return ContextCompat.getColor(requireContext(), R.color.mood_1);
        if (mood == 2) return ContextCompat.getColor(requireContext(), R.color.mood_2);
        if (mood == 3) return ContextCompat.getColor(requireContext(), R.color.mood_3);
        if (mood == 4) return ContextCompat.getColor(requireContext(), R.color.mood_4);
        if (mood == 5) return ContextCompat.getColor(requireContext(), R.color.mood_5);
        return ContextCompat.getColor(requireContext(), R.color.no_mood);
    }

    static class MonthViewContainer extends ViewContainer {
        MonthViewContainer(@NonNull View view) { super(view); }
    }

    static class DayViewContainer extends ViewContainer {
        DayViewContainer(@NonNull View view) { super(view); }
    }
}
