package com.guilttrip.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** Progress ring: today's screen time against the goal. Over 100% it laps round in a brighter shade. */
public class RingView extends View {
    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint lap = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private float progress; // 1.0 = goal reached

    public RingView(Context c) {
        super(c);
        float w = Ui.dp(c, 14);
        for (Paint p : new Paint[]{track, arc, lap}) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(w);
            p.setStrokeCap(Paint.Cap.ROUND);
        }
        track.setColor(Ui.SURFACE2);
        setColor(Ui.ACCENT);
    }

    public void setColor(int color) {
        arc.setColor(color);
        lap.setColor(Ui.lighten(color, 0.45f));
        invalidate();
    }

    public void setProgress(float p) {
        progress = Math.max(0, p);
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        float pad = track.getStrokeWidth() / 2f + 2;
        box.set(pad, pad, getWidth() - pad, getHeight() - pad);
        canvas.drawArc(box, 0, 360, false, track);
        float first = Math.min(progress, 1f) * 360f;
        if (first > 0.5f) canvas.drawArc(box, -90, first, false, arc);
        if (progress > 1f) {
            float second = Math.min(progress - 1f, 1f) * 360f;
            canvas.drawArc(box, -90, second, false, lap);
        }
    }
}
