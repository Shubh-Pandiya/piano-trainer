package com.shubh.pianotrainer.update;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.os.Build;
import com.shubh.pianotrainer.BuildConfig;
import com.shubh.pianotrainer.core.UpdatePolicy;
import com.shubh.pianotrainer.core.UpdateSchedule;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Update check against the public GitHub repository's latest release. Works without a token; an optional saved token is
 * sent only to api.github.com (e.g. for a higher rate limit). Installation always needs user confirmation.
 */
public final class UpdateManager {
    private static final String PREFS = "update_state";

    public static final class Available {
        public final String versionName;
        public final long versionCode;
        public final String assetUrl;
        public final long size;
        public final String notes;

        Available(String versionName, long versionCode, String assetUrl, long size, String notes) {
            this.versionName = versionName;
            this.versionCode = versionCode;
            this.assetUrl = assetUrl;
            this.size = size;
            this.notes = notes;
        }
    }

    public interface ProgressListener {
        void onProgress(long bytes, long total);
    }

    private UpdateManager() {}

    public static long installedVersionCode(Context c) {
        try {
            PackageInfo pi = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            return pi.getLongVersionCode();
        } catch (PackageManager.NameNotFoundException e) {
            return BuildConfig.VERSION_CODE;
        }
    }

    /** Update checks are on by default: the release repository is public, so no token is needed. */
    public static boolean canCheck(Context c) {
        return UpdatePolicy.isValidRepo(BuildConfig.UPDATE_REPO);
    }

    /**
     * Foreground check on launch / return to the app, throttled by {@link UpdateSchedule#FOREGROUND_INTERVAL_MS}.
     * Silent: errors (offline, GitHub rate limit) are only shown when the user checks manually in Settings.
     */
    public static void checkIfDue(Activity a, Runnable onDone) {
        Context c = a.getApplicationContext();
        long now = System.currentTimeMillis();
        if (!canCheck(c) || !UpdateSchedule.shouldCheck(now, prefs(c).getLong("lastCheckMs", -1))) return;
        prefs(c).edit().putLong("lastCheckMs", now).apply();
        new Thread(() -> {
            try {
                check(c);
            } catch (Exception ignored) {
                // Shown on the Updates screen when the user checks manually.
            }
            a.runOnUiThread(onDone);
        }, "update-check").start();
    }

    /** Returns the available update, or null if up to date. Caches the result for prompts and the home banner. */
    public static Available check(Context c) throws Exception {
        long current = installedVersionCode(c);
        Available best = DebugHooks.fakeUpdate(c, current);
        if (best == null) best = checkGitHub(c, current);
        SharedPreferences.Editor e = prefs(c).edit();
        if (best == null) {
            e.remove("avName").remove("avCode").remove("avUrl").remove("avSize").remove("avNotes");
        } else {
            e.putString("avName", best.versionName).putLong("avCode", best.versionCode).putString("avUrl", best.assetUrl)
                    .putLong("avSize", best.size).putString("avNotes", best.notes);
        }
        e.apply();
        return best;
    }

    private static Available checkGitHub(Context c, long current) throws Exception {
        String latest = UpdatePolicy.latestReleaseUrl(BuildConfig.UPDATE_REPO);
        String token = TokenVault.load(c);
        String json;
        try {
            json = SafeHttp.getJson(latest, token);
        } catch (SafeHttp.HttpException e) {
            if (token == null || e.code != 401) throw e;
            json = SafeHttp.getJson(latest, null); // expired or revoked optional token: the public repo still works without it
        }
        JSONObject rel = new JSONObject(json);
        JSONArray assets = rel.optJSONArray("assets");
        Available best = null;
        for (int i = 0; assets != null && i < assets.length(); i++) {
            JSONObject a = assets.getJSONObject(i);
            long vc = UpdatePolicy.versionCodeFromAssetName(a.optString("name"));
            String url = a.optString("url");
            if (vc > current && UpdatePolicy.mayCarryToken(url) && (best == null || vc > best.versionCode)) {
                best = new Available(rel.optString("tag_name", "v?"), vc, url, a.optLong("size", -1), rel.optString("body", ""));
            }
        }
        return best;
    }

    /** Whether the in-app "Update available" dialog should appear now for this version. */
    public static boolean shouldPrompt(Context c, Available a) {
        SharedPreferences p = prefs(c);
        return a != null && UpdateSchedule.shouldPrompt(a.versionCode, System.currentTimeMillis(),
                p.getLong("snoozeCode", -1), p.getLong("snoozeUntil", 0));
    }

    /** "Later": don't prompt for this version again until the snooze ends. */
    public static void snooze(Context c, Available a) {
        prefs(c).edit().putLong("snoozeCode", a.versionCode)
                .putLong("snoozeUntil", System.currentTimeMillis() + UpdateSchedule.SNOOZE_MS).apply();
    }

    /** Records that a system notification was posted for this version; returns false if it already was. */
    public static boolean claimNotification(Context c, Available a) {
        if (!UpdateSchedule.shouldNotify(a.versionCode, prefs(c).getLong("notifiedCode", -1))) return false;
        prefs(c).edit().putLong("notifiedCode", a.versionCode).apply();
        return true;
    }

    /** Clears cached results, throttles and snoozes (used when the token changes and by debug tests). */
    public static void resetState(Context c) {
        prefs(c).edit().remove("lastCheckMs").remove("lastCheck").remove("snoozeCode").remove("snoozeUntil")
                .remove("notifiedCode").remove("avName").remove("avCode").remove("avUrl").remove("avSize").remove("avNotes")
                .commit();
    }

    public static Available cachedAvailable(Context c) {
        SharedPreferences p = prefs(c);
        String url = p.getString("avUrl", null);
        long code = p.getLong("avCode", -1);
        if (url == null || code <= installedVersionCode(c)) return null;
        return new Available(p.getString("avName", "?"), code, url, p.getLong("avSize", -1), p.getString("avNotes", ""));
    }

    /** True when GitHub refused because of its hourly rate limit; callers stay quiet and try later. */
    public static boolean isRateLimited(Exception e) {
        return e instanceof SafeHttp.HttpException && ((SafeHttp.HttpException) e).rateLimited;
    }

    static File apkFile(Context c) {
        File dir = new File(c.getFilesDir(), "updates");
        //noinspection ResultOfMethodCallIgnored
        dir.mkdirs();
        return new File(dir, "update.apk");
    }

    public static File download(Context c, Available a, ProgressListener l) throws Exception {
        String token = TokenVault.load(c);
        File f = apkFile(c);
        try {
            SafeHttp.download(a.assetUrl, token, f, a.size, l);
        } catch (SafeHttp.HttpException e) {
            if (token == null || e.code != 401) throw e;
            SafeHttp.download(a.assetUrl, null, f, a.size, l);
        }
        return f;
    }


    public static UpdatePolicy.Verdict verify(Context c, File apk) {
        PackageManager pm = c.getPackageManager();
        int flags = Build.VERSION.SDK_INT >= 28 ? PackageManager.GET_SIGNING_CERTIFICATES : PackageManager.GET_SIGNATURES;
        PackageInfo archive = pm.getPackageArchiveInfo(apk.getAbsolutePath(), flags);
        try {
            PackageInfo self = pm.getPackageInfo(c.getPackageName(), flags);
            return UpdatePolicy.verifyApk(c.getPackageName(), self.getLongVersionCode(), signers(self),
                    archive == null ? null : archive.packageName, archive == null ? -1 : archive.getLongVersionCode(),
                    archive == null ? null : signers(archive));
        } catch (Exception e) {
            return UpdatePolicy.verifyApk(c.getPackageName(), Long.MAX_VALUE, null, null, -1, null);
        }
    }

    private static List<String> signers(PackageInfo pi) throws Exception {
        Signature[] sigs;
        if (Build.VERSION.SDK_INT >= 28) {
            if (pi.signingInfo == null) return null;
            sigs = pi.signingInfo.hasMultipleSigners() ? pi.signingInfo.getApkContentsSigners()
                    : pi.signingInfo.getSigningCertificateHistory();
            if (!pi.signingInfo.hasMultipleSigners() && sigs != null && sigs.length > 0) {
                sigs = new Signature[]{sigs[sigs.length - 1]}; // current signer (last in rotation history)
            }
        } else {
            sigs = pi.signatures;
        }
        if (sigs == null) return null;
        List<String> out = new ArrayList<>();
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        for (Signature s : sigs) {
            StringBuilder sb = new StringBuilder();
            for (byte b : md.digest(s.toByteArray())) sb.append(String.format("%02x", b));
            out.add(sb.toString());
        }
        return out;
    }

    public static String signerFingerprint(Context c) {
        try {
            int flags = Build.VERSION.SDK_INT >= 28 ? PackageManager.GET_SIGNING_CERTIFICATES : PackageManager.GET_SIGNATURES;
            List<String> s = signers(c.getPackageManager().getPackageInfo(c.getPackageName(), flags));
            return s == null || s.isEmpty() ? "unknown" : s.get(0);
        } catch (Exception e) {
            return "unknown";
        }
    }

    /** Hands a verified APK to Android's PackageInstaller; Android shows its own confirmation and re-checks the signature. */
    public static void install(Context c, File apk) throws Exception {
        UpdatePolicy.Verdict v = verify(c, apk);
        if (!v.ok) throw new SecurityException(v.reason);
        PackageInstaller installer = c.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams params = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        params.setAppPackageName(c.getPackageName());
        params.setSize(apk.length());
        if (Build.VERSION.SDK_INT >= 31) params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED);
        int id = installer.createSession(params);
        try (PackageInstaller.Session s = installer.openSession(id)) {
            try (InputStream in = new FileInputStream(apk); OutputStream out = s.openWrite("base.apk", 0, apk.length())) {
                byte[] buf = new byte[64 * 1024];
                int r;
                while ((r = in.read(buf)) != -1) out.write(buf, 0, r);
                s.fsync(out);
            }
            Intent i = new Intent(c, InstallResultReceiver.class);
            int f = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0);
            s.commit(PendingIntent.getBroadcast(c, id, i, f).getIntentSender());
        }
    }

    public static void setStatus(Context c, String s) {
        prefs(c).edit().putString("status", s).apply();
    }

    public static String status(Context c) {
        return prefs(c).getString("status", "");
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
