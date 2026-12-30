package com.shubh.pianotrainer.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** One moment in a piece: one or more keys struck together, their finger numbers, and the duration in beats. */
public final class Step {
    public final int[] midis;
    public final int[] fingers;
    public final double beats;

    public Step(int[] midis, int[] fingers, double beats) {
        this.midis = midis;
        this.fingers = fingers;
        this.beats = beats;
    }

    public static boolean isLeftHand(int midi) {
        return midi < Notes.MIDDLE_C;
    }

    public int fingerFor(int midi) {
        for (int i = 0; i < midis.length; i++) if (midis[i] == midi) return fingers[i];
        return 0;
    }

    public boolean contains(int midi) {
        for (int m : midis) if (m == midi) return true;
        return false;
    }

    /** Beginner rhythm syllable for this duration. */
    public String syllable() {
        if (beats >= 4) return "ta-a-a-a";
        if (beats >= 3) return "ta-a-a";
        if (beats >= 2) return "ta-a";
        return "ta";
    }

    /**
     * Parses compact notation: tokens separated by spaces, each "NOTE/finger[+NOTE/finger]:beats".
     * Example: "C4/1:1 E4/3:1 C3/5+G4/5:4".
     */
    public static List<Step> parse(String s) {
        List<Step> out = new ArrayList<>();
        for (String tok : s.trim().split("\\s+")) {
            String[] parts = tok.split(":");
            double beats = parts.length > 1 ? Double.parseDouble(parts[1]) : 1;
            String[] notes = parts[0].split("\\+");
            int[] m = new int[notes.length];
            int[] f = new int[notes.length];
            for (int i = 0; i < notes.length; i++) {
                String[] nf = notes[i].split("/");
                m[i] = Notes.parse(nf[0]);
                f[i] = nf.length > 1 ? Integer.parseInt(nf[1]) : 0;
            }
            out.add(new Step(m, f, beats));
        }
        return Collections.unmodifiableList(out);
    }

    public static double totalBeats(List<Step> steps) {
        double t = 0;
        for (Step s : steps) t += s.beats;
        return t;
    }
}
