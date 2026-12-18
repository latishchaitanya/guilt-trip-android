package com.guilttrip.app.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;

import com.guilttrip.app.R;

/** Draws the shareable roast card: a 1080×1920 image sized for WhatsApp status and stories. */
public final class ShareCard {

    public static final int W = 1080, H = 1920;

    public static class Data {
        public String date = "";         // "Fri, 18 Dec"
        public String time = "";         // "3h 10m"
        public String goal = "";         // "of 2h goal" / "Goal: zero"
        public String level = "";        // "Level 4 · Way over"
        public int color = Ui.ACCENT;    // level colour
        public String roast = "";
        public String unlocks = "—", streak = "—", topApp = "—", topAppTime = "";
        public String footer = "Get roasted too: github.com/latishchaitanya/guilt-trip-android";
    }

    private ShareCard() {}

    public static Bitmap render(Context c, Data d) {
        Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        // Background: dark, warmed by the level colour towards the bottom
        p.setShader(new LinearGradient(0, 0, 0, H, Ui.BG, blend(Ui.BG, d.color, 0.22f), Shader.TileMode.CLAMP));
        cv.drawRect(0, 0, W, H, p);
        p.setShader(null);

        // Header: logo + name + date
        float x0 = 90;
        p.setShader(new LinearGradient(x0, 110, x0 + 96, 206, Ui.ACCENT, Ui.ACCENT2, Shader.TileMode.CLAMP));
        cv.drawRoundRect(new RectF(x0, 110, x0 + 96, 206), 30, 30, p);
        p.setShader(null);
        Drawable fg = c.getDrawable(R.drawable.ic_launcher_fg);
        if (fg != null) {
            cv.save();
            cv.clipRect(x0, 110, x0 + 96, 206);
            fg.setBounds((int) x0 - 17, 93, (int) x0 + 113, 223);
            fg.draw(cv);
            cv.restore();
        }
        TextPaint t = text(c, 40, Ui.TEXT, Ui.BOLD);
        t.setLetterSpacing(0.12f);
        cv.drawText("GUILT TRIP", x0 + 126, 172, t);
        TextPaint dt = text(c, 34, Ui.MUTED, Ui.REGULAR);
        dt.setTextAlign(Paint.Align.RIGHT);
        cv.drawText(d.date, W - 90, 170, dt);

        // Lay out the roast first, so the middle block can be centred vertically
        TextPaint roast = text(c, 62, 0xFFFFFFFF, Ui.BOLD);
        int textW = W - 2 * 90 - 2 * 70;
        StaticLayout sl = layout(roast, "“" + d.roast + "”", textW, 4);
        while (sl.getLineCount() > 4 && roast.getTextSize() > 40) {
            roast.setTextSize(roast.getTextSize() - 4);
            sl = layout(roast, "“" + d.roast + "”", textW, 4);
        }
        float boxH = sl.getHeight() + 2 * 70;
        float blockTop = 370, blockBottom = 960 + boxH + 80 + 200;
        float oy = Math.max(0, ((H - 200) - 260 - (blockBottom - blockTop)) / 2f - (blockTop - 260));

        // Big number
        TextPaint lab = text(c, 34, Ui.MUTED, Ui.MEDIUM);
        lab.setLetterSpacing(0.14f);
        lab.setTextAlign(Paint.Align.CENTER);
        cv.drawText("TODAY'S SCREEN TIME", W / 2f, 420 + oy, lab);
        TextPaint big = text(c, 230, Ui.lighten(d.color, 0.35f), Ui.BLACK);
        big.setTextAlign(Paint.Align.CENTER);
        fitWidth(big, d.time, W - 160);
        cv.drawText(d.time, W / 2f, 640 + oy, big);
        TextPaint goal = text(c, 40, Ui.MUTED, Ui.REGULAR);
        goal.setTextAlign(Paint.Align.CENTER);
        cv.drawText(d.goal, W / 2f, 720 + oy, goal);

        // Level chip
        TextPaint chip = text(c, 36, Ui.lighten(d.color, 0.5f), Ui.MEDIUM);
        float cw = chip.measureText(d.level) + 64;
        RectF cr = new RectF(W / 2f - cw / 2, 780 + oy, W / 2f + cw / 2, 856 + oy);
        p.setColor(Ui.alpha(d.color, 0.30f));
        cv.drawRoundRect(cr, 38, 38, p);
        chip.setTextAlign(Paint.Align.CENTER);
        cv.drawText(d.level, W / 2f, 830 + oy, chip);

        // The roast, as a big pill in the level colour
        float top = 960 + oy;
        RectF box = new RectF(90, top, W - 90, top + boxH);
        p.setColor(d.color);
        cv.drawRoundRect(box, 64, 64, p);
        cv.save();
        cv.translate(90 + 70, top + 70);
        sl.draw(cv);
        cv.restore();

        // Stats
        float sy = top + boxH + 80;
        String[][] stats = {{d.unlocks, "Unlocks"}, {d.streak, "Day streak"}, {d.topApp, d.topAppTime.isEmpty() ? "Top app" : "Top · " + d.topAppTime}};
        float tileW = (W - 2 * 90 - 2 * 30) / 3f;
        for (int i = 0; i < 3; i++) {
            float x = 90 + i * (tileW + 30);
            RectF r = new RectF(x, sy, x + tileW, sy + 200);
            p.setColor(Ui.alpha(0xFFFFFFFF, 0.06f));
            cv.drawRoundRect(r, 40, 40, p);
            TextPaint v = text(c, 58, Ui.TEXT, Ui.BOLD);
            fitWidth(v, stats[i][0], tileW - 60);
            cv.drawText(stats[i][0], x + 36, sy + 100, v);
            TextPaint n = text(c, 30, Ui.MUTED, Ui.REGULAR);
            cv.drawText(TextUtils.ellipsize(stats[i][1], n, tileW - 60, TextUtils.TruncateAt.END).toString(), x + 36, sy + 158, n);
        }

        // Footer
        TextPaint f = text(c, 32, Ui.lighten(Ui.MUTED, 0.1f), Ui.REGULAR);
        f.setTextAlign(Paint.Align.CENTER);
        cv.drawText(d.footer, W / 2f, H - 110, f);
        return b;
    }

    private static TextPaint text(Context c, float px, int color, android.graphics.Typeface tf) {
        TextPaint t = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        t.setTextSize(px);
        t.setColor(color);
        t.setTypeface(tf);
        return t;
    }

    private static void fitWidth(TextPaint t, String s, float max) {
        while (t.measureText(s) > max && t.getTextSize() > 20) t.setTextSize(t.getTextSize() - 4);
    }

    private static StaticLayout layout(TextPaint p, String s, int w, int maxLines) {
        return StaticLayout.Builder.obtain(s, 0, s.length(), p, w)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(0, 1.12f)
                .setIncludePad(false)
                .build();
    }

    private static int blend(int a, int b, float f) {
        int r = Math.round(((a >> 16) & 0xFF) * (1 - f) + ((b >> 16) & 0xFF) * f);
        int g = Math.round(((a >> 8) & 0xFF) * (1 - f) + ((b >> 8) & 0xFF) * f);
        int bl = Math.round((a & 0xFF) * (1 - f) + (b & 0xFF) * f);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }
}
