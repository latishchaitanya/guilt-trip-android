package com.guilttrip.app.ui;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * "Are you sure?" — shown full screen when you open a time-sink app while over your goal
 * (or over that app's own limit). "Open anyway" unlocks after a short countdown.
 */
public class GateScreen {

    public interface Actions {
        void onLeave();       // "Nah, I'm out"
        void onOpenAnyway();
    }

    private static final int COUNTDOWN_S = 5;

    private final Context c;
    private final FrameLayout root;
    private final TextView anyway;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private int left = COUNTDOWN_S;

    public GateScreen(Context c, String appName, String title, String line, String stats, int color, Actions a) {
        this.c = c;
        root = new FrameLayout(c);
        root.setBackgroundColor(Ui.alpha(Ui.BG, 0.97f));
        root.setClickable(true); // swallow taps so nothing underneath gets them

        LinearLayout col = Ui.column(c);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(dp(28), dp(24), dp(28), dp(28));

        col.addView(Ui.logo(c, 64));

        TextView ask = Ui.text(c, "Open " + appName + "?", 16, Ui.MUTED, Ui.MEDIUM);
        ask.setGravity(Gravity.CENTER);
        col.addView(ask, Ui.matchWrap(c, 26, 0));

        TextView t = Ui.text(c, title, 30, Ui.lighten(color, 0.3f), Ui.BLACK);
        t.setGravity(Gravity.CENTER);
        t.setLineSpacing(0, 1.1f);
        col.addView(t, Ui.matchWrap(c, 12, 0));

        TextView l = Ui.text(c, line, 18, Ui.TEXT, Ui.MEDIUM);
        l.setGravity(Gravity.CENTER);
        l.setLineSpacing(0, 1.25f);
        col.addView(l, Ui.matchWrap(c, 16, 0));

        TextView s = Ui.chip(c, stats, color);
        LinearLayout.LayoutParams sl = Ui.wrap();
        sl.topMargin = dp(22);
        col.addView(s, sl);

        View spacer = new View(c);
        col.addView(spacer, new LinearLayout.LayoutParams(1, dp(48)));

        TextView leave = Ui.primaryButton(c, "Nah, I'm out");
        leave.setOnClickListener(v -> { stop(); a.onLeave(); });
        col.addView(leave, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(58)));

        anyway = Ui.secondaryButton(c, "");
        anyway.setOnClickListener(v -> { if (left <= 0) { stop(); a.onOpenAnyway(); } });
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(54));
        al.topMargin = dp(12);
        col.addView(anyway, al);

        root.addView(col, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        updateAnyway();
    }

    public View view() { return root; }

    /** Starts the "Open anyway" countdown. */
    public void start() {
        left = COUNTDOWN_S;
        updateAnyway();
        handler.postDelayed(new Runnable() {
            @Override public void run() {
                left--;
                updateAnyway();
                if (left > 0) handler.postDelayed(this, 1000);
            }
        }, 1000);
    }

    public void stop() { handler.removeCallbacksAndMessages(null); }

    private void updateAnyway() {
        anyway.setText(left > 0 ? "Open anyway (" + left + ")" : "Open anyway");
        anyway.setTextColor(left > 0 ? Ui.FAINT : Ui.MUTED);
        anyway.setEnabled(left <= 0);
    }

    private int dp(float v) { return Ui.dp(c, v); }
}
