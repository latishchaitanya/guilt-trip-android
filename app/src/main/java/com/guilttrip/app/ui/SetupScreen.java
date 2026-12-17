package com.guilttrip.app.ui;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.guilttrip.app.R;

/** First-run setup: permission steps as cards, required ones first. */
public class SetupScreen {

    public static class State {
        public boolean usage, overlay, notifications, background;
        public String brand;       // null if this phone needs no extra step
        public String brandSteps;
        public boolean fromDashboard;
    }

    public interface Actions {
        void onUsage();
        void onOverlay();
        void onNotifications();
        void onBackground();
        void onBrand();
        void onContinue();
    }

    private final Context c;
    private final Actions a;
    private final LinearLayout root;
    private final LinearLayout steps;
    private final TextView cta;
    private final TextView title, subtitle;

    public SetupScreen(Context c, Actions a) {
        this.c = c;
        this.a = a;
        root = Ui.column(c);
        root.setBackgroundColor(Ui.BG);

        ScrollView scroll = new ScrollView(c);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout col = Ui.column(c);
        col.setPadding(dp(22), dp(28), dp(22), dp(20));
        scroll.addView(col);

        col.addView(Ui.logo(c, 68));

        title = Ui.text(c, "", 28, Ui.TEXT, Ui.BOLD);
        title.setLineSpacing(0, 1.1f);
        col.addView(title, Ui.matchWrap(c, 22, 0));
        subtitle = Ui.body(c, "");
        subtitle.setTextSize(15);
        col.addView(subtitle, Ui.matchWrap(c, 10, 22));

        steps = Ui.column(c);
        col.addView(steps);

        LinearLayout privacy = Ui.row(c);
        privacy.setGravity(Gravity.TOP);
        privacy.setBackground(Ui.round(c, Ui.alpha(Ui.GOOD, 0.10f), 16));
        privacy.setPadding(dp(14), dp(14), dp(14), dp(14));
        privacy.addView(Ui.icon(c, R.drawable.ic_lock, Ui.GOOD, 18));
        TextView pt = Ui.body(c, "No internet permission. Your screen time never leaves this phone.");
        pt.setTextColor(Ui.lighten(Ui.GOOD, 0.5f));
        pt.setPadding(dp(12), 0, 0, 0);
        privacy.addView(pt, Ui.weight(1));
        col.addView(privacy, Ui.matchWrap(c, 8, 0));

        root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        LinearLayout bottom = Ui.column(c);
        bottom.setPadding(dp(22), dp(12), dp(22), dp(22));
        cta = Ui.primaryButton(c, "");
        cta.setOnClickListener(v -> a.onContinue());
        bottom.addView(cta, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(58)));
        root.addView(bottom);
    }

    public View view() { return root; }

    private int dp(float v) { return Ui.dp(c, v); }

    public void bind(State s) {
        title.setText(s.fromDashboard ? "Permissions" : "Let's set up\nyour guilt.");
        subtitle.setText(s.fromDashboard
                ? "Everything Guilt Trip needs, and why."
                : "Two permissions are required. The rest keep the pill alive and on time. Takes about 30 seconds.");

        steps.removeAllViews();
        int n = 1;
        steps.addView(step(n++, R.drawable.ic_chart, "Usage access", "To see how long apps were open today. It can't see inside them.",
                true, s.usage, v -> a.onUsage()), Ui.matchWrap(c, 0, 10));
        steps.addView(step(n++, R.drawable.ic_layers, "Display over other apps", "So the pill can sit on top of whatever you're using.",
                true, s.overlay, v -> a.onOverlay()), Ui.matchWrap(c, 0, 10));
        steps.addView(step(n++, R.drawable.ic_bell, "Notifications", "For the 10 pm report card and the \"Hide 15 min\" button.",
                false, s.notifications, v -> a.onNotifications()), Ui.matchWrap(c, 0, 10));
        steps.addView(step(n++, R.drawable.ic_battery, "Run in the background", "Stops battery saver from quietly killing the pill.",
                false, s.background, v -> a.onBackground()), Ui.matchWrap(c, 0, 10));
        if (s.brand != null) {
            steps.addView(step(n, R.drawable.ic_rocket, s.brand + " autostart", s.brandSteps,
                    false, false, v -> a.onBrand()), Ui.matchWrap(c, 0, 10));
        }
        if (!s.usage) {
            LinearLayout help = Ui.row(c);
            help.setGravity(Gravity.TOP);
            help.setBackground(Ui.round(c, Ui.SURFACE, 16));
            help.setPadding(dp(14), dp(12), dp(14), dp(12));
            TextView h = Ui.body(c, "Usage access greyed out? Settings › Apps › Guilt Trip › ⋮ › Allow restricted settings, then try again.");
            h.setTextSize(12);
            help.addView(h, Ui.weight(1));
            steps.addView(help, Ui.matchWrap(c, 0, 10));
        }

        boolean ok = s.usage && s.overlay;
        if (s.fromDashboard) {
            cta.setText("Done");
        } else {
            cta.setText(ok ? "Continue" : "Allow the 2 required steps");
        }
        boolean on = ok || s.fromDashboard;
        cta.setEnabled(on);
        cta.setTextColor(on ? 0xFFFFFFFF : Ui.MUTED);
        cta.setBackground(on ? Ui.ripple(c, Ui.gradient(c, Ui.ACCENT, Ui.ACCENT2, 18), 18)
                : Ui.round(c, Ui.SURFACE2, 18));
    }

    private View step(int n, int icon, String title, String desc, boolean required, boolean done, View.OnClickListener click) {
        LinearLayout card = Ui.row(c);
        card.setGravity(Gravity.TOP);
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        card.setBackground(Ui.ripple(c, done
                ? Ui.outlined(c, Ui.SURFACE, Ui.alpha(Ui.GOOD, 0.45f), 1, 20)
                : Ui.outlined(c, Ui.SURFACE, required ? Ui.alpha(Ui.ACCENT, 0.6f) : Ui.STROKE, 1, 20), 20));

        card.addView(Ui.iconTile(c, done ? R.drawable.ic_check : icon, done ? Ui.GOOD : (required ? Ui.ACCENT : Ui.MUTED), 42));

        LinearLayout text = Ui.column(c);
        text.setPadding(dp(14), 0, dp(8), 0);
        LinearLayout head = Ui.row(c);
        head.addView(Ui.oneLine(Ui.text(c, title, 16, Ui.TEXT, Ui.MEDIUM)), Ui.weight(1));
        TextView tag = Ui.text(c, required ? "Required" : "Recommended", 11,
                required ? Ui.lighten(Ui.ACCENT, 0.3f) : Ui.MUTED, Ui.MEDIUM);
        tag.setPadding(dp(8), dp(3), dp(8), dp(3));
        tag.setBackground(Ui.round(c, required ? Ui.alpha(Ui.ACCENT, 0.15f) : Ui.SURFACE2, 10));
        if (!done) head.addView(tag);
        text.addView(head);
        TextView d = Ui.body(c, desc);
        d.setPadding(0, dp(6), 0, 0);
        text.addView(d);

        TextView action = Ui.text(c, done ? "Allowed" : "Allow  ›", 13, done ? Ui.GOOD : Ui.lighten(Ui.ACCENT, 0.2f), Ui.MEDIUM);
        action.setPadding(0, dp(10), 0, 0);
        text.addView(action);
        card.addView(text, Ui.weight(1));

        if (!done) {
            card.setOnClickListener(click);
        } else {
            card.setClickable(false);
        }
        return card;
    }
}
