package com.guilttrip.app;

import android.app.KeyguardManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.content.res.Configuration;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.TextView;

/**
 * Keeps the guilt pill on screen, just below the status bar, over every app.
 *
 * Battery rules:
 *  - Works only while the phone is unlocked and the screen is on. Screen off or
 *    lock screen = no timer, no work at all.
 *  - Each 30-second update only reads what's new (see ScreenTime).
 *  - The pill and the notification are only redrawn when their text actually changes.
 *  - The pill hides in landscape and when an app goes full screen (videos, games).
 */
public class OverlayService extends Service {

    public static final String ACTION_SNOOZE = "com.guilttrip.app.SNOOZE";
    public static final String ACTION_STOP = "com.guilttrip.app.STOP";
    public static final String ACTION_REFRESH = "com.guilttrip.app.REFRESH";

    private static final String CHANNEL = "guilt";
    private static final int NOTIF_ID = 1;
    private static final long TICK_MS = 30_000L;
    private static final long SNOOZE_MS = 15 * 60_000L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private WindowManager wm;
    private TextView pill;
    private View fullscreenDetector;
    private boolean pillAttached, detectorAttached;

    private boolean ticking;
    private long snoozeUntil;
    private boolean landscape;
    private boolean fullscreen;

    private String shownText;   // what the pill currently says
    private int shownTier = -1;
    private String notifText;   // what the notification currently says

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            refresh();
            handler.postDelayed(this, TICK_MS);
        }
    };

    private final BroadcastReceiver screenReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            String a = i.getAction();
            if (Intent.ACTION_SCREEN_OFF.equals(a)) {
                stopTicking();
            } else if (Intent.ACTION_USER_PRESENT.equals(a)) {
                startTicking(); // unlocked
            } else if (Intent.ACTION_SCREEN_ON.equals(a) && !isLocked()) {
                startTicking(); // screen on with no lock screen (e.g. no PIN set)
            }
        }
    };

    public static void start(Context c) {
        try {
            c.startForegroundService(new Intent(c, OverlayService.class));
        } catch (Exception ignored) {
            // Android can refuse to start it from the background; the app retries when opened.
        }
    }

    /** Re-draws the pill now (after a settings change), if the service is running. */
    public static void poke(Context c) {
        if (!Prefs.enabled(c)) return;
        try {
            c.startForegroundService(new Intent(c, OverlayService.class).setAction(ACTION_REFRESH));
        } catch (Exception ignored) {}
    }

    public static void stop(Context c) {
        c.stopService(new Intent(c, OverlayService.class));
    }

    // ---------- lifecycle ----------

    @Override public void onCreate() {
        super.onCreate();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        pill = buildPill();
        fullscreenDetector = buildFullscreenDetector();
        landscape = getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;

        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_SCREEN_ON);
        f.addAction(Intent.ACTION_SCREEN_OFF);
        f.addAction(Intent.ACTION_USER_PRESENT);
        registerReceiver(screenReceiver, f);
        ReportReceiver.schedule(this);
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        goForeground();

        String action = intent == null ? null : intent.getAction();
        if (ACTION_STOP.equals(action)) {
            Prefs.setEnabled(this, false);
            stopSelf();
            return START_NOT_STICKY;
        }
        if (ACTION_REFRESH.equals(action)) {
            if (ticking) {
                handler.removeCallbacks(tick);
                handler.post(tick);
            } else if (((PowerManager) getSystemService(POWER_SERVICE)).isInteractive() && !isLocked()) {
                startTicking();
            }
            return START_STICKY;
        }
        if (ACTION_SNOOZE.equals(action)) {
            snoozeUntil = System.currentTimeMillis() + SNOOZE_MS;
            applyVisibility();
            return START_STICKY;
        }

        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        if (pm.isInteractive() && !isLocked()) startTicking();
        return START_STICKY;
    }

    @Override public void onDestroy() {
        stopTicking();
        try { unregisterReceiver(screenReceiver); } catch (Exception ignored) {}
        super.onDestroy();
    }

    @Override public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        landscape = newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE;
        pill.setMaxWidth((int) (getResources().getDisplayMetrics().widthPixels * 0.85f));
        if (pillAttached) {
            try { wm.updateViewLayout(pill, pillParams()); } catch (Exception ignored) {}
        }
        applyVisibility();
    }

    @Override public IBinder onBind(Intent intent) { return null; }

    // ---------- timer: only while unlocked ----------

    private void startTicking() {
        if (ticking) return;
        ticking = true;
        attachDetector();
        handler.post(tick);
    }

    private void stopTicking() {
        ticking = false;
        handler.removeCallbacks(tick);
        hidePill();
        detachDetector();
    }

    private boolean isLocked() {
        KeyguardManager km = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
        return km != null && km.isKeyguardLocked();
    }

    private boolean underGoal;

    private void refresh() {
        if (!ScreenTime.hasUsageAccess(this) || !Settings.canDrawOverlays(this)) {
            shownText = null;
            applyVisibility();
            setNotification("Needs permissions. Open Guilt Trip to fix.");
            return;
        }
        long goalMs = Prefs.goalMinutes(this) * 60_000L;
        ScreenTime.Result r = ScreenTime.today(this);
        underGoal = r.totalMs < goalMs;

        setNotification(ScreenTime.format(r.totalMs) + " today · " + r.unlocks + " unlocks · goal "
                + ScreenTime.format(goalMs));

        String msg = Guilt.message(this, r);
        int tier = Guilt.tier(r.totalMs, goalMs);
        if (!msg.equals(shownText)) {          // skip redraw if nothing changed
            pill.setText(msg);
            shownText = msg;
        }
        if (tier != shownTier) {
            ((GradientDrawable) pill.getBackground()).setColor(Guilt.TIER_COLORS[tier]);
            shownTier = tier;
        }
        applyVisibility();
    }

    /** One place that decides whether the pill should be on screen right now. */
    private void applyVisibility() {
        boolean show = ticking
                && shownText != null
                && System.currentTimeMillis() >= snoozeUntil
                && !landscape
                && !fullscreen
                && !(Prefs.onlyOverGoal(this) && underGoal);
        if (show) showPill(); else hidePill();
    }

    // ---------- the pill ----------

    private TextView buildPill() {
        TextView tv = new TextView(this);
        tv.setTextColor(0xFFFFFFFF);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        tv.setMaxLines(2);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        tv.setGravity(Gravity.CENTER);
        int h = dp(14), v = dp(6);
        tv.setPadding(h, v, h, v);
        tv.setMaxWidth((int) (getResources().getDisplayMetrics().widthPixels * 0.85f));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(18));
        bg.setColor(Guilt.TIER_COLORS[0]);
        tv.setBackground(bg);
        tv.setElevation(dp(4));
        return tv;
    }

    private WindowManager.LayoutParams pillParams() {
        WindowManager.LayoutParams lp = overlayParams(
                WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        lp.y = statusBarHeight() + dp(6);
        // Android 12+ only lets taps pass through another app's overlay when it is
        // at most 80% opaque, so keep it there and the pill never blocks your taps.
        lp.alpha = 0.8f;
        return lp;
    }

    private void showPill() {
        if (pillAttached) return;
        try {
            wm.addView(pill, pillParams());
            pillAttached = true;
        } catch (Exception ignored) {}
    }

    private void hidePill() {
        if (!pillAttached) return;
        try { wm.removeView(pill); } catch (Exception ignored) {}
        pillAttached = false;
    }

    // ---------- full-screen detection ----------
    // An invisible 1x1 overlay. When the status bar disappears (a video or game went
    // full screen), Android tells this view, and we hide the pill until it comes back.

    private View buildFullscreenDetector() {
        View v = new View(this);
        if (Build.VERSION.SDK_INT >= 30) {
            v.setOnApplyWindowInsetsListener((view, insets) -> {
                setFullscreen(!insets.isVisible(WindowInsets.Type.statusBars()));
                return insets;
            });
        } else {
            v.setOnSystemUiVisibilityChangeListener(vis ->
                    setFullscreen((vis & View.SYSTEM_UI_FLAG_FULLSCREEN) != 0));
        }
        return v;
    }

    private void setFullscreen(boolean fs) {
        if (fs == fullscreen) return;
        fullscreen = fs;
        applyVisibility();
    }

    private void attachDetector() {
        if (detectorAttached || !Settings.canDrawOverlays(this)) return;
        WindowManager.LayoutParams lp = overlayParams(1, 1);
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.alpha = 0f;
        try {
            wm.addView(fullscreenDetector, lp);
            detectorAttached = true;
        } catch (Exception ignored) {}
    }

    private void detachDetector() {
        if (!detectorAttached) return;
        try { wm.removeView(fullscreenDetector); } catch (Exception ignored) {}
        detectorAttached = false;
        fullscreen = false;
    }

    private WindowManager.LayoutParams overlayParams(int w, int h) {
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(w, h,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        if (Build.VERSION.SDK_INT >= 28) {
            lp.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }
        if (Build.VERSION.SDK_INT >= 30) {
            lp.setFitInsetsTypes(0); // we position things ourselves
        }
        return lp;
    }

    private int statusBarHeight() {
        int id = getResources().getIdentifier("status_bar_height", "dimen", "android");
        return id > 0 ? getResources().getDimensionPixelSize(id) : dp(24);
    }

    private int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    // ---------- notification (Android requires one for a service that keeps running) ----------

    private void goForeground() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm.getNotificationChannel(CHANNEL) == null) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "Guilt pill",
                    NotificationManager.IMPORTANCE_MIN);
            ch.setShowBadge(false);
            nm.createNotificationChannel(ch);
        }
        String text = notifText != null ? notifText : "Counting your screen time…";
        Notification n = buildNotification(text);
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTIF_ID, n);
        }
    }

    /** Only re-posts the notification when its text changed (about once a minute at most). */
    private void setNotification(String text) {
        if (text.equals(notifText)) return;
        notifText = text;
        getSystemService(NotificationManager.class).notify(NOTIF_ID, buildNotification(text));
    }

    private Notification buildNotification(String text) {
        int f = PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT;
        PendingIntent open = PendingIntent.getActivity(this, 0,
                new Intent(this, MainActivity.class), f);
        PendingIntent snooze = PendingIntent.getService(this, 1,
                new Intent(this, OverlayService.class).setAction(ACTION_SNOOZE), f);
        PendingIntent stop = PendingIntent.getService(this, 2,
                new Intent(this, OverlayService.class).setAction(ACTION_STOP), f);

        return new Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_notif)
                .setContentTitle("Guilt Trip")
                .setContentText(text)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setContentIntent(open)
                .addAction(new Notification.Action.Builder(null, "Hide 15 min", snooze).build())
                .addAction(new Notification.Action.Builder(null, "Turn off", stop).build())
                .build();
    }
}
