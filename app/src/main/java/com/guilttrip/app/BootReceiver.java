package com.guilttrip.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;

/** Brings the pill back after the phone restarts or the app is updated, if it was on before. */
public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        String a = i.getAction();
        if (!Intent.ACTION_BOOT_COMPLETED.equals(a) && !Intent.ACTION_MY_PACKAGE_REPLACED.equals(a)) return;
        if (Prefs.enabled(c) && Settings.canDrawOverlays(c) && ScreenTime.hasUsageAccess(c)) {
            OverlayService.start(c);
            ReportReceiver.schedule(c);
        }
    }
}
