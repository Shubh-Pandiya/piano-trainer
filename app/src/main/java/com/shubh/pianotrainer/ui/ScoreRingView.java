package com.shubh.pianotrainer.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import androidx.annotation.NonNull;
import androidx.core.content.res.ResourcesCompat;
import com.google.android.material.color.MaterialColors;
import com.shubh.pianotrainer.R;

/** Animated circular score (0–100%) with a centered value and caption. */
public final class ScoreRingView extends View {
    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final float d;
    private float shown;
    private String value = "—", caption = "";
    private int color;

    public ScoreRingView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        track.setStyle(Paint.Style.STROKE);
        arc.setStyle(Paint.Style.STROKE);
        arc.setStrokeCap(Paint.Cap.ROUND);
        text.setTextAlign(Paint.Align.CENTER);
        Typeface tf = ResourcesCompat.getFont(c, R.font.manrope);
        text.setTypeface(Typeface.create(tf, 800, false));
        color = MaterialColors.getColor(c, androidx.appcompat.R.attr.colorPrimary, 0);
    }

    /** @param fraction 0..1, or negative for "no score". */
    public void setScore(float fraction, String caption, int color) {
        this.caption = caption;
        this.color = color;
        value = fraction < 0 ? "—" : Math.round(fraction * 100) + "%";
        setContentDescription(caption + ": " + (fraction < 0 ? "none" : value));
        ValueAnimator a = ValueAnimator.ofFloat(0, Math.max(0, fraction));
        a.setDuration(1100);
        a.setStartDelay(200);
        a.setInterpolator(new DecelerateInterpolator(2f));
        a.addUpdateListener(v -> {
            shown = (float) v.getAnimatedValue();
            invalidate();
        });
        a.start();
    }

    @Override
    protected void onMeasure(int w, int h) {
        int s = (int) (128 * d);
        setMeasuredDimension(resolveSize(s, w), resolveSize((int) (s + 22 * d), h));
    }

    @Override
    protected void onDraw(@NonNull Canvas c) {
        float size = Math.min(getWidth(), getHeight() - 22 * d);
        float stroke = 11 * d;
        float cx = getWidth() / 2f;
        r.set(cx - size / 2 + stroke, stroke, cx + size / 2 - stroke, size - stroke);
        track.setStrokeWidth(stroke);
        track.setColor(MaterialColors.getColor(this, com.google.android.material.R.attr.colorSurfaceContainerHighest));
        c.drawArc(r, 0, 360, false, track);
        arc.setStrokeWidth(stroke);
        arc.setColor(color);
        if (shown > 0) c.drawArc(r, -90, 360 * shown, false, arc);
        text.setColor(MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurface));
        text.setTextSize(26 * d);
        c.drawText(value, cx, r.centerY() + 9 * d, text);
        text.setTextSize(12 * d);
        text.setColor(MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurfaceVariant));
        c.drawText(caption, cx, getHeight() - 4 * d, text);
    }
}
