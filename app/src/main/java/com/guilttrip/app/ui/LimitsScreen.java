package com.guilttrip.app.ui;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import com.guilttrip.app.R;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** "App limits": every app with today's time and its daily limit. Tap a row to change it. */
public class LimitsScreen {

    public static class App {
        public final String pkg, label;
        public final Drawable icon;
        public final long todayMs;
        public int limitMin; // 0 = no limit
        public App(String pkg, String label, Drawable icon, long todayMs, int limitMin) {
            this.pkg = pkg; this.label = label; this.icon = icon; this.todayMs = todayMs; this.limitMin = limitMin;
        }
    }

    public interface Actions {
        void onBack();
        void onPick(App app);
    }

    private final Context c;
    private final LinearLayout root;
    private final List<App> all;
    private final List<App> shown = new ArrayList<>();
    private final BaseAdapter adapter;
    private final TextView count;
    private String query = "";

    public LimitsScreen(Context c, List<App> apps, Actions a) {
        this.c = c;
        this.all = apps;
        root = Ui.column(c);
        root.setBackgroundColor(Ui.BG);

        LinearLayout head = Ui.column(c);
        head.setPadding(dp(12), dp(14), dp(20), dp(8));
        LinearLayout bar = Ui.row(c);
        FrameLayout back = new FrameLayout(c);
        back.setBackground(Ui.ripple(c, Ui.round(c, 0x00000000, 22), 22));
        back.addView(Ui.icon(c, R.drawable.ic_back, Ui.TEXT, 24), new FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER));
        back.setOnClickListener(v -> a.onBack());
        bar.addView(back, new LinearLayout.LayoutParams(dp(44), dp(44)));
        TextView title = Ui.text(c, "App limits", 20, Ui.TEXT, Ui.BOLD);
        title.setPadding(dp(6), 0, 0, 0);
        bar.addView(title, Ui.weight(1));
        head.addView(bar);
        TextView sub = Ui.body(c, "Give an app a daily allowance. Go over it and you get its own roasts, "
                + "plus an \"Are you sure?\" screen before you open it again.");
        sub.setPadding(dp(8), dp(6), 0, dp(14));
        head.addView(sub);

        LinearLayout search = Ui.row(c);
        search.setBackground(Ui.outlined(c, Ui.SURFACE, Ui.STROKE, 1, 16));
        search.setPadding(dp(14), 0, dp(14), 0);
        search.addView(Ui.icon(c, R.drawable.ic_search, Ui.FAINT, 18));
        EditText q = new EditText(c);
        q.setHint("Search apps");
        q.setHintTextColor(Ui.FAINT);
        q.setTextColor(Ui.TEXT);
        q.setTextSize(15);
        q.setSingleLine(true);
        q.setBackground(null);
        q.setPadding(dp(10), dp(12), 0, dp(12));
        q.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int x, int y, int z) {}
            @Override public void onTextChanged(CharSequence s, int x, int y, int z) { filter(s.toString()); }
            @Override public void afterTextChanged(Editable s) {}
        });
        search.addView(q, Ui.weight(1));
        LinearLayout.LayoutParams sl = Ui.matchWrap(c, 0, 0);
        sl.leftMargin = dp(8);
        head.addView(search, sl);

        count = Ui.text(c, "", 12, Ui.MUTED, Ui.MEDIUM);
        count.setLetterSpacing(0.06f);
        count.setPadding(dp(12), dp(16), 0, dp(4));
        head.addView(count);
        root.addView(head);

        ListView list = new ListView(c);
        list.setDivider(null);
        list.setSelector(new android.graphics.drawable.ColorDrawable(0));
        list.setPadding(dp(16), 0, dp(16), dp(24));
        list.setClipToPadding(false);
        list.setVerticalScrollBarEnabled(false);
        adapter = new BaseAdapter() {
            @Override public int getCount() { return shown.size(); }
            @Override public Object getItem(int i) { return shown.get(i); }
            @Override public long getItemId(int i) { return i; }
            @Override public View getView(int i, View v, ViewGroup p) { return row(shown.get(i), v, a); }
        };
        list.setAdapter(adapter);
        root.addView(list, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        filter("");
    }

    public View view() { return root; }

    /** Call after a limit changes. */
    public void refresh() { filter(query); }

    private int dp(float v) { return Ui.dp(c, v); }

    private void filter(String q) {
        query = q;
        String s = q.trim().toLowerCase(Locale.ROOT);
        shown.clear();
        int limited = 0;
        for (App app : all) {
            if (app.limitMin > 0) limited++;
            if (s.isEmpty() || app.label.toLowerCase(Locale.ROOT).contains(s)) shown.add(app);
        }
        count.setText(limited == 0 ? "NO LIMITS SET YET" : limited + (limited == 1 ? " APP LIMITED" : " APPS LIMITED"));
        adapter.notifyDataSetChanged();
    }

    private View row(App app, View recycled, Actions a) {
        LinearLayout r;
        ImageView icon;
        TextView label, sub, chip;
        if (recycled instanceof LinearLayout) {
            r = (LinearLayout) recycled;
            icon = (ImageView) r.getChildAt(0);
            LinearLayout t = (LinearLayout) r.getChildAt(1);
            label = (TextView) t.getChildAt(0);
            sub = (TextView) t.getChildAt(1);
            chip = (TextView) r.getChildAt(2);
        } else {
            r = Ui.row(c);
            r.setPadding(dp(12), dp(10), dp(12), dp(10));
            icon = new ImageView(c);
            r.addView(icon, new LinearLayout.LayoutParams(dp(40), dp(40)));
            LinearLayout t = Ui.column(c);
            t.setPadding(dp(14), 0, dp(10), 0);
            label = Ui.oneLine(Ui.text(c, "", 15, Ui.TEXT, Ui.MEDIUM));
            sub = Ui.text(c, "", 12, Ui.MUTED, Ui.REGULAR);
            sub.setPadding(0, dp(4), 0, 0);
            t.addView(label);
            t.addView(sub);
            r.addView(t, Ui.weight(1));
            chip = Ui.text(c, "", 13, Ui.MUTED, Ui.MEDIUM);
            chip.setPadding(dp(12), dp(7), dp(12), dp(7));
            r.addView(chip);
        }
        icon.setImageDrawable(app.icon);
        label.setText(app.label);
        boolean over = app.limitMin > 0 && app.todayMs > app.limitMin * 60_000L;
        sub.setText("Today " + DashboardScreen.fmt(app.todayMs) + (over ? "  ·  over limit" : ""));
        sub.setTextColor(over ? Ui.lighten(Ui.ACCENT, 0.25f) : Ui.MUTED);
        if (app.limitMin > 0) {
            chip.setText(DashboardScreen.fmt(app.limitMin * 60_000L) + " a day");
            chip.setTextColor(0xFFFFFFFF);
            chip.setBackground(Ui.gradient(c, Ui.ACCENT, Ui.ACCENT2, 14));
        } else {
            chip.setText("No limit");
            chip.setTextColor(Ui.MUTED);
            chip.setBackground(Ui.outlined(c, 0x00000000, Ui.STROKE, 1, 14));
        }
        r.setBackground(Ui.ripple(c, Ui.round(c, 0x00000000, 16), 16));
        r.setOnClickListener(v -> a.onPick(app));
        return r;
    }
}
