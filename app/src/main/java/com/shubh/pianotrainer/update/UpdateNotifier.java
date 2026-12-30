package com.shubh.pianotrainer.update;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import com.shubh.pianotrainer.R;
import com.shubh.pianotrainer.ui.MainActivity;

/** System notification for an available update. Tapping it opens the app's update dialog. */
public final class UpdateNotifier {
    public static final String EXTRA_SHOW_UPDATE = "com.shubh.pianotrainer.SHOW_UPDATE";
    private static final String CHANNEL = "updates";
    private static final int ID = 1001;

    private UpdateNotifier() {}

    public static boolean canPost(Context c) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) return false;
        return NotificationManagerCompat.from(c).areNotificationsEnabled();
    }

    public static void ensureChannel(Context c) {
        NotificationChannel ch = new NotificationChannel(CHANNEL, "App updates", NotificationManager.IMPORTANCE_DEFAULT);
        ch.setDescription("Tells you when a new Piano Trainer version is ready to install.");
        c.getSystemService(NotificationManager.class).createNotificationChannel(ch);
    }

    public static void show(Context c, UpdateManager.Available a) {
        if (!canPost(c)) return; // in-app dialog still appears when the app is opened
        ensureChannel(c);
        Intent open = new Intent(c, MainActivity.class).putExtra(EXTRA_SHOW_UPDATE, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pi = PendingIntent.getActivity(c, ID, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        String text = "Piano Trainer " + a.versionName + " is ready. Tap to review and install.";
        NotificationCompat.Builder b = new NotificationCompat.Builder(c, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_update)
                .setColor(ContextCompat.getColor(c, R.color.md_primary))
                .setContentTitle("Update available — please update")
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
                .setContentIntent(pi)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true);
        try {
            NotificationManagerCompat.from(c).notify(ID, b.build());
        } catch (SecurityException ignored) {
            // Permission revoked between the check and the post.
        }
    }

    public static void cancel(Context c) {
        NotificationManagerCompat.from(c).cancel(ID);
    }
}
