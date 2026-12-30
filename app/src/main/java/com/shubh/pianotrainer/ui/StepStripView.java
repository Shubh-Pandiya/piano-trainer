package com.shubh.pianotrainer.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.core.content.res.ResourcesCompat;
import com.google.android.material.color.MaterialColors;
import com.shubh.pianotrainer.R;
import com.shubh.pianotrainer.core.Notes;
import com.shubh.pianotrainer.core.Sargam;
import com.shubh.pianotrainer.core.Step;
import java.util.List;

/** Beginner rhythm strip: one pill per step, width proportional to beats, with note, finger and "ta" syllable. */
public final class StepStripView extends View {
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final float d;
    private final Typeface bold, regular;
    private List<Step> steps;
    private int current = -1;
    private boolean hidden;
    private boolean sargam;
    private boolean rightHandOnly;

    public void setRightHandOnly(boolean b) { rightHandOnly = b; }

    public void setSargam(boolean enabled) { sargam = enabled; }

    public StepStripView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        Typeface tf = ResourcesCompat.getFont(c, R.font.manrope);
        bold = Typeface.create(tf, 800, false);
        regular = Typeface.create(tf, 600, false);
        text.setTextAlign(Paint.Align.CENTER);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    }

    public void setSteps(List<Step> steps, boolean hideAfterFirst) {
        this.steps = steps;
        this.hidden = hideAfterFirst;
        this.current = -1;
        StringBuilder sb = new StringBuilder("Notes: ");
        for (int i = 0; i < steps.size(); i++) {
            if (hideAfterFirst && i > 0) {
                sb.append(", then from memory");
                break;
            }
            Step s = steps.get(i);
            sb.append(i == 0 ? "" : ", ").append(PianoView.spokenName(s.midis[0]).replace(", middle C", ""));
            if (sargam && s.midis.length == 1) sb.append(", ").append(Sargam.spoken(s.midis[0]));
            sb.append(" finger ").append(s.fingers[0]).append(" for ").append(fmt(s.beats)).append(s.beats == 1 ? " beat" : " beats");
        }
        setContentDescription(sb.toString());
        requestLayout();
        invalidate();
    }

    private static String fmt(double b) {
        return b == Math.floor(b) ? String.valueOf((int) b) : String.valueOf(b);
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
        return 50 * d;
    }

    @Override
    protected void onMeasure(int w, int h) {
        float total = steps == null ? 0 : unit() * (float) Step.totalBeats(steps);
        setMeasuredDimension((int) Math.max(total + 8 * d, getSuggestedMinimumWidth()), (int) ((sargam ? 78 : 66) * d));
    }

    @Override
    protected void onDraw(@NonNull Canvas c) {
        if (steps == null) return;
        int onSurface = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurface);
        int container = MaterialColors.getColor(this, com.google.android.material.R.attr.colorSurfaceContainerHighest);
        float x = 4 * d;
        for (int i = 0; i < steps.size(); i++) {
            Step s = steps.get(i);
            float w = unit() * (float) s.beats;
            r.set(x + 3 * d, 4 * d, x + w - 3 * d, getHeight() - 4 * d);
            boolean left = !rightHandOnly && Step.isLeftHand(s.midis[0]) && s.midis.length == 1;
            int hand = left ? PianoView.LH : PianoView.RH;
            boolean cur = i == current;
            boolean past = current >= 0 && i < current;
            fill.setColor(cur ? hand : container);
            if (cur) fill.setShadowLayer(6 * d, 0, 2 * d, 0x44000000);
            else fill.clearShadowLayer();
            c.drawRoundRect(r, 14 * d, 14 * d, fill);
            fill.clearShadowLayer();
            fill.setColor(cur ? Color.WHITE : hand);
            c.drawRoundRect(r.left + 8 * d, r.top + 5 * d, r.right - 8 * d, r.top + 8 * d, 2 * d, 2 * d, fill);

            int fg = cur ? Color.WHITE : onSurface;
            text.setColor(past ? withAlpha(fg, 120) : fg);
            boolean hide = hidden && i > 0;
            StringBuilder names = new StringBuilder(), fingers = new StringBuilder();
            for (int k = s.midis.length - 1; k >= 0; k--) {
                if (names.length() > 0) {
                    names.append('+');
                    fingers.append('·');
                }
                names.append(Notes.letter(s.midis[k]));
                fingers.append(s.fingers[k]);
            }
            text.setTypeface(bold);
            text.setTextSize(15 * d);
            c.drawText(hide ? "?" : names.toString(), r.centerX(), r.top + 27 * d, text);
            boolean showSargam = sargam && !hide && s.midis.length == 1;
            if (showSargam) {
                text.setTypeface(bold);
                text.setTextSize(12 * d);
                int sc = cur ? Color.WHITE : MaterialColors.getColor(this, androidx.appcompat.R.attr.colorPrimary);
                text.setColor(past ? withAlpha(sc, 120) : sc);
                c.drawText(Sargam.label(s.midis[0]), r.centerX(), r.top + 44 * d, text);
                text.setColor(past ? withAlpha(fg, 120) : fg);
            }
            text.setTypeface(regular);
            text.setTextSize(11 * d);
            c.drawText((hide ? "" : fingers + "  ") + s.syllable(), r.centerX(), r.top + (showSargam ? 62 : 45) * d, text);
            x += w;
        }
    }

    private static int withAlpha(int c, int a) {
        return Color.argb(a, Color.red(c), Color.green(c), Color.blue(c));
    }
}
