package com.shubh.pianotrainer.update;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Debug-build only: lets an emulator test exercise the real prompt, worker and notification paths without a
 * GitHub token. Set via {@link DebugUpdateReceiver} from adb. Not compiled into release builds.
 */
final class DebugHooks {
    static final String PREFS = "debug_update";

    private DebugHooks() {}

    static UpdateManager.Available fakeUpdate(Context c, long installedCode) {
        SharedPreferences p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String name = p.getString("name", null);
        if (name == null) return null;
        return new UpdateManager.Available(name, installedCode + 1,
                "https://api.github.com/repos/Shubh-Pandiya/piano-trainer/releases/assets/0", -1, p.getString("notes", ""));
    }
}
