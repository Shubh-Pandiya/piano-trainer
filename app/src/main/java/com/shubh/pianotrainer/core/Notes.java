package com.shubh.pianotrainer.core;

/**
 * MIDI note helpers. Find-all exercises use C3 (48) to C5 (72). Other exercises can show
 * G2 to F5 on large screens. Middle C is C4 (60).
 */
public final class Notes {
    public static final int LOW = 48;
    public static final int HIGH = 72;
    public static final int WIDE_LOW = 43;
    public static final int WIDE_HIGH = 77;
    public static final int MIDDLE_C = 60;

    private static final String[] NAMES = {"C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B"};

    private Notes() {}

    public static String letter(int midi) {
        return NAMES[midi % 12];
    }

    public static String name(int midi) {
        return NAMES[midi % 12] + (midi / 12 - 1);
    }

    public static boolean isBlack(int midi) {
        int p = midi % 12;
        return p == 1 || p == 3 || p == 6 || p == 8 || p == 10;
    }

    public static int parse(String s) {
        String t = s.trim();
        int i = 1;
        int base;
        switch (Character.toUpperCase(t.charAt(0))) {
            case 'C': base = 0; break;
            case 'D': base = 2; break;
            case 'E': base = 4; break;
            case 'F': base = 5; break;
            case 'G': base = 7; break;
            case 'A': base = 9; break;
            case 'B': base = 11; break;
            default: throw new IllegalArgumentException("Bad note: " + s);
        }
        if (t.length() > 1 && t.charAt(1) == '#') {
            base++;
            i = 2;
        }
        int octave = Integer.parseInt(t.substring(i));
        return (octave + 1) * 12 + base;
    }

    /** All keys in the on-screen range with the given pitch class letter, e.g. "C". */
    public static int[] allOf(String letter) {
        int pc = parse(letter + "4") % 12;
        int count = 0;
        for (int m = LOW; m <= HIGH; m++) if (m % 12 == pc) count++;
        int[] out = new int[count];
        int k = 0;
        for (int m = LOW; m <= HIGH; m++) if (m % 12 == pc) out[k++] = m;
        return out;
    }

    private static int whiteIndex(int midi) {
        int[] idx = {0, -1, 1, -1, 2, 3, -1, 4, -1, 5, -1, 6};
        return (midi / 12) * 7 + idx[midi % 12];
    }

    /** Specific, actionable correction for a wrong key, e.g. "move 1 white key to the left". */
    public static String describeMove(int target, int played) {
        if (target == played) return "that's the right key";
        String dir = target < played ? "left" : "right";
        if (!isBlack(target) && !isBlack(played)) {
            int d = Math.abs(whiteIndex(target) - whiteIndex(played));
            return "move " + d + " white key" + (d == 1 ? "" : "s") + " to the " + dir;
        }
        int d = Math.abs(target - played);
        return "move " + d + " key" + (d == 1 ? "" : "s") + " (counting black keys) to the " + dir;
    }
}
