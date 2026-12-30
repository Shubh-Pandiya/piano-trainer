package com.shubh.pianotrainer.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.shubh.pianotrainer.BuildConfig;
import com.shubh.pianotrainer.R;
import com.shubh.pianotrainer.core.UpdatePolicy;
import com.shubh.pianotrainer.update.TokenVault;
import com.shubh.pianotrainer.update.UpdateManager;
import com.shubh.pianotrainer.update.UpdateNotifier;
import java.io.File;

/** Appearance, haptics, the private update flow (token → check → download → verify → Android-confirmed install), data, about. */
public final class SettingsActivity extends BaseActivity {
    static final String EXTRA_AUTO_UPDATE = "autoUpdate";
    private boolean autoInstall;
    private TextView tokenState, status, details;
    private TextInputEditText tokenInput;
    private TextInputLayout tokenLayout;
    private MaterialButton checkBtn, downloadBtn, installBtn;
    private LinearProgressIndicator progress;
    private UpdateManager.Available available;
    private File verifiedApk;

    @Override
    protected boolean allowsUpdatePrompt() {
        return false;
    }

    @Override
    protected int railItem() {
        return R.id.nav_settings;
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE); // keep the token out of screenshots/recents
        LinearLayout content = scrollScreen(getString(R.string.settings));
        LayoutInflater.from(this).inflate(R.layout.content_settings, content, true);

        MaterialSwitch dyn = findViewById(R.id.dynamicSwitch);
        if (!com.google.android.material.color.DynamicColors.isDynamicColorAvailable()) {
            dyn.setEnabled(false);
            ((TextView) findViewById(R.id.dynamicHint)).setText("Not available on this device.");
        }
        dyn.setChecked(Prefs.dynamicColor(this));
        dyn.setOnCheckedChangeListener((v, on) -> {
            Prefs.setDynamicColor(this, on);
            Haptics.tick(v);
            restartApp();
        });
        MaterialSwitch hap = findViewById(R.id.hapticsSwitch);
        hap.setChecked(Prefs.haptics(this));
        hap.setOnCheckedChangeListener((v, on) -> {
            Prefs.setHaptics(this, on);
            Haptics.tick(v);
        });

        tokenState = findViewById(R.id.tokenState);
        status = findViewById(R.id.status);
        details = findViewById(R.id.details);
        tokenInput = findViewById(R.id.tokenInput);
        tokenLayout = findViewById(R.id.tokenLayout);
        checkBtn = findViewById(R.id.check);
        downloadBtn = findViewById(R.id.download);
        installBtn = findViewById(R.id.install);
        progress = findViewById(R.id.updProgress);
        ((TextView) findViewById(R.id.installed)).setText("Version " + BuildConfig.VERSION_NAME + " (" + UpdateManager.installedVersionCode(this) + ")");
        status.setText(UpdateManager.status(this));
        findViewById(R.id.saveToken).setOnClickListener(v -> saveToken());
        findViewById(R.id.removeToken).setOnClickListener(v -> {
            TokenVault.clear(this);
            UpdateManager.resetState(this);
            UpdateNotifier.cancel(this);
            available = null;
            verifiedApk = null;
            refreshButtons();
            status.setText("");
            details.setVisibility(View.GONE);
            refreshToken();
            snack("Token removed");
        });
        checkBtn.setOnClickListener(v -> check());
        downloadBtn.setOnClickListener(v -> download());
        installBtn.setOnClickListener(v -> install());
        findViewById(R.id.reset).setOnClickListener(v -> new MaterialAlertDialogBuilder(this)
                .setIcon(R.drawable.ic_delete_outline)
                .setTitle("Reset all progress?")
                .setMessage("This erases lessons, scores and review schedules on this phone. It can't be undone.")
                .setPositiveButton("Reset", (d, w) -> {
                    Store.reset(this);
                    Haptics.reject(v);
                    snack("Progress reset");
                })
                .setNegativeButton("Cancel", null)
                .show());

        String fp = UpdateManager.signerFingerprint(this);
        ((TextView) findViewById(R.id.about)).setText("Piano Trainer " + BuildConfig.VERSION_NAME
                + (BuildConfig.DEBUG ? " · DEBUG build (" + getPackageName() + "); release updates are refused here" : "")
                + "\nUpdates from private repository " + BuildConfig.UPDATE_REPO
                + "\nSigning key SHA-256 " + abbreviate(fp)
                + "\n\nAll lessons and melodies are original. Works fully offline; the only network use is the optional update check."
                + "\n\nFonts: Manrope and DM Serif Display, SIL Open Font License 1.1. Icons: Material Symbols, Apache License 2.0."
                + " Material Components and AndroidX, Apache License 2.0.");

        available = UpdateManager.cachedAvailable(this);
        refreshToken();
        refreshButtons();
        if (available != null) showAvailable();
        if (getIntent().getBooleanExtra(EXTRA_AUTO_UPDATE, false) && b == null) startAutoUpdate();
    }

    /** From the "Update now" dialog: download and verify, then hand over to Android's install confirmation. */
    private void startAutoUpdate() {
        if (available == null) return;
        if (!TokenVault.has(this)) {
            status.setText("Save your access token below to download version " + available.versionName + ".");
            return;
        }
        autoInstall = true;
        download();
    }

    private void restartApp() {
        Intent i = new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
        startActivity(new Intent(this, SettingsActivity.class));
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    private void snack(String s) {
        Snackbar.make(findViewById(R.id.scroll), s, Snackbar.LENGTH_SHORT).show();
    }

    private static String abbreviate(String s) {
        return s.length() > 16 ? s.substring(0, 8) + "…" + s.substring(s.length() - 8) : s;
    }

    private void refreshToken() {
        boolean has = TokenVault.has(this);
        tokenState.setText(!has ? "Not set — add a token to get automatic update prompts"
                : UpdateNotifier.canPost(this) ? "Saved and encrypted on this phone · checks automatically"
                : "Saved and encrypted on this phone · checks when you open the app (notifications are off)");
        checkBtn.setEnabled(has);
    }

    private void refreshButtons() {
        downloadBtn.setVisibility(available != null && verifiedApk == null ? View.VISIBLE : View.GONE);
        installBtn.setVisibility(verifiedApk != null ? View.VISIBLE : View.GONE);
    }

    private void busy(boolean on) {
        progress.setVisibility(on ? View.VISIBLE : View.GONE);
        checkBtn.setEnabled(!on && TokenVault.has(this));
        downloadBtn.setEnabled(!on);
    }

    private void saveToken() {
        String t = tokenInput.getText() == null ? "" : tokenInput.getText().toString().trim();
        tokenInput.setText("");
        if (t.isEmpty() || t.contains(" ") || t.length() > 400) {
            tokenLayout.setError("That doesn't look like a token");
            return;
        }
        tokenLayout.setError(null);
        try {
            TokenVault.save(this, t);
            UpdateManager.resetState(this);
            snack("Token saved securely");
            UpdatePrompter.requestNotificationsOnce(this);
            Haptics.confirm(tokenInput);
        } catch (Exception e) {
            tokenLayout.setError("Couldn't store the token securely on this device");
        }
        refreshToken();
    }

    private void check() {
        status.setText("Checking…");
        busy(true);
        new Thread(() -> {
            String msg;
            UpdateManager.Available a = null;
            try {
                a = UpdateManager.check(getApplicationContext());
                msg = a == null ? "You're up to date" : "";
            } catch (Exception e) {
                msg = "Check failed: " + safeMessage(e);
            }
            final String m = msg;
            final UpdateManager.Available fa = a;
            runOnUiThread(() -> {
                if (isDestroyed()) return;
                available = fa;
                verifiedApk = null;
                busy(false);
                status.setText(m);
                details.setVisibility(View.GONE);
                if (fa != null) showAvailable();
                refreshButtons();
            });
        }, "update-check").start();
    }

    private void showAvailable() {
        status.setText("Version " + available.versionName + " is available");
        String notes = available.notes == null ? "" : available.notes.trim();
        if (notes.length() > 1500) notes = notes.substring(0, 1500) + "…";
        details.setText(notes);
        details.setVisibility(notes.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void download() {
        if (available == null) return;
        busy(true);
        progress.setIndeterminate(false);
        progress.setMax(100);
        status.setText("Downloading…");
        final UpdateManager.Available a = available;
        new Thread(() -> {
            String msg;
            File ok = null;
            try {
                File f = UpdateManager.download(getApplicationContext(), a, (n, total) -> {
                    if (total > 0 && n % (256 * 1024) < 65536) {
                        int pct = (int) (n * 100 / total);
                        runOnUiThread(() -> {
                            progress.setProgressCompat(pct, true);
                            status.setText("Downloading… " + pct + "%");
                        });
                    }
                });
                UpdatePolicy.Verdict v = UpdateManager.verify(getApplicationContext(), f);
                msg = v.reason;
                if (v.ok) ok = f;
                else //noinspection ResultOfMethodCallIgnored
                    f.delete();
            } catch (Exception e) {
                msg = "Download failed: " + safeMessage(e);
            }
            final String m = msg;
            final File fOk = ok;
            runOnUiThread(() -> {
                if (isDestroyed()) return;
                progress.setIndeterminate(true);
                busy(false);
                status.setText(m);
                verifiedApk = fOk;
                refreshButtons();
                if (fOk != null && autoInstall) install();
                autoInstall = false;
            });
        }, "update-download").start();
    }

    private void install() {
        if (verifiedApk == null) return;
        if (!getPackageManager().canRequestPackageInstalls()) {
            status.setText("Allow \"Install unknown apps\" for Piano Trainer, then come back and tap Install again.");
            startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getPackageName())));
            return;
        }
        try {
            UpdateManager.install(this, verifiedApk);
            status.setText("Handing over to Android's installer…");
        } catch (Exception e) {
            status.setText("Install blocked: " + safeMessage(e));
        }
    }

    /** Exception messages here are produced by our own code or the platform and never contain the token. */
    private static String safeMessage(Exception e) {
        String m = e.getMessage();
        if (e instanceof java.net.UnknownHostException) return "No internet connection.";
        if (e instanceof javax.net.ssl.SSLException) {
            return "Secure connection to GitHub failed. This network may be intercepting HTTPS (e.g. a work proxy); try another network.";
        }
        if (e instanceof org.json.JSONException) return "Unexpected response from GitHub.";
        return m == null ? e.getClass().getSimpleName() : m;
    }
}
