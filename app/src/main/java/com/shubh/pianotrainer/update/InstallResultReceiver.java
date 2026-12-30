package com.shubh.pianotrainer.update;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.os.Build;
import android.widget.Toast;

/** Receives PackageInstaller results; on PENDING_USER_ACTION it opens Android's own install confirmation screen. */
public final class InstallResultReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        int status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent confirm = Build.VERSION.SDK_INT >= 33
                    ? intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent.class)
                    : intent.getParcelableExtra(Intent.EXTRA_INTENT);
            if (confirm != null) {
                confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                c.startActivity(confirm);
            }
            UpdateManager.setStatus(c, "Waiting for your confirmation in Android's installer…");
            return;
        }
        String msg = status == PackageInstaller.STATUS_SUCCESS ? "Update installed."
                : "Install did not complete: " + intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
        UpdateManager.setStatus(c, msg);
        if (status == PackageInstaller.STATUS_SUCCESS) {
            //noinspection ResultOfMethodCallIgnored
            UpdateManager.apkFile(c).delete();
        }
        Toast.makeText(c, msg, Toast.LENGTH_LONG).show();
    }
}
