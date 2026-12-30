package com.shubh.pianotrainer.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class UpdateScheduleTest {
    private static final long H = 60L * 60 * 1000;

    @Test
    public void foregroundChecksAreThrottled() {
        assertTrue(UpdateSchedule.shouldCheck(1000, -1));
        assertFalse(UpdateSchedule.shouldCheck(10 * H + 3 * H, 10 * H));
        assertTrue(UpdateSchedule.shouldCheck(10 * H + 4 * H, 10 * H));
        assertTrue("clock moved backwards", UpdateSchedule.shouldCheck(5 * H, 10 * H));
    }

    @Test
    public void laterSnoozesOnlyThatVersion() {
        long now = 100 * H, until = now + UpdateSchedule.SNOOZE_MS;
        assertTrue(UpdateSchedule.shouldPrompt(4, now, -1, 0));
        assertFalse(UpdateSchedule.shouldPrompt(4, now + H, 4, until));
        assertTrue(UpdateSchedule.shouldPrompt(4, until, 4, until));
        assertTrue("newer version prompts at once", UpdateSchedule.shouldPrompt(5, now + H, 4, until));
        assertTrue("absurd snooze from a wrong clock is ignored", UpdateSchedule.shouldPrompt(4, now, 4, now + 30 * 24 * H));
        assertFalse(UpdateSchedule.shouldPrompt(0, now, -1, 0));
    }

    @Test
    public void notifiesOncePerVersion() {
        assertTrue(UpdateSchedule.shouldNotify(4, -1));
        assertFalse(UpdateSchedule.shouldNotify(4, 4));
        assertTrue(UpdateSchedule.shouldNotify(5, 4));
    }

    @Test
    public void notesAreShortPlainText() {
        String md = "## What's new\n\n- **Faster** `checks`\n* Second\n\nSigner SHA-256: abc";
        assertEquals("• Faster checks\n• Second", UpdateSchedule.shortNotes(md));
        StringBuilder long_ = new StringBuilder();
        for (int i = 0; i < 40; i++) long_.append("- line number ").append(i).append('\n');
        String s = UpdateSchedule.shortNotes(long_.toString());
        assertTrue(s.length() <= UpdateSchedule.NOTES_MAX_CHARS + 2);
        assertTrue(s.endsWith("…"));
        assertEquals("", UpdateSchedule.shortNotes(null));
    }
}
