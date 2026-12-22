package com.guilttrip.app;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Android side of the roasts: loads the language files and gathers today's facts. */
public final class Guilt {

    public static final String[] TONE_NAMES = {"Gentle", "Honest", "Savage", "Pro Max"};
    public static final String[] LANG_CODES = {"en", "te", "hi"};
    public static final String[] LANG_NAMES = {"English", "Tenglish", "Hinglish"};

    /** Pill colours, from "fine" to "way over". */
    public static final int[] TIER_COLORS = {
            0xFF1B5E20, // under half the goal: green
            0xFF8D6E00, // getting there: amber
            0xFFD84315, // over goal: orange
            0xFFC62828, // 1.5x goal: red
            0xFF6A1B9A  // 2x goal or more: purple
    };

    private static final Map<String, RoastBook> books = new HashMap<>();
    private static final RoastPicker picker = new RoastPicker(new Random());

    private Guilt() {}

    /** "2h 30m", or "zero" for a zero goal. */
    public static String goalText(long goalMs) {
        return goalMs <= 0 ? "zero" : ScreenTime.format(goalMs);
    }

    /** The level for today's numbers, including the bedtime penalty. */
    public static int tier(Context ctx, ScreenTime.Result r) {
        long goal = Prefs.goalMinutes(ctx) * 60_000L;
        long extra = 0;
        if (Prefs.bedtimeOn(ctx)) extra = Habits.bedtimePenalty(r.hours, Prefs.bedtimeStart(ctx), Prefs.bedtimeWake(ctx));
        return RoastPicker.tier(r.totalMs + extra, goal);
    }

    public static long bedtimePenalty(Context ctx, ScreenTime.Result r) {
        if (!Prefs.bedtimeOn(ctx)) return 0;
        return Habits.bedtimePenalty(r.hours, Prefs.bedtimeStart(ctx), Prefs.bedtimeWake(ctx));
    }

    public static RoastBook bookFor(Context ctx) { return book(ctx, Prefs.lang(ctx)); }

    public static int tier(long totalMs, long goalMs) {
        return RoastPicker.tier(totalMs, goalMs);
    }

    /** The roast to show right now (changes every rotation period). */
    public static synchronized String message(Context ctx, ScreenTime.Result r) {
        String lang = Prefs.lang(ctx);
        RoastPicker.Facts f = facts(ctx, r);
        return picker.current(book(ctx, lang), lang, f, System.currentTimeMillis(),
                Prefs.rotateSec(ctx) * 1000L);
    }

    /** Pick a new line on the next call, e.g. after the user changes language or tone. */
    public static synchronized void reshuffle() { picker.reset(); }

    /** A win/fail line for the challenge notification (only needs the challenge numbers). */
    public static synchronized String challengeLine(Context ctx, String event) {
        RoastPicker.Facts f = new RoastPicker.Facts();
        f.tone = Prefs.tone(ctx);
        f.challenge = event;
        f.challengeLenMs = Prefs.challengeLenMs(ctx);
        f.challengeLastedMs = Prefs.challengeLasted(ctx);
        f.totalMs = 60_000L;
        java.util.List<String> ok = new java.util.ArrayList<>();
        for (String l : book(ctx, Prefs.lang(ctx)).extra("challenge_" + event, f.tone <= 1)) {
            if (RoastPicker.valid(l, f)) ok.add(l);
        }
        return ok.isEmpty() ? "" : RoastPicker.render(ok.get(new Random().nextInt(ok.size())), f);
    }

    /** {title, line} for the "Are you sure?" screen. */
    public static synchronized String[] gate(Context ctx, ScreenTime.Result r) {
        return RoastPicker.gate(book(ctx, Prefs.lang(ctx)), facts(ctx, r), new Random());
    }

    /** A caption to go with a shared roast card. */
    public static String shareText(Context ctx) {
        java.util.List<String> l = book(ctx, Prefs.lang(ctx)).shareText;
        return l.isEmpty() ? "My phone just roasted me" : l.get(new Random().nextInt(l.size()));
    }

    /** {title, line, summary} for the nightly report card. */
    public static synchronized String[] report(Context ctx, ScreenTime.Result r) {
        return RoastPicker.report(book(ctx, Prefs.lang(ctx)), facts(ctx, r), new Random());
    }

    static RoastPicker.Facts facts(Context ctx, ScreenTime.Result r) {
        RoastPicker.Facts f = new RoastPicker.Facts();
        f.totalMs = r.totalMs;
        f.goalMs = Prefs.goalMinutes(ctx) * 60_000L;
        f.unlocks = r.unlocks;
        f.appLabel = r.topAppLabel;
        f.appKey = r.topAppKey;
        f.appMs = r.topAppMs;
        f.streakBefore = ScreenTime.streakBeforeToday(ctx, f.goalMs);
        f.hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        f.tone = Prefs.tone(ctx);
        // v0.4: the app on screen, its limit, and any challenge event
        f.curLabel = r.curLabel;
        f.curKey = r.curKey;
        f.sessionMs = r.sessionMs;
        f.curAppMs = r.curAppMs;
        if (r.curPkg != null) {
            Integer lim = Prefs.appLimits(ctx).get(r.curPkg);
            f.curLimitMs = lim == null ? 0 : lim * 60_000L;
        }
        f.challenge = Challenge.pillEvent(ctx);
        // v0.5: bedtime counts double
        if (Prefs.bedtimeOn(ctx)) {
            int bs = Prefs.bedtimeStart(ctx), bw = Prefs.bedtimeWake(ctx);
            f.bedtime = Habits.inWindow(bs, bw, f.hour);
            f.penaltyMs = Habits.bedtimePenalty(r.hours, bs, bw);
        }
        f.challengeLenMs = Prefs.challengeLenMs(ctx);
        f.challengeLastedMs = Prefs.challengeLasted(ctx);
        // v0.7: friends (only counted while Friends is on)
        f.friends = Prefs.onlineOn(ctx) ? Prefs.friendCount(ctx) : 0;
        return f;
    }

    /** A dinner-challenge line. %N name, %w how long they lasted, %S the stake. Nulls skip lines that need them. */
    public static synchronized String dinnerLine(Context ctx, String key, String name, String lasted, String stake) {
        java.util.List<String> l = book(ctx, Prefs.lang(ctx)).extra(key, Prefs.tone(ctx) <= 1);
        return RoastPicker.dinnerLine(l, name, lasted, stake, new Random());
    }

    /** A line for the Friends screen: "friends_empty", or "friend_added" with %N = their nickname. */
    public static synchronized String friendLine(Context ctx, String key, String name) {
        java.util.List<String> l = book(ctx, Prefs.lang(ctx)).extra(key, Prefs.tone(ctx) <= 1);
        if (l.isEmpty()) return "";
        return RoastPicker.friendLine(l.get(new Random().nextInt(l.size())), name);
    }

    // ---- loading assets/roasts/<lang>.json ----

    static RoastBook book(Context ctx, String lang) {
        RoastBook b = books.get(lang);
        if (b != null) return b;
        try (InputStream in = ctx.getAssets().open("roasts/" + lang + ".json")) {
            byte[] bytes = new byte[in.available()];
            int off = 0, n;
            while (off < bytes.length && (n = in.read(bytes, off, bytes.length - off)) > 0) off += n;
            b = parse(new JSONObject(new String(bytes, 0, off, StandardCharsets.UTF_8)));
        } catch (Exception e) {
            if (!"en".equals(lang)) return book(ctx, "en");
            b = new RoastBook();
        }
        books.put(lang, b);
        return b;
    }

    private static RoastBook parse(JSONObject o) throws Exception {
        RoastBook b = new RoastBook();
        JSONObject tiers = o.getJSONObject("tiers");
        for (String tone : RoastBook.TONES) {
            JSONArray arr = tiers.getJSONArray(tone);
            List<List<String>> levels = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) levels.add(strings(arr.getJSONArray(i)));
            b.tiers.put(tone, levels);
        }
        JSONArray zero = o.optJSONArray("zero");
        if (zero != null) {
            for (int i = 0; i < zero.length(); i++) b.zero.add(mildHarsh(zero.getJSONObject(i)));
        }
        JSONObject apps = o.getJSONObject("apps");
        for (Iterator<String> it = apps.keys(); it.hasNext(); ) {
            String k = it.next();
            b.apps.put(k, mildHarsh(apps.getJSONObject(k)));
        }
        for (String k : new String[]{"clean", "night", "morning", "unlocks", "equiv", "streak", "streak_broken",
                "doom", "limit", "challenge_armed", "challenge_fail", "challenge_win", "gate",
                "bedtime", "recap", "achievement", "social", "friends_empty", "friend_added", "nudge", "friend_goal", "board_last", "board_me_last",
                "weekly_board", "dinner_lost", "dinner_you_lost", "dinner_win"}) {
            if (o.has(k)) b.extras.put(k, mildHarsh(o.getJSONObject(k)));
        }
        JSONObject doomApps = o.optJSONObject("doom_apps");
        if (doomApps != null) {
            for (Iterator<String> it = doomApps.keys(); it.hasNext(); ) {
                String k = it.next();
                b.doomApps.put(k, mildHarsh(doomApps.getJSONObject(k)));
            }
        }
        b.gateTitleGoal = o.optString("gate_title_goal", b.gateTitleGoal);
        b.gateTitleZero = o.optString("gate_title_zero", b.gateTitleZero);
        b.gateTitleLimit = o.optString("gate_title_limit", b.gateTitleLimit);
        JSONArray share = o.optJSONArray("share_text");
        if (share != null) b.shareText.addAll(strings(share));
        JSONObject weekly = o.optJSONObject("weekly");
        if (weekly != null) {
            for (Iterator<String> it = weekly.keys(); it.hasNext(); ) {
                String g = it.next();
                b.weekly.put(g, strings(weekly.getJSONArray(g)));
            }
        }
        b.weeklyTitle = o.optString("weekly_title", b.weeklyTitle);
        b.weeklySummary = o.optString("weekly_summary", b.weeklySummary);
        b.weeklySummaryNoApp = o.optString("weekly_summary_noapp", b.weeklySummaryNoApp);
        JSONObject rep = o.getJSONObject("report");
        for (Iterator<String> it = rep.keys(); it.hasNext(); ) {
            String g = it.next();
            b.report.put(g, strings(rep.getJSONArray(g)));
        }
        b.reportTitle = o.optString("report_title", b.reportTitle);
        b.reportSummary = o.optString("report_summary", b.reportSummary);
        b.reportSummaryNoApp = o.optString("report_summary_noapp", b.reportSummaryNoApp);
        return b;
    }

    private static Map<String, List<String>> mildHarsh(JSONObject o) throws Exception {
        Map<String, List<String>> m = new HashMap<>();
        m.put("mild", o.has("mild") ? strings(o.getJSONArray("mild")) : new ArrayList<>());
        m.put("harsh", o.has("harsh") ? strings(o.getJSONArray("harsh")) : new ArrayList<>());
        return m;
    }

    private static List<String> strings(JSONArray a) throws Exception {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < a.length(); i++) out.add(a.getString(i));
        return out;
    }
}
