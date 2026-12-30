package com.shubh.pianotrainer.core;

import static org.junit.Assert.*;

import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;

public class UpdatePolicyTest {

    @Test
    public void onlyAllowlistedHttpsHostsAreFollowed() {
        assertTrue(UpdatePolicy.isAllowedDownloadUrl("https://api.github.com/repos/a/b/releases/assets/1"));
        assertTrue(UpdatePolicy.isAllowedDownloadUrl("https://objects.githubusercontent.com/x?sig=1"));
        assertFalse(UpdatePolicy.isAllowedDownloadUrl("http://objects.githubusercontent.com/x"));
        assertFalse(UpdatePolicy.isAllowedDownloadUrl("https://evil.com/x"));
        assertFalse(UpdatePolicy.isAllowedDownloadUrl("https://objects.githubusercontent.com.evil.com/x"));
        assertFalse(UpdatePolicy.isAllowedDownloadUrl("https://user@api.github.com/x"));
        assertFalse(UpdatePolicy.isAllowedDownloadUrl("https://api.github.com:8443/x"));
    }

    @Test
    public void tokenNeverLeavesTheApiHost() {
        assertTrue(UpdatePolicy.mayCarryToken("https://api.github.com/repos/a/b"));
        assertFalse(UpdatePolicy.mayCarryToken("https://objects.githubusercontent.com/x"));
        assertFalse(UpdatePolicy.mayCarryToken("https://release-assets.githubusercontent.com/x"));
        assertFalse(UpdatePolicy.mayCarryToken("http://api.github.com/x"));
    }

    @Test
    public void redirectsResolveAndAreChecked() {
        String cur = "https://api.github.com/repos/a/b/releases/assets/1";
        assertEquals("https://objects.githubusercontent.com/f?x=1",
                UpdatePolicy.resolveRedirect(cur, "https://objects.githubusercontent.com/f?x=1"));
        assertEquals("https://api.github.com/other", UpdatePolicy.resolveRedirect(cur, "/other"));
        assertNull(UpdatePolicy.resolveRedirect(cur, "http://objects.githubusercontent.com/f"));
        assertNull(UpdatePolicy.resolveRedirect(cur, "https://example.com/f"));
        assertNull(UpdatePolicy.resolveRedirect(cur, null));
    }

    @Test
    public void assetNameCarriesVersionCode() {
        assertEquals(3, UpdatePolicy.versionCodeFromAssetName("piano-trainer-v1.2.0-vc3.apk"));
        assertEquals(-1, UpdatePolicy.versionCodeFromAssetName("piano-trainer-v1.2.0.apk"));
        assertEquals(-1, UpdatePolicy.versionCodeFromAssetName("../piano-trainer-v1-vc3.apk"));
        assertFalse(UpdatePolicy.isValidRepo("a/b/../c"));
        assertTrue(UpdatePolicy.isValidRepo("Shubh-Pandiya/piano-trainer"));
    }

    @Test
    public void apkMustMatchPackageBeNewerAndShareSigner() {
        java.util.List<String> me = Collections.singletonList("aa11");
        assertTrue(UpdatePolicy.verifyApk("p", 1, me, "p", 2, me).ok);
        assertFalse(UpdatePolicy.verifyApk("p", 1, me, "q", 2, me).ok);
        assertFalse(UpdatePolicy.verifyApk("p", 2, me, "p", 2, me).ok);
        assertFalse(UpdatePolicy.verifyApk("p", 1, me, "p", 2, Collections.singletonList("bb22")).ok);
        assertFalse(UpdatePolicy.verifyApk("p", 1, me, "p", 2, Arrays.asList("aa11", "bb22")).ok);
        assertFalse(UpdatePolicy.verifyApk("p", 1, me, null, 2, me).ok);
    }

    @Test
    public void rateLimitIsRecognisedOnlyFromGitHubSignals() {
        assertTrue(UpdatePolicy.isRateLimited(429, null));
        assertTrue(UpdatePolicy.isRateLimited(403, "0"));
        assertFalse(UpdatePolicy.isRateLimited(403, "12"));
        assertFalse(UpdatePolicy.isRateLimited(403, null));
        assertFalse(UpdatePolicy.isRateLimited(401, "0"));
    }
}
