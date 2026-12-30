package com.shubh.pianotrainer.ui;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.shubh.pianotrainer.BuildConfig;
import com.shubh.pianotrainer.core.UpdatePolicy;
import com.shubh.pianotrainer.update.TokenVault;
import com.shubh.pianotrainer.update.UpdateManager;
import java.io.File;

/** Manual update flow: save token → check → download → verify → Android-confirmed install. */
public final class UpdateActivity extends Activity {
    private TextView tokenState, status, details;
    private EditText tokenInput;
    private Button checkBtn, downloadBtn, installBtn;
    private UpdateManager.Available available;
    private File verifiedApk;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE); // keep the token out of screenshots/recents
        ScrollView sv = new ScrollView(this);
        LinearLayout root = Ui.vertical(this);
        sv.addView(root);
        Ui.applyInsets(sv, Ui.dp(this, 16));

        root.addView(Ui.text(this, "App updates", 26, true));
        root.addView(Ui.text(this, "Installed: " + BuildConfig.VERSION_NAME + " (" + UpdateManager.installedVersionCode(this) + ")\n"
                + "Source: private GitHub repository " + BuildConfig.UPDATE_REPO + "\n"
                + "Signing key SHA-256: " + abbreviate(UpdateManager.signerFingerprint(this)) + "\n", 13, false));
        if (BuildConfig.DEBUG) {
            root.addView(Ui.text(this, "This is a DEBUG build (package " + getPackageName() + "). Release updates are for the "
                    + "release app and will be refused here.\n", 13, true));
        }

        LinearLayout tok = Ui.card(this);
        tok.addView(Ui.text(this, "Access token (stays on this phone)", 17, true));
        tok.addView(Ui.text(this, "Because the repository is private, checking needs a GitHub fine-grained personal access token. "
                + "Create one on github.com → Settings → Developer settings → Fine-grained tokens:\n"
                + "• Resource owner: Shubh-Pandiya\n• Repository access: Only select → piano-trainer\n"
                + "• Permissions: Contents → Read-only (nothing else)\n• Expiration: e.g. 90 days\n\n"
                + "Paste it below. It's encrypted with a key held in Android Keystore, sent only to api.github.com, and never "
                + "included in the app or logs. Don't share it in chats or messages.", 13, false));
        tokenState = Ui.text(this, "", 14, true);
        tok.addView(tokenState);
        tokenInput = new EditText(this);
        tokenInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        tokenInput.setHint("github_pat_…");
        tok.addView(tokenInput);
        LinearLayout row = new LinearLayout(this);
        row.addView(Ui.button(this, "Save token", v -> saveToken()));
        row.addView(Ui.button(this, "Remove token", v -> {
            TokenVault.clear(this);
            refreshToken();
        }));
        tok.addView(row);
        root.addView(tok);

        LinearLayout up = Ui.card(this);
        checkBtn = Ui.button(this, "Check for update", v -> check());
        downloadBtn = Ui.button(this, "Download & verify", v -> download());
        installBtn = Ui.button(this, "Install (Android will ask you to confirm)", v -> install());
        status = Ui.text(this, UpdateManager.status(this), 14, true);
        details = Ui.text(this, "", 13, false);
        up.addView(checkBtn);
        up.addView(status);
        up.addView(details);
        up.addView(downloadBtn);
        up.addView(installBtn);
        root.addView(up);
        root.addView(Ui.text(this, "Before installing, the app checks that the download is this same app (package ID), a newer "
                + "version, and signed with the same key as the installed app. Android's installer then verifies the signature "
                + "again and asks you to confirm. Nothing is ever installed silently.", 12, false));
        setContentView(sv);

        available = UpdateManager.cachedAvailable(this);
        refreshToken();
        refreshButtons();
        if (available != null) showAvailable();
    }

    private static String abbreviate(String s) {
        return s.length() > 16 ? s.substring(0, 8) + "…" + s.substring(s.length() - 8) : s;
    }

    private void refreshToken() {
        boolean has = TokenVault.has(this);
        tokenState.setText(has ? "Token saved (encrypted)." : "No token saved — update checks are off.");
        checkBtn.setEnabled(has);
    }

    private void refreshButtons() {
        downloadBtn.setVisibility(available != null ? View.VISIBLE : View.GONE);
        installBtn.setVisibility(verifiedApk != null ? View.VISIBLE : View.GONE);
    }

    private void saveToken() {
        String t = tokenInput.getText().toString().trim();
        tokenInput.setText("");
        if (t.isEmpty() || t.contains(" ") || t.length() > 400) {
            status.setText("That doesn't look like a token.");
            return;
        }
        try {
            TokenVault.save(this, t);
            status.setText("Token saved.");
        } catch (Exception e) {
            status.setText("Couldn't store the token securely on this device.");
        }
        refreshToken();
    }

    private void check() {
        status.setText("Checking…");
        checkBtn.setEnabled(false);
        new Thread(() -> {
            String msg;
            UpdateManager.Available a = null;
            try {
                a = UpdateManager.check(getApplicationContext());
                msg = a == null ? "You're up to date." : "";
            } catch (Exception e) {
                msg = "Check failed: " + safeMessage(e);
            }
            final String m = msg;
            final UpdateManager.Available fa = a;
            runOnUiThread(() -> {
                available = fa;
                verifiedApk = null;
                status.setText(m);
                details.setText("");
                if (fa != null) showAvailable();
                checkBtn.setEnabled(true);
                refreshButtons();
            });
        }, "update-check").start();
    }

    private void showAvailable() {
        status.setText("Update available: " + available.versionName + " (version code " + available.versionCode + ")");
        String notes = available.notes == null ? "" : available.notes.trim();
        if (notes.length() > 1500) notes = notes.substring(0, 1500) + "…";
        details.setText(notes);
    }

    private void download() {
        if (available == null) return;
        downloadBtn.setEnabled(false);
        status.setText("Downloading…");
        final UpdateManager.Available a = available;
        new Thread(() -> {
            String msg;
            File ok = null;
            try {
                File f = UpdateManager.download(getApplicationContext(), a, (n, total) -> {
                    if (total > 0 && n % (256 * 1024) < 65536) {
                        runOnUiThread(() -> status.setText("Downloading… " + (n * 100 / total) + "%"));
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
                status.setText(m);
                verifiedApk = fOk;
                downloadBtn.setEnabled(true);
                refreshButtons();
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
