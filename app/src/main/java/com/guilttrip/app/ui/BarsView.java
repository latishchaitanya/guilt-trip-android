package com.guilttrip.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** Hour-by-hour bars for today. The worst hour is drawn in the accent colour. */
public class BarsView extends View {
    private final Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint label = new Paint(Paint.ANTI_ALIAS_FLAG);
    private long[] hours = new long[24];
    private int peak = -1;

    public BarsView(Context c) {
        super(c);
        label.setColor(Ui.FAINT);
        label.setTextSize(Ui.dp(c, 10));
        label.setTextAlign(Paint.Align.CENTER);
    }

    public void setHours(long[] h, int peakHour) {
        hours = h == null ? new long[24] : h;
        peak = peakHour;
        invalidate();
    }

    @Override protected void onDraw(Canvas cv) {
        float w = getWidth(), h = getHeight();
        float labelH = Ui.dp(getContext(), 16);
        float chartH = h - labelH;
        long max = 60 * 60_000L / 4; // scale to at least 15 minutes
        for (long x : hours) max = Math.max(max, x);
        float slot = w / 24f, bw = slot * 0.62f, r = bw / 2f;
        for (int i = 0; i < 24; i++) {
            float x = i * slot + (slot - bw) / 2f;
            float bh = Math.max(Ui.dp(getContext(), 3), chartH * hours[i] / (float) max);
            bar.setColor(i == peak ? Ui.ACCENT : (hours[i] > 0 ? Ui.lighten(Ui.SURFACE2, 0.25f) : Ui.SURFACE2));
            cv.drawRoundRect(new RectF(x, chartH - bh, x + bw, chartH), r, r, bar);
        }
        String[] marks = {"12a", "6a", "12p", "6p"};
        for (int k = 0; k < 4; k++) cv.drawText(marks[k], (k * 6 + 0.5f) * slot, h - 2, label);
    }
}
