package com.guilttrip.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldPath;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * v0.7b/c: shares today's numbers with friends (a few small writes a day), builds the
 * leaderboard, and tells friends when you cross your goal. Only totals, never app names.
 */
public final class Social {
    private Social() {}

    /** Upload at most this often, unless the level changes or a new day starts. */
    static final long EVERY_MS = 3 * 3_600_000L;

    static final String CH_FRIENDS = "friends";

    private static FirebaseFirestore db() { return FirebaseFirestore.getInstance(); }

    private static String uid() {
        return FirebaseAuth.getInstance().getCurrentUser() == null ? null : FirebaseAuth.getInstance().getCurrentUser().getUid();
    }

    // ------------------------------------------------------------------ sync

    /** Called on every pill refresh (every 30 s while the screen is on). Usually does nothing. */
    public static void tick(Context c, ScreenTime.Result r, int tier) {
        if (!Online.on(c) || uid() == null) return;
        long now = System.currentTimeMillis();
        String day = Board.dayId(now);
        boolean newDay = !day.equals(Prefs.syncDay(c));
        boolean due = newDay || tier != Prefs.syncTier(c) || now - Prefs.syncAt(c) >= EVERY_MS;
        if (due) upload(c, r, tier, newDay);
        maybeGoalAlert(c, r, day);
    }

    /** Uploads now if the last upload is older than `minAgeMs` (e.g. when the Friends screen opens). */
    public static void syncSoon(Context c, long minAgeMs) {
        if (!Online.on(c) || uid() == null || !ScreenTime.hasUsageAccess(c)) return;
        if (System.currentTimeMillis() - Prefs.syncAt(c) < minAgeMs) return;
        ScreenTime.Result r = ScreenTime.today(c);
        upload(c, r, Guilt.tier(c, r), !Board.dayId(System.currentTimeMillis()).equals(Prefs.syncDay(c)));
    }

    private static void upload(Context c, ScreenTime.Result r, int tier, boolean newDay) {
        String me = uid();
        if (me == null) return;
        long now = System.currentTimeMillis();
        long goal = Prefs.goalMinutes(c) * 60_000L;
        Map<String, Object> d = new HashMap<>();
        d.put("total", r.totalMs);
        d.put("unlocks", (long) r.unlocks);
        d.put("tier", (long) tier);
        d.put("goal", goal);
        d.put("streak", (long) ScreenTime.streakBeforeToday(c, goal));
        d.put("updated", now);
        // Firestore keeps writes made offline and sends them when the phone is back online.
        db().collection("users").document(me).collection("days").document(Board.dayId(now)).set(d);
        if (newDay) {
            // Yesterday's final number (the last upload may have been hours before midnight).
            List<Long> y = ScreenTime.lastDays(c, 1);
            if (!y.isEmpty() && y.get(0) != null) {
                Map<String, Object> f = new HashMap<>();
                f.put("total", y.get(0));
                f.put("updated", now);
                db().collection("users").document(me).collection("days").document(Board.dayId(now, 1))
                        .set(f, SetOptions.merge());
            }
        }
        Prefs.setSynced(c, Board.dayId(now), now, tier);
    }

    /** Once a day, when you first go over your goal: your friends get a ping (if you allow it). */
    private static void maybeGoalAlert(Context c, ScreenTime.Result r, String day) {
        long goal = Prefs.goalMinutes(c) * 60_000L;
        if (goal <= 0 || r.totalMs < goal || day.equals(Prefs.goalAlertDay(c))) return;
        Prefs.setGoalAlertDay(c, day);
        if (!Prefs.shareGoalAlerts(c) || Prefs.friendCount(c) == 0) return;
        Push.send(c, "goal", null, null);
    }

    // ------------------------------------------------------------------ leaderboard

    /** You and your friends, with today's and this week's numbers. */
    public static void loadBoard(Context c, Online.Done<List<Board.Entry>> done) {
        Context app = c.getApplicationContext();
        Online.loadFriends(app, new Online.Done<List<Online.Friend>>() {
            @Override public void ok(List<Online.Friend> friends) {
                long now = System.currentTimeMillis();
                String today = Board.dayId(now), weekStart = Board.dayId(now, 6);
                List<Board.Entry> out = new ArrayList<>();
                out.add(meEntry(app));
                if (friends.isEmpty()) { done.ok(out); return; }
                int[] left = {friends.size()};
                for (Online.Friend f : friends) {
                    Board.Entry e = new Board.Entry();
                    e.uid = f.uid;
                    e.nick = f.nick;
                    db().collection("users").document(f.uid).collection("days")
                            .whereGreaterThanOrEqualTo(FieldPath.documentId(), weekStart).get()
                            .addOnCompleteListener(t -> {
                                if (t.isSuccessful() && t.getResult() != null) {
                                    Map<String, Long> days = new HashMap<>();
                                    for (DocumentSnapshot d : t.getResult().getDocuments()) {
                                        Long total = d.getLong("total");
                                        days.put(d.getId(), total);
                                        if (d.getId().equals(today) && total != null) {
                                            e.today = total;
                                            e.tier = d.getLong("tier") == null ? Guilt.tier(total, 0) : d.getLong("tier").intValue();
                                            e.streak = d.getLong("streak") == null ? 0 : d.getLong("streak").intValue();
                                            e.goal = d.getLong("goal") == null ? 0 : d.getLong("goal");
                                        }
                                    }
                                    Board.addDays(e, days, today, weekStart);
                                }
                                out.add(e);
                                if (--left[0] == 0) done.ok(out);
                            });
                }
            }
            @Override public void fail(String why) { done.fail(why); }
        });
    }

    static Board.Entry meEntry(Context c) {
        Board.Entry me = new Board.Entry();
        me.me = true;
        me.uid = uid();
        me.nick = Prefs.nick(c).isEmpty() ? "You" : Prefs.nick(c);
        me.goal = Prefs.goalMinutes(c) * 60_000L;
        if (ScreenTime.hasUsageAccess(c)) {
            ScreenTime.Result r = ScreenTime.today(c);
            me.today = r.totalMs;
            me.tier = Guilt.tier(c, r);
            me.streak = ScreenTime.streakBeforeToday(c, me.goal);
            me.weekTotal = r.totalMs;
            me.weekDays = 1;
            for (Long d : ScreenTime.lastDays(c, 6)) {
                if (d == null) continue;
                me.weekTotal += d;
                me.weekDays++;
            }
        }
        return me;
    }

    /** Sundays at 10 pm (with the weekly report): how you did against your friends this week. */
    public static void maybeWeeklyBoard(Context c, Runnable finished) {
        Calendar cal = Calendar.getInstance();
        long today = ScreenTime.startOfToday();
        if (cal.get(Calendar.DAY_OF_WEEK) != Calendar.SUNDAY || !Online.on(c) || Prefs.friendCount(c) == 0
                || Prefs.boardWeekDay(c) == today) {
            finished.run();
            return;
        }
        Prefs.setBoardWeekDay(c, today);
        Context app = c.getApplicationContext();
        loadBoard(app, new Online.Done<List<Board.Entry>>() {
            @Override public void ok(List<Board.Entry> all) {
                try {
                    List<Board.Entry> w = Board.week(all);
                    int n = Board.ranked(w, true);
                    if (n >= 2) {
                        int rank = 0;
                        for (int i = 0; i < w.size(); i++) if (w.get(i).me) rank = i + 1;
                        Board.Entry last = w.get(n - 1);
                        String line = last.me ? Guilt.friendLine(app, "board_me_last", null)
                                : Guilt.friendLine(app, "weekly_board", last.nick);
                        String title = "This week: you're #" + rank + " of " + n + " friends";
                        String text = line + "\n🥇 " + w.get(0).nick + " · avg " + ScreenTime.format(w.get(0).weekAvg())
                                + "/day\n💀 " + last.nick + " · avg " + ScreenTime.format(last.weekAvg()) + "/day";
                        alert(app, 4101, title, text, FriendsActivity.class);
                    }
                } finally {
                    finished.run();
                }
            }
            @Override public void fail(String why) { finished.run(); }
        });
    }

    // ------------------------------------------------------------------ helpers

    static void alert(Context c, int id, String title, String text, Class<?> open) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null) return;
        if (nm.getNotificationChannel(CH_FRIENDS) == null) {
            nm.createNotificationChannel(new NotificationChannel(CH_FRIENDS, "Friends",
                    NotificationManager.IMPORTANCE_HIGH));
        }
        PendingIntent pi = PendingIntent.getActivity(c, id, new Intent(c, open).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        int nl = text.indexOf('\n');
        try {
            nm.notify(id, new Notification.Builder(c, CH_FRIENDS)
                    .setSmallIcon(R.drawable.ic_notif)
                    .setContentTitle(title)
                    .setContentText(nl > 0 ? text.substring(0, nl) : text)
                    .setStyle(new Notification.BigTextStyle().bigText(text))
                    .setContentIntent(pi)
                    .setAutoCancel(true)
                    .build());
        } catch (SecurityException ignored) {
            // notifications not allowed
        }
    }
}
