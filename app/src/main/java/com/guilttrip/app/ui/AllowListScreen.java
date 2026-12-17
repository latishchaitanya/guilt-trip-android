package com.guilttrip.app.ui;

import android.content.Context;
import android.content.res.ColorStateList;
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
import java.util.Set;

/** "Apps that don't count": searchable list with tick boxes. */
public class AllowListScreen {

    public static class App {
        public final String pkg, label;
        public final Drawable icon;
        public App(String pkg, String label, Drawable icon) { this.pkg = pkg; this.label = label; this.icon = icon; }
    }

    public interface Actions {
        void onBack();
        void onChanged();
    }

    private final Context c;
    private final LinearLayout root;
    private final List<App> all;
    private final List<App> shown = new ArrayList<>();
    private final Set<String> selected;
    private final BaseAdapter adapter;
    private final TextView count;
    private final Actions a;

    public AllowListScreen(Context c, List<App> apps, Set<String> selected, Actions a) {
        this.c = c;
        this.all = apps;
        this.selected = selected;
        this.a = a;
        root = Ui.column(c);
        root.setBackgroundColor(Ui.BG);

        // Header
        LinearLayout head = Ui.column(c);
        head.setPadding(dp(12), dp(14), dp(20), dp(8));
        LinearLayout bar = Ui.row(c);
        FrameLayout back = new FrameLayout(c);
        back.setBackground(Ui.ripple(c, Ui.round(c, 0x00000000, 22), 22));
        back.addView(Ui.icon(c, R.drawable.ic_back, Ui.TEXT, 24), new FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER));
        back.setOnClickListener(v -> a.onBack());
        bar.addView(back, new LinearLayout.LayoutParams(dp(44), dp(44)));
        TextView title = Ui.text(c, "Apps that don't count", 20, Ui.TEXT, Ui.BOLD);
        title.setPadding(dp(6), 0, 0, 0);
        bar.addView(title, Ui.weight(1));
        head.addView(bar);
        TextView sub = Ui.body(c, "Time in ticked apps is ignored: no screen time, no roasts. Good for calls, maps, music and payments.");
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
            @Override public View getView(int i, View v, ViewGroup p) { return row(shown.get(i), v); }
        };
        list.setAdapter(adapter);
        root.addView(list, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        filter("");
    }

    public View view() { return root; }

    private int dp(float v) { return Ui.dp(c, v); }

    private void filter(String q) {
        String s = q.trim().toLowerCase(Locale.ROOT);
        shown.clear();
        for (App app : all) if (s.isEmpty() || app.label.toLowerCase(Locale.ROOT).contains(s)) shown.add(app);
        updateCount();
        adapter.notifyDataSetChanged();
    }

    private void updateCount() {
        int n = 0;
        for (App app : all) if (selected.contains(app.pkg)) n++;
        count.setText(n + " OF " + all.size() + " APPS IGNORED");
        count.setLetterSpacing(0.06f);
    }

    private View row(App app, View recycled) {
        LinearLayout r;
        ImageView icon;
        TextView label;
        FrameLayout box;
        if (recycled instanceof LinearLayout) {
            r = (LinearLayout) recycled;
            icon = (ImageView) r.getChildAt(0);
            label = (TextView) r.getChildAt(1);
            box = (FrameLayout) r.getChildAt(2);
        } else {
            r = Ui.row(c);
            r.setPadding(dp(12), dp(10), dp(12), dp(10));
            icon = new ImageView(c);
            r.addView(icon, new LinearLayout.LayoutParams(dp(40), dp(40)));
            label = Ui.oneLine(Ui.text(c, "", 15, Ui.TEXT, Ui.MEDIUM));
            label.setPadding(dp(14), 0, dp(10), 0);
            r.addView(label, Ui.weight(1));
            box = new FrameLayout(c);
            ImageView tick = Ui.icon(c, R.drawable.ic_check, 0xFFFFFFFF, 16);
            box.addView(tick, new FrameLayout.LayoutParams(dp(16), dp(16), Gravity.CENTER));
            r.addView(box, new LinearLayout.LayoutParams(dp(26), dp(26)));
        }
        boolean on = selected.contains(app.pkg);
        icon.setImageDrawable(app.icon);
        label.setText(app.label);
        box.setBackground(on ? Ui.gradient(c, Ui.ACCENT, Ui.ACCENT2, 8) : Ui.outlined(c, 0x00000000, Ui.FAINT, 1.5f, 8));
        box.getChildAt(0).setVisibility(on ? View.VISIBLE : View.INVISIBLE);
        r.setBackground(Ui.ripple(c, Ui.round(c, on ? Ui.alpha(Ui.ACCENT, 0.06f) : 0x00000000, 16), 16));
        r.setOnClickListener(v -> {
            if (!selected.remove(app.pkg)) selected.add(app.pkg);
            updateCount();
            adapter.notifyDataSetChanged();
            a.onChanged();
        });
        return r;
    }

    @SuppressWarnings("unused")
    private static ColorStateList tint(int c) { return ColorStateList.valueOf(c); }
}
