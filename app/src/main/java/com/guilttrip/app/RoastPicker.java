package com.guilttrip.app;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Random;

/**
 * Decides which roast to show. Plain Java so it can be tested off the phone.
 *
 *  - A new line is picked every rotation period (default 1 minute), or straight away
 *    when something important changes: level, tone, language, a doomscroll milestone,
 *    an app going over its limit, or a phone-down challenge event.
 *  - Lines are chosen at random from several pools (level lines, doomscroll, app limits,
 *    app roasts, late night, unlocks, real-world equivalents, streaks), weighted, and the
 *    last 40 shown are skipped so repeats are rare.
 *  - The chosen line is kept as a template, so the numbers in it stay live.
 */
final class RoastPicker {

    /** Everything a roast can talk about. */
    static final class Facts {
        long totalMs, goalMs;
        int unlocks;
        String appLabel, appKey;      // most-used app today (may be null)
        long appMs;
        int streakBefore;             // days in a row under goal, not counting today
        int hour;                     // 0-23, local time
        int tone;                     // 0 gentle .. 3 pro max
        // v0.4
        String curLabel, curKey;      // app on screen right now (may be null)
        long sessionMs;               // how long it has been open nonstop
        long curAppMs;                // its time today
        long curLimitMs;              // its daily limit (0 = none)
        String challenge;             // null, "armed", "fail" or "win"
        long challengeLenMs, challengeLastedMs;
        // v0.5
        boolean bedtime;              // inside the bedtime window right now
        long penaltyMs;               // bedtime minutes count double: this is the extra
        // v0.7
        int friends;                  // friends added (0 when Friends is off)
    }

    /** The time the level is judged on: real time plus the bedtime penalty. */
    static long guiltMs(Facts f) { return f.totalMs + f.penaltyMs; }

    /** Nonstop time on one app before the doomscroll roasts start. */
    static final long DOOM_MS = 20 * 60_000L;

    private static final int RECENT = 40;
    private static final long MIN = 60_000L;

    private final Random rnd;
    private final Deque<String> recent = new ArrayDeque<>();
    private String template;
    private String stateKey;
    private long slot = -1;

    RoastPicker(Random rnd) { this.rnd = rnd; }

    static int tier(long totalMs, long goalMs) {
        if (goalMs <= 0) {
            // Zero goal: levels follow the actual time on screen.
            long m = totalMs / MIN;
            if (m < 15) return 0;
            if (m < 45) return 1;
            if (m < 90) return 2;
            if (m < 180) return 3;
            return 4;
        }
        double r = (double) totalMs / goalMs;
        if (r < 0.5) return 0;
        if (r < 1.0) return 1;
        if (r < 1.5) return 2;
        if (r < 2.0) return 3;
        return 4;
    }

    static boolean dooming(Facts f) { return f.curLabel != null && f.sessionMs >= DOOM_MS; }

    static boolean overLimit(Facts f) { return f.curLabel != null && f.curLimitMs > 0 && f.curAppMs > f.curLimitMs; }

    /** The line to show right now. */
    String current(RoastBook book, String lang, Facts f, long nowMs, long rotateMs) {
        int tier = tier(guiltMs(f), f.goalMs);
        // A new doomscroll milestone every 10 minutes, a limit crossing or a challenge
        // event changes the key, so the pill reacts immediately.
        long doom = dooming(f) ? f.sessionMs / (10 * MIN) : -1;
        String key = lang + "|" + f.tone + "|" + tier + "|" + doom + "|" + overLimit(f) + "|" + f.challenge
                + "|" + (dooming(f) || overLimit(f) ? f.curLabel : "") + "|" + f.bedtime;
        long s = nowMs / Math.max(10_000L, rotateMs);
        if (template == null || !key.equals(stateKey) || s != slot || !valid(template, f)) {
            template = pick(book, f, tier);
            stateKey = key;
            slot = s;
        }
        return render(template, f);
    }

    /** Forces a fresh line next time (e.g. after a settings change). */
    void reset() { template = null; }

    private String pick(RoastBook book, Facts f, int tier) {
        boolean mild = f.tone <= 1;
        List<List<String>> pools = new ArrayList<>();
        List<Integer> weights = new ArrayList<>();

        // A phone-down challenge event takes over the pill until it expires.
        if (f.challenge != null) {
            add(pools, weights, book.extra("challenge_" + f.challenge, mild), 1, f);
            if (!pools.isEmpty()) return choose(pools.get(0));
        }

        if (f.totalMs < MIN) add(pools, weights, book.extra("clean", mild), 6, f); // nothing used yet today
        if (f.goalMs <= 0) add(pools, weights, book.zero(tier, mild), 6, f);
        else add(pools, weights, book.tier(f.tone, tier), 6, f);
        if (dooming(f)) {
            if (f.curKey != null) add(pools, weights, book.doomApp(f.curKey, mild), 9, f);
            add(pools, weights, book.extra("doom", mild), 9, f);
        }
        if (overLimit(f)) add(pools, weights, book.extra("limit", mild), 12, f);
        if (f.appKey != null && f.appMs >= 20 * MIN && tier >= 1) {
            add(pools, weights, book.app(f.appKey, mild), 3, f);
        }
        if (f.unlocks >= 30) add(pools, weights, book.extra("unlocks", mild), 2, f);
        if (f.friends > 0 && f.totalMs >= MIN) add(pools, weights, book.extra("social", mild), 2, f);
        if (f.totalMs >= 60 * MIN) add(pools, weights, book.extra("equiv", mild), 2, f);
        if (f.bedtime) add(pools, weights, book.extra("bedtime", mild), 10, f);
        else if (f.hour >= 23 || f.hour < 5) add(pools, weights, book.extra("night", mild), 4, f);
        else if (f.hour < 9) add(pools, weights, book.extra("morning", mild), 3, f);
        if (f.streakBefore >= 2) {
            if (f.totalMs <= f.goalMs) add(pools, weights, book.extra("streak", mild), 2, f);
            else add(pools, weights, book.extra("streak_broken", mild), 3, f);
        }
        if (pools.isEmpty()) return "%t";

        int sum = 0;
        for (int w : weights) sum += w;
        int r = rnd.nextInt(sum);
        int i = 0;
        while (r >= weights.get(i)) { r -= weights.get(i); i++; }
        return choose(pools.get(i));
    }

    private String choose(List<String> pool) {
        List<String> fresh = new ArrayList<>();
        for (String line : pool) if (!recent.contains(line)) fresh.add(line);
        if (fresh.isEmpty()) {
            for (String line : pool) if (!line.equals(template)) fresh.add(line);
        }
        if (fresh.isEmpty()) fresh = pool;
        String chosen = fresh.get(rnd.nextInt(fresh.size()));
        recent.addLast(chosen);
        while (recent.size() > RECENT) recent.removeFirst();
        return chosen;
    }

    private static void add(List<List<String>> pools, List<Integer> weights, List<String> lines, int w, Facts f) {
        List<String> ok = new ArrayList<>();
        for (String l : lines) if (valid(l, f)) ok.add(l);
        if (!ok.isEmpty()) {
            pools.add(ok);
            weights.add(w);
        }
    }

    /** A line can only be used if every number/name it mentions makes sense right now. */
    static boolean valid(String l, Facts f) {
        if (l.contains("%t") && f.totalMs < MIN) return false; // never show "0m"
        if (l.contains("%a") && f.appLabel == null) return false;
        if (l.contains("%d") && (f.appLabel == null || f.appMs < MIN)) return false;
        if (l.contains("%u") && f.unlocks <= 0) return false;
        if (l.contains("%o") && (f.totalMs <= f.goalMs || f.goalMs <= 0)) return false;
        if (l.contains("%g") && f.goalMs <= 0) return false;
        if (l.contains("%s") && f.streakBefore < 2) return false;
        if (l.contains("%M") && movies(f) < 1) return false;
        if (l.contains("%E") && episodes(f) < 1) return false;
        if (l.contains("%K") && km(f) < 1) return false;
        if (l.contains("%P") && pages(f) < 10) return false;
        if (l.contains("%c") && f.curLabel == null) return false;
        if (l.contains("%n") && f.sessionMs < MIN) return false;
        if ((l.contains("%x") || l.contains("%l")) && f.curLimitMs <= 0) return false;
        if (l.contains("%h") && f.challengeLenMs < MIN) return false;
        if (l.contains("%w") && f.challengeLastedMs < 0) return false;
        if (l.contains("%F") && f.friends < 2) return false;  // "your 1 friends" reads badly
        return true;
    }

    static long movies(Facts f) { return f.totalMs / (150 * MIN); }   // 2.5 h each
    static long episodes(Facts f) { return f.totalMs / (45 * MIN); }
    static long km(Facts f) { return f.totalMs / (12 * MIN); }        // walking 5 km/h
    static long pages(Facts f) { return f.totalMs / (2 * MIN); }      // 30 pages an hour

    static String render(String t, Facts f) {
        return t.replace("%t", fmt(f.totalMs))
                .replace("%o", fmt(f.totalMs - f.goalMs))
                .replace("%g", fmt(f.goalMs))
                .replace("%d", fmt(f.appMs))
                .replace("%u", Integer.toString(f.unlocks))
                .replace("%s", Integer.toString(f.streakBefore))
                .replace("%M", Long.toString(movies(f)))
                .replace("%E", Long.toString(episodes(f)))
                .replace("%K", Long.toString(km(f)))
                .replace("%P", Long.toString(pages(f)))
                .replace("%n", fmt(f.sessionMs))
                .replace("%x", fmt(f.curAppMs))
                .replace("%l", fmt(f.curLimitMs))
                .replace("%h", fmt(f.challengeLenMs))
                .replace("%w", fmtShort(f.challengeLastedMs))
                .replace("%F", Integer.toString(f.friends))
                // app names last, so a name can never be mistaken for a placeholder
                .replace("%a", f.appLabel == null ? "" : f.appLabel)
                .replace("%c", f.curLabel == null ? "" : f.curLabel);
    }

    /** Picks a dinner line whose placeholders can all be filled. %N name, %w lasted, %S stake. */
    static String dinnerLine(List<String> lines, String name, String lasted, String stake, Random rnd) {
        List<String> ok = new ArrayList<>();
        boolean hasName = name != null && !name.isEmpty(), hasLasted = lasted != null && !lasted.isEmpty(),
                hasStake = stake != null && !stake.isEmpty();
        for (String l : lines) {
            if (l.contains("%N") && !hasName) continue;
            if (l.contains("%w") && !hasLasted) continue;
            if (l.contains("%S") && !hasStake) continue;
            ok.add(l);
        }
        if (ok.isEmpty()) return "";
        String t = ok.get(rnd.nextInt(ok.size()));
        // the stake is typed by a person: replace it last so it can't be read as a placeholder
        return t.replace("%w", hasLasted ? lasted : "").replace("%N", hasName ? name : "")
                .replace("%S", hasStake ? lowerFirst(stake) : "");
    }

    /** "Pays the bill" reads better mid-sentence as "pays the bill". */
    static String lowerFirst(String s) {
        if (s.length() < 2 || !Character.isUpperCase(s.charAt(0)) || Character.isUpperCase(s.charAt(1))) return s;
        return Character.toLowerCase(s.charAt(0)) + s.substring(1);
    }

    /** A Friends-screen line with %N replaced by a nickname. */
    static String friendLine(String template, String name) {
        return template.replace("%N", name == null || name.isEmpty() ? "Your friend" : name);
    }

    static String fmt(long ms) {
        long mins = Math.max(0, ms) / 60_000L;
        long h = mins / 60, m = mins % 60;
        if (h == 0) return m + "m";
        if (m == 0) return h + "h";
        return h + "h " + m + "m";
    }

    /** Like fmt, but shows seconds under a minute ("40s") for quick challenge fails. */
    static String fmtShort(long ms) {
        if (ms < MIN) return Math.max(0, ms / 1000) + "s";
        return fmt(ms);
    }

    // ---- v0.5: morning recap, weekly report, achievements ----

    /** Yesterday in one line. %y = yesterday's total, %b = its top app (lines with %b need one). */
    static String recap(RoastBook book, int tone, long yesterdayMs, String yesterdayApp, Random rnd) {
        List<String> ok = new ArrayList<>();
        for (String l : book.extra("recap", tone <= 1)) {
            if (l.contains("%b") && yesterdayApp == null) continue;
            ok.add(l);
        }
        if (ok.isEmpty()) return fmt(yesterdayMs);
        return ok.get(rnd.nextInt(ok.size()))
                .replace("%y", fmt(yesterdayMs))
                .replace("%b", yesterdayApp == null ? "" : yesterdayApp);
    }

    /** Returns {title, line, summary} for the weekly report card. */
    static String[] weekly(RoastBook book, Habits.Week w, long goalMs, String topApp, Random rnd) {
        String g = grade(w.avgMs, goalMs);
        List<String> lines = book.weekly.getOrDefault(g, new ArrayList<>());
        String line = lines.isEmpty() ? "" : lines.get(rnd.nextInt(lines.size()));
        String summary = (topApp != null ? book.weeklySummary : book.weeklySummaryNoApp)
                .replace("%t", fmt(w.avgMs))
                .replace("%B", w.bestDay == null ? "-" : w.bestDay)
                .replace("%W", w.worstDay == null ? "-" : w.worstDay)
                .replace("%a", topApp == null ? "" : topApp);
        if (w.prevAvgMs >= 0) {
            long diff = w.avgMs - w.prevAvgMs;
            summary += Math.abs(diff) < MIN ? "  ·  = last week"
                    : (diff < 0 ? "  ·  ↓ " : "  ·  ↑ ") + fmt(Math.abs(diff)) + " vs last week";
        }
        return new String[]{book.weeklyTitle.replace("%G", g), line.replace("%t", fmt(w.avgMs)), summary};
    }

    /** A line to go with a new achievement. %A = its name. */
    static String achievement(RoastBook book, int tone, String name, Random rnd) {
        List<String> l = book.extra("achievement", tone <= 1);
        return l.isEmpty() ? name : l.get(rnd.nextInt(l.size())).replace("%A", name);
    }

    // ---- "Are you sure?" screen ----

    /** Returns {title, line} for the gate shown before opening a watched app. */
    static String[] gate(RoastBook book, Facts f, Random rnd) {
        String title;
        if (overLimit(f)) title = book.gateTitleLimit;
        else if (f.goalMs <= 0) title = book.gateTitleZero;
        else title = book.gateTitleGoal;
        List<String> ok = new ArrayList<>();
        for (String l : book.extra("gate", f.tone <= 1)) if (valid(l, f)) ok.add(l);
        String line = ok.isEmpty() ? "" : ok.get(rnd.nextInt(ok.size()));
        return new String[]{render(title, f), render(line, f)};
    }

    // ---- nightly report card ----

    static String grade(long totalMs, long goalMs) {
        if (goalMs <= 0) {
            long m = totalMs / MIN;
            if (m <= 30) return "A";
            if (m <= 60) return "B";
            if (m <= 120) return "C";
            if (m <= 180) return "D";
            return "F";
        }
        double r = (double) totalMs / goalMs;
        if (r <= 0.75) return "A";
        if (r <= 1.0) return "B";
        if (r <= 1.25) return "C";
        if (r <= 1.5) return "D";
        return "F";
    }

    /** Returns {title, line, summary}. */
    static String[] report(RoastBook book, Facts f, Random rnd) {
        String g = grade(f.totalMs, f.goalMs);
        List<String> lines = book.report.getOrDefault(g, new ArrayList<>());
        String line = lines.isEmpty() ? "" : lines.get(rnd.nextInt(lines.size()));
        String summary = f.appLabel != null ? book.reportSummary : book.reportSummaryNoApp;
        return new String[]{
                book.reportTitle.replace("%G", g),
                render(line, f),
                render(summary, f)
        };
    }
}
