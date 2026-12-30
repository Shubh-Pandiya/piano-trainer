package com.shubh.pianotrainer.core;

/** Gradual tempo increases: speed up only after two accurate runs in a row; slow down after a rough one. */
public final class TempoLadder {
    public static final int STEP = 6;
    public static final double ADVANCE = 0.9;
    public static final double RETREAT = 0.7;

    public final int bpm;
    public final int streak;

    public TempoLadder(int bpm, int streak) {
        this.bpm = bpm;
        this.streak = streak;
    }

    public TempoLadder record(double score, int minBpm, int maxBpm) {
        if (score >= ADVANCE) {
            int s = streak + 1;
            if (s >= 2 && bpm < maxBpm) return new TempoLadder(Math.min(maxBpm, bpm + STEP), 0);
            return new TempoLadder(bpm, s);
        }
        if (score < RETREAT) return new TempoLadder(Math.max(minBpm, bpm - STEP), 0);
        return new TempoLadder(bpm, 0);
    }
}
