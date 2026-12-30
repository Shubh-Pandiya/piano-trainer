package com.shubh.pianotrainer.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.SparseArray;
import android.util.SparseIntArray;
import android.view.MotionEvent;
import android.view.View;
import com.shubh.pianotrainer.core.Notes;
import com.shubh.pianotrainer.core.Step;
import java.util.HashMap;
import java.util.Map;

/** Multi-touch two-octave keyboard (C3–C5) with target highlights, finger numbers and right/wrong flashes. */
public final class PianoView extends View {

    public interface Listener {
        void onKeyDown(int midi, long uptimeMs);
    }

    public static final int RH = Color.rgb(33, 150, 243);
    public static final int LH = Color.rgb(255, 152, 0);
    public static final int GOOD = Color.rgb(67, 160, 71);
    public static final int BAD = Color.rgb(229, 57, 53);

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Map<Integer, RectF> rects = new HashMap<>();
    private final SparseIntArray targets = new SparseIntArray(); // midi -> finger (0 = no number)
    private final SparseIntArray marks = new SparseIntArray();   // midi -> persistent color
    private final SparseIntArray flash = new SparseIntArray();   // midi -> temporary color
    private final SparseArray<Integer> pointerKey = new SparseArray<>();
    private final SparseIntArray downCount = new SparseIntArray();
    private Listener listener;
    private boolean showNames = true;
    private final float density;

    public PianoView(Context c) {
        super(c);
        density = c.getResources().getDisplayMetrics().density;
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setColor(Color.rgb(60, 60, 60));
        stroke.setStrokeWidth(density);
        text.setTextAlign(Paint.Align.CENTER);
        setContentDescription("Piano keyboard from C3 to C5");
    }

    public void setListener(Listener l) {
        listener = l;
    }

    public void setShowNames(boolean b) {
        showNames = b;
        invalidate();
    }

    public boolean isShowingNames() {
        return showNames;
    }

    public void clearTargets() {
        targets.clear();
        invalidate();
    }

    public void setTargets(Step step) {
        targets.clear();
        if (step != null) for (int i = 0; i < step.midis.length; i++) targets.put(step.midis[i], step.fingers[i]);
        invalidate();
    }

    public void setTarget(int midi, int finger) {
        targets.put(midi, finger);
        invalidate();
    }

    public void mark(int midi, int color) {
        marks.put(midi, color);
        invalidate();
    }

    public void clearMarks() {
        marks.clear();
        flash.clear();
        invalidate();
    }

    public void flash(int midi, int color) {
        flash.put(midi, color);
        invalidate();
        postDelayed(() -> {
            if (flash.get(midi) == color) {
                flash.delete(midi);
                invalidate();
            }
        }, 350);
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        rects.clear();
        int whites = 0;
        for (int m = Notes.LOW; m <= Notes.HIGH; m++) if (!Notes.isBlack(m)) whites++;
        float ww = (float) w / whites;
        float x = 0;
        for (int m = Notes.LOW; m <= Notes.HIGH; m++) {
            if (!Notes.isBlack(m)) {
                rects.put(m, new RectF(x, 0, x + ww, h));
                x += ww;
            } else {
                float bw = ww * 0.6f;
                rects.put(m, new RectF(x - bw / 2, 0, x + bw / 2, h * 0.6f));
            }
        }
    }

    @Override
    protected void onDraw(Canvas c) {
        for (int pass = 0; pass < 2; pass++) {
            for (int m = Notes.LOW; m <= Notes.HIGH; m++) {
                boolean black = Notes.isBlack(m);
                if ((pass == 0) == black) continue;
                RectF r = rects.get(m);
                if (r == null) continue;
                int base = black ? Color.rgb(25, 25, 25) : Color.WHITE;
                int color = base;
                if (targets.indexOfKey(m) >= 0) color = blend(base, Step.isLeftHand(m) ? LH : RH, black ? 0.75f : 0.45f);
                if (marks.indexOfKey(m) >= 0) color = blend(base, marks.get(m), 0.6f);
                if (downCount.get(m) > 0) color = blend(color, Color.GRAY, 0.35f);
                if (flash.indexOfKey(m) >= 0) color = blend(base, flash.get(m), 0.8f);
                fill.setColor(color);
                c.drawRoundRect(r, 3 * density, 3 * density, fill);
                c.drawRoundRect(r, 3 * density, 3 * density, stroke);

                float cx = r.centerX();
                if (targets.indexOfKey(m) >= 0 && targets.get(m) > 0) {
                    float rad = Math.min(r.width() * 0.38f, 14 * density);
                    float cy = black ? r.bottom - rad - 6 * density : r.bottom - rad - 30 * density;
                    fill.setColor(Step.isLeftHand(m) ? LH : RH);
                    c.drawCircle(cx, cy, rad, fill);
                    text.setColor(Color.WHITE);
                    text.setFakeBoldText(true);
                    text.setTextSize(rad * 1.3f);
                    c.drawText(String.valueOf(targets.get(m)), cx, cy + rad * 0.45f, text);
                }
                if (!black) {
                    text.setFakeBoldText(false);
                    text.setTextSize(12 * density);
                    text.setColor(Color.rgb(90, 90, 90));
                    if (showNames) c.drawText(Notes.name(m), cx, r.bottom - 10 * density, text);
                    if (m == Notes.MIDDLE_C) {
                        fill.setColor(Color.rgb(90, 90, 90));
                        c.drawCircle(cx, r.bottom - (showNames ? 28 : 12) * density, 3 * density, fill);
                    }
                }
            }
        }
    }

    private static int blend(int a, int b, float t) {
        return Color.rgb(
                (int) (Color.red(a) * (1 - t) + Color.red(b) * t),
                (int) (Color.green(a) * (1 - t) + Color.green(b) * t),
                (int) (Color.blue(a) * (1 - t) + Color.blue(b) * t));
    }

    private int keyAt(float x, float y) {
        for (int m = Notes.LOW; m <= Notes.HIGH; m++) {
            RectF r = rects.get(m);
            if (Notes.isBlack(m) && r != null && r.contains(x, y)) return m;
        }
        for (int m = Notes.LOW; m <= Notes.HIGH; m++) {
            RectF r = rects.get(m);
            if (!Notes.isBlack(m) && r != null && r.contains(x, y)) return m;
        }
        return -1;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int action = e.getActionMasked();
        int idx = e.getActionIndex();
        switch (action) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN: {
                int key = keyAt(e.getX(idx), e.getY(idx));
                if (key >= 0) {
                    pointerKey.put(e.getPointerId(idx), key);
                    downCount.put(key, downCount.get(key) + 1);
                    if (listener != null) listener.onKeyDown(key, e.getEventTime());
                    invalidate();
                }
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP:
            case MotionEvent.ACTION_CANCEL: {
                if (action == MotionEvent.ACTION_CANCEL) {
                    pointerKey.clear();
                    downCount.clear();
                } else {
                    Integer key = pointerKey.get(e.getPointerId(idx));
                    pointerKey.remove(e.getPointerId(idx));
                    if (key != null) downCount.put(key, Math.max(0, downCount.get(key) - 1));
                }
                invalidate();
                if (action == MotionEvent.ACTION_UP) performClick();
                return true;
            }
            default:
                return true;
        }
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }
}
