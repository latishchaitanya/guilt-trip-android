package com.guilttrip.app;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class Prefs {
    private static final String FILE = "guilt";
    private Prefs() {}

    private static SharedPreferences p(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static int goalMinutes(Context c) { return p(c).getInt("goal", 120); }
    public static void setGoalMinutes(Context c, int v) { p(c).edit().putInt("goal", v).apply(); }

    /** 0 Gentle, 1 Honest, 2 Savage, 3 Pro Max */
    public static int tone(Context c) { return p(c).getInt("tone", 1); }
    public static void setTone(Context c, int v) { p(c).edit().putInt("tone", v).apply(); }

    /** "en", "te" (Tenglish) or "hi" (Hinglish) */
    public static String lang(Context c) { return p(c).getString("lang", "en"); }
    public static void setLang(Context c, String v) { p(c).edit().putString("lang", v).apply(); }

    /** How often the roast changes, in seconds. */
    public static int rotateSec(Context c) { return p(c).getInt("rotate", 60); }
    public static void setRotateSec(Context c, int v) { p(c).edit().putInt("rotate", v).apply(); }

    public static boolean onlyOverGoal(Context c) { return p(c).getBoolean("only_over", false); }
    public static void setOnlyOverGoal(Context c, boolean v) { p(c).edit().putBoolean("only_over", v).apply(); }

    public static boolean setupDone(Context c) { return p(c).getBoolean("setup_done", false); }
    public static void setSetupDone(Context c, boolean v) { p(c).edit().putBoolean("setup_done", v).apply(); }

    public static boolean enabled(Context c) { return p(c).getBoolean("enabled", false); }
    public static void setEnabled(Context c, boolean v) { p(c).edit().putBoolean("enabled", v).apply(); }

    // ---- allow-list: apps whose time doesn't count ----

    /** Common "useful" apps, pre-ticked the first time: calls, maps, music, payments. */
    static final String[] DEFAULT_ALLOWED = {
            "com.google.android.dialer", "com.samsung.android.dialer", "com.android.dialer",
            "com.google.android.apps.maps",
            "com.amazon.mp3", "com.spotify.music", "com.jio.media.jiobeats",
            "com.google.android.apps.youtube.music", "com.gaana", "com.bsbportal.music",
            "com.google.android.apps.nbu.paisa.user", "com.phonepe.app", "net.one97.paytm",
            "in.org.npci.upiapp", "com.google.android.deskclock", "com.android.camera",
            "com.google.android.GoogleCamera", "com.sec.android.app.camera"
    };

    public static Set<String> allowList(Context c) {
        SharedPreferences sp = p(c);
        if (!sp.contains("allow")) {
            Set<String> d = new HashSet<>(Arrays.asList(DEFAULT_ALLOWED));
            sp.edit().putStringSet("allow", d).apply();
            return d;
        }
        return new HashSet<>(sp.getStringSet("allow", new HashSet<>()));
    }

    public static void setAllowList(Context c, Set<String> v) {
        p(c).edit().putStringSet("allow", new HashSet<>(v)).apply();
    }

    // ---- v0.4: escalation and the "Are you sure?" screen ----

    public static boolean gateEnabled(Context c) { return p(c).getBoolean("gate", true); }
    public static void setGateEnabled(Context c, boolean v) { p(c).edit().putBoolean("gate", v).apply(); }

    public static boolean vibrateEnabled(Context c) { return p(c).getBoolean("vibrate", true); }
    public static void setVibrateEnabled(Context c, boolean v) { p(c).edit().putBoolean("vibrate", v).apply(); }

    public static boolean pulseEnabled(Context c) { return p(c).getBoolean("pulse", true); }
    public static void setPulseEnabled(Context c, boolean v) { p(c).edit().putBoolean("pulse", v).apply(); }

    /** Highest level we've already buzzed for today, so each crossing vibrates only once. */
    public static int buzzedLevel(Context c, long day) {
        return p(c).getLong("buzz_day", 0) == day ? p(c).getInt("buzz_level", -1) : -1;
    }
    public static void setBuzzedLevel(Context c, long day, int level) {
        p(c).edit().putLong("buzz_day", day).putInt("buzz_level", level).apply();
    }

    // ---- v0.4: per-app limits (package -> minutes per day) ----

    public static Map<String, Integer> appLimits(Context c) {
        Map<String, Integer> out = new HashMap<>();
        for (String e : p(c).getStringSet("limits", new HashSet<>())) {
            int i = e.lastIndexOf('=');
            if (i <= 0) continue;
            try { out.put(e.substring(0, i), Integer.parseInt(e.substring(i + 1))); } catch (NumberFormatException ignored) {}
        }
        return out;
    }

    public static void setAppLimit(Context c, String pkg, int minutes) {
        Map<String, Integer> m = appLimits(c);
        if (minutes <= 0) m.remove(pkg); else m.put(pkg, minutes);
        Set<String> out = new HashSet<>();
        for (Map.Entry<String, Integer> e : m.entrySet()) out.add(e.getKey() + "=" + e.getValue());
        p(c).edit().putStringSet("limits", out).apply();
    }

    // ---- v0.4: phone-down challenge ----

    /** "none", "armed" (waiting for the screen to lock) or "running". */
    public static String challengeState(Context c) { return p(c).getString("ch_state", "none"); }
    public static long challengeLenMs(Context c) { return p(c).getLong("ch_len", 30 * 60_000L); }
    public static long challengeStart(Context c) { return p(c).getLong("ch_start", 0); }
    public static int challengeWins(Context c) { return p(c).getInt("ch_wins", 0); }
    public static int challengeLosses(Context c) { return p(c).getInt("ch_losses", 0); }
    /** Last result: "win" or "fail", when it happened and how long it lasted. */
    public static String challengeResult(Context c) { return p(c).getString("ch_result", null); }
    public static long challengeResultAt(Context c) { return p(c).getLong("ch_result_at", 0); }
    public static long challengeLasted(Context c) { return p(c).getLong("ch_lasted", 0); }

    public static void armChallenge(Context c, long lenMs) {
        p(c).edit().putString("ch_state", "armed").putLong("ch_len", lenMs).putLong("ch_start", 0).apply();
    }
    public static void startChallenge(Context c, long now) {
        p(c).edit().putString("ch_state", "running").putLong("ch_start", now).apply();
    }
    public static void cancelChallenge(Context c) {
        p(c).edit().putString("ch_state", "none").apply();
    }
    public static void finishChallenge(Context c, boolean won, long now, long lasted) {
        SharedPreferences.Editor e = p(c).edit()
                .putString("ch_state", "none")
                .putString("ch_result", won ? "win" : "fail")
                .putLong("ch_result_at", now)
                .putLong("ch_lasted", lasted);
        if (won) e.putInt("ch_wins", challengeWins(c) + 1);
        else e.putInt("ch_losses", challengeLosses(c) + 1);
        e.apply();
    }

    // ---- v0.5: bedtime, quiet hours, out loud ----

    public static boolean bedtimeOn(Context c) { return p(c).getBoolean("bed_on", false); }
    public static int bedtimeStart(Context c) { return p(c).getInt("bed_start", 23); }
    public static int bedtimeWake(Context c) { return p(c).getInt("bed_wake", 6); }
    public static void setBedtime(Context c, boolean on, int start, int wake) {
        p(c).edit().putBoolean("bed_on", on).putInt("bed_start", start).putInt("bed_wake", wake).apply();
    }

    public static boolean quietOn(Context c) { return p(c).getBoolean("quiet_on", false); }
    public static int quietStart(Context c) { return p(c).getInt("quiet_start", 10); }
    public static int quietEnd(Context c) { return p(c).getInt("quiet_end", 13); }
    public static boolean quietWeekdaysOnly(Context c) { return p(c).getBoolean("quiet_weekdays", true); }
    public static void setQuiet(Context c, boolean on, int start, int end, boolean weekdaysOnly) {
        p(c).edit().putBoolean("quiet_on", on).putInt("quiet_start", start).putInt("quiet_end", end)
                .putBoolean("quiet_weekdays", weekdaysOnly).apply();
    }

    public static boolean speakOn(Context c) { return p(c).getBoolean("speak", false); }
    public static void setSpeakOn(Context c, boolean v) { p(c).edit().putBoolean("speak", v).apply(); }

    // ---- v0.5: goal coach, morning recap, weekly report ----

    /** The coach card stays hidden until this time after "Not now". */
    public static long coachSnoozedUntil(Context c) { return p(c).getLong("coach_snooze", 0); }
    public static void snoozeCoach(Context c, long until) { p(c).edit().putLong("coach_snooze", until).apply(); }

    public static long recapDay(Context c) { return p(c).getLong("recap_day", 0); }
    public static void setRecapDay(Context c, long day) { p(c).edit().putLong("recap_day", day).apply(); }

    public static long weeklyDay(Context c) { return p(c).getLong("weekly_day", 0); }
    public static void setWeeklyDay(Context c, long day) { p(c).edit().putLong("weekly_day", day).apply(); }

    // ---- v0.5: achievements ----

    /** Earned badges: id -> when. */
    public static Map<String, Long> achievements(Context c) {
        Map<String, Long> out = new HashMap<>();
        for (String e : p(c).getStringSet("ach", new HashSet<>())) {
            int i = e.lastIndexOf('=');
            if (i <= 0) continue;
            try { out.put(e.substring(0, i), Long.parseLong(e.substring(i + 1))); } catch (NumberFormatException ignored) {}
        }
        return out;
    }

    public static void addAchievement(Context c, String id, long when) {
        Set<String> s = new HashSet<>(p(c).getStringSet("ach", new HashSet<>()));
        s.add(id + "=" + when);
        p(c).edit().putStringSet("ach", s).apply();
    }

    public static int gateLeaves(Context c) { return p(c).getInt("gate_leaves", 0); }
    public static void addGateLeave(Context c) { p(c).edit().putInt("gate_leaves", gateLeaves(c) + 1).apply(); }

    public static boolean shared(Context c) { return p(c).getBoolean("shared", false); }
    public static void setShared(Context c) { p(c).edit().putBoolean("shared", true).apply(); }

    public static boolean wonHour(Context c) { return p(c).getBoolean("won_hour", false); }
    public static void setWonHour(Context c) { p(c).edit().putBoolean("won_hour", true).apply(); }

    // ---- v0.7: friends (online, off by default) ----

    /** True once the user has turned on Friends. Nothing is sent anywhere while this is false. */
    public static boolean onlineOn(Context c) { return p(c).getBoolean("online", false); }
    public static void setOnlineOn(Context c, boolean v) { p(c).edit().putBoolean("online", v).apply(); }

    public static String nick(Context c) { return p(c).getString("nick", ""); }
    public static void setNick(Context c, String v) { p(c).edit().putString("nick", v).apply(); }

    public static String myCode(Context c) { return p(c).getString("my_code", ""); }
    public static void setMyCode(Context c, String v) { p(c).edit().putString("my_code", v).apply(); }

    /** Friend count, cached so the dashboard can show it without going online. */
    public static int friendCount(Context c) { return p(c).getInt("friend_count", 0); }
    public static void setFriendCount(Context c, int v) { p(c).edit().putInt("friend_count", v).apply(); }

    // v0.7b: daily totals sync
    public static String syncDay(Context c) { return p(c).getString("sync_day", ""); }
    public static long syncAt(Context c) { return p(c).getLong("sync_at", 0); }
    public static int syncTier(Context c) { return p(c).getInt("sync_tier", -1); }
    public static void setSynced(Context c, String day, long at, int tier) {
        p(c).edit().putString("sync_day", day).putLong("sync_at", at).putInt("sync_tier", tier).apply();
    }

    // v0.7c: push
    public static boolean shareGoalAlerts(Context c) { return p(c).getBoolean("share_goal", true); }
    public static void setShareGoalAlerts(Context c, boolean v) { p(c).edit().putBoolean("share_goal", v).apply(); }
    public static boolean friendAlerts(Context c) { return p(c).getBoolean("friend_alerts", true); }
    public static void setFriendAlerts(Context c, boolean v) { p(c).edit().putBoolean("friend_alerts", v).apply(); }
    public static String goalAlertDay(Context c) { return p(c).getString("goal_alert_day", ""); }
    public static void setGoalAlertDay(Context c, String v) { p(c).edit().putString("goal_alert_day", v).apply(); }
    public static String savedToken(Context c) { return p(c).getString("push_token", ""); }
    public static void setSavedToken(Context c, String v) { p(c).edit().putString("push_token", v).apply(); }
    public static long boardWeekDay(Context c) { return p(c).getLong("board_week_day", 0); }
    public static void setBoardWeekDay(Context c, long v) { p(c).edit().putLong("board_week_day", v).apply(); }

    // v0.7d: dinner challenge (the one this phone is in, if any)
    public static String dinnerId(Context c) { return p(c).getString("dinner_id", ""); }
    public static long dinnerStart(Context c) { return p(c).getLong("dinner_start", 0); }
    public static long dinnerEnd(Context c) { return p(c).getLong("dinner_end", 0); }
    public static long dinnerLost(Context c) { return p(c).getLong("dinner_lost", 0); }
    public static String dinnerStake(Context c) { return p(c).getString("dinner_stake", ""); }
    public static void setDinner(Context c, String id, String stake) {
        java.util.Set<String> all = new java.util.HashSet<>(p(c).getStringSet("dinner_all", new java.util.HashSet<>()));
        all.add(id);
        p(c).edit().putString("dinner_id", id).putString("dinner_stake", stake).putLong("dinner_start", 0)
                .putLong("dinner_end", 0).putLong("dinner_lost", 0).putStringSet("dinner_all", all).apply();
    }
    public static void setDinnerTimes(Context c, long start, long end) {
        p(c).edit().putLong("dinner_start", start).putLong("dinner_end", end).apply();
    }
    public static void setDinnerLost(Context c, long t) { p(c).edit().putLong("dinner_lost", t).apply(); }
    public static void clearDinner(Context c) {
        p(c).edit().remove("dinner_id").remove("dinner_stake").remove("dinner_start").remove("dinner_end")
                .remove("dinner_lost").apply();
    }
    /** Every challenge this phone joined, so "delete my data" can remove you from them. */
    public static java.util.Set<String> dinnersJoined(Context c) {
        return new java.util.HashSet<>(p(c).getStringSet("dinner_all", new java.util.HashSet<>()));
    }

    public static void clearOnline(Context c) {
        p(c).edit().remove("online").remove("nick").remove("my_code").remove("friend_count")
                .remove("sync_day").remove("sync_at").remove("sync_tier").remove("goal_alert_day")
                .remove("push_token").remove("dinner_all").apply();
        clearDinner(c);
    }
}
