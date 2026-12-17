package com.guilttrip.app;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;

import com.guilttrip.app.ui.AllowListScreen;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Pick apps whose time doesn't count (calls, maps, music, payments…). */
public class AllowListActivity extends Activity {

    private Set<String> allowed;
    private Set<String> original;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        allowed = Prefs.allowList(this);
        original = new HashSet<>(allowed);

        PackageManager pm = getPackageManager();
        List<AllowListScreen.App> apps = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        Intent launch = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        for (ResolveInfo ri : pm.queryIntentActivities(launch, 0)) {
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(getPackageName()) || !seen.add(pkg)) continue;
            apps.add(new AllowListScreen.App(pkg, ri.loadLabel(pm).toString(), ri.loadIcon(pm)));
        }
        Collections.sort(apps, (x, y) -> {
            boolean xa = allowed.contains(x.pkg), ya = allowed.contains(y.pkg);
            if (xa != ya) return xa ? -1 : 1;
            return x.label.compareToIgnoreCase(y.label);
        });

        setContentView(new AllowListScreen(this, apps, allowed, new AllowListScreen.Actions() {
            @Override public void onBack() { finish(); }
            @Override public void onChanged() {}
        }).view());
    }

    @Override protected void onPause() {
        super.onPause();
        if (!allowed.equals(original)) {
            Prefs.setAllowList(this, allowed);
            ScreenTime.invalidate(this); // recount today and past days with the new list
            Guilt.reshuffle();
            OverlayService.poke(this);
            original = new HashSet<>(allowed);
        }
    }
}
