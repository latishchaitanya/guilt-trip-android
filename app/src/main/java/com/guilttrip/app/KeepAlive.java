package com.guilttrip.app;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;
import android.provider.Settings;

import java.util.Locale;

/**
 * Some phone brands kill background apps to save battery, which makes the pill vanish.
 * This asks Android not to, and opens the brand's own "autostart" screen where one exists.
 */
final class KeepAlive {
    private KeepAlive() {}

    static boolean isExempt(Activity a) {
        PowerManager pm = a.getSystemService(PowerManager.class);
        return pm != null && pm.isIgnoringBatteryOptimizations(a.getPackageName());
    }

    static void requestExemption(Activity a) {
        try {
            a.startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:" + a.getPackageName())));
        } catch (Exception e) {
            tryStart(a, new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
        }
    }

    private static String brand() {
        return (Build.MANUFACTURER + " " + Build.BRAND).toLowerCase(Locale.ROOT);
    }

    /** Brand name for the button, or null if this phone doesn't need an extra step. */
    static String brandName() {
        String b = brand();
        if (b.contains("xiaomi") || b.contains("redmi") || b.contains("poco")) return "Xiaomi";
        if (b.contains("samsung")) return "Samsung";
        if (b.contains("oppo")) return "Oppo";
        if (b.contains("realme")) return "Realme";
        if (b.contains("oneplus")) return "OnePlus";
        if (b.contains("vivo") || b.contains("iqoo")) return "Vivo";
        return null;
    }

    /** Plain steps for the brand's own battery settings. */
    static String brandSteps() {
        String n = brandName();
        if (n == null) return "";
        switch (n) {
            case "Xiaomi":
                return "Turn on Autostart for Guilt Trip, then set Battery saver to \"No restrictions\".";
            case "Samsung":
                return "Battery › Background usage limits › Never sleeping apps › add Guilt Trip.";
            case "Vivo":
                return "Battery › Background power consumption › Guilt Trip › Allow.";
            default: // Oppo, Realme, OnePlus (ColorOS)
                return "Turn on Auto launch for Guilt Trip, and allow background activity in its battery settings.";
        }
    }

    /** Opens the brand's autostart/battery screen, or this app's settings page as a fallback. */
    static void openBrandSettings(Activity a) {
        String n = brandName();
        ComponentName[] targets = new ComponentName[0];
        if ("Xiaomi".equals(n)) {
            targets = new ComponentName[]{
                    new ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")};
        } else if ("Oppo".equals(n) || "Realme".equals(n) || "OnePlus".equals(n)) {
            targets = new ComponentName[]{
                    new ComponentName("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"),
                    new ComponentName("com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity"),
                    new ComponentName("com.oplus.safecenter", "com.oplus.safecenter.permission.startup.StartupAppListActivity"),
                    new ComponentName("com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity")};
        } else if ("Vivo".equals(n)) {
            targets = new ComponentName[]{
                    new ComponentName("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"),
                    new ComponentName("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager")};
        } else if ("Samsung".equals(n)) {
            targets = new ComponentName[]{
                    new ComponentName("com.samsung.android.lool", "com.samsung.android.sm.battery.ui.BatteryActivity")};
        }
        for (ComponentName cn : targets) {
            if (tryStart(a, new Intent().setComponent(cn).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) return;
        }
        tryStart(a, new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + a.getPackageName())));
    }

    private static boolean tryStart(Activity a, Intent i) {
        try {
            a.startActivity(i);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
