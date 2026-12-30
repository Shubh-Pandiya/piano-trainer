package com.shubh.pianotrainer.update;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Debug builds only, and only reachable by holders of DUMP (adb shell):
 * am broadcast -a com.shubh.pianotrainer.debug.FAKE_UPDATE -p com.shubh.pianotrainer.debug --es name v9.9.9 [--ez run_worker true]
 * am broadcast -a com.shubh.pianotrainer.debug.FAKE_UPDATE -p com.shubh.pianotrainer.debug --ez clear true
 */
public final class DebugUpdateReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        if (i.getBooleanExtra("clear", false)) {
            c.getSharedPreferences(DebugHooks.PREFS, Context.MODE_PRIVATE).edit().clear().commit();
            UpdateManager.resetState(c);
            return;
        }
        c.getSharedPreferences(DebugHooks.PREFS, Context.MODE_PRIVATE).edit()
                .putString("name", i.getStringExtra("name") == null ? "v9.9.9" : i.getStringExtra("name"))
                .putString("notes", i.getStringExtra("notes") == null
                        ? "## What's new\n- Update prompts when a new version is ready\n- Daily background check with a notification\n- Smoother lesson screens"
                        : i.getStringExtra("notes"))
                .commit();
        UpdateManager.resetState(c);
        if (i.getBooleanExtra("run_worker", false)) UpdateScheduler.runOnce(c);
    }
}
