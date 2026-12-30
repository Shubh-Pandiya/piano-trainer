package com.shubh.pianotrainer.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;
import com.shubh.pianotrainer.core.Notes;
import com.shubh.pianotrainer.core.Step;
import java.util.List;

/** Beginner rhythm strip: one box per step, width proportional to beats, with note, finger and "ta" syllable. */
public final class StepStripView extends View {
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float d;
    private List<Step> steps;
    private int current = -1;
    private boolean hidden;

    public StepStripView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        text.setTextAlign(Paint.Align.CENTER);
    }

    public void setSteps(List<Step> steps, boolean hideAfterFirst) {
        this.steps = steps;
        this.hidden = hideAfterFirst;
        this.current = -1;
        requestLayout();
        invalidate();
    }

    public void setCurrent(int i) {
        current = i;
        invalidate();
    }

    public float xOf(int index) {
        float x = 0;
        for (int i = 0; i < index && steps != null && i < steps.size(); i++) x += unit() * (float) steps.get(i).beats;
        return x;
    }

    private float unit() {
        return 46 * d;
    }

    @Override
    protected void onMeasure(int w, int h) {
        float total = steps == null ? 0 : unit() * (float) Step.totalBeats(steps);
        setMeasuredDimension((int) Math.max(total + 4 * d, getSuggestedMinimumWidth()), (int) (64 * d));
    }

    @Override
    protected void onDraw(Canvas c) {
        if (steps == null) return;
        boolean night = (getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        float x = 0;
        for (int i = 0; i < steps.size(); i++) {
            Step s = steps.get(i);
            float w = unit() * (float) s.beats;
            RectF r = new RectF(x + 2 * d, 2 * d, x + w - 2 * d, getHeight() - 2 * d);
            boolean left = Step.isLeftHand(s.midis[0]) && s.midis.length == 1;
            int base = left ? PianoView.LH : PianoView.RH;
            fill.setColor(i == current ? base : Color.argb(night ? 90 : 50, Color.red(base), Color.green(base), Color.blue(base)));
            c.drawRoundRect(r, 6 * d, 6 * d, fill);
            int fg = i == current ? Color.WHITE : (night ? Color.WHITE : Color.rgb(30, 30, 30));
            text.setColor(fg);
            boolean hide = hidden && i > 0;
            StringBuilder names = new StringBuilder();
            StringBuilder fingers = new StringBuilder();
            for (int k = s.midis.length - 1; k >= 0; k--) {
                if (names.length() > 0) {
                    names.append('+');
                    fingers.append('+');
                }
                names.append(Notes.letter(s.midis[k]));
                fingers.append(s.fingers[k]);
            }
            text.setFakeBoldText(true);
            text.setTextSize(13 * d);
            c.drawText(hide ? "?" : names.toString(), r.centerX(), r.top + 18 * d, text);
            text.setFakeBoldText(false);
            text.setTextSize(11 * d);
            c.drawText(hide ? "" : "f " + fingers, r.centerX(), r.top + 34 * d, text);
            c.drawText(s.syllable(), r.centerX(), r.top + 52 * d, text);
            x += w;
        }
    }
}
