package com.shubh.pianotrainer.core;

import java.util.Locale;

/** When to check for, prompt about and notify about updates. Pure Java so it is unit-tested. */
public final class UpdateSchedule {
    /** Foreground checks (launch / return to app) run at most this often. */
    public static final long FOREGROUND_INTERVAL_MS = 4L * 60 * 60 * 1000;
    /** After "Later", the same version is not prompted again for this long. */
    public static final long SNOOZE_MS = 24L * 60 * 60 * 1000;
    public static final int NOTES_MAX_CHARS = 420;

    private UpdateSchedule() {}

    public static boolean shouldCheck(long nowMs, long lastCheckMs) {
        return lastCheckMs < 0 || nowMs < lastCheckMs || nowMs - lastCheckMs >= FOREGROUND_INTERVAL_MS;
    }

    /** A newer version than the snoozed one prompts at once; the snoozed version waits until the snooze ends. */
    public static boolean shouldPrompt(long availableCode, long nowMs, long snoozedCode, long snoozedUntilMs) {
        if (availableCode <= 0) return false;
        if (availableCode > snoozedCode) return true;
        return nowMs >= snoozedUntilMs || snoozedUntilMs - nowMs > SNOOZE_MS;
    }

    /** One system notification per new version. */
    public static boolean shouldNotify(long availableCode, long notifiedCode) {
        return availableCode > 0 && availableCode > notifiedCode;
    }

    /** Turns Markdown release notes into a few short plain lines for the dialog. */
    public static String shortNotes(String markdown) {
        if (markdown == null) return "";
        StringBuilder out = new StringBuilder();
        for (String raw : markdown.replace("\r", "").split("\n")) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#") || line.toLowerCase(Locale.ROOT).startsWith("signer sha-256")) continue;
            line = line.replaceAll("^[-*]\\s+", "• ").replace("**", "").replace("`", "");
            if (line.isEmpty()) continue;
            if (out.length() + line.length() + 1 > NOTES_MAX_CHARS) {
                if (out.length() == 0) out.append(line, 0, Math.max(0, NOTES_MAX_CHARS - 1)).append('…');
                else out.append("\n…");
                break;
            }
            if (out.length() > 0) out.append('\n');
            out.append(line);
        }
        return out.toString();
    }
}
