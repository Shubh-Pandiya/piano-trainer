package com.shubh.pianotrainer.ui;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.shubh.pianotrainer.BuildConfig;
import com.shubh.pianotrainer.R;
import com.shubh.pianotrainer.core.UpdateSchedule;
import com.shubh.pianotrainer.update.UpdateManager;
import com.shubh.pianotrainer.update.UpdateNotifier;

/**
 * "Update available — please update" dialog. Shown after a throttled check on launch / return to the app, or when
 * the update notification is tapped. Never interrupts a lesson; "Later" snoozes the same version for a day.
 */
final class UpdatePrompter {
    private static final int REQ_NOTIFICATIONS = 7301;
    private static AlertDialog showing;

    private UpdatePrompter() {}

    static void onResume(BaseActivity a) {
        Intent i = a.getIntent();
        boolean fromNotification = i != null && i.getBooleanExtra(UpdateNotifier.EXTRA_SHOW_UPDATE, false);
        if (fromNotification) i.removeExtra(UpdateNotifier.EXTRA_SHOW_UPDATE);
        if (!a.allowsUpdatePrompt()) return;
        if (a instanceof MainActivity && !Store.load(a).history.isEmpty()) requestNotificationsOnce(a);
        if (UpdateManager.cachedAvailable(a) == null) UpdateNotifier.cancel(a);
        maybeShow(a, fromNotification);
        UpdateManager.checkIfDue(a, () -> {
            a.onUpdateStateChanged();
            maybeShow(a, false);
        });
    }

    private static void maybeShow(BaseActivity a, boolean force) {
        if (a.isFinishing() || a.isDestroyed() || !a.isResumedNow()) return;
        if (showing != null && showing.isShowing()) return;
        UpdateManager.Available av = UpdateManager.cachedAvailable(a);
        if (av == null || (!force && !UpdateManager.shouldPrompt(a, av))) return;
        UpdateNotifier.cancel(a);

        View v = LayoutInflater.from(a).inflate(R.layout.dialog_update, null, false);
        ((TextView) v.findViewById(R.id.updVersion)).setText(av.versionName + "  ·  you have " + BuildConfig.VERSION_NAME);
        ((TextView) v.findViewById(R.id.updLead)).setText("A new version of Piano Trainer is ready. Please update to get the latest lessons and fixes.");
        String notes = UpdateSchedule.shortNotes(av.notes);
        TextView n = v.findViewById(R.id.updNotes);
        n.setText(notes);
        int vis = notes.isEmpty() ? View.GONE : View.VISIBLE;
        n.setVisibility(vis);
        v.findViewById(R.id.updNotesLabel).setVisibility(vis);

        showing = new MaterialAlertDialogBuilder(a, R.style.ThemeOverlay_PT_UpdateDialog)
                .setIcon(R.drawable.ic_cloud_download)
                .setTitle("Update available — please update")
                .setView(v)
                .setPositiveButton("Update now", (d, w) -> {
                    Haptics.confirm(v);
                    a.startActivity(new Intent(a, SettingsActivity.class).putExtra(SettingsActivity.EXTRA_AUTO_UPDATE, true));
                })
                .setNegativeButton("Later", (d, w) -> later(a, av))
                .setOnCancelListener(d -> later(a, av))
                .setOnDismissListener(d -> showing = null)
                .show();
    }

    private static void later(Activity a, UpdateManager.Available av) {
        UpdateManager.snooze(a, av);
        requestNotificationsOnce(a);
    }

    /**
     * Asks for POST_NOTIFICATIONS once, at a moment where the benefit is obvious: back on the home screen after the
     * first finished session, or after "Later". Denial only disables the system notification; the dialog still works.
     */
    static void requestNotificationsOnce(Activity a) {
        if (Build.VERSION.SDK_INT < 33 || !UpdateManager.canCheck(a)) return;
        if (ContextCompat.checkSelfPermission(a, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return;
        android.content.SharedPreferences p = a.getSharedPreferences("update_ui", Context.MODE_PRIVATE);
        if (p.getBoolean("askedNotifications", false)) return;
        p.edit().putBoolean("askedNotifications", true).apply();
        ActivityCompat.requestPermissions(a, new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIFICATIONS);
    }
}
