package com.shubh.pianotrainer.update;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

/** Background check: posts one system notification per new version. Works without a token; quiet on errors and rate limits. */
public final class UpdateWorker extends Worker {
    public UpdateWorker(@NonNull Context c, @NonNull WorkerParameters p) {
        super(c, p);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context c = getApplicationContext();
        if (!UpdateManager.canCheck(c)) return Result.success();
        try {
            UpdateManager.Available a = UpdateManager.check(c);
            if (a != null && UpdateManager.claimNotification(c, a)) UpdateNotifier.show(c, a);
        } catch (java.io.IOException e) {
            if (UpdateManager.isRateLimited(e)) return Result.success();
            return getRunAttemptCount() < 2 ? Result.retry() : Result.success();
        } catch (Exception ignored) {
            // Authentication or parsing problems are surfaced only on a manual check in Settings.
        }
        return Result.success();
    }
}
