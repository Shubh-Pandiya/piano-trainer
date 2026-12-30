package com.shubh.pianotrainer.ui;

import android.app.Application;
import com.google.android.material.color.DynamicColors;
import com.google.android.material.color.DynamicColorsOptions;

public final class PianoApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        // Brand palette by default; wallpaper-based Material You colors when the user opts in.
        DynamicColors.applyToActivitiesIfAvailable(this, new DynamicColorsOptions.Builder()
                .setPrecondition((activity, theme) -> Prefs.dynamicColor(activity))
                .build());
        com.shubh.pianotrainer.update.UpdateScheduler.ensureScheduled(this);
    }
}
