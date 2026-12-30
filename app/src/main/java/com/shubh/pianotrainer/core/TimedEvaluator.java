package com.shubh.pianotrainer.core;

import java.util.ArrayList;
import java.util.List;

/** Scores a performance against a metronome: right key and right time. */
public final class TimedEvaluator {

    public static final class Played {
        public final int midi;
        public final long ms;

        public Played(int midi, long ms) {
            this.midi = midi;
            this.ms = ms;
        }
    }

    public static final class Report {
        public int expected;
        public int onTime;
        public int offTime;
        public int wrong;
        public int missed;
        public long meanOffsetMs;
        public double score;
        public String feedback;
    }

    private TimedEvaluator() {}

    public static long beatMs(int bpm) {
        return Math.round(60000.0 / bpm);
    }

    public static long toleranceMs(int bpm) {
        return Math.max(100, beatMs(bpm) / 4);
    }

    /**
     * @param played key presses with times in ms relative to beat 1 of the piece (after the count-in),
     *               already corrected for the device's measured touch/audio latency.
     */
    public static Report evaluate(List<Step> steps, int bpm, List<Played> played) {
        long beat = beatMs(bpm);
        long tol = toleranceMs(bpm);
        long window = beat / 2;

        List<long[]> exp = new ArrayList<>(); // {midi, onsetMs, stepIndex}
        double t = 0;
        for (int i = 0; i < steps.size(); i++) {
            Step s = steps.get(i);
            for (int m : s.midis) exp.add(new long[]{m, Math.round(t * beat), i});
            t += s.beats;
        }
        boolean[] matched = new boolean[exp.size()];

        Report r = new Report();
        r.expected = exp.size();
        long offsetSum = 0;
        int offsetCount = 0;
        String firstIssue = null;

        for (Played p : played) {
            int best = -1;
            long bestAbs = Long.MAX_VALUE;
            for (int i = 0; i < exp.size(); i++) {
                if (matched[i] || exp.get(i)[0] != p.midi) continue;
                long d = Math.abs(p.ms - exp.get(i)[1]);
                if (d <= window && d < bestAbs) {
                    bestAbs = d;
                    best = i;
                }
            }
            if (best < 0) {
                r.wrong++;
                if (firstIssue == null) {
                    int near = nearestExpected(exp, matched, p.ms);
                    if (near >= 0 && Math.abs(exp.get(near)[1] - p.ms) <= window) {
                        int target = (int) exp.get(near)[0];
                        firstIssue = "Note " + (exp.get(near)[2] + 1) + ": you played " + Notes.name(p.midi) + " but it's "
                                + Notes.name(target) + " — " + Notes.describeMove(target, p.midi) + ".";
                    } else {
                        firstIssue = "An extra " + Notes.name(p.midi) + " was played between notes.";
                    }
                }
                continue;
            }
            matched[best] = true;
            long off = p.ms - exp.get(best)[1];
            offsetSum += off;
            offsetCount++;
            if (Math.abs(off) <= tol) {
                r.onTime++;
            } else {
                r.offTime++;
                if (firstIssue == null) {
                    firstIssue = "Note " + (exp.get(best)[2] + 1) + " (" + Notes.name(p.midi) + ") was "
                            + Math.abs(off) + " ms " + (off < 0 ? "early" : "late") + ".";
                }
            }
        }
        for (int i = 0; i < exp.size(); i++) {
            if (!matched[i]) {
                r.missed++;
                if (firstIssue == null) {
                    firstIssue = "Note " + (exp.get(i)[2] + 1) + " (" + Notes.name((int) exp.get(i)[0]) + ") was missed.";
                }
            }
        }
        r.meanOffsetMs = offsetCount == 0 ? 0 : offsetSum / offsetCount;
        double denom = r.expected + r.wrong;
        r.score = denom == 0 ? 0 : Math.min(1.0, (r.onTime + 0.5 * r.offTime) / denom);

        StringBuilder sb = new StringBuilder();
        sb.append(r.onTime).append("/").append(r.expected).append(" on time");
        if (r.offTime > 0) sb.append(", ").append(r.offTime).append(" right key but off the beat");
        if (r.wrong > 0) sb.append(", ").append(r.wrong).append(" wrong/extra");
        if (r.missed > 0) sb.append(", ").append(r.missed).append(" missed");
        sb.append(". ");
        if (offsetCount >= 3 && Math.abs(r.meanOffsetMs) >= tol / 2) {
            sb.append(r.meanOffsetMs < 0 ? "You tend to rush (early by ~" : "You tend to drag (late by ~")
                    .append(Math.abs(r.meanOffsetMs)).append(" ms) — listen for the click. ");
        }
        if (firstIssue != null) sb.append("First thing to fix: ").append(firstIssue);
        else sb.append("Clean run!");
        r.feedback = sb.toString().trim();
        return r;
    }

    private static int nearestExpected(List<long[]> exp, boolean[] matched, long ms) {
        int best = -1;
        long bestAbs = Long.MAX_VALUE;
        for (int i = 0; i < exp.size(); i++) {
            if (matched[i]) continue;
            long d = Math.abs(ms - exp.get(i)[1]);
            if (d < bestAbs) {
                bestAbs = d;
                best = i;
            }
        }
        return best;
    }

    public static final class BeatReport {
        public long medianOffsetMs;
        public long spreadMs;
        public double score;
        public boolean calibrationUsable;
        public String feedback;
    }

    /**
     * Steady-beat tapping. Offsets are tap time minus click time. The median is the learner's
     * habitual offset (mostly device touch + audio latency); spread measures steadiness.
     */
    public static BeatReport evaluateBeat(int bpm, int beats, List<Long> tapMs) {
        long beat = beatMs(bpm);
        List<Long> offs = new ArrayList<>();
        boolean[] used = new boolean[beats];
        for (long t : tapMs) {
            int k = (int) Math.round((double) t / beat);
            if (k < 0 || k >= beats || used[k]) continue;
            used[k] = true;
            offs.add(t - k * beat);
        }
        BeatReport r = new BeatReport();
        if (offs.size() < 3) {
            r.feedback = "Not enough taps — tap one key on every click.";
            return r;
        }
        List<Long> sorted = new ArrayList<>(offs);
        java.util.Collections.sort(sorted);
        r.medianOffsetMs = sorted.get(sorted.size() / 2);
        List<Long> dev = new ArrayList<>();
        for (long o : offs) dev.add(Math.abs(o - r.medianOffsetMs));
        java.util.Collections.sort(dev);
        r.spreadMs = dev.get(dev.size() / 2);
        long tol = toleranceMs(bpm);
        int steady = 0;
        for (long o : offs) if (Math.abs(o - r.medianOffsetMs) <= tol) steady++;
        r.score = (double) steady / beats;
        r.calibrationUsable = offs.size() >= beats * 3 / 4 && r.spreadMs <= tol && Math.abs(r.medianOffsetMs) <= 300;
        r.feedback = steady + "/" + beats + " taps steady (typical wobble ±" + r.spreadMs + " ms).";
        return r;
    }
}
