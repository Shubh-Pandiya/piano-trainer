package com.shubh.pianotrainer.core;

/** Monophonic pitch estimate using a normalized difference function (YIN). */
public final class PitchDetector {
    public static final int RATE = 16000;
    public static final int WINDOW = 1024;
    private final double[] difference = new double[231];

    public static double rms(short[] frame) {
        double mean = 0, power = 0;
        for (short sample : frame) {
            double x = sample / 32768.0;
            mean += x;
            power += x * x;
        }
        mean /= frame.length;
        return Math.sqrt(Math.max(0, power / frame.length - mean * mean));
    }

    public double frequency(short[] frame) {
        double sum = 0;
        int max = difference.length - 1;
        for (int lag = 1; lag <= max; lag++) {
            double energy = 0;
            for (int i = 0; i < WINDOW - max; i++) {
                double delta = frame[i] - frame[i + lag];
                energy += delta * delta;
            }
            sum += energy;
            difference[lag] = sum > 0 ? energy * lag / sum : 1;
        }
        for (int lag = 18; lag < max; lag++) {
            if (difference[lag] >= 0.14) continue;
            while (lag < max - 1 && difference[lag + 1] < difference[lag]) lag++;
            double left = difference[lag - 1], center = difference[lag], right = difference[lag + 1];
            double curvature = left + right - 2 * center;
            return RATE / (lag + (curvature > 0 ? 0.5 * (left - right) / curvature : 0));
        }
        return 0;
    }

    public static double midi(double hz) {
        return 69 + 12 * Math.log(hz / 440) / Math.log(2);
    }
}
