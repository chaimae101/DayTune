package com.example.daytune.ui.checkin;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import androidx.viewpager2.widget.ViewPager2;

import com.example.daytune.R;
import com.example.daytune.data.database.AppDatabase;
import com.example.daytune.ui.mood.MoodOptions;
import com.example.daytune.data.entity.CheckInEntity;
import com.example.daytune.logic.Plan;
import com.example.daytune.logic.PlanGenerator;
import com.example.daytune.logic.UserCheckIn;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.slider.Slider;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;

public class CheckInFragment extends Fragment {

    private ViewPager2 checkinPager;
    private MaterialButton btnBack;
    private MaterialButton btnNext;
    private MaterialButton btnSave;
    private CheckInPagerAdapter pagerAdapter;

    private boolean wiredMealsOther = false;
    private boolean wiredWorkOther = false;
    private boolean wiredHobbyOther = false;
    private boolean wiredSportOther = false;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_checkin, container, false);

        checkinPager = view.findViewById(R.id.checkinPager);
        btnBack = view.findViewById(R.id.btnBack);
        btnNext = view.findViewById(R.id.btnNext);
        btnSave = view.findViewById(R.id.btnSave);

        pagerAdapter = new CheckInPagerAdapter(inflater);
        checkinPager.setAdapter(pagerAdapter);

        // Keep all pages in memory so we can read values on Save.
        checkinPager.setOffscreenPageLimit(pagerAdapter.getItemCount() - 1);

        updateButtons(0);
        checkinPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                updateButtons(position);
                wireDynamicInputs(position);
            }
        });

        btnBack.setOnClickListener(v -> {
            int pos = checkinPager.getCurrentItem();
            if (pos > 0) checkinPager.setCurrentItem(pos - 1, true);
        });

        btnNext.setOnClickListener(v -> {
            int pos = checkinPager.getCurrentItem();
            if (pos < pagerAdapter.getItemCount() - 1) checkinPager.setCurrentItem(pos + 1, true);
        });

        btnSave.setOnClickListener(v -> onSave());

        // Try to wire "Other" inputs as soon as views are created.
        checkinPager.post(() -> wireDynamicInputs(checkinPager.getCurrentItem()));

        return view;
    }

    private void updateButtons(int position) {
        btnBack.setEnabled(position != 0);
        boolean isLast = position == pagerAdapter.getItemCount() - 1;
        btnNext.setVisibility(isLast ? View.GONE : View.VISIBLE);
        btnSave.setVisibility(isLast ? View.VISIBLE : View.GONE);
    }

    /**
     * Show/hide "Other" text fields when the user taps the "Other" chip.
     */
    private void wireDynamicInputs(int position) {
        if (position == CheckInPagerAdapter.PAGE_MEALS && !wiredMealsOther) {
            View mealsPage = pagerAdapter.getPageView(CheckInPagerAdapter.PAGE_MEALS);
            wiredMealsOther = wireOtherChip(mealsPage,
                    R.id.chipMealOther,
                    R.id.inputMealOther,
                    R.id.editMealOther);
        }

        if (position == CheckInPagerAdapter.PAGE_WORK && !wiredWorkOther) {
            View workPage = pagerAdapter.getPageView(CheckInPagerAdapter.PAGE_WORK);
            wiredWorkOther = wireOtherChip(workPage,
                    R.id.chipStudyOther,
                    R.id.inputStudyOther,
                    R.id.editStudyOther);
        }

        if (position == CheckInPagerAdapter.PAGE_HOBBY && !wiredHobbyOther) {
            View hobbyPage = pagerAdapter.getPageView(CheckInPagerAdapter.PAGE_HOBBY);
            wiredHobbyOther = wireOtherChip(hobbyPage,
                    R.id.chipHobbyOther,
                    R.id.inputHobbyOther,
                    R.id.editHobbyOther);
        }

        if (position == CheckInPagerAdapter.PAGE_SPORT && !wiredSportOther) {
            View sportPage = pagerAdapter.getPageView(CheckInPagerAdapter.PAGE_SPORT);
            wiredSportOther = wireOtherChip(sportPage,
                    R.id.chipSportOther,
                    R.id.inputSportOther,
                    R.id.editSportOther);
        }
    }

    private boolean wireOtherChip(View page, int chipOtherId, int inputLayoutId, int editId) {
        if (page == null) return false;
        View maybeChip = page.findViewById(chipOtherId);
        View maybeLayout = page.findViewById(inputLayoutId);
        View maybeEdit = page.findViewById(editId);

        if (!(maybeChip instanceof Chip) || !(maybeLayout instanceof TextInputLayout) || !(maybeEdit instanceof TextInputEditText)) {
            return false;
        }

        Chip chipOther = (Chip) maybeChip;
        TextInputLayout inputOther = (TextInputLayout) maybeLayout;
        TextInputEditText editOther = (TextInputEditText) maybeEdit;

        // Initial state
        inputOther.setVisibility(chipOther.isChecked() ? View.VISIBLE : View.GONE);

        chipOther.setOnCheckedChangeListener((buttonView, isChecked) -> {
            inputOther.setVisibility(isChecked ? View.VISIBLE : View.GONE);
            if (isChecked) {
                editOther.requestFocus();
            } else {
                editOther.setText("");
            }
        });

        return true;
    }

    private void onSave() {
        // --- Page 0: mood ---
        View moodPage = pagerAdapter.getPageView(CheckInPagerAdapter.PAGE_MOOD);
        if (moodPage == null) {
            Toast.makeText(requireContext(), "Mood page not ready", Toast.LENGTH_SHORT).show();
            return;
        }

        MaterialButtonToggleGroup toggleGroup = moodPage.findViewById(R.id.moodToggleGroup);
        if (toggleGroup == null) {
            Toast.makeText(requireContext(), "Mood controls missing", Toast.LENGTH_SHORT).show();
            return;
        }
        int checkedId = toggleGroup.getCheckedButtonId();
        if (checkedId == View.NO_ID) {
            Toast.makeText(requireContext(), "Please pick your mood", Toast.LENGTH_SHORT).show();
            return;
        }
        String mood = mapMood(checkedId);
        if (TextUtils.isEmpty(mood)) {
            Toast.makeText(requireContext(), "Please pick your mood", Toast.LENGTH_SHORT).show();
            return;
        }

        // --- Page 1: energy ---
        View energyPage = pagerAdapter.getPageView(CheckInPagerAdapter.PAGE_ENERGY);
        if (energyPage == null) {
            Toast.makeText(requireContext(), "Energy page not ready", Toast.LENGTH_SHORT).show();
            return;
        }
        Slider sliderEnergy = energyPage.findViewById(R.id.sliderEnergy);
        if (sliderEnergy == null) {
            Toast.makeText(requireContext(), "Energy slider missing", Toast.LENGTH_SHORT).show();
            return;
        }
        float energyVal = sliderEnergy.getValue();

        // --- Page 2: sleep ---
        View sleepPage = pagerAdapter.getPageView(CheckInPagerAdapter.PAGE_SLEEP);
        if (sleepPage == null) {
            Toast.makeText(requireContext(), "Sleep page not ready", Toast.LENGTH_SHORT).show();
            return;
        }
        Slider sliderSleep = sleepPage.findViewById(R.id.sliderSleep);
        if (sliderSleep == null) {
            Toast.makeText(requireContext(), "Sleep slider missing", Toast.LENGTH_SHORT).show();
            return;
        }
        float sleepHours = sliderSleep.getValue();

        // Simple adjustment: low sleep slightly reduces effective energy.
        if (sleepHours < 5f) {
            energyVal = Math.max(1f, energyVal - 2f);
        }

        String energyLevel = (energyVal >= 7f) ? "High" : (energyVal >= 4f ? "Medium" : "Low");
        // We no longer ask for time available; keep a reasonable default.
        String timeAvailable = "45 minutes";

        // --- Page 3: meals ---
        View mealsPage = pagerAdapter.getPageView(CheckInPagerAdapter.PAGE_MEALS);
        if (mealsPage == null) {
            Toast.makeText(requireContext(), "Meals page not ready", Toast.LENGTH_SHORT).show();
            return;
        }
        ChipGroup chipGroupMeals = mealsPage.findViewById(R.id.chipGroupMeals);
        if (chipGroupMeals == null) {
            Toast.makeText(requireContext(), "Meal chips missing", Toast.LENGTH_SHORT).show();
            return;
        }

        String foodPreference = "Balanced";
        int mealCheckedId = chipGroupMeals.getCheckedChipId();
        if (mealCheckedId != View.NO_ID) {
            Chip checked = mealsPage.findViewById(mealCheckedId);
            String txt = checked == null || checked.getText() == null ? "" : checked.getText().toString();

            if (mealCheckedId == R.id.chipMealOther) {
                TextInputEditText editOther = mealsPage.findViewById(R.id.editMealOther);
                String custom = editOther == null || editOther.getText() == null ? "" : editOther.getText().toString().trim();
                if (!custom.isEmpty()) {
                    foodPreference = custom;
                } else {
                    foodPreference = "Balanced";
                }
            } else if (txt.contains("Light")) foodPreference = "Light";
            else if (txt.contains("Healthy")) foodPreference = "Healthy";
            else if (txt.contains("Protein")) foodPreference = "Protein";
            else if (txt.contains("Comfort")) foodPreference = "Comfort";
            else if (txt.contains("Heavy")) foodPreference = "Heavy";
            else foodPreference = "Balanced";
        }

        // --- Page 4: work/study ---
        View workPage = pagerAdapter.getPageView(CheckInPagerAdapter.PAGE_WORK);
        if (workPage == null) {
            Toast.makeText(requireContext(), "Work/study page not ready", Toast.LENGTH_SHORT).show();
            return;
        }
        ChipGroup chipGroupStudy = workPage.findViewById(R.id.chipGroupStudy);
        if (chipGroupStudy == null) {
            Toast.makeText(requireContext(), "Work/study chips missing", Toast.LENGTH_SHORT).show();
            return;
        }

        // --- Page 7: tags ---
        View tagsPage = pagerAdapter.getPageView(CheckInPagerAdapter.PAGE_TAGS);

        List<String> tags = new ArrayList<>();

        // Store sleep hours as a tag so History/Day details can show it without DB migration
        tags.add(String.format(java.util.Locale.US, "Sleep: %.1f h", sleepHours));

        // Auto-tags based on sliders
        if (sleepHours < 5f) tags.add("Low sleep");

        // Work/study selection
        for (int i = 0; i < chipGroupStudy.getChildCount(); i++) {
            View child = chipGroupStudy.getChildAt(i);
            if (child instanceof Chip) {
                Chip chip = (Chip) child;
                if (chip.isChecked()) {
                    if (chip.getId() == R.id.chipStudyOther) continue; // handled below
                    tags.add(chip.getText().toString());
                }
            }
        }

        // Work/study custom
        Chip chipStudyOther = workPage.findViewById(R.id.chipStudyOther);
        if (chipStudyOther != null && chipStudyOther.isChecked()) {
            TextInputEditText editOther = workPage.findViewById(R.id.editStudyOther);
            String custom = editOther == null || editOther.getText() == null ? "" : editOther.getText().toString().trim();
            if (!custom.isEmpty()) {
                tags.add("Work: " + custom);
            }
        }

        // Hobby (optional)
        View hobbyPage = pagerAdapter.getPageView(CheckInPagerAdapter.PAGE_HOBBY);
        if (hobbyPage != null) {
            ChipGroup hobbyGroup = hobbyPage.findViewById(R.id.chipGroupHobby);
            if (hobbyGroup != null) {
                int id = hobbyGroup.getCheckedChipId();
                if (id != View.NO_ID) {
                    Chip c = hobbyPage.findViewById(id);
                    if (c != null && c.getText() != null) {
                        String t = c.getText().toString();
                        String lower = t.toLowerCase();
                        if (id == R.id.chipHobbyOther) {
                            TextInputEditText editOther = hobbyPage.findViewById(R.id.editHobbyOther);
                            String custom = editOther == null || editOther.getText() == null ? "" : editOther.getText().toString().trim();
                            if (!custom.isEmpty()) {
                                tags.add("Hobby: " + custom);
                            }
                        } else if (!lower.contains("no hobby")) {
                            String cleaned = t.replaceAll("^[^A-Za-z0-9]+\\s*", "").trim();
                            tags.add("Hobby: " + cleaned);
                        }
                    }
                }
            }
        }

        // Sport (optional)
        View sportPage = pagerAdapter.getPageView(CheckInPagerAdapter.PAGE_SPORT);
        if (sportPage != null) {
            ChipGroup sportGroup = sportPage.findViewById(R.id.chipGroupSport);
            if (sportGroup != null) {
                int id = sportGroup.getCheckedChipId();
                if (id != View.NO_ID) {
                    Chip c = sportPage.findViewById(id);
                    if (c != null && c.getText() != null) {
                        String t = c.getText().toString();
                        String lower = t.toLowerCase();
                        if (id == R.id.chipSportOther) {
                            TextInputEditText editOther = sportPage.findViewById(R.id.editSportOther);
                            String custom = editOther == null || editOther.getText() == null ? "" : editOther.getText().toString().trim();
                            if (!custom.isEmpty()) {
                                tags.add("Sport: " + custom);
                            }
                        } else if (!lower.contains("no sport")) {
                            String cleaned = t.replaceAll("^[^A-Za-z0-9]+\\s*", "").trim();
                            tags.add("Sport: " + cleaned);
                        }
                    }
                }
            }
        }

        // Extra tags page
        if (tagsPage != null) {
            ChipGroup chipGroup = tagsPage.findViewById(R.id.chipGroupTags);
            if (chipGroup != null) {
                for (int i = 0; i < chipGroup.getChildCount(); i++) {
                    View child = chipGroup.getChildAt(i);
                    if (child instanceof Chip) {
                        Chip chip = (Chip) child;
                        if (chip.isChecked()) tags.add(chip.getText().toString());
                    }
                }
            }
        }

        UserCheckIn userCheckIn = new UserCheckIn(mood, energyLevel, foodPreference, timeAvailable);
        Plan plan = new PlanGenerator().generatePlan(userCheckIn, tags);

        String dateKey = com.example.daytune.data.util.DateUtils.todayKey();
        AppDatabase db = AppDatabase.getInstance(requireContext());

        com.example.daytune.data.entity.PlanEntity entity =
                com.example.daytune.data.entity.PlanEntity.from(dateKey, userCheckIn, plan, tags);

        AppDatabase.DB_EXECUTOR.execute(() -> db.planDao().upsert(entity));

        // Save Check-in to Room
        CheckInEntity checkIn = new CheckInEntity(dateKey);
        checkIn.mood = mood;
        checkIn.energyLevel = energyLevel;
        checkIn.foodPreference = foodPreference;
        checkIn.timeAvailable = timeAvailable;
        checkIn.tagsCsv = TextUtils.join(",", tags);

        AppDatabase.DB_EXECUTOR.execute(() -> db.checkInDao().upsert(checkIn));

        // Navigate to Today
        Bundle b = new Bundle();
        b.putSerializable("plan", plan);
        b.putStringArrayList("tags", new ArrayList<>(tags));
        b.putString("date", dateKey);
        NavHostFragment.findNavController(this).navigate(R.id.todayFragment, b);
    }

    @NonNull
    private String mapMood(int checkedId) {
        return MoodOptions.moodFromButtonId(checkedId);
    }

}