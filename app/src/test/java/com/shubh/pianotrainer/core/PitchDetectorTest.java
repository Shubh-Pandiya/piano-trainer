package com.shubh.pianotrainer.core;

import static org.junit.Assert.assertEquals;
import org.junit.Test;
import java.util.Random;

public class PitchDetectorTest {
    @Test
    public void estimatesFundamentalWithPianoLikeHarmonics() {
        PitchDetector detector = new PitchDetector();
        for (int midi : new int[]{43, 48, 60, 63, 66, 69, 77}) {
            double hz = 440 * Math.pow(2, (midi - 69) / 12.0);
            short[] frame = new short[PitchDetector.WINDOW];
            for (int i = 0; i < frame.length; i++) {
                double phase = 2 * Math.PI * hz * i / PitchDetector.RATE;
                frame[i] = (short) (12000 * Math.exp(-i / 2300.0) * (0.50 * Math.sin(phase)
                        + 0.30 * Math.sin(phase * 2) + 0.18 * Math.sin(phase * 3)));
            }
            assertEquals(midi, PitchDetector.midi(detector.frequency(frame)), 0.15);
        }
    }

    @Test
    public void rejectsSilenceAndWhiteNoise() {
        PitchDetector detector = new PitchDetector();
        short[] frame = new short[PitchDetector.WINDOW];
        assertEquals(0, detector.frequency(frame), 0);
        Random random = new Random(734);
        for (int i = 0; i < frame.length; i++) frame[i] = (short) random.nextInt();
        assertEquals(0, detector.frequency(frame), 0);
    }

    @Test
    public void labelsKomalAndTivraRelativeToSa() {
        assertEquals("Sa", Sargam.label(72));
        assertEquals("ga", Sargam.label(63));
        assertEquals("Mā", Sargam.label(66));
    }
}
