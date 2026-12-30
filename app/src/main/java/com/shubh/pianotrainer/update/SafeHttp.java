package com.shubh.pianotrainer.update;

import com.shubh.pianotrainer.BuildConfig;
import com.shubh.pianotrainer.core.UpdatePolicy;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URL;
import javax.net.ssl.HttpsURLConnection;

/**
 * Minimal HTTPS client for GitHub release access. Redirects are followed manually so every hop is checked
 * against the allowlist, and the Authorization header (only when an optional token is saved) is attached only for
 * api.github.com. The public repository works without any token.
 */
final class SafeHttp {
    static final class HttpException extends IOException {
        final int code;
        final boolean rateLimited;

        HttpException(int code, boolean rateLimited, String msg) {
            super(msg);
            this.code = code;
            this.rateLimited = rateLimited;
        }
    }

    private SafeHttp() {}

    static String getJson(String url, String token) throws IOException {
        HttpsURLConnection c = open(url, token, "application/vnd.github+json");
        try (InputStream in = c.getInputStream()) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            copy(in, out, 2 * 1024 * 1024, -1, null);
            return out.toString("UTF-8");
        } finally {
            c.disconnect();
        }
    }

    static void download(String url, String token, File dest, long expectedSize, UpdateManager.ProgressListener l) throws IOException {
        HttpsURLConnection c = open(url, token, "application/octet-stream");
        File tmp = new File(dest.getPath() + ".part");
        try (InputStream in = c.getInputStream(); OutputStream out = new FileOutputStream(tmp)) {
            long len = c.getContentLengthLong();
            if (len > UpdatePolicy.MAX_APK_BYTES) throw new IOException("Update file is unexpectedly large.");
            long n = copy(in, out, UpdatePolicy.MAX_APK_BYTES, len > 0 ? len : expectedSize, l);
            if (expectedSize > 0 && n != expectedSize) throw new IOException("Download size didn't match the release.");
        } catch (IOException e) {
            //noinspection ResultOfMethodCallIgnored
            tmp.delete();
            throw e;
        } finally {
            c.disconnect();
        }
        if (dest.exists() && !dest.delete()) throw new IOException("Couldn't replace old download.");
        if (!tmp.renameTo(dest)) throw new IOException("Couldn't save download.");
    }

    private static HttpsURLConnection open(String startUrl, String token, String accept) throws IOException {
        String url = startUrl;
        for (int hop = 0; hop <= UpdatePolicy.MAX_REDIRECTS; hop++) {
            if (!UpdatePolicy.isAllowedDownloadUrl(url)) throw new IOException("Blocked a non-allowlisted address.");
            HttpsURLConnection c = (HttpsURLConnection) new URL(url).openConnection();
            c.setInstanceFollowRedirects(false);
            c.setUseCaches(false);
            c.setConnectTimeout(15000);
            c.setReadTimeout(30000);
            c.setRequestProperty("User-Agent", "PianoTrainer/" + BuildConfig.VERSION_NAME);
            c.setRequestProperty("Accept", accept);
            if (UpdatePolicy.mayCarryToken(url)) {
                c.setRequestProperty("X-GitHub-Api-Version", "2022-11-28");
                if (token != null) c.setRequestProperty("Authorization", "Bearer " + token);
            }
            int code = c.getResponseCode();
            if (code >= 300 && code < 400) {
                String next = UpdatePolicy.resolveRedirect(url, c.getHeaderField("Location"));
                c.disconnect();
                if (next == null) throw new IOException("Blocked a redirect to a non-allowlisted address.");
                url = next;
                continue;
            }
            if (code == 200) return c;
            boolean limited = UpdatePolicy.isRateLimited(code, c.getHeaderField("X-RateLimit-Remaining"));
            c.disconnect();
            throw new HttpException(code, limited, limited
                    ? "GitHub's hourly limit for update checks was reached. The app will try again later."
                    : describe(code));
        }
        throw new IOException("Too many redirects.");
    }

    private static String describe(int code) {
        switch (code) {
            case 401: return "GitHub rejected the request. If you saved an optional token, remove it and try again.";
            case 403: return "GitHub refused the request. Try again later.";
            case 404: return "No published release was found.";
            default: return "GitHub returned HTTP " + code + ".";
        }
    }

    private static long copy(InputStream in, OutputStream out, long max, long total, UpdateManager.ProgressListener l) throws IOException {
        byte[] buf = new byte[64 * 1024];
        long n = 0;
        int r;
        while ((r = in.read(buf)) != -1) {
            n += r;
            if (n > max) throw new IOException("Response too large.");
            out.write(buf, 0, r);
            if (l != null) l.onProgress(n, total);
        }
        return n;
    }
}
