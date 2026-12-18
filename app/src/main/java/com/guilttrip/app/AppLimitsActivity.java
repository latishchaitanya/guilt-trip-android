package com.guilttrip.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;

import com.guilttrip.app.ui.LimitsScreen;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Set a daily time limit per app. */
public class AppLimitsActivity extends Activity {

    private static final int[] CHOICES = {0, 15, 30, 45, 60, 90, 120, 180};
    private static final String[] CHOICE_NAMES = {"No limit", "15 min", "30 min", "45 min", "1 hour", "1 hour 30 min", "2 hours", "3 hours"};

    private LimitsScreen screen;
    private boolean changed;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Map<String, Integer> limits = Prefs.appLimits(this);
        ScreenTime.Result today = ScreenTime.hasUsageAccess(this) ? ScreenTime.today(this) : null;
        Set<String> skip = Prefs.allowList(this); // apps that don't count can't be limited

        PackageManager pm = getPackageManager();
        List<LimitsScreen.App> apps = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        Intent launch = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        for (ResolveInfo ri : pm.queryIntentActivities(launch, 0)) {
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(getPackageName()) || skip.contains(pkg) || !seen.add(pkg)) continue;
            Integer lim = limits.get(pkg);
            apps.add(new LimitsScreen.App(pkg, ri.loadLabel(pm).toString(), ri.loadIcon(pm),
                    today == null ? 0 : today.appMs(pkg), lim == null ? 0 : lim));
        }
        // Limited apps first, then the ones you use most today
        Collections.sort(apps, (x, y) -> {
            if ((x.limitMin > 0) != (y.limitMin > 0)) return x.limitMin > 0 ? -1 : 1;
            if (x.todayMs != y.todayMs) return Long.compare(y.todayMs, x.todayMs);
            return x.label.compareToIgnoreCase(y.label);
        });

        screen = new LimitsScreen(this, apps, new LimitsScreen.Actions() {
            @Override public void onBack() { finish(); }
            @Override public void onPick(LimitsScreen.App app) { choose(app); }
        });
        setContentView(screen.view());
    }

    private void choose(LimitsScreen.App app) {
        int sel = 0;
        for (int i = 0; i < CHOICES.length; i++) if (CHOICES[i] == app.limitMin) sel = i;
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Daily limit for " + app.label)
                .setSingleChoiceItems(CHOICE_NAMES, sel, (d, which) -> {
                    app.limitMin = CHOICES[which];
                    Prefs.setAppLimit(this, app.pkg, app.limitMin);
                    changed = true;
                    screen.refresh();
                    d.dismiss();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override protected void onPause() {
        super.onPause();
        if (changed) {
            Guilt.reshuffle();
            OverlayService.poke(this);
            changed = false;
        }
    }
}
