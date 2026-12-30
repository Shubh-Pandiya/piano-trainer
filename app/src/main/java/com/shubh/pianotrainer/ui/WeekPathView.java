package com.shubh.pianotrainer.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.core.content.res.ResourcesCompat;
import com.google.android.material.color.MaterialColors;
import com.shubh.pianotrainer.R;

/** Seven-day journey: completed days filled with a check, the current day ringed, upcoming days outlined. */
public final class WeekPathView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float d;
    private int done;
    private boolean onDark;

    public WeekPathView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        t.setTextAlign(Paint.Align.CENTER);
        t.setTypeface(Typeface.create(ResourcesCompat.getFont(c, R.font.manrope), 800, false));
    }

    public void setDone(int done, boolean onDarkBackground) {
        this.done = done;
        this.onDark = onDarkBackground;
        setContentDescription("Week one: " + done + " of 7 days complete");
        invalidate();
    }

    @Override
    protected void onMeasure(int w, int h) {
        setMeasuredDimension(resolveSize((int) (320 * d), w), (int) (58 * d));
    }

    @Override
    protected void onDraw(@NonNull Canvas c) {
        int primary = onDark ? 0xFFF5BE48 : MaterialColors.getColor(this, androidx.appcompat.R.attr.colorPrimary);
        int onPrimary = onDark ? 0xFF261900 : MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnPrimary);
        int line = onDark ? 0x55FFFFFF : MaterialColors.getColor(this, com.google.android.material.R.attr.colorOutlineVariant);
        int label = onDark ? 0xCCFFFFFF : MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurfaceVariant);
        float r = 13 * d, cy = 18 * d;
        float pad = r + 2 * d;
        float step = (getWidth() - 2 * pad) / 6f;
        p.setStrokeWidth(3 * d);
        for (int i = 0; i < 6; i++) {
            p.setColor(i < done ? primary : line);
            c.drawLine(pad + i * step + r, cy, pad + (i + 1) * step - r, cy, p);
        }
        for (int i = 0; i < 7; i++) {
            float cx = pad + i * step;
            if (i < done) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(primary);
                c.drawCircle(cx, cy, r, p);
                p.setStyle(Paint.Style.STROKE);
                p.setColor(onPrimary);
                p.setStrokeWidth(2.4f * d);
                p.setStrokeCap(Paint.Cap.ROUND);
                c.drawLine(cx - 5 * d, cy, cx - 1.5f * d, cy + 4 * d, p);
                c.drawLine(cx - 1.5f * d, cy + 4 * d, cx + 5.5f * d, cy - 4 * d, p);
            } else {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth((i == done ? 3 : 2) * d);
                p.setColor(i == done ? primary : line);
                c.drawCircle(cx, cy, r - d, p);
                t.setColor(i == done ? primary : label);
                t.setTextSize(12 * d);
                c.drawText(String.valueOf(i + 1), cx, cy + 4.3f * d, t);
            }
            p.setStyle(Paint.Style.FILL);
            p.setStrokeWidth(3 * d);
            t.setColor(label);
            t.setTextSize(10 * d);
            c.drawText(i == done ? "Today" : "Day " + (i + 1), cx, getHeight() - 4 * d, t);
        }
    }
}
