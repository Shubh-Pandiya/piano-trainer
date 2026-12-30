package com.shubh.pianotrainer.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.SparseArray;
import android.util.SparseIntArray;
import android.util.SparseLongArray;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.core.content.res.ResourcesCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat;
import androidx.customview.widget.ExploreByTouchHelper;
import com.shubh.pianotrainer.R;
import com.shubh.pianotrainer.core.Notes;
import com.shubh.pianotrainer.core.Sargam;
import com.shubh.pianotrainer.core.Step;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A realistic, multi-touch two-octave keyboard (C3–C5): ivory and ebony keys with depth, a felt strip,
 * pressed-key travel, animated right/wrong glows, finger-number bubbles, and per-key TalkBack access.
 */
public final class PianoView extends View {

    public interface Listener {
        void onKeyDown(int midi, long uptimeMs);
    }

    /** Hand colours are fixed (not theme-tinted) so right/left hand coding never changes. */
    public static final int RH = Color.rgb(63, 75, 168);
    public static final int LH = Color.rgb(183, 121, 31);
    public static final int GOOD = Color.rgb(30, 158, 74);
    public static final int BAD = Color.rgb(217, 48, 37);
    private static final long FLASH_MS = 480;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shadow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Map<Integer, RectF> rects = new HashMap<>();
    private final SparseIntArray targets = new SparseIntArray();
    private final SparseIntArray marks = new SparseIntArray();
    private final SparseIntArray flashColor = new SparseIntArray();
    private final SparseLongArray flashStart = new SparseLongArray();
    private final SparseArray<Integer> pointerKey = new SparseArray<>();
    private final SparseIntArray downCount = new SparseIntArray();
    private final RectF tmp = new RectF();
    private final Path path = new Path();
    private final float d;
    private final KeyAccess access;
    private Listener listener;
    private boolean showNames = true;
    private boolean sargam;
    private boolean rightHandOnly;
    private int low = Notes.LOW, high = Notes.HIGH;
    private float keysTop, keysBottom, whiteW;
    private Shader whiteShader, whitePressedShader, blackShader, blackFaceShader, feltShader, housingShader, topShadowShader;

    public PianoView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        Typeface tf = ResourcesCompat.getFont(c, R.font.manrope);
        text.setTypeface(tf == null ? Typeface.DEFAULT_BOLD : Typeface.create(tf, 700, false));
        text.setTextAlign(Paint.Align.CENTER);
        shadow.setColor(Color.TRANSPARENT);
        setFocusable(true);
        access = new KeyAccess();
        ViewCompat.setAccessibilityDelegate(this, access);
        setContentDescription("Piano keyboard, " + Notes.name(low) + " to " + Notes.name(high));
    }

    public void setListener(Listener l) { listener = l; }

    /** Visible key range; lessons only target C3–C5, so a wider range just adds context keys. */
    public void setRange(int lowMidi, int highMidi) {
        low = lowMidi;
        high = highMidi;
        setContentDescription("Piano keyboard, " + Notes.name(low) + " to " + Notes.name(high));
        if (getWidth() > 0) onSizeChanged(getWidth(), getHeight(), getWidth(), getHeight());
        invalidate();
        access.invalidateRoot();
    }

    public void setShowNames(boolean b) { showNames = b; invalidate(); }

    public boolean isShowingNames() { return showNames; }

    public void setSargam(boolean enabled) { sargam = enabled; invalidateKeys(); }

    /** Songs are right-hand arrangements even below middle C. */
    public void setRightHandOnly(boolean b) { rightHandOnly = b; invalidateKeys(); }

    private boolean left(int midi) { return !rightHandOnly && Step.isLeftHand(midi); }

    public void clearTargets() { targets.clear(); invalidateKeys(); }

    public void setTargets(Step step) {
        targets.clear();
        if (step != null) for (int i = 0; i < step.midis.length; i++) targets.put(step.midis[i], step.fingers[i]);
        invalidateKeys();
    }

    public void mark(int midi, int color) { marks.put(midi, color); invalidateKeys(); }

    public void clearMarks() {
        marks.clear();
        flashColor.clear();
        flashStart.clear();
        invalidateKeys();
    }

    public void flash(int midi, int color) {
        flashColor.put(midi, color);
        flashStart.put(midi, SystemClock.uptimeMillis());
        postInvalidateOnAnimation();
    }

    private void invalidateKeys() {
        invalidate();
        access.invalidateRoot();
    }

    // ---------- layout ----------

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        rects.clear();
        float side = 6 * d;
        keysTop = 12 * d;
        keysBottom = h - 6 * d;
        int whites = 0;
        for (int m = low; m <= high; m++) if (!Notes.isBlack(m)) whites++;
        whiteW = (w - 2 * side) / whites;
        float x = side;
        float blackBottom = keysTop + (keysBottom - keysTop) * 0.62f;
        for (int m = low; m <= high; m++) {
            if (!Notes.isBlack(m)) {
                rects.put(m, new RectF(x, keysTop, x + whiteW, keysBottom));
                x += whiteW;
            } else {
                float bw = whiteW * 0.58f;
                // Slight offsets like a real keyboard: C#/F# sit left, D#/A# sit right.
                int pc = m % 12;
                float shift = (pc == 1 || pc == 6) ? -bw * 0.12f : (pc == 3 || pc == 10) ? bw * 0.12f : 0;
                rects.put(m, new RectF(x - bw / 2 + shift, keysTop, x + bw / 2 + shift, blackBottom));
            }
        }
        float kh = keysBottom - keysTop;
        whiteShader = new LinearGradient(0, keysTop, 0, keysBottom,
                new int[]{0xFFE9E5DC, 0xFFFFFFFF, 0xFFFBFAF6, 0xFFF1EEE7},
                new float[]{0f, 0.06f, 0.85f, 1f}, Shader.TileMode.CLAMP);
        whitePressedShader = new LinearGradient(0, keysTop, 0, keysBottom,
                new int[]{0xFFD6D1C6, 0xFFEDEAE3, 0xFFEFECE5, 0xFFE6E2DA},
                new float[]{0f, 0.1f, 0.85f, 1f}, Shader.TileMode.CLAMP);
        blackShader = new LinearGradient(0, keysTop, 0, blackBottom, 0xFF45454D, 0xFF0A0A0D, Shader.TileMode.CLAMP);
        blackFaceShader = new LinearGradient(0, keysTop, 0, blackBottom, 0xFF1C1C21, 0xFF2E2E35, Shader.TileMode.CLAMP);
        feltShader = new LinearGradient(0, 6 * d, 0, keysTop, 0xFF8E1B2E, 0xFF5A0F1C, Shader.TileMode.CLAMP);
        housingShader = new LinearGradient(0, 0, 0, h, 0xFF2C2C34, 0xFF111116, Shader.TileMode.CLAMP);
        topShadowShader = new LinearGradient(0, keysTop, 0, keysTop + Math.min(14 * d, kh * 0.12f),
                0x55000000, 0x00000000, Shader.TileMode.CLAMP);
    }

    // ---------- drawing ----------

    @Override
    protected void onDraw(@NonNull Canvas c) {
        if (rects.isEmpty()) return;
        long now = SystemClock.uptimeMillis();
        boolean animating = false;

        paint.setColor(Color.BLACK); // shaders inherit the paint alpha
        paint.setShader(housingShader);
        tmp.set(0, 0, getWidth(), getHeight());
        c.drawRoundRect(tmp, 14 * d, 14 * d, paint);
        paint.setColor(Color.BLACK); // shaders inherit the paint alpha
        paint.setShader(feltShader);
        c.drawRect(6 * d, 6 * d, getWidth() - 6 * d, keysTop, paint);
        paint.setShader(null);

        float lip = 9 * d;
        for (int m = low; m <= high; m++) {
            if (Notes.isBlack(m)) continue;
            RectF r = rects.get(m);
            boolean down = downCount.get(m) > 0;
            float inset = 0.75f * d;
            roundedBottom(r.left + inset, r.top, r.right - inset, r.bottom, 5 * d);
            paint.setColor(Color.BLACK); // shaders inherit the paint alpha
            paint.setShader(down ? whitePressedShader : whiteShader);
            c.drawPath(path, paint);
            paint.setShader(null);
            // Front lip: shorter when the key is pressed down.
            float l = down ? lip * 0.35f : lip;
            paint.setColor(down ? 0xFFD3CEC3 : 0xFFE2DDD3);
            roundedBottom(r.left + inset, r.bottom - l, r.right - inset, r.bottom, 5 * d);
            c.drawPath(path, paint);
            animating |= drawOverlay(c, m, r, false, now);
            if (showNames) {
                text.setTextSize(Math.min(12 * d, whiteW * 0.3f));
                text.setColor(0xFF8C877E);
                c.drawText(sargam ? Sargam.label(m) : Notes.name(m),
                        r.centerX(), r.bottom - lip - 8 * d, text);
            }
            if (m == Notes.MIDDLE_C) {
                paint.setColor(RH);
                c.drawCircle(r.centerX(), r.bottom - lip - (showNames ? 26 : 10) * d, 3 * d, paint);
            }
        }
        paint.setColor(Color.BLACK); // shaders inherit the paint alpha
        paint.setShader(topShadowShader);
        c.drawRect(6 * d, keysTop, getWidth() - 6 * d, keysTop + 14 * d, paint);
        paint.setShader(null);

        for (int m = low; m <= high; m++) {
            if (!Notes.isBlack(m)) continue;
            RectF r = rects.get(m);
            boolean down = downCount.get(m) > 0;
            shadow.setColor(0xFF000000);
            shadow.setShadowLayer(5 * d, 1.5f * d, (down ? 1.5f : 3.5f) * d, 0x88000000);
            roundedBottom(r.left, r.top, r.right, r.bottom, 3 * d);
            c.drawPath(path, shadow);
            paint.setColor(Color.BLACK); // shaders inherit the paint alpha
            paint.setShader(blackShader);
            c.drawPath(path, paint);
            float faceBottom = r.bottom - (down ? 3 : 9) * d;
            paint.setColor(Color.BLACK); // shaders inherit the paint alpha
            paint.setShader(blackFaceShader);
            roundedBottom(r.left + 2.2f * d, r.top, r.right - 2.2f * d, faceBottom, 2.5f * d);
            c.drawPath(path, paint);
            paint.setShader(null);
            paint.setColor(0x33FFFFFF);
            c.drawRect(r.left + 2.2f * d, r.top, r.left + 3.2f * d, faceBottom - 3 * d, paint);
            animating |= drawOverlay(c, m, r, true, now);
            if (showNames && sargam && targets.get(m) <= 0) {
                text.setTextSize(Math.min(11 * d, r.width() * 0.26f));
                text.setColor(0xFFE0DDE7);
                c.drawText(Sargam.label(m), r.centerX(), faceBottom - 5 * d, text);
            }
        }
        if (animating) postInvalidateOnAnimation();
    }

    private boolean drawOverlay(Canvas c, int m, RectF r, boolean black, long now) {
        boolean animating = false;
        if (targets.indexOfKey(m) >= 0) {
            int col = left(m) ? LH : RH;
            paint.setColor(withAlpha(col, black ? 150 : 70));
            roundedBottom(r.left + d, r.top, r.right - d, r.bottom, black ? 3 * d : 5 * d);
            c.drawPath(path, paint);
            paint.setColor(col);
            c.drawRect(r.left + 3 * d, r.bottom - (black ? 5 : 13) * d, r.right - 3 * d, r.bottom - (black ? 3 : 11) * d, paint);
            int finger = targets.get(m);
            if (finger > 0) {
                float rad = Math.min(r.width() * 0.4f, 16 * d);
                float cy = black ? r.bottom - rad - 9 * d : r.bottom - rad - 40 * d;
                shadow.setColor(col);
                shadow.setShadowLayer(4 * d, 0, 2 * d, 0x66000000);
                c.drawCircle(r.centerX(), cy, rad, shadow);
                paint.setColor(Color.WHITE);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(1.5f * d);
                c.drawCircle(r.centerX(), cy, rad, paint);
                paint.setStyle(Paint.Style.FILL);
                text.setColor(Color.WHITE);
                text.setTextSize(rad * 1.15f);
                c.drawText(String.valueOf(finger), r.centerX(), cy + rad * 0.4f, text);
            }
        }
        if (marks.indexOfKey(m) >= 0) {
            paint.setColor(withAlpha(marks.get(m), black ? 170 : 90));
            roundedBottom(r.left + d, r.top, r.right - d, r.bottom, 5 * d);
            c.drawPath(path, paint);
        }
        if (flashColor.indexOfKey(m) >= 0) {
            float t = (now - flashStart.get(m)) / (float) FLASH_MS;
            if (t >= 1) {
                flashColor.delete(m);
                flashStart.delete(m);
            } else {
                float a = (1 - t) * (1 - t);
                paint.setColor(withAlpha(flashColor.get(m), (int) (a * (black ? 230 : 170))));
                roundedBottom(r.left + d, r.top, r.right - d, r.bottom, 5 * d);
                c.drawPath(path, paint);
                animating = true;
            }
        }
        return animating;
    }

    private void roundedBottom(float l, float t, float r, float b, float rad) {
        path.reset();
        path.addRoundRect(l, t, r, b, new float[]{0, 0, 0, 0, rad, rad, rad, rad}, Path.Direction.CW);
    }

    private static int withAlpha(int color, int alpha) {
        return Color.argb(Math.max(0, Math.min(255, alpha)), Color.red(color), Color.green(color), Color.blue(color));
    }

    // ---------- input ----------

    private int keyAt(float x, float y) {
        for (int m = low; m <= high; m++) {
            RectF r = rects.get(m);
            if (Notes.isBlack(m) && r != null && r.contains(x, y)) return m;
        }
        for (int m = low; m <= high; m++) {
            RectF r = rects.get(m);
            if (!Notes.isBlack(m) && r != null && x >= r.left && x < r.right && y >= 0 && y <= getHeight()) return m;
        }
        return -1;
    }

    private void press(int key, long time) {
        Haptics.key(this);
        if (listener != null) listener.onKeyDown(key, time);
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
                    press(key, e.getEventTime());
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
    public boolean performClick() { return super.performClick(); }

    @Override
    protected boolean dispatchHoverEvent(MotionEvent event) {
        return access.dispatchHoverEvent(event) || super.dispatchHoverEvent(event);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        return access.dispatchKeyEvent(event) || super.dispatchKeyEvent(event);
    }

    @Override
    protected void onFocusChanged(boolean gain, int direction, Rect previous) {
        super.onFocusChanged(gain, direction, previous);
        access.onFocusChanged(gain, direction, previous);
    }

    static String spokenName(int midi) {
        String l = Notes.letter(midi);
        String base = l.length() > 1 ? l.charAt(0) + " sharp" : l;
        return base + " " + (midi / 12 - 1) + (midi == Notes.MIDDLE_C ? ", middle C" : "");
    }

    /** Exposes each key to TalkBack/Switch Access as its own button. */
    private final class KeyAccess extends ExploreByTouchHelper {
        KeyAccess() { super(PianoView.this); }

        @Override
        protected int getVirtualViewAt(float x, float y) {
            int k = keyAt(x, y);
            return k < 0 ? ExploreByTouchHelper.INVALID_ID : k;
        }

        @Override
        protected void getVisibleVirtualViews(List<Integer> ids) {
            for (int m = low; m <= high; m++) ids.add(m);
        }

        @Override
        protected void onPopulateNodeForVirtualView(int id, @NonNull AccessibilityNodeInfoCompat node) {
            StringBuilder sb = new StringBuilder(spokenName(id));
            if (sargam && showNames) sb.append(", ").append(Sargam.spoken(id));
            if (targets.indexOfKey(id) >= 0) {
                sb.append(", next note").append(targets.get(id) > 0 ? ", finger " + targets.get(id) : "")
                        .append(left(id) ? ", left hand" : ", right hand");
            }
            node.setContentDescription(sb.toString());
            node.setClassName("android.widget.Button");
            node.addAction(AccessibilityNodeInfoCompat.ACTION_CLICK);
            RectF r = rects.get(id);
            Rect b = new Rect();
            if (r != null) {
                if (Notes.isBlack(id)) r.round(b);
                else b.set((int) r.left, (int) (keysTop + (keysBottom - keysTop) * 0.62f), (int) r.right, (int) r.bottom);
            }
            if (b.isEmpty()) b.set(0, 0, 1, 1);
            node.setBoundsInParent(b);
        }

        @Override
        protected boolean onPerformActionForVirtualView(int id, int action, Bundle args) {
            if (action == AccessibilityNodeInfoCompat.ACTION_CLICK) {
                press(id, SystemClock.uptimeMillis());
                sendEventForVirtualView(id, android.view.accessibility.AccessibilityEvent.TYPE_VIEW_CLICKED);
                return true;
            }
            return false;
        }
    }
}
