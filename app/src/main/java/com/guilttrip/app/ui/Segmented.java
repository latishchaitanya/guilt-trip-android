package com.guilttrip.app.ui;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** A pill-shaped segmented control. */
public class Segmented {
    public interface OnPick { void on(int i); }

    private final Context c;
    private final LinearLayout box;
    private final TextView[] items;

    public Segmented(Context c, String[] labels, OnPick pick) {
        this.c = c;
        box = Ui.row(c);
        int p = Ui.dp(c, 4);
        box.setPadding(p, p, p, p);
        box.setBackground(Ui.round(c, Ui.SURFACE2, 16));
        items = new TextView[labels.length];
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            TextView t = Ui.oneLine(Ui.text(c, labels[i], 14, Ui.MUTED, Ui.MEDIUM));
            t.setGravity(Gravity.CENTER);
            t.setPadding(Ui.dp(c, 4), Ui.dp(c, 10), Ui.dp(c, 4), Ui.dp(c, 10));
            t.setClickable(true);
            t.setOnClickListener(v -> { select(idx); pick.on(idx); });
            box.addView(t, Ui.weight(1));
            items[i] = t;
        }
    }

    public View view() { return box; }

    public void select(int sel) {
        for (int i = 0; i < items.length; i++) {
            boolean s = i == sel;
            items[i].setTextColor(s ? 0xFFFFFFFF : Ui.MUTED);
            items[i].setBackground(Ui.ripple(c, s ? Ui.gradient(c, Ui.ACCENT, Ui.ACCENT2, 12)
                    : Ui.round(c, 0x00000000, 12), 12));
        }
    }
}
