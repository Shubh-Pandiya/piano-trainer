package com.shubh.pianotrainer.update;

import android.content.Context;

/** Release builds have no test hooks. */
final class DebugHooks {
    private DebugHooks() {}

    static UpdateManager.Available fakeUpdate(Context c, long installedCode) {
        return null;
    }
}
