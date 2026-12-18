package com.guilttrip.app;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.widget.RemoteViews;

import com.guilttrip.app.ui.Ui;

/**
 * Home-screen widget. Android refreshes it every 30 minutes on its own; while you use the
 * phone, the pill service also refreshes it whenever the roast changes.
 */
public class GuiltWidget extends AppWidgetProvider {

    private static String lastKey;
    private static final int[] PILLS = {R.drawable.widget_pill_0, R.drawable.widget_pill_1,
            R.drawable.widget_pill_2, R.drawable.widget_pill_3, R.drawable.widget_pill_4};

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        lastKey = null;
        update(c, null, null);
    }

    /** Redraws all widgets. Pass today's numbers and roast if you have them, or nulls. */
    public static void update(Context c, ScreenTime.Result r, String roast) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        int[] ids = m.getAppWidgetIds(new ComponentName(c, GuiltWidget.class));
        if (ids.length == 0) return;
        if (r == null) {
            if (!ScreenTime.hasUsageAccess(c)) return;
            r = ScreenTime.today(c);
        }
        if (roast == null) roast = Guilt.message(c, r);
        long goal = Prefs.goalMinutes(c) * 60_000L;
        String key = r.totalMs / 60_000L + "|" + roast + "|" + goal;
        if (key.equals(lastKey)) return; // nothing changed
        lastKey = key;

        int tier = Guilt.tier(c, r);
        int color = Guilt.TIER_COLORS[tier];
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_guilt);
        v.setTextViewText(R.id.widget_time, ScreenTime.format(r.totalMs));
        v.setTextViewText(R.id.widget_goal, goal <= 0 ? "goal: zero" : "of " + ScreenTime.format(goal));
        v.setTextViewText(R.id.widget_roast, roast);
        v.setInt(R.id.widget_roast, "setBackgroundResource", PILLS[tier]);
        int streak = ScreenTime.streakBeforeToday(c, goal);
        v.setTextViewText(R.id.widget_stats, "🔥 " + streak + "-day streak  ·  🔓 " + r.unlocks + " unlocks");
        float progress = goal > 0 ? (float) r.totalMs / goal : r.totalMs / (180f * 60_000f);
        v.setImageViewBitmap(R.id.widget_ring, ring(c, progress, color));
        v.setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(c, 30,
                new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        m.updateAppWidget(ids, v);
    }

    private static Bitmap ring(Context c, float progress, int color) {
        int s = Ui.dp(c, 84);
        Bitmap b = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        float w = Ui.dp(c, 7);
        p.setStrokeWidth(w);
        RectF box = new RectF(w / 2 + 2, w / 2 + 2, s - w / 2 - 2, s - w / 2 - 2);
        p.setColor(Ui.SURFACE2);
        cv.drawArc(box, 0, 360, false, p);
        p.setColor(Ui.lighten(color, 0.15f));
        float first = Math.min(progress, 1f) * 360f;
        if (first > 0.5f) cv.drawArc(box, -90, first, false, p);
        if (progress > 1f) {
            p.setColor(Ui.lighten(color, 0.5f));
            cv.drawArc(box, -90, Math.min(progress - 1f, 1f) * 360f, false, p);
        }
        return b;
    }
}
