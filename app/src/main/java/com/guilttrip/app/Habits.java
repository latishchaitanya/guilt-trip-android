package com.guilttrip.app;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * v0.5 habit logic, in plain Java so it can be tested off the phone:
 * bedtime and quiet-hour windows, the goal coach, weekly stats and achievements.
 */
final class Habits {
    private Habits() {}

    static final long MIN = 60_000L, HOUR = 3_600_000L;

    // ---------------------------------------------------------------- windows

    /** True if hour h falls in [start, end), wrapping past midnight (e.g. 23 -> 6). */
    static boolean inWindow(int start, int end, int h) {
        if (start == end) return false;
        return start < end ? (h >= start && h < end) : (h >= start || h < end);
    }

    /**
     * Bedtime counts double: the extra "guilt" time is the screen time spent today in
     * bedtime hours (after bedtime tonight, or before wake-up this morning).
     */
    static long bedtimePenalty(long[] hours, int bedStart, int wake) {
        long p = 0;
        for (int i = 0; i < 24; i++) if (inWindow(bedStart, wake, i)) p += hours[i];
        return p;
    }

    /** The hour with the most screen time today, or -1 if nothing yet. */
    static int peakHour(long[] hours) {
        int best = -1;
        long max = 0;
        for (int i = 0; i < hours.length; i++) if (hours[i] > max) { max = hours[i]; best = i; }
        return best;
    }

    /** "10 pm", "12 am", "1 pm". */
    static String hourName(int h) {
        int x = h % 12 == 0 ? 12 : h % 12;
        return x + (h < 12 ? " am" : " pm");
    }

    // ---------------------------------------------------------------- goal coach

    /**
     * Suggests a goal from recent days: 10% under your average, rounded down to 15 minutes,
     * never under 30 minutes. Returns -1 when there's nothing useful to suggest (fewer than
     * 3 days of data, a zero goal, or a suggestion within 15 minutes of the current goal).
     */
    static long coach(List<Long> recentDays, long goalMs) {
        if (goalMs <= 0 || recentDays.size() < 3) return -1;
        long sum = 0;
        for (long d : recentDays) sum += d;
        long avg = sum / recentDays.size();
        long target = (long) (avg * 0.9) / (15 * MIN) * (15 * MIN);
        target = Math.max(30 * MIN, Math.min(6 * HOUR, target));
        return Math.abs(target - goalMs) < 15 * MIN ? -1 : target;
    }

    static long average(List<Long> days) {
        if (days.isEmpty()) return 0;
        long s = 0;
        for (long d : days) s += d;
        return s / days.size();
    }

    // ---------------------------------------------------------------- weekly report

    static final class Week {
        long avgMs;
        String bestDay, worstDay;  // "Tue"
        long bestMs, worstMs;
        int daysUnderGoal, days;
        long prevAvgMs = -1;       // previous week's average, or -1 if unknown
    }

    /** dayNames and totals are in the same order (oldest first); null totals are skipped. */
    static Week week(List<String> dayNames, List<Long> totals, long goalMs, List<Long> previousWeek) {
        Week w = new Week();
        long sum = 0;
        w.bestMs = Long.MAX_VALUE;
        w.worstMs = -1;
        for (int i = 0; i < totals.size(); i++) {
            Long t = totals.get(i);
            if (t == null) continue;
            w.days++;
            sum += t;
            if (goalMs > 0 ? t <= goalMs : t < HOUR) w.daysUnderGoal++;
            if (t < w.bestMs) { w.bestMs = t; w.bestDay = dayNames.get(i); }
            if (t > w.worstMs) { w.worstMs = t; w.worstDay = dayNames.get(i); }
        }
        w.avgMs = w.days == 0 ? 0 : sum / w.days;
        if (previousWeek != null && previousWeek.size() >= 3) w.prevAvgMs = average(previousWeek);
        return w;
    }

    // ---------------------------------------------------------------- achievements

    static final class Badge {
        final String id, emoji, name, desc;
        Badge(String id, String emoji, String name, String desc) { this.id = id; this.emoji = emoji; this.name = name; this.desc = desc; }
    }

    static final Map<String, Badge> BADGES = new LinkedHashMap<>();
    static {
        add("day_one", "🌱", "Day one", "Turned on the guilt");
        add("under_goal", "✅", "Under goal", "Finished a day under your goal");
        add("streak_3", "🔥", "3-day streak", "Three days in a row under goal");
        add("streak_7", "⚡", "7-day streak", "A full week under goal");
        add("streak_30", "👑", "30-day streak", "A month under goal. Who are you?");
        add("zero_hour", "🧘", "Zero-hour day", "A whole day under 1 hour");
        add("put_it_down", "📵", "Put it down", "Won a phone-down challenge");
        add("monk_mode", "🪷", "Monk mode", "Won a 1-hour challenge");
        add("gatekeeper", "🚪", "Gatekeeper", "Said \"Nah, I'm out\" 10 times");
        add("early_bird", "🐦", "Early bird", "No phone before 9 am");
        add("weekend_warrior", "🏖️", "Weekend warrior", "A whole weekend under goal");
        add("roasted_proud", "📸", "Roasted & proud", "Shared your roast card");
    }

    private static void add(String id, String e, String n, String d) { BADGES.put(id, new Badge(id, e, n, d)); }

    /** Everything the achievement checks look at. */
    static final class Progress {
        boolean enabled;
        long goalMs;
        int streak;              // finished days in a row under goal
        Long yesterdayMs;        // null if unknown
        int wins;
        boolean wonHour;         // ever won a 60-minute challenge
        int gateLeaves;
        int hourNow;
        int unlocksToday;
        long firstUnlockHour = -1; // hour of today's first unlock, -1 if none recorded
        Long lastSatMs, lastSunMs; // the most recent finished weekend
        boolean shared;
    }

    /** Badges earned now that aren't in {@code have}, in display order. */
    static List<String> newlyEarned(Progress p, Set<String> have) {
        List<String> out = new ArrayList<>();
        check(out, have, "day_one", p.enabled);
        boolean yUnder = p.yesterdayMs != null && (p.goalMs > 0 ? p.yesterdayMs <= p.goalMs : p.yesterdayMs < HOUR);
        check(out, have, "under_goal", yUnder || p.streak >= 1);
        check(out, have, "streak_3", p.streak >= 3);
        check(out, have, "streak_7", p.streak >= 7);
        check(out, have, "streak_30", p.streak >= 30);
        check(out, have, "zero_hour", p.yesterdayMs != null && p.yesterdayMs < HOUR);
        check(out, have, "put_it_down", p.wins >= 1);
        check(out, have, "monk_mode", p.wonHour);
        check(out, have, "gatekeeper", p.gateLeaves >= 10);
        check(out, have, "early_bird", p.hourNow >= 9 && p.unlocksToday > 0 && p.firstUnlockHour >= 9);
        boolean weekend = p.lastSatMs != null && p.lastSunMs != null && p.goalMs > 0
                && p.lastSatMs <= p.goalMs && p.lastSunMs <= p.goalMs;
        check(out, have, "weekend_warrior", weekend);
        check(out, have, "roasted_proud", p.shared);
        return out;
    }

    private static void check(List<String> out, Set<String> have, String id, boolean earned) {
        if (earned && !have.contains(id)) out.add(id);
    }
}
