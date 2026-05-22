package com.example.daytune.logic;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PlanGenerator {

    private final Random random = new Random();

    // Backward compatible
    public Plan generatePlan(UserCheckIn userCheckIn) {
        return generatePlan(userCheckIn, null);
    }

    // New: pass tags
    public Plan generatePlan(UserCheckIn userCheckIn, List<String> tags) {
        Plan plan = new Plan();

        String mood = safe(userCheckIn.getMood());
        String energy = normalizeEnergy(userCheckIn.getEnergyLevel());
        String mealChoice = safe(userCheckIn.getFoodPreference());
        int minutes = parseMinutes(userCheckIn.getTimeAvailable());

        boolean tagLowEnergy = hasTag(tags, "Low energy");
        boolean tagSore = hasTag(tags, "Feeling sore");
        boolean tagFocus = hasTag(tags, "Need focus");
        boolean tagStressed = hasTag(tags, "Stressed");
        boolean tagOutdoor = hasTag(tags, "Outdoor");
        boolean tagQuick = hasTag(tags, "Quick session") || minutes <= 20;
        boolean tagNoEquip = hasTag(tags, "No equipment");
        boolean tagSick = hasTag(tags, "Sick");
        boolean tagLowSleep = hasTag(tags, "Low sleep");

        // Optional user choices coming from extra pages
        String hobbyChoice = findPref(tags, "Hobby:");
        String sportChoice = findPref(tags, "Sport:");

        // Make energy a bit more realistic based on mood/tags
        String effectiveEnergy = energy;
        if (tagLowEnergy || moodEquals(mood, "Tired")) effectiveEnergy = downshiftEnergy(effectiveEnergy);
        if (tagSore) effectiveEnergy = downshiftEnergy(effectiveEnergy);
        if (tagSick) effectiveEnergy = downshiftEnergy(downshiftEnergy(effectiveEnergy));
        if (tagStressed || moodEquals(mood, "Stressed")) {
            if (effectiveEnergy.equals("High")) effectiveEnergy = "Medium";
        }

        plan.setWorkout(generateWorkout(effectiveEnergy, minutes, tagQuick, tagSore, tagStressed, tagOutdoor, tagNoEquip, tagSick, sportChoice));
        plan.setMeals(generateMeals(mealChoice, effectiveEnergy, tagStressed, tagSick));
        plan.setWaterIntake(generateWaterIntake(effectiveEnergy, minutes, tagOutdoor, tagSick));
        plan.setWorkload(generateWorkload(effectiveEnergy, minutes, tagFocus, tagStressed, tags));
        plan.setActivities(generateActivities(mood, minutes, tagOutdoor, tagStressed, tagSore, tagLowSleep, tagSick, hobbyChoice, sportChoice));

        return plan;
    }

    private String generateWorkout(String energy, int minutes, boolean quick, boolean sore,
                                   boolean stressed, boolean outdoor, boolean noEquip,
                                   boolean sick, String sportChoice) {

        if (sick) {
            return "Recovery day: rest + 10 min gentle stretching + short walk if you feel ok";
        }

        // If the user explicitly picked a sport, try to honor it.
        String chosen = safe(sportChoice);
        if (!chosen.isEmpty() && !chosen.equalsIgnoreCase("Rest")) {
            return workoutFromChoice(chosen, energy, minutes, quick, outdoor, noEquip, sore, stressed);
        }

        int dur = pickWorkoutDuration(minutes, quick);

        if (sore) {
            if (outdoor) return "Easy walk (" + dur + " min) + light mobility (5 min)";
            return "Mobility + stretching (" + dur + " min)";
        }

        if (stressed) {
            if (outdoor) return "Outdoor reset: calm walk (" + dur + " min) + breathing (5 min)";
            return "Low-stress movement: yoga / stretching (" + dur + " min)";
        }

        if (energy.equals("Low")) {
            if (outdoor) return "Light walk (" + dur + " min)";
            return "Stretching + light core (" + dur + " min)";
        }

        if (energy.equals("Medium")) {
            if (noEquip) return "Bodyweight circuit (" + dur + " min): squats, pushups, lunges, plank";
            if (outdoor) return "Jog / walk intervals (" + dur + " min)";
            return "Gym: moderate full-body (" + dur + " min)";
        }

        // High energy
        if (noEquip) return "HIIT bodyweight (" + dur + " min) (keep form clean)";
        if (outdoor) return "Run (" + dur + " min) + strides";
        return "Gym: intensity day (" + dur + " min) (push/pull/legs)";
    }

    private String workoutFromChoice(String choice, String energy, int minutes, boolean quick,
                                    boolean outdoor, boolean noEquip, boolean sore, boolean stressed) {
        int dur = pickWorkoutDuration(minutes, quick);
        String c = choice.trim().toLowerCase();

        if (sore) return "Keep it gentle: " + choice + " (" + Math.min(dur, 25) + " min) + stretching";

        if (c.contains("walk")) return "Walk (" + dur + " min) + 5 min mobility";
        if (c.contains("yoga")) return "Yoga (" + dur + " min) + breathing";
        if (c.contains("stretch")) return "Stretching (" + dur + " min) + posture reset";

        if (c.contains("run")) {
            if (energy.equals("Low") || stressed) return "Easy run/walk (" + Math.min(dur, 25) + " min)";
            return "Run (" + dur + " min)";
        }

        if (c.contains("gym")) {
            if (noEquip) return "No equipment today: bodyweight circuit (" + dur + " min)";
            if (energy.equals("Low") || stressed) return "Gym: light full-body (" + Math.min(dur, 35) + " min)";
            if (energy.equals("High")) return "Gym: strong session (" + dur + " min)";
            return "Gym: moderate session (" + dur + " min)";
        }

        // Fallback
        if (outdoor) return choice + " (" + dur + " min) outdoors";
        return choice + " (" + dur + " min)";
    }

    private String generateMeals(String mealChoice, String energy, boolean stressed, boolean sick) {
        String type = mealChoice.isEmpty() ? "Balanced" : mealChoice;

        List<String> options = mealOptions(type);

        // Ensure we always show up to 10 ideas (as requested).
        List<String> picked = pickDistinct(options, 10);

        StringBuilder sb = new StringBuilder();
        sb.append(type).append(" meal ideas:");
        for (String s : picked) {
            sb.append("\n• ").append(s);
        }

        if (sick) sb.append("\n\nTip: when sick, prioritize warm fluids, soup, fruit, and easy-to-digest foods.");
        else if (stressed) sb.append("\n\nTip: calming foods like warm tea, oats, bananas, nuts can help.");
        else if (energy.equals("High")) sb.append("\n\nTip: add protein (eggs/legumes/lean meat) to stay energized.");

        return sb.toString();
    }

    private String generateWaterIntake(String energy, int minutes, boolean outdoor, boolean sick) {
        double liters = 2.0;
        if (energy.equals("High")) liters += 0.8;
        else if (energy.equals("Medium")) liters += 0.4;
        if (minutes >= 60) liters += 0.4;
        if (outdoor) liters += 0.3;
        if (sick) liters += 0.6;

        liters = Math.max(1.5, Math.min(4.0, liters));

        String note = "";
        if (sick) note = " (add warm tea / soup too)";
        return String.format(java.util.Locale.US, "%.1f L%s", liters, note);
    }

    private String generateWorkload(String energy, int minutes, boolean focus, boolean stressed, List<String> tags) {
        boolean hasExam = hasTag(tags, "Exam");
        boolean hasHomework = hasTag(tags, "Homework");
        boolean hasStudySession = hasTag(tags, "Study session");
        boolean hasProject = hasTag(tags, "Project");
        boolean hasWorkProject = hasTag(tags, "Work project");

        String customWork = findPref(tags, "Work:");
        String customStudy = findPref(tags, "Study:");

        String main = "";
        if (!customWork.isEmpty()) main = customWork;
        else if (!customStudy.isEmpty()) main = customStudy;
        else if (hasExam) main = "Exam prep";
        else if (hasHomework) main = "Homework";
        else if (hasProject || hasWorkProject) main = "Project work";
        else if (hasStudySession) main = "Study session";

        if (main.isEmpty()) {
            if (stressed) return "Light day: 2–3 small tasks + lots of breaks";
            if (energy.equals("Low")) return "Light day: easy tasks + tidy up + 1 short focused block";
            if (energy.equals("Medium")) return focus ? "2 focus blocks + admin tasks" : "Balanced: 1–2 focus blocks + admin tasks";
            return focus ? "Deep work: 2–3 focus blocks + minimal meetings" : "High energy: big task first + 2 focus blocks";
        }

        // If the user has something specific today, tailor the message.
        if (stressed || energy.equals("Low")) {
            return main + ": keep it light (25–30 min sessions) + breaks";
        }
        if (energy.equals("High")) {
            return main + ": strong focus (45–60 min sessions) + 1 review block";
        }
        return main + ": steady pace (35–45 min sessions) + short breaks";
    }

    private String generateActivities(String mood, int minutes, boolean outdoor, boolean stressed, boolean sore,
                                      boolean lowSleep, boolean sick, String hobbyChoice, String sportChoice) {

        List<String> acts = new ArrayList<>();

        if (lowSleep) {
            acts.add("😴 15–25 min power nap (early afternoon)");
        }

        if (sick) {
            acts.add("🫖 Warm tea / soup break");
            acts.add("🧘 3–5 min breathing");
            acts.add("📵 Screen-free rest for 20 min");
        } else if (stressed || moodEquals(mood, "Stressed")) {
            acts.add(outdoor ? "🌿 10 min fresh air walk" : "🧘 5 min breathing");
            acts.add("📓 Write 3 priorities (2 min)");
            acts.add("🎧 Calm playlist (10 min)");
        } else if (sore) {
            acts.add("🧎 Gentle mobility (8 min)");
            acts.add("🧊 Quick stretch + hydrate");
        } else {
            acts.add("✅ 5 min tidy / reset your space");
            acts.add("📓 Plan your top 3 tasks");
        }

        // Add hobby choice if any
        String hobby = safe(hobbyChoice);
        if (!hobby.isEmpty()) {
            acts.add("🎯 Hobby time: " + hobby + " (20–30 min)");
        }

        // Sport choice also counts as an activity (even if workout covers it)
        String sport = safe(sportChoice);
        if (!sport.isEmpty() && !sport.equalsIgnoreCase("Rest")) {
            acts.add("🏃 Movement: " + sport + " (even 10 min counts)");
        }

        // Keep it readable in the UI
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < acts.size(); i++) {
            if (i > 0) sb.append("\n• ");
            else sb.append("• ");
            sb.append(acts.get(i));
        }
        return sb.toString();
    }

    // ---------- Meal ideas ----------

    private List<String> mealOptions(String type) {
        String t = type == null ? "" : type.trim().toLowerCase();
        List<String> list = new ArrayList<>();

        if (t.contains("light")) {
            addAll(list, LIGHT_MEALS);
        } else if (t.contains("healthy")) {
            addAll(list, HEALTHY_MEALS);
        } else if (t.contains("protein")) {
            addAll(list, PROTEIN_MEALS);
        } else if (t.contains("comfort")) {
            addAll(list, COMFORT_MEALS);
        } else if (t.contains("heavy")) {
            addAll(list, HEAVY_MEALS);
        } else {
            addAll(list, BALANCED_MEALS);
        }

        return list;
    }

    private void addAll(List<String> out, String[] items) {
        for (String s : items) out.add(s);
    }

    private List<String> pickDistinct(List<String> items, int n) {
        List<String> copy = new ArrayList<>(items);
        List<String> out = new ArrayList<>();
        while (!copy.isEmpty() && out.size() < n) {
            int idx = random.nextInt(copy.size());
            out.add(copy.remove(idx));
        }
        return out;
    }

    private static final String[] LIGHT_MEALS = new String[]{
            "Greek yogurt + berries + honey",
            "Veggie soup + toast",
            "Salad + tuna / chickpeas",
            "Omelet + side salad",
            "Avocado toast + tomato",
            "Fruit + nuts + water",
            "Chicken/bean wrap + veggies",
            "Couscous bowl + vegetables",
            "Smoothie (banana + milk + oats)",
            "Rice bowl + egg + veggies"
    };

    private static final String[] HEALTHY_MEALS = new String[]{
            "Oats + banana + peanut butter",
            "Grilled chicken + veggies",
            "Lentil soup + salad",
            "Salmon + rice + greens",
            "Quinoa bowl + beans + veggies",
            "Eggs + whole grain toast + fruit",
            "Chickpea salad + olive oil",
            "Yogurt + granola + fruit",
            "Stir-fry veggies + tofu",
            "Mixed nuts + fruit + yogurt"
    };

    private static final String[] PROTEIN_MEALS = new String[]{
            "Eggs + yogurt",
            "Chicken + rice",
            "Tuna salad",
            "Greek yogurt + nuts",
            "Lentils + bread",
            "Tofu stir-fry",
            "Beans + rice bowl",
            "Turkey / beef + veggies",
            "Protein smoothie",
            "Cottage cheese + fruit"
    };

    private static final String[] COMFORT_MEALS = new String[]{
            "Warm soup + bread",
            "Pasta + tomato sauce",
            "Rice + chicken",
            "Oatmeal + cinnamon",
            "Mashed potatoes + veggies",
            "Ramen (add eggs/veggies)",
            "Grilled cheese + soup",
            "Tagine / stew (easy digest)",
            "Baked potatoes + yogurt",
            "Hot chocolate + fruit"
    };

    private static final String[] HEAVY_MEALS = new String[]{
            "Burger + side salad",
            "Pizza slice + water",
            "Big rice bowl + protein",
            "Pasta + meatballs / beans",
            "Sandwich + fries (small portion)",
            "Kebab + bread + salad",
            "Fried rice + egg",
            "Steak + potatoes",
            "Tacos + beans",
            "Shawarma + salad"
    };

    private static final String[] BALANCED_MEALS = new String[]{
            "Eggs + toast + fruit",
            "Chicken + rice + salad",
            "Bean bowl + veggies",
            "Pasta + veggies + protein",
            "Soup + sandwich",
            "Yogurt + granola + fruit",
            "Fish + rice + greens",
            "Stir-fry veggies + protein",
            "Couscous + chicken/beans",
            "Salad + olive oil + bread"
    };

    // ---------- Helpers / existing logic ----------

    private String normalizeEnergy(String energyLevel) {
        String e = safe(energyLevel);
        if (equalsIgnoreCase(e, "High") || e.equals("3")) return "High";
        if (equalsIgnoreCase(e, "Medium") || e.equals("2")) return "Medium";
        if (equalsIgnoreCase(e, "Low") || e.equals("1")) return "Low";
        return "Medium";
    }

    private String downshiftEnergy(String energy) {
        if (energy.equals("High")) return "Medium";
        if (energy.equals("Medium")) return "Low";
        return "Low";
    }

    private int pickWorkoutDuration(int minutes, boolean quick) {
        int base = Math.max(10, Math.min(60, minutes));
        if (quick) return Math.min(20, base);
        // Keep durations sane for the demo app
        if (base <= 20) return 15;
        if (base <= 35) return 25;
        if (base <= 60) return 40;
        return 45;
    }

    /**
     * Parses a "time available" string into minutes.
     *
     * Accepts inputs like:
     * - "45", "45 min", "45 minutes"
     * - "1h", "1 hour", "1.5 hours"
     * - "4.0" (heuristic: treats small decimals as hours to avoid NumberFormatException)
     */
    int parseMinutes(String timeAvailable) {
        String s = safe(timeAvailable).toLowerCase();
        if (s.isEmpty()) return 45;

        try {
            Matcher m = Pattern.compile("(\\d+(?:\\.\\d+)?)").matcher(s);
            if (!m.find()) return 45;

            double val = Double.parseDouble(m.group(1));
            boolean hasHourUnit = s.contains("hour") || s.contains("hr") || s.contains(" h") || s.endsWith("h") || s.contains("h ");

            // Heuristic: if the user typed a decimal like "4.0" and the value is small, it's most likely hours.
            boolean looksLikeHours = hasHourUnit || (s.contains(".") && val <= 12.0);

            int minutes = (int) Math.round(looksLikeHours ? (val * 60.0) : val);

            if (minutes < 10) return 10;
            if (minutes > 180) return 180;
            return minutes;
        } catch (Exception ignored) {
            return 45;
        }
    }

    private boolean hasTag(List<String> tags, String label) {
        if (tags == null || label == null) return false;
        for (String t : tags) {
            if (equalsIgnoreCase(t, label)) return true;
        }
        return false;
    }

    private String findPref(List<String> tags, String prefix) {
        if (tags == null || prefix == null) return "";
        for (String t : tags) {
            if (t == null) continue;
            String trimmed = t.trim();
            if (trimmed.startsWith(prefix)) {
                return trimmed.substring(prefix.length()).trim();
            }
        }
        return "";
    }

    private boolean moodEquals(String mood, String target) {
        return equalsIgnoreCase(mood, target);
    }

    private boolean equalsIgnoreCase(String a, String b) {
        return a != null && b != null && a.trim().equalsIgnoreCase(b.trim());
    }

    private String safe(String s) {
        return s == null ? "" : s.trim();
    }

    /**
     * Optional helper used by TodayFragment when weather is available.
     * Java 11 compatible (does not use the Java 15+ "\\s" escape).
     *
     * @param waterText existing water text (e.g., "2.4 L" or "2.4 L (note)")
     * @param tempC     temperature in Celsius
     */
    public static String applyWeatherToWaterText(String waterText, double tempC) {
        if (waterText == null) return null;
        // Only adjust for warm/hot days.
        if (tempC < 25.0) return waterText;

        final double extra = 0.3;

        // Extract first number from the string (liters).
        Matcher m = Pattern
                .compile("([0-9]+(?:\\.[0-9]+)?)")
                .matcher(waterText);

        if (!m.find()) {
            // Fallback: we couldn't parse liters; just append a note.
            if (waterText.toLowerCase().contains("hot day")) return waterText;
            return waterText + " (hot day: +0.3 L)";
        }

        double base;
        try {
            base = Double.parseDouble(m.group(1));
        } catch (Exception ignored) {
            return waterText;
        }

        double updated = base + extra;
        // Keep the same clamp behavior as the main generator.
        updated = Math.max(1.5, Math.min(4.0, updated));

        // Preserve any note that existed after 'L'.
        String suffix = "";
        int idxL = waterText.indexOf('L');
        if (idxL >= 0 && idxL + 1 < waterText.length()) {
            suffix = waterText.substring(idxL + 1); // keep spaces/parentheses
        }

        // Add a small hint, without duplicating.
        String lower = suffix.toLowerCase();
        if (!lower.contains("hot day")) {
            if (suffix.trim().isEmpty()) {
                suffix = " (hot day: +0.3 L)";
            } else {
                suffix = suffix + " • hot day: +0.3 L";
            }
        }

        return String.format(java.util.Locale.US, "%.1f L%s", updated, suffix);
    }
}
