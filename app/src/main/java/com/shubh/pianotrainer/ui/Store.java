package com.shubh.pianotrainer.ui;

import android.content.Context;
import android.content.SharedPreferences;
import com.shubh.pianotrainer.core.Progress;
import java.time.LocalDate;

/** On-device persistence (no account, no network). */
public final class Store {
    private static final String PREFS = "progress";
    private static final String KEY = "data";

    private Store() {}

    public static Progress load(Context c) {
        return Progress.parse(prefs(c).getString(KEY, null));
    }

    public static void save(Context c, Progress p) {
        prefs(c).edit().putString(KEY, p.serialize()).apply();
    }

    public static void reset(Context c) {
        prefs(c).edit().clear().apply();
    }

    public static long today() {
        return LocalDate.now().toEpochDay();
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
