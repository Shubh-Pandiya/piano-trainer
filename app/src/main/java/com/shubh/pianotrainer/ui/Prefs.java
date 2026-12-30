package com.shubh.pianotrainer.ui;

import android.content.Context;
import android.content.SharedPreferences;

/** Small user settings (separate from learning progress). */
public final class Prefs {
    public static final String KEYBOARD_YES = "yes";
    public static final String KEYBOARD_SOMETIMES = "sometimes";
    public static final String KEYBOARD_NOT_YET = "no";

    private Prefs() {}

    private static SharedPreferences p(Context c) {
        return c.getSharedPreferences("settings", Context.MODE_PRIVATE);
    }

    public static boolean onboarded(Context c) { return p(c).getBoolean("onboarded", false); }
    public static void setOnboarded(Context c) { p(c).edit().putBoolean("onboarded", true).apply(); }
    public static boolean dynamicColor(Context c) { return p(c).getBoolean("dynamic", false); }
    public static void setDynamicColor(Context c, boolean v) { p(c).edit().putBoolean("dynamic", v).apply(); }
    public static boolean haptics(Context c) { return p(c).getBoolean("haptics", true); }
    public static void setHaptics(Context c, boolean v) { p(c).edit().putBoolean("haptics", v).apply(); }
    public static String keyboard(Context c) { return p(c).getString("keyboard", KEYBOARD_SOMETIMES); }
    public static void setKeyboard(Context c, String v) { p(c).edit().putString("keyboard", v).apply(); }
    public static void reset(Context c) { p(c).edit().clear().apply(); }
}
