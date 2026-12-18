package com.guilttrip.app;

import android.app.Activity;
import android.content.ClipData;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import android.widget.Toast;

import com.guilttrip.app.ui.DashboardScreen;
import com.guilttrip.app.ui.ShareCard;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Shares today's roast card. The image is saved privately in the app's cache and handed
 * to the share sheet through this tiny provider, so no storage permission is needed.
 */
public class Share extends ContentProvider {

    public static final String AUTHORITY = "com.guilttrip.app.share";
    private static final String FILE = "guilt-trip-roast.png";

    /** Builds today's card and opens the share sheet. */
    public static void today(Activity a) {
        if (!ScreenTime.hasUsageAccess(a)) return;
        try {
            ScreenTime.Result r = ScreenTime.today(a);
            Bitmap card = ShareCard.render(a, cardData(a, r));
            File dir = new File(a.getCacheDir(), "share");
            //noinspection ResultOfMethodCallIgnored
            dir.mkdirs();
            try (FileOutputStream out = new FileOutputStream(new File(dir, FILE))) {
                card.compress(Bitmap.CompressFormat.PNG, 100, out);
            }
            card.recycle();

            Uri uri = Uri.parse("content://" + AUTHORITY + "/" + FILE);
            Intent send = new Intent(Intent.ACTION_SEND)
                    .setType("image/png")
                    .putExtra(Intent.EXTRA_STREAM, uri)
                    .putExtra(Intent.EXTRA_TEXT, Guilt.shareText(a)
                            + "\nhttps://github.com/latishchaitanya/guilt-trip-android")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            send.setClipData(ClipData.newRawUri("roast", uri));
            a.startActivity(Intent.createChooser(send, "Share your roast"));
            Prefs.setShared(a);
        } catch (Exception e) {
            Toast.makeText(a, "Couldn't make the card, sorry", Toast.LENGTH_SHORT).show();
        }
    }

    static ShareCard.Data cardData(Context c, ScreenTime.Result r) {
        long goalMs = Prefs.goalMinutes(c) * 60_000L;
        int tier = Guilt.tier(r.totalMs, goalMs);
        ShareCard.Data d = new ShareCard.Data();
        d.date = new SimpleDateFormat("EEE, d MMM", Locale.ENGLISH).format(new Date());
        d.time = ScreenTime.format(r.totalMs);
        d.goal = goalMs <= 0 ? "Goal: zero" : "of " + ScreenTime.format(goalMs) + " goal";
        d.level = "Level " + (tier + 1) + " · " + DashboardScreen.levelName(tier, goalMs <= 0);
        d.color = Guilt.TIER_COLORS[tier];
        d.roast = Guilt.message(c, r);
        d.unlocks = String.valueOf(r.unlocks);
        d.streak = String.valueOf(ScreenTime.streakBeforeToday(c, goalMs));
        if (r.topAppLabel != null) {
            d.topApp = r.topAppLabel;
            d.topAppTime = ScreenTime.format(r.topAppMs);
        }
        return d;
    }

    // ---------- the provider: serves only the one card file ----------

    @Override public boolean onCreate() { return true; }

    @Override public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        if (!FILE.equals(uri.getLastPathSegment())) throw new FileNotFoundException();
        File f = new File(new File(getContext().getCacheDir(), "share"), FILE);
        return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override public String getType(Uri uri) { return "image/png"; }

    @Override public Cursor query(Uri uri, String[] projection, String sel, String[] args, String sort) {
        File f = new File(new File(getContext().getCacheDir(), "share"), FILE);
        MatrixCursor c = new MatrixCursor(new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE});
        c.addRow(new Object[]{FILE, f.length()});
        return c;
    }

    @Override public Uri insert(Uri uri, ContentValues v) { return null; }
    @Override public int delete(Uri uri, String s, String[] a) { return 0; }
    @Override public int update(Uri uri, ContentValues v, String s, String[] a) { return 0; }
}
