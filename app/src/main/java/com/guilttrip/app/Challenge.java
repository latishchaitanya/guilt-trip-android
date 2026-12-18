package com.guilttrip.app;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Phone-down challenge.
 *
 *   tap Start  ->  "armed": the pill says "lock your phone"
 *   screen off ->  "running": the clock starts
 *   unlock before the time is up  ->  lost (roasted)
 *   time is up                    ->  won (notification, and a smug pill on next unlock)
 *
 * An unlock within 10 seconds of locking doesn't count as quitting: it re-arms instead.
 */
public class Challenge extends BroadcastReceiver {

    private static final String CHANNEL = "challenge";
    private static final int NOTIF_ID = 3;
    private static final long GRACE_MS = 10_000L;
    /** How long the pill keeps talking about a win or a loss. */
    private static final long EVENT_SHOWN_MS = 5 * 60_000L;

    public static final long[] LENGTHS_MIN = {15, 30, 60};

    /** Alarm at the end of a running challenge. */
    @Override public void onReceive(Context c, Intent i) {
        if (!"running".equals(Prefs.challengeState(c))) return;
        long now = System.currentTimeMillis();
        long len = Prefs.challengeLenMs(c);
        if (now - Prefs.challengeStart(c) >= len) {
            Prefs.finishChallenge(c, true, now, len);
            if (len >= 60 * 60_000L) Prefs.setWonHour(c);
            notifyResult(c, "win");
        }
    }

    public static void arm(Context c, long lenMs) {
        Prefs.armChallenge(c, lenMs);
        Guilt.reshuffle();
        OverlayService.poke(c);
    }

    public static void cancel(Context c) {
        Prefs.cancelChallenge(c);
        alarm(c, 0);
        Guilt.reshuffle();
        OverlayService.poke(c);
    }

    /** Screen went off: an armed challenge starts now. */
    public static void onScreenOff(Context c) {
        if (!"armed".equals(Prefs.challengeState(c))) return;
        long now = System.currentTimeMillis();
        Prefs.startChallenge(c, now);
        alarm(c, now + Prefs.challengeLenMs(c));
    }

    /** Phone unlocked: decides a running challenge. Returns true if something changed. */
    public static boolean onUnlock(Context c) {
        if (!"running".equals(Prefs.challengeState(c))) return false;
        long now = System.currentTimeMillis();
        long lasted = now - Prefs.challengeStart(c);
        long len = Prefs.challengeLenMs(c);
        if (lasted < GRACE_MS) {
            Prefs.armChallenge(c, len); // just a quick peek right after locking: start again
            alarm(c, 0);
        } else if (lasted < len) {
            Prefs.finishChallenge(c, false, now, lasted);
            alarm(c, 0);
            notifyResult(c, "fail");
        } else {
            Prefs.finishChallenge(c, true, now, len);
            if (len >= 60 * 60_000L) Prefs.setWonHour(c);
            alarm(c, 0);
        }
        Guilt.reshuffle();
        return true;
    }

    /** What the pill should talk about: "armed", a recent "win"/"fail", or null. */
    public static String pillEvent(Context c) {
        String st = Prefs.challengeState(c);
        if ("armed".equals(st)) return "armed";
        if ("running".equals(st)) return null;
        String res = Prefs.challengeResult(c);
        if (res != null && System.currentTimeMillis() - Prefs.challengeResultAt(c) < EVENT_SHOWN_MS) return res;
        return null;
    }

    private static void alarm(Context c, long at) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        PendingIntent pi = PendingIntent.getBroadcast(c, 20, new Intent(c, Challenge.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        if (at <= 0) {
            am.cancel(pi);
        } else {
            // Inexact is fine: the result is also decided the moment you unlock.
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        }
    }

    private static void notifyResult(Context c, String event) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Phone-down challenge",
                    NotificationManager.IMPORTANCE_DEFAULT));
        }
        String line = Guilt.challengeLine(c, event);
        PendingIntent open = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n = new Notification.Builder(c, CHANNEL)
                .setSmallIcon(R.drawable.ic_notif)
                .setContentTitle("win".equals(event) ? "Challenge won 🏆" : "Challenge lost 💀")
                .setContentText(line)
                .setStyle(new Notification.BigTextStyle().bigText(line))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build();
        nm.notify(NOTIF_ID, n);
    }
}
