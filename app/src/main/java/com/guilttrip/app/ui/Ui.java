package com.guilttrip.app.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** The app's design system: colours, type, cards, rows and buttons. */
public final class Ui {
    private Ui() {}

    // Colours
    public static final int BG = 0xFF0F0F12;
    public static final int SURFACE = 0xFF19191F;
    public static final int SURFACE2 = 0xFF23232B;
    public static final int STROKE = 0xFF2C2C36;
    public static final int TEXT = 0xFFF4F4F7;
    public static final int MUTED = 0xFF9C9CA8;
    public static final int FAINT = 0xFF6B6B78;
    public static final int ACCENT = 0xFFFF5A4E;
    public static final int ACCENT2 = 0xFFFF8A3D;
    public static final int GOOD = 0xFF4CAF50;
    public static final int WARN = 0xFFFFB300;

    public static final Typeface REGULAR = Typeface.create("sans-serif", Typeface.NORMAL);
    public static final Typeface MEDIUM = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    public static final Typeface BOLD = Typeface.create("sans-serif", Typeface.BOLD);
    public static final Typeface BLACK = Typeface.create("sans-serif-black", Typeface.NORMAL);

    public static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    public static int alpha(int color, float a) {
        return (Math.round(a * 255) << 24) | (color & 0x00FFFFFF);
    }

    public static int lighten(int c, float f) {
        int r = (c >> 16) & 0xFF, g = (c >> 8) & 0xFF, b = c & 0xFF;
        r = r + Math.round((255 - r) * f);
        g = g + Math.round((255 - g) * f);
        b = b + Math.round((255 - b) * f);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    // ---------- text ----------

    public static TextView text(Context c, CharSequence s, float sp, int color, Typeface tf) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setTypeface(tf);
        t.setIncludeFontPadding(false);
        return t;
    }

    public static TextView body(Context c, CharSequence s) {
        TextView t = text(c, s, 13, MUTED, REGULAR);
        t.setLineSpacing(0, 1.25f);
        return t;
    }

    public static TextView sectionTitle(Context c, String s) {
        TextView t = text(c, s, 13, MUTED, MEDIUM);
        t.setLetterSpacing(0.04f);
        t.setPadding(dp(c, 4), 0, 0, 0);
        return t;
    }

    public static TextView oneLine(TextView t) {
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        return t;
    }

    // ---------- shapes ----------

    public static GradientDrawable round(Context c, int color, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(c, radiusDp));
        return d;
    }

    public static GradientDrawable outlined(Context c, int fill, int stroke, float strokeDp, float radiusDp) {
        GradientDrawable d = round(c, fill, radiusDp);
        d.setStroke(Math.max(1, dp(c, strokeDp)), stroke);
        return d;
    }

    public static GradientDrawable gradient(Context c, int from, int to, float radiusDp) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{from, to});
        d.setCornerRadius(dp(c, radiusDp));
        return d;
    }

    /** Adds a touch ripple on top of a background. */
    public static Drawable ripple(Context c, Drawable content, float radiusDp) {
        return new RippleDrawable(ColorStateList.valueOf(0x22FFFFFF), content, round(c, 0xFFFFFFFF, radiusDp));
    }

    // ---------- building blocks ----------

    public static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static LinearLayout card(Context c) {
        LinearLayout l = column(c);
        l.setBackground(outlined(c, SURFACE, STROKE, 1, 22));
        int p = dp(c, 18);
        l.setPadding(p, p, p, p);
        return l;
    }

    public static ImageView icon(Context c, int res, int tint, float sizeDp) {
        ImageView v = new ImageView(c);
        v.setImageResource(res);
        v.setImageTintList(ColorStateList.valueOf(tint));
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(c, sizeDp), dp(c, sizeDp)));
        return v;
    }

    /** An icon in a soft rounded square, tinted with the given colour. */
    public static FrameLayout iconTile(Context c, int res, int color, float sizeDp) {
        FrameLayout f = new FrameLayout(c);
        f.setBackground(round(c, alpha(color, 0.16f), sizeDp * 0.32f));
        ImageView i = new ImageView(c);
        i.setImageResource(res);
        i.setImageTintList(ColorStateList.valueOf(color));
        int s = dp(c, sizeDp * 0.5f);
        f.addView(i, new FrameLayout.LayoutParams(s, s, Gravity.CENTER));
        f.setLayoutParams(new LinearLayout.LayoutParams(dp(c, sizeDp), dp(c, sizeDp)));
        return f;
    }

    /** The app logo: the sad-phone mark on the brand gradient. */
    public static FrameLayout logo(Context c, float sizeDp) {
        FrameLayout logo = new FrameLayout(c);
        logo.setBackground(gradient(c, ACCENT, ACCENT2, sizeDp * 0.32f));
        ImageView fg = new ImageView(c);
        fg.setImageResource(com.guilttrip.app.R.drawable.ic_launcher_fg);
        int s = dp(c, sizeDp * 1.35f);
        logo.addView(fg, new FrameLayout.LayoutParams(s, s, Gravity.CENTER));
        logo.setLayoutParams(new LinearLayout.LayoutParams(dp(c, sizeDp), dp(c, sizeDp)));
        return logo;
    }

    public static TextView chip(Context c, String s, int color) {
        TextView t = text(c, s, 12, lighten(color, 0.35f), MEDIUM);
        t.setBackground(round(c, alpha(color, 0.18f), 20));
        t.setPadding(dp(c, 12), dp(c, 6), dp(c, 12), dp(c, 6));
        return t;
    }

    public static TextView primaryButton(Context c, String s) {
        TextView b = text(c, s, 16, 0xFFFFFFFF, MEDIUM);
        b.setGravity(Gravity.CENTER);
        b.setBackground(ripple(c, gradient(c, ACCENT, ACCENT2, 18), 18));
        b.setClickable(true);
        b.setFocusable(true);
        return b;
    }

    public static TextView secondaryButton(Context c, String s) {
        TextView b = text(c, s, 16, TEXT, MEDIUM);
        b.setGravity(Gravity.CENTER);
        b.setBackground(ripple(c, outlined(c, SURFACE, STROKE, 1, 18), 18));
        b.setClickable(true);
        b.setFocusable(true);
        return b;
    }

    public static View divider(Context c, float insetDp) {
        View v = new View(c);
        v.setBackgroundColor(STROKE);
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1);
        l.leftMargin = dp(c, insetDp);
        v.setLayoutParams(l);
        return v;
    }

    // ---------- layout params ----------

    public static LinearLayout.LayoutParams matchWrap(Context c, float topDp, float bottomDp) {
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        l.topMargin = dp(c, topDp);
        l.bottomMargin = dp(c, bottomDp);
        return l;
    }

    public static LinearLayout.LayoutParams weight(float w) {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, w);
    }

    public static LinearLayout.LayoutParams wrap() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }
}
