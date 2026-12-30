package com.shubh.pianotrainer.update;

import android.content.Context;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import java.util.concurrent.TimeUnit;

/** Schedules the once-a-day, network-constrained background update check. */
public final class UpdateScheduler {
    static final String WORK = "daily-update-check";

    private UpdateScheduler() {}

    private static Constraints constraints() {
        return new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build();
    }

    public static void ensureScheduled(Context c) {
        PeriodicWorkRequest req = new PeriodicWorkRequest.Builder(UpdateWorker.class, 24, TimeUnit.HOURS, 4, TimeUnit.HOURS)
                .setConstraints(constraints())
                .build();
        WorkManager.getInstance(c).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, req);
    }

    /** Immediate one-off run (debug test hook). */
    static void runOnce(Context c) {
        WorkManager.getInstance(c).enqueue(new OneTimeWorkRequest.Builder(UpdateWorker.class).setConstraints(constraints()).build());
    }
}
