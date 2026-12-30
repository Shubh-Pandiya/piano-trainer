package com.shubh.pianotrainer.ui;

import com.shubh.pianotrainer.core.Exercise;
import java.util.Locale;

/**
 * Teaching repertoire, easiest first. Every melody is public domain or traditional, arranged here as a
 * simplified right-hand line (single notes, so microphone scoring works). No lyrics are included.
 */
enum PracticeSong {
    MARY(Level.BEGINNER, "Mary Had a Little Lamb", null, "Traditional American, 1830s",
            "Three notes · C position", "Thumb on middle C. Uses only fingers 1, 2, 3 and one reach to 5.",
            "E4/3 D4/2 C4/1 D4/2 E4/3 E4/3 E4/3:2 D4/2 D4/2 D4/2:2 E4/3 G4/5 G4/5:2 "
                    + "E4/3 D4/2 C4/1 D4/2 E4/3 E4/3 E4/3 E4/3 D4/2 D4/2 E4/3 D4/2 C4/1:4"),
    TWINKLE(Level.BEGINNER, "Twinkle, Twinkle, Little Star", null, "Traditional French melody, 1761",
            "Six notes · C position", "Stay in C position; finger 5 stretches from G up to A and comes back.",
            "C4/1 C4/1 G4/5 G4/5 A4/5 A4/5 G4/5:2 F4/4 F4/4 E4/3 E4/3 D4/2 D4/2 C4/1:2 "
                    + "G4/5 G4/5 F4/4 F4/4 E4/3 E4/3 D4/2:2 G4/5 G4/5 F4/4 F4/4 E4/3 E4/3 D4/2:2 "
                    + "C4/1 C4/1 G4/5 G4/5 A4/5 A4/5 G4/5:2 F4/4 F4/4 E4/3 E4/3 D4/2 D4/2 C4/1:2"),
    ALANKAR_1(Level.BEGINNER, "Alankar 1 · Sa to Sa", "अलंकार १", "Traditional Hindustani exercise",
            "Sargam scale · thumb under", "Sa Re Ga Ma Pa Dha Ni Sa and back. The thumb passes under on Ma going up; 3 crosses over going down.",
            "C4/1 D4/2 E4/3 F4/1 G4/2 A4/3 B4/4 C5/5:2 C5/5 B4/4 A4/3 G4/2 F4/1 E4/3 D4/2 C4/1:2"),
    ODE(Level.ELEMENTARY, "Ode to Joy", null, "Beethoven, Symphony No. 9 (1824)",
            "Five notes · C position", "Keep one finger per key. Hold the dotted notes a little longer.",
            "E4/3 E4/3 F4/4 G4/5 G4/5 F4/4 E4/3 D4/2 C4/1 C4/1 D4/2 E4/3 E4/3:1.5 D4/2:0.5 D4/2:2 "
                    + "E4/3 E4/3 F4/4 G4/5 G4/5 F4/4 E4/3 D4/2 C4/1 C4/1 D4/2 E4/3 D4/2:1.5 C4/1:0.5 C4/1:2"),
    JINGLE(Level.ELEMENTARY, "Jingle Bells (chorus)", null, "James Lord Pierpont (1857)",
            "Repeated notes · C position", "Lift and replay each repeated note clearly so the mic hears every one.",
            "E4/3 E4/3 E4/3:2 E4/3 E4/3 E4/3:2 E4/3 G4/5 C4/1:1.5 D4/2:0.5 E4/3:4 "
                    + "F4/4 F4/4 F4/4:1.5 F4/4:0.5 F4/4 E4/3 E4/3 E4/3:0.5 E4/3:0.5 E4/3 D4/2 D4/2 E4/3 D4/2:2 G4/5:2"),
    ALANKAR_2(Level.ELEMENTARY, "Alankar 2 · Groups of three", "अलंकार २", "Traditional Hindustani exercise",
            "Sa Re Ga, Re Ga Ma… · one shift", "Climb in overlapping groups of three, then move the thumb to Ma for the top half.",
            "C4/1 D4/2 E4/3 D4/2 E4/3 F4/4 E4/3 F4/4 G4/5 F4/1 G4/2 A4/3 G4/2 A4/3 B4/4 A4/3 B4/4 C5/5:2"),
    LULLABY(Level.ELEMENTARY, "Brahms' Lullaby", null, "Johannes Brahms, Wiegenlied (1868)",
            "Wide hand · one shift", "Open the hand from E to C for the first phrase, then return to C position.",
            "E4/1 E4/1 G4/2:2 E4/1 E4/1 G4/2:2 E4/1 G4/2 C5/5:1.5 B4/4:0.5 A4/3:2 G4/2 "
                    + "D4/2 E4/3 F4/4:2 D4/2 D4/2 E4/3 F4/4:2 D4/2 C4/1:3"),
    BIRTHDAY(Level.INTERMEDIATE, "Happy Birthday", null, "Hill sisters, Good Morning to All (1893)",
            "Leaps · one black key", "Jump up an octave in the third phrase; play B flat with finger 4 near the end.",
            "C4/1:0.5 C4/1:0.5 D4/2 C4/1 F4/4 E4/3:2 C4/1:0.5 C4/1:0.5 D4/2 C4/1 G4/5 F4/4:2 "
                    + "C4/1:0.5 C4/1:0.5 C5/5 A4/4 F4/3 E4/2 D4/1:2 A#4/4:0.5 A#4/4:0.5 A4/3 F4/1 G4/2 F4/1:2"),
    MINUET(Level.INTERMEDIATE, "Minuet in G (in C)", null, "Christian Petzold (c. 1725)",
            "Quick notes · hand shifts", "Transposed to C for beginners. Play the quick pairs evenly.",
            "G4/5 C4/1:0.5 D4/2:0.5 E4/3:0.5 F4/4:0.5 G4/5 C4/1 C4/1 "
                    + "A4/3 F4/1:0.5 G4/2:0.5 A4/3:0.5 B4/4:0.5 C5/5 C4/1 C4/1 "
                    + "F4/4 G4/5:0.5 F4/4:0.5 E4/3:0.5 D4/2:0.5 E4/3 F4/4:0.5 E4/3:0.5 D4/2:0.5 C4/1:0.5 "
                    + "D4/3 E4/4:0.5 D4/3:0.5 C4/2:0.5 B3/1:0.5 C4/2:3"),
    CANON(Level.INTERMEDIATE, "Canon in D (simplified)", null, "Johann Pachelbel (c. 1680)",
            "Slow melody · sharps", "The famous stepwise line in D major. Let each long note ring for two beats.",
            "F#4/5:2 E4/4:2 D4/3:2 C#4/2:2 B3/1:2 A3/1:2 B3/2:2 C#4/3:2 "
                    + "D4/5:2 C#4/4:2 B3/3:2 A3/2:2 G3/1:2 F#3/1:2 G3/2:2 A3/3:2 D4/5:4"),
    FUR_ELISE(Level.ADVANCING, "Für Elise (opening)", null, "Ludwig van Beethoven (1810)",
            "Black-key turns · arpeggios", "One octave lower than written so it fits every keyboard. Keep the E–D♯ turn light.",
            "E4/5 D#4/4 E4/5 D#4/4 E4/5 B3/2 D4/4 C4/3 A3/1:2 C3/1 E3/2 A3/4 B3/5:2 "
                    + "E3/1 G#3/3 B3/4 C4/5:2 E4/5 D#4/4 E4/5 D#4/4 E4/5 B3/2 D4/4 C4/3 A3/1:2 "
                    + "C3/1 E3/2 A3/4 B3/5:2 E3/1 C4/5 B3/4 A3/3:3"),
    YAMAN(Level.ADVANCING, "Raag Yaman · Aaroh and avroh", "राग यमन", "Traditional Hindustani raag",
            "Tivra Ma · crossings", "Ascend Ni Re Ga Mā Dha Ni Sa, then descend Sa Ni Dha Pa Mā Ga Re Sa.",
            "B3/1 D4/2 E4/3 F#4/1 A4/2 B4/3 C5/4:2 B4/3 A4/2 G4/1 F#4/4 E4/3 D4/2 C4/1:3");

    enum Level {
        BEGINNER("Beginner"), ELEMENTARY("Elementary"), INTERMEDIATE("Intermediate"), ADVANCING("Advancing");
        final String label;
        Level(String label) { this.label = label; }
    }

    final Level level;
    final String title, hindi, source, focus, tip, notation;

    PracticeSong(Level level, String title, String hindi, String source, String focus, String tip, String notation) {
        this.level = level;
        this.title = title;
        this.hindi = hindi;
        this.source = source;
        this.focus = focus;
        this.tip = tip;
        this.notation = notation;
    }

    String id() {
        return "song-" + name().toLowerCase(Locale.ROOT);
    }

    Exercise exercise() {
        return Exercise.play(id(), null, title, source + " · " + focus + "\n" + tip + " Right hand only. Note accuracy is scored; take any tempo.", notation);
    }

    static PracticeSong find(String name) {
        for (PracticeSong song : values()) if (song.name().equals(name)) return song;
        return null;
    }
}
