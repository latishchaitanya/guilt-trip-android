package com.guilttrip.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/** Android side of v0.5's habit features: morning recap, weekly report, achievements, goal coach. */
public final class HabitsRunner {
    private HabitsRunner() {}

    private static final String CH_RECAP = "recap", CH_ACH = "achievements", CH_WEEK = "report";
    private static final int ID_RECAP = 4, ID_WEEK = 5, ID_ACH_BASE = 100;

    // ---------------------------------------------------------------- morning recap

    /** At the first unlock of a new day: a one-line summary of yesterday. */
    public static void maybeRecap(Context c) {
        long today = ScreenTime.startOfToday();
        if (Prefs.recapDay(c) == today || !ScreenTime.hasUsageAccess(c)) return;
        Prefs.setRecapDay(c, today);
        List<Long> y = ScreenTime.lastDays(c, 1);
        Long ms = y.isEmpty() ? null : y.get(0);
        if (ms == null || ms < 60_000L) return;
        String app = ScreenTime.topAppOn(c, ScreenTime.startOfDay(today, 1));
        String line = RoastPicker.recap(Guilt.bookFor(c), Prefs.tone(c), ms, app, new Random());
        notify(c, CH_RECAP, "Morning recap", NotificationManager.IMPORTANCE_LOW, ID_RECAP,
                "Yesterday: " + ScreenTime.format(ms), line);
    }

    // ---------------------------------------------------------------- weekly report

    /** Sunday evenings: the week's grade, best and worst day, top app and trend. */
    public static void maybeWeekly(Context c) {
        Calendar cal = Calendar.getInstance();
        if (cal.get(Calendar.DAY_OF_WEEK) != Calendar.SUNDAY || !ScreenTime.hasUsageAccess(c)) return;
        long today = ScreenTime.startOfToday();
        if (Prefs.weeklyDay(c) == today) return;
        Prefs.setWeeklyDay(c, today);
        post(c, buildWeekly(c));
    }

    /** {title, line, summary} for this week (the last 6 days plus today so far). */
    public static String[] buildWeekly(Context c) {
        long today = ScreenTime.startOfToday();
        List<Long> past = ScreenTime.lastDays(c, 13);          // 13 finished days, oldest first
        List<Long> thisWeek = new ArrayList<>(past.subList(7, 13));
        thisWeek.add(ScreenTime.today(c).totalMs);
        List<Long> prev = new ArrayList<>();
        for (Long d : past.subList(0, 7)) if (d != null) prev.add(d);
        List<String> names = new ArrayList<>();
        SimpleDateFormat f = new SimpleDateFormat("EEE", Locale.ENGLISH);
        for (int i = 6; i >= 0; i--) names.add(f.format(new Date(ScreenTime.startOfDay(today, i) + 12 * 3_600_000L)));
        long goal = Prefs.goalMinutes(c) * 60_000L;
        Habits.Week w = Habits.week(names, thisWeek, goal, prev);

        // Top app of the week: add up each day's apps (only done once a week)
        Map<String, Integer> votes = new HashMap<>();
        for (int i = 6; i >= 1; i--) {
            String a = ScreenTime.topAppOn(c, ScreenTime.startOfDay(today, i));
            if (a != null) votes.put(a, votes.getOrDefault(a, 0) + 1);
        }
        String top = null;
        int best = 0;
        for (Map.Entry<String, Integer> e : votes.entrySet()) if (e.getValue() > best) { best = e.getValue(); top = e.getKey(); }
        return RoastPicker.weekly(Guilt.bookFor(c), w, goal, top, new Random());
    }

    private static void post(Context c, String[] rep) {
        notify(c, CH_WEEK, "Nightly report card", NotificationManager.IMPORTANCE_DEFAULT, ID_WEEK,
                rep[0], rep[1] + "\n" + rep[2]);
    }

    // ---------------------------------------------------------------- achievements

    /** Checks for newly earned badges and announces each one. Cheap: run it on each refresh. */
    public static List<String> checkAchievements(Context c, ScreenTime.Result r) {
        Habits.Progress p = new Habits.Progress();
        p.enabled = Prefs.enabled(c);
        p.goalMs = Prefs.goalMinutes(c) * 60_000L;
        p.streak = ScreenTime.streakBeforeToday(c, p.goalMs);
        List<Long> y = ScreenTime.lastDays(c, 1);
        p.yesterdayMs = y.isEmpty() ? null : y.get(0);
        p.wins = Prefs.challengeWins(c);
        p.wonHour = Prefs.wonHour(c);
        p.gateLeaves = Prefs.gateLeaves(c);
        Calendar cal = Calendar.getInstance();
        p.hourNow = cal.get(Calendar.HOUR_OF_DAY);
        p.unlocksToday = r.unlocks;
        if (r.firstUnlock > 0) {
            Calendar fu = Calendar.getInstance();
            fu.setTimeInMillis(r.firstUnlock);
            p.firstUnlockHour = fu.get(Calendar.HOUR_OF_DAY);
        }
        // last finished weekend
        int dow = cal.get(Calendar.DAY_OF_WEEK);           // Sunday = 1 ... Saturday = 7
        int daysSinceSun = dow == Calendar.SUNDAY ? 7 : dow - 1;
        if (daysSinceSun <= 8) {
            List<Long> d = ScreenTime.lastDays(c, daysSinceSun + 1);
            p.lastSunMs = d.get(d.size() - daysSinceSun);
            p.lastSatMs = d.get(d.size() - daysSinceSun - 1);
        }
        p.shared = Prefs.shared(c);

        List<String> earned = Habits.newlyEarned(p, Prefs.achievements(c).keySet());
        long now = System.currentTimeMillis();
        for (String id : earned) {
            Prefs.addAchievement(c, id, now);
            Habits.Badge b = Habits.BADGES.get(id);
            String line = RoastPicker.achievement(Guilt.bookFor(c), Prefs.tone(c), b.name, new Random());
            notify(c, CH_ACH, "Achievements", NotificationManager.IMPORTANCE_DEFAULT,
                    ID_ACH_BASE + id.hashCode() % 1000, b.emoji + " Achievement unlocked: " + b.name,
                    b.desc + "\n" + line);
        }
        return earned;
    }

    // ---------------------------------------------------------------- goal coach

    /** A suggested new goal from the last 7 days, or -1. Hidden for a week after "Not now". */
    public static long coach(Context c) {
        if (System.currentTimeMillis() < Prefs.coachSnoozedUntil(c)) return -1;
        List<Long> days = new ArrayList<>();
        for (Long d : ScreenTime.lastDays(c, 7)) if (d != null) days.add(d);
        return Habits.coach(days, Prefs.goalMinutes(c) * 60_000L);
    }

    public static long recentAverage(Context c) {
        List<Long> days = new ArrayList<>();
        for (Long d : ScreenTime.lastDays(c, 7)) if (d != null) days.add(d);
        return Habits.average(days);
    }

    // ---------------------------------------------------------------- helpers

    private static void notify(Context c, String channel, String channelName, int importance, int id,
                               String title, String text) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm.getNotificationChannel(channel) == null) {
            nm.createNotificationChannel(new NotificationChannel(channel, channelName, importance));
        }
        PendingIntent open = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        int nl = text.indexOf('\n');
        nm.notify(id, new Notification.Builder(c, channel)
                .setSmallIcon(R.drawable.ic_notif)
                .setContentTitle(title)
                .setContentText(nl > 0 ? text.substring(0, nl) : text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build());
    }
}
