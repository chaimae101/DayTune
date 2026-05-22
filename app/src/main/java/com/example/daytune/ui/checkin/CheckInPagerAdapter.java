package com.example.daytune.ui.checkin;

import android.util.SparseArray;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import androidx.emoji2.text.EmojiCompat;

import com.example.daytune.R;
import com.google.android.material.button.MaterialButton;

import java.lang.ref.WeakReference;

/**
 * ViewPager2 adapter that inflates static "step" layouts.
 *
 * Steps (Daylio-style):
 * 0 Mood → 1 Energy → 2 Sleep → 3 Meals → 4 Work/Study → 5 Hobby → 6 Sport → 7 Tags
 */
public class CheckInPagerAdapter extends RecyclerView.Adapter<CheckInPagerAdapter.PageVH> {

    public static final int PAGE_MOOD = 0;
    public static final int PAGE_ENERGY = 1;
    public static final int PAGE_SLEEP = 2;
    public static final int PAGE_MEALS = 3;
    public static final int PAGE_WORK = 4;
    public static final int PAGE_HOBBY = 5;
    public static final int PAGE_SPORT = 6;
    public static final int PAGE_TAGS = 7;

    private final LayoutInflater inflater;
    private final SparseArray<View> pageViews = new SparseArray<>();

    public CheckInPagerAdapter(@NonNull LayoutInflater inflater) {
        this.inflater = inflater;
    }

    @Override
    public int getItemCount() {
        return 8;
    }

    @Override
    public int getItemViewType(int position) {
        return position;
    }

    @NonNull
    @Override
    public PageVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        final int layoutRes;
        switch (viewType) {
            case PAGE_MOOD:
                layoutRes = R.layout.step_mood;
                break;
            case PAGE_ENERGY:
                layoutRes = R.layout.step_energy;
                break;
            case PAGE_SLEEP:
                layoutRes = R.layout.step_sleep;
                break;
            case PAGE_MEALS:
                layoutRes = R.layout.step_meals;
                break;
            case PAGE_WORK:
                layoutRes = R.layout.step_work;
                break;
            case PAGE_HOBBY:
                layoutRes = R.layout.step_hobby;
                break;
            case PAGE_SPORT:
                layoutRes = R.layout.step_sport;
                break;
            default:
                layoutRes = R.layout.step_tags;
                break;
        }

        View v = inflater.inflate(layoutRes, parent, false);
        return new PageVH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull PageVH holder, int position) {
        pageViews.put(position, holder.itemView);

        // Ensure emoji moods render correctly even on devices/emulators without an emoji font.
        if (position == PAGE_MOOD) {
            wireMoodEmojiCompat(holder.itemView);
        }
    }

    public View getPageView(int position) {
        return pageViews.get(position);
    }

    /**
     * MaterialButton renders emoji via system fonts. On some emulators/devices the emoji font is
     * missing, resulting in "..." placeholders.
     *
     * We fix that by processing the button text through EmojiCompat (bundled emoji font).
     */
    private void wireMoodEmojiCompat(@NonNull View moodView) {
        // Only run once per inflated mood view.
        if (moodView.getTag(R.id.tag_mood_emoji_processed) != null) return;
        if (!EmojiCompat.isConfigured()) return;

        moodView.setTag(R.id.tag_mood_emoji_processed, true);

        final WeakReference<View> viewRef = new WeakReference<>(moodView);
        final int[] buttonIds = new int[]{
                R.id.moodHappy,
                R.id.moodGood,
                R.id.moodNeutral,
                R.id.moodStressed,
                R.id.moodTired
        };

        final EmojiCompat compat = EmojiCompat.get();

        final Runnable apply = () -> {
            View v = viewRef.get();
            if (v == null) return;

            for (int id : buttonIds) {
                View maybeBtn = v.findViewById(id);
                if (!(maybeBtn instanceof MaterialButton)) continue;

                MaterialButton btn = (MaterialButton) maybeBtn;
                CharSequence current = btn.getText();
                if (current == null) continue;

                btn.setText(compat.process(current));
            }
        };

        if (compat.getLoadState() == EmojiCompat.LOAD_STATE_SUCCEEDED) {
            apply.run();
        } else {
            compat.registerInitCallback(new EmojiCompat.InitCallback() {
                @Override
                public void onInitialized() {
                    View v = viewRef.get();
                    if (v == null) return;
                    v.post(apply);
                }
            });
        }
    }

    static class PageVH extends RecyclerView.ViewHolder {
        PageVH(@NonNull View itemView) {
            super(itemView);
        }
    }
}
