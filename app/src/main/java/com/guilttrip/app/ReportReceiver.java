package com.guilttrip.app;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import java.util.Calendar;

/** The nightly report card: a notification at about 10 pm with a grade and the day's worst app. */
public class ReportReceiver extends BroadcastReceiver {

    private static final String CHANNEL = "report";
    private static final int NOTIF_ID = 2;
    private static final int HOUR = 22;

    @Override public void onReceive(Context c, Intent i) {
        if (Prefs.enabled(c)) {
            post(c);
            try { HabitsRunner.maybeWeekly(c); } catch (Exception ignored) {} // Sundays
            schedule(c);
            // v0.7: Sundays, how you did against your friends (goes online, so finish asynchronously)
            PendingResult pr = goAsync();
            try { Social.maybeWeeklyBoard(c, pr::finish); } catch (Exception e) { pr.finish(); }
        }
    }

    /** Schedules the next report for 10 pm (within a 15-minute window, which saves battery). */
    public static void schedule(Context c) {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, HOUR);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        if (cal.getTimeInMillis() <= System.currentTimeMillis()) cal.add(Calendar.DAY_OF_YEAR, 1);

        AlarmManager am = c.getSystemService(AlarmManager.class);
        PendingIntent pi = PendingIntent.getBroadcast(c, 10, new Intent(c, ReportReceiver.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        am.setWindow(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), 15 * 60_000L, pi);
    }

    /** Posts today's report card now (also used by the "Preview report card" button). */
    public static void post(Context c) {
        if (!ScreenTime.hasUsageAccess(c)) return;
        ScreenTime.Result r = ScreenTime.today(c);
        String[] rep = Guilt.report(c, r); // {title, line, summary}

        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Nightly report card",
                    NotificationManager.IMPORTANCE_DEFAULT));
        }
        PendingIntent open = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n = new Notification.Builder(c, CHANNEL)
                .setSmallIcon(R.drawable.ic_notif)
                .setContentTitle(rep[0])
                .setContentText(rep[1])
                .setStyle(new Notification.BigTextStyle().bigText(rep[1] + "\n" + rep[2]))
                .setContentIntent(open)
                .setAutoCancel(true)
                .addAction(new Notification.Action.Builder(null, "Share my roast",
                        PendingIntent.getActivity(c, 11, new Intent(c, MainActivity.class)
                                        .setAction(MainActivity.ACTION_SHARE),
                                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT)).build())
                .build();
        nm.notify(NOTIF_ID, n);
    }
}
