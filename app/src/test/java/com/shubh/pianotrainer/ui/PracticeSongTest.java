package com.shubh.pianotrainer.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import com.shubh.pianotrainer.core.Notes;
import com.shubh.pianotrainer.core.Step;
import org.junit.Test;

public class PracticeSongTest {
    @Test
    public void everySongIsPlayableWithMicOnEveryKeyboardAndOrderedByLevel() {
        int lastLevel = 0;
        for (PracticeSong song : PracticeSong.values()) {
            assertTrue(song + " is out of difficulty order", song.level.ordinal() >= lastLevel);
            lastLevel = song.level.ordinal();
            for (Step s : song.exercise().steps) {
                assertEquals(song + " must be single notes for mic scoring", 1, s.midis.length);
                assertTrue(song + " leaves the phone keyboard", s.midis[0] >= Notes.LOW && s.midis[0] <= Notes.HIGH);
                assertTrue(song + " needs a finger 1-5", s.fingers[0] >= 1 && s.fingers[0] <= 5);
            }
        }
    }
}
