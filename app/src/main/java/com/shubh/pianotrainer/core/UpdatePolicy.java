package com.shubh.pianotrainer.core;

import java.net.URI;
import java.util.Collection;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Security rules for the public-release update check. Pure Java so they are unit-tested. */
public final class UpdatePolicy {
    public static final String API_HOST = "api.github.com";
    /** Hosts GitHub uses for release-asset downloads (the API redirects to a short-lived signed URL). */
    private static final Set<String> DOWNLOAD_HOSTS = Set.of(
            API_HOST, "objects.githubusercontent.com", "release-assets.githubusercontent.com", "github-releases.githubusercontent.com");
    public static final int MAX_REDIRECTS = 5;
    public static final long MAX_APK_BYTES = 150L * 1024 * 1024;
    private static final Pattern ASSET = Pattern.compile("^piano-trainer-v[0-9A-Za-z.\\-]+-vc([0-9]{1,9})\\.apk$");
    private static final Pattern REPO = Pattern.compile("^[A-Za-z0-9-]+/[A-Za-z0-9._-]+$");

    private UpdatePolicy() {}

    public static URI parseHttps(String url) {
        if (url == null) return null;
        try {
            URI u = new URI(url);
            if (!"https".equalsIgnoreCase(u.getScheme()) || u.getHost() == null || u.getUserInfo() != null) return null;
            if (u.getPort() != -1 && u.getPort() != 443) return null;
            return u;
        } catch (Exception e) {
            return null;
        }
    }

    /** Only HTTPS on the exact allowlisted hosts (no subdomain wildcards, no other ports, no userinfo). */
    public static boolean isAllowedDownloadUrl(String url) {
        URI u = parseHttps(url);
        return u != null && DOWNLOAD_HOSTS.contains(u.getHost().toLowerCase(Locale.ROOT));
    }

    /** The token is only ever sent to the GitHub API host, never to redirect targets. */
    public static boolean mayCarryToken(String url) {
        URI u = parseHttps(url);
        return u != null && API_HOST.equals(u.getHost().toLowerCase(Locale.ROOT));
    }

    /** Resolves a redirect Location against the current URL and checks it against the allowlist; null if rejected. */
    public static String resolveRedirect(String current, String location) {
        if (location == null || location.isEmpty()) return null;
        try {
            String next = new URI(current).resolve(location.trim()).toString();
            return isAllowedDownloadUrl(next) ? next : null;
        } catch (Exception e) {
            return null;
        }
    }

    /** GitHub signals its rate limit with 429, or 403 plus X-RateLimit-Remaining: 0. */
    public static boolean isRateLimited(int httpCode, String rateLimitRemaining) {
        return httpCode == 429 || (httpCode == 403 && "0".equals(rateLimitRemaining == null ? null : rateLimitRemaining.trim()));
    }

    public static boolean isValidRepo(String repo) {
        return repo != null && REPO.matcher(repo).matches();
    }

    public static String latestReleaseUrl(String repo) {
        if (!isValidRepo(repo)) throw new IllegalArgumentException("bad repo");
        return "https://" + API_HOST + "/repos/" + repo + "/releases/latest";
    }

    /** Asset names look like piano-trainer-v1.2.0-vc3.apk; returns the version code or -1. */
    public static long versionCodeFromAssetName(String name) {
        if (name == null) return -1;
        Matcher m = ASSET.matcher(name);
        return m.matches() ? Long.parseLong(m.group(1)) : -1;
    }

    public static final class Verdict {
        public final boolean ok;
        public final String reason;

        Verdict(boolean ok, String reason) {
            this.ok = ok;
            this.reason = reason;
        }
    }

    /**
     * Checks a downloaded APK before handing it to Android's installer (which re-verifies signatures itself).
     * Signer sets are SHA-256 digests of signing certificates, as hex strings.
     */
    public static Verdict verifyApk(String expectedPackage, long installedVersionCode, Collection<String> installedSigners,
                                    String apkPackage, long apkVersionCode, Collection<String> apkSigners) {
        if (apkPackage == null) return new Verdict(false, "The download is not a readable Android package.");
        if (!expectedPackage.equals(apkPackage)) return new Verdict(false, "Package ID mismatch (" + apkPackage + ").");
        if (apkVersionCode <= installedVersionCode) return new Verdict(false, "Not newer than the installed version.");
        if (installedSigners == null || installedSigners.isEmpty() || apkSigners == null || apkSigners.isEmpty()) {
            return new Verdict(false, "Signing certificate could not be read.");
        }
        if (!new java.util.HashSet<>(installedSigners).equals(new java.util.HashSet<>(apkSigners))) {
            return new Verdict(false, "Signed by a different key than this app — refusing to install.");
        }
        return new Verdict(true, "Verified: same app, newer version, same signing key.");
    }
}
