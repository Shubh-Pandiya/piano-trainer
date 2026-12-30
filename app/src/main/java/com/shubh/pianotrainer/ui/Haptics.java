package com.shubh.pianotrainer.ui;

import android.view.HapticFeedbackConstants;
import android.view.View;

/** Purposeful haptics: a light tick per key, distinct confirm/reject on results. Respects the user setting. */
public final class Haptics {
    private Haptics() {}

    public static void key(View v) { fire(v, HapticFeedbackConstants.KEYBOARD_TAP); }
    public static void tick(View v) { fire(v, HapticFeedbackConstants.CLOCK_TICK); }
    public static void confirm(View v) { fire(v, HapticFeedbackConstants.CONFIRM); }
    public static void reject(View v) { fire(v, HapticFeedbackConstants.REJECT); }

    private static void fire(View v, int type) {
        if (v != null && Prefs.haptics(v.getContext())) v.performHapticFeedback(type);
    }
}
