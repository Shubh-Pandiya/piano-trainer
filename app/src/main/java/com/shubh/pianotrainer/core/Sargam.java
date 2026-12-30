package com.shubh.pianotrainer.core;

/** Teaching convention: movable Sa is anchored to C in this app. */
public final class Sargam {
    private static final String[] SHORT = {"Sa", "re", "Re", "ga", "Ga", "Ma", "Mā", "Pa", "dha", "Dha", "ni", "Ni"};

    private Sargam() {}

    public static String label(int midi) { return SHORT[Math.floorMod(midi, 12)]; }

    public static String spoken(int midi) {
        switch (Math.floorMod(midi, 12)) {
            case 1: return "komal Re";
            case 3: return "komal Ga";
            case 6: return "tivra Ma";
            case 8: return "komal Dha";
            case 10: return "komal Ni";
            default: return label(midi);
        }
    }
}
