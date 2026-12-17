package com.guilttrip.app;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Pick apps whose time doesn't count (calls, maps, music, payments…). */
public class AllowListActivity extends Activity {

    private static final int BG = 0xFF111114, CARD = 0xFF1D1D22, TEXT = 0xFFF2F2F5, MUTED = 0xFF9A9AA5;

    private static final class App {
        final String pkg, label;
        App(String pkg, String label) { this.pkg = pkg; this.label = label; }
    }

    private final List<App> all = new ArrayList<>();
    private final List<App> shown = new ArrayList<>();
    private final Map<String, Drawable> icons = new HashMap<>();
    private Set<String> allowed;
    private Set<String> original;
    private BaseAdapter adapter;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        allowed = Prefs.allowList(this);
        original = new HashSet<>(allowed);
        loadApps();

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setBackgroundColor(BG);
        col.setPadding(dp(18), dp(30), dp(18), 0);

        TextView title = text("Apps that don't count", 22, TEXT);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        col.addView(title);
        TextView sub = text("Time in ticked apps is ignored: no screen time, no roasts.", 13, MUTED);
        sub.setPadding(0, dp(4), 0, dp(12));
        col.addView(sub);

        EditText search = new EditText(this);
        search.setHint("Search apps");
        search.setHintTextColor(MUTED);
        search.setTextColor(TEXT);
        search.setSingleLine(true);
        search.setPadding(dp(14), dp(10), dp(14), dp(10));
        GradientDrawable sb = new GradientDrawable();
        sb.setColor(CARD);
        sb.setCornerRadius(dp(12));
        search.setBackground(sb);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int c, int d) {}
            @Override public void onTextChanged(CharSequence s, int a, int c, int d) { filter(s.toString()); }
            @Override public void afterTextChanged(Editable s) {}
        });
        col.addView(search, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        ListView list = new ListView(this);
        list.setDivider(null);
        list.setPadding(0, dp(8), 0, dp(16));
        list.setClipToPadding(false);
        adapter = new BaseAdapter() {
            @Override public int getCount() { return shown.size(); }
            @Override public Object getItem(int i) { return shown.get(i); }
            @Override public long getItemId(int i) { return i; }
            @Override public View getView(int i, View v, ViewGroup parent) { return row(shown.get(i), v); }
        };
        list.setAdapter(adapter);
        col.addView(list, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        setContentView(col);
        filter("");
    }

    @Override protected void onPause() {
        super.onPause();
        if (!allowed.equals(original)) {
            Prefs.setAllowList(this, allowed);
            ScreenTime.invalidate(this); // recount today and past days with the new list
            Guilt.reshuffle();
            original = new HashSet<>(allowed);
        }
    }

    private void loadApps() {
        PackageManager pm = getPackageManager();
        Intent launch = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        Set<String> seen = new HashSet<>();
        for (ResolveInfo ri : pm.queryIntentActivities(launch, 0)) {
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(getPackageName()) || !seen.add(pkg)) continue;
            all.add(new App(pkg, ri.loadLabel(pm).toString()));
        }
        Collections.sort(all, (a, b) -> {
            boolean aa = allowed.contains(a.pkg), bb = allowed.contains(b.pkg);
            if (aa != bb) return aa ? -1 : 1;
            return a.label.compareToIgnoreCase(b.label);
        });
    }

    private void filter(String q) {
        String s = q.trim().toLowerCase(Locale.ROOT);
        shown.clear();
        for (App a : all) {
            if (s.isEmpty() || a.label.toLowerCase(Locale.ROOT).contains(s)) shown.add(a);
        }
        adapter.notifyDataSetChanged();
    }

    private View row(App app, View recycled) {
        LinearLayout row;
        ImageView icon;
        TextView label;
        CheckBox box;
        if (recycled instanceof LinearLayout) {
            row = (LinearLayout) recycled;
            icon = (ImageView) row.getChildAt(0);
            label = (TextView) row.getChildAt(1);
            box = (CheckBox) row.getChildAt(2);
        } else {
            row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(4), dp(8), dp(4), dp(8));
            icon = new ImageView(this);
            row.addView(icon, new LinearLayout.LayoutParams(dp(36), dp(36)));
            label = text("", 15, TEXT);
            label.setPadding(dp(14), 0, dp(8), 0);
            row.addView(label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            box = new CheckBox(this);
            box.setClickable(false);
            row.addView(box);
        }
        Drawable d = icons.get(app.pkg);
        if (d == null) {
            try { d = getPackageManager().getApplicationIcon(app.pkg); } catch (Exception ignored) {}
            if (d != null) icons.put(app.pkg, d);
        }
        icon.setImageDrawable(d);
        label.setText(app.label);
        box.setChecked(allowed.contains(app.pkg));
        row.setOnClickListener(v -> {
            if (!allowed.remove(app.pkg)) allowed.add(app.pkg);
            adapter.notifyDataSetChanged();
        });
        return row;
    }

    private TextView text(String s, float sp, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        return t;
    }

    private int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
